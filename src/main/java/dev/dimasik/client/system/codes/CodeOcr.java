package dev.dimasik.client.system.codes;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import javax.imageio.ImageIO;
import net.sourceforge.tess4j.ITessAPI;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.Word;

/**
 * Распознавание кода с картинки поста через Tess4J.
 *
 * <p>Порядок работы: картинка увеличивается втрое, переводится в оттенки серого и
 * бинаризуется, затем пробуется и инверсия ({@link CodeImagePrep}). Сомнительный
 * результат — низкая уверенность, похожие символы (O/0, I/l/1) или код, найденный
 * только эвристикой — помечается {@code needsConfirmation} и сам не активируется.
 *
 * <p>Tess4J грузится лениво: без него модуль продолжает работать по тексту постов.
 */
public final class CodeOcr implements AutoCloseable {
   /** Символы, которые OCR путает между собой: ноль с буквой O, единица с I и l. */
   private static final String CONFUSABLE = "0OoIl1|";
   /** С похожими символами код считается надёжным только при очень высокой уверенности. */
   private static final float STRICT_CONFIDENCE = 95.0F;
   private static final String CHAR_WHITELIST =
         "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_/ ";
   /** Пары «код с дефисом» и «буквы+цифры» — на случай, если на картинке нет «/code». */
   private static final Pattern HYPHEN_TOKEN = Pattern.compile("\\b[A-Za-z0-9]{2,}[-_][A-Za-z0-9]{2,}\\b");
   private static final Pattern MIXED_TOKEN =
         Pattern.compile("\\b(?=[A-Za-z0-9]{6,20}\\b)(?=[A-Za-z0-9]*\\d)(?=[A-Za-z0-9]*[A-Za-z])[A-Za-z0-9]+\\b");
   private static final List<String> WINDOWS_LIBRARIES = List.of(
         "libtesseract554", "libtesseract553", "libtesseract550", "libtesseract5",
         "libleptonica1870", "libleptonica1850", "libleptonica1840");
   private static final String RESOURCE_PREFIX = "win32-x86-64";

   /** Один распознанный кандидат. */
   public record Candidate(String code, float confidence, boolean needsConfirmation, String reason, String variant) {
   }

   /**
    * Итог распознавания одной картинки.
    *
    * @param candidates   кандидаты, лучший первым
    * @param text         весь распознанный текст (для логов)
    * @param status       пустая строка или причина, почему OCR не сработал
    * @param engineReady  Tess4J и tessdata на месте
    */
   public record Result(List<Candidate> candidates, String text, String status, boolean engineReady) {
      public Result {
         candidates = candidates == null ? List.of() : List.copyOf(candidates);
         text = text == null ? "" : text;
         status = status == null ? "" : status;
      }

      static Result failed(String status, boolean engineReady) {
         return new Result(List.of(), "", status, engineReady);
      }
   }

   /** Держит Tesseract отдельным классом, чтобы его не грузил сам {@code CodeOcr}. */
   private static final class Engine {
      private final Tesseract tesseract = new Tesseract();

      Engine(Path tessdata, String language) {
         this.tesseract.setDatapath(tessdata.toAbsolutePath().toString());
         this.tesseract.setLanguage(language);
         this.tesseract.setOcrEngineMode(ITessAPI.TessOcrEngineMode.OEM_LSTM_ONLY);
         // LSTM игнорирует белый список символов, но с ним легче на старых данных,
         // а лишнее всё равно отсекает regex кода.
         this.tesseract.setVariable("tessedit_char_whitelist", CHAR_WHITELIST);
         this.tesseract.setVariable("user_defined_dpi", "300");
      }

      List<Word> words(BufferedImage image, int pageSegMode) {
         this.tesseract.setPageSegMode(pageSegMode);
         List<Word> words = this.tesseract.getWords(image, ITessAPI.TessPageIteratorLevel.RIL_WORD);
         return words == null ? List.of() : words;
      }
   }

   private final Path directory;
   private volatile String language = "eng";
   private volatile float minConfidence = 80.0F;
   private Engine engine;
   private String engineLanguage = "";
   private boolean nativePrepared;
   private String status = "";

   /**
    * @param directory папка модуля, {@code config/skadi/codesfarm}: внутри ожидается
    *                  {@code tessdata} с файлами языков
    */
   public CodeOcr(Path directory) {
      this.directory = directory;
   }

   public void setLanguage(String value) {
      this.language = value == null || value.isBlank() ? "eng" : value.strip();
   }

   public void setMinConfidence(float value) {
      this.minConfidence = Math.clamp(value, 0.0F, 100.0F);
   }

   public Path tessdataDirectory() {
      return this.directory.resolve("tessdata");
   }

   /** Последняя причина, почему OCR не сработал. */
   public synchronized String status() {
      return this.status;
   }

   /**
    * Ищет код на картинке. Вызывается только из фонового потока.
    *
    * @param image   байты картинки
    * @param profile профиль, из которого берётся regex кода
    */
   public Result recognize(byte[] image, CodeProfile profile) {
      BufferedImage source;
      try {
         source = ImageIO.read(new ByteArrayInputStream(image));
      } catch (IOException unreadable) {
         return Result.failed("Картинка не читается: " + describe(unreadable), true);
      }
      if (source == null) {
         return Result.failed("Неподдерживаемый формат картинки", true);
      }
      Engine current;
      try {
         current = engine();
      } catch (Throwable missing) {
         String reason = tessdataHint(missing);
         synchronized (this) {
            this.status = reason;
         }
         return Result.failed(reason, false);
      }

      Pattern strict = profile.compiledCodePattern();
      Pattern relaxed = relaxed(profile.codeRegex());
      Map<String, Candidate> best = new LinkedHashMap<>();
      StringBuilder allText = new StringBuilder();

      for (CodeImagePrep.Variant variant : CodeImagePrep.variants(source)) {
         for (int pageSegMode : new int[] {ITessAPI.TessPageSegMode.PSM_SINGLE_BLOCK,
               ITessAPI.TessPageSegMode.PSM_SINGLE_LINE}) {
            List<Word> words;
            try {
               words = current.words(variant.image(), pageSegMode);
            } catch (Throwable broken) {
               String reason = "OCR не выполнился: " + describe(broken);
               synchronized (this) {
                  this.status = reason;
               }
               return Result.failed(reason, false);
            }
            if (words.isEmpty()) {
               continue;
            }
            StringBuilder text = new StringBuilder();
            for (Word word : words) {
               if (word.getText() != null) {
                  text.append(word.getText().strip()).append(' ');
               }
            }
            String joined = text.toString().strip();
            if (joined.isEmpty()) {
               continue;
            }
            allText.append(joined).append('\n');
            collect(best, CodeParser.codes(strict, joined), words, variant.name(), false);
            collect(best, CodeParser.codes(relaxed, joined), words, variant.name(), true);
            collect(best, tokens(joined), words, variant.name(), true);
         }
      }

      if (best.isEmpty()) {
         String reason = allText.isEmpty() ? "OCR ничего не прочитал" : "Код на картинке не найден";
         synchronized (this) {
            this.status = reason;
         }
         return new Result(List.of(), allText.toString().strip(), reason, true);
      }

      List<Candidate> candidates = new ArrayList<>(markCollisions(List.copyOf(best.values())));
      candidates.sort((left, right) -> Float.compare(right.confidence(), left.confidence()));
      synchronized (this) {
         this.status = "";
      }
      return new Result(candidates, allText.toString().strip(), "", true);
   }

   private void collect(Map<String, Candidate> best, List<String> codes,
         List<Word> words, String variant, boolean heuristic) {
      for (String code : codes) {
         if (!CodeProfile.CODE_WHITELIST.matcher(code).matches()) {
            continue;
         }
         float confidence = confidenceOf(code, words);
         Candidate candidate = judge(code, confidence, variant, heuristic);
         Candidate previous = best.get(code);
         if (previous == null) {
            best.put(code, candidate);
            continue;
         }
         // Из двух проходов берём лучший: более высокую уверенность и меньше сомнений.
         boolean needsConfirmation = previous.needsConfirmation() && candidate.needsConfirmation();
         Candidate better = candidate.confidence() > previous.confidence() ? candidate : previous;
         best.put(code, new Candidate(code, better.confidence(), needsConfirmation,
               needsConfirmation ? better.reason() : "", better.variant()));
      }
   }

   /** Решает, можно ли коду верить без подтверждения владельцем клиента. */
   private Candidate judge(String code, float confidence, String variant, boolean heuristic) {
      boolean confusable = hasConfusable(code);
      if (heuristic) {
         return new Candidate(code, confidence, true, "код прочитан без «/code» рядом", variant);
      }
      if (confidence < this.minConfidence) {
         return new Candidate(code, confidence, true, "низкая уверенность " + Math.round(confidence) + "%", variant);
      }
      if (confusable && confidence < STRICT_CONFIDENCE) {
         return new Candidate(code, confidence, true,
               "похожие символы (O/0, I/l/1) при уверенности " + Math.round(confidence) + "%", variant);
      }
      return new Candidate(code, confidence, false, "", variant);
   }

   /**
    * Если два прохода прочитали один код по-разному и различия только в похожих
    * символах — верить нельзя ни одному варианту.
    */
   private static List<Candidate> markCollisions(List<Candidate> candidates) {
      Map<String, Integer> groups = new LinkedHashMap<>();
      for (Candidate candidate : candidates) {
         groups.merge(canonical(candidate.code()), 1, Integer::sum);
      }
      List<Candidate> result = new ArrayList<>(candidates.size());
      for (Candidate candidate : candidates) {
         if (groups.getOrDefault(canonical(candidate.code()), 1) > 1 && !candidate.needsConfirmation()) {
            result.add(new Candidate(candidate.code(), candidate.confidence(), true,
                  "варианты разошлись в похожих символах (O/0, I/l/1)", candidate.variant()));
         } else {
            result.add(candidate);
         }
      }
      return List.copyOf(result);
   }

   /** Код без различий между O и 0, I, l и 1: так видно «одинаковые» прочтения. */
   static String canonical(String code) {
      StringBuilder out = new StringBuilder(code.length());
      for (int i = 0; i < code.length(); i++) {
         char symbol = Character.toUpperCase(code.charAt(i));
         out.append(switch (symbol) {
            case 'O' -> '0';
            case 'I', 'L', '|' -> '1';
            default -> symbol;
         });
      }
      return out.toString();
   }

   /** Уверенность слова, в котором встретился код; если слова нет — средняя по странице. */
   private static float confidenceOf(String code, List<Word> words) {
      float total = 0.0F;
      int counted = 0;
      for (Word word : words) {
         String text = word.getText() == null ? "" : word.getText().strip();
         if (text.isEmpty()) {
            continue;
         }
         total += word.getConfidence();
         counted++;
         if (text.contains(code)) {
            return word.getConfidence();
         }
      }
      return counted == 0 ? 0.0F : total / counted;
   }

   static boolean hasConfusable(String code) {
      for (int i = 0; i < code.length(); i++) {
         if (CONFUSABLE.indexOf(code.charAt(i)) >= 0) {
            return true;
         }
      }
      return false;
   }

   /** Кандидаты из текста без «/code»: «CobraGrief-Q3B2» или «A1B2C3D4». */
   static List<String> tokens(String text) {
      List<String> found = new ArrayList<>();
      for (Pattern pattern : List.of(HYPHEN_TOKEN, MIXED_TOKEN)) {
         Matcher matcher = pattern.matcher(text);
         while (matcher.find() && found.size() < 8) {
            String token = matcher.group();
            if (CodeProfile.CODE_WHITELIST.matcher(token).matches() && !found.contains(token)) {
               found.add(token);
            }
         }
      }
      return List.copyOf(found);
   }

   /** Тот же regex, но «/code» разрешено без слэша: OCR его часто теряет. */
   static Pattern relaxed(String codeRegex) {
      try {
         return Pattern.compile(codeRegex.replace("/code", "/?\\s*code"));
      } catch (PatternSyntaxException broken) {
         return Pattern.compile(CodeProfile.DEFAULT_CODE_REGEX.replace("/code", "/?\\s*code"));
      }
   }

   private synchronized Engine engine() throws Exception {
      String wanted = this.language;
      if (this.engine != null && wanted.equals(this.engineLanguage)) {
         return this.engine;
      }
      Path tessdata = this.tessdataDirectory();
      if (!Files.isDirectory(tessdata) || trainedData(tessdata).isEmpty()) {
         throw new IllegalStateException("нет файлов языка в " + tessdata.toAbsolutePath());
      }
      this.prepareNative();
      this.engine = new Engine(tessdata, wanted);
      this.engineLanguage = wanted;
      this.status = "";
      return this.engine;
   }

   private static List<String> trainedData(Path tessdata) {
      try (var files = Files.list(tessdata)) {
         return files.map(path -> path.getFileName().toString())
               .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".traineddata"))
               .toList();
      } catch (IOException unreadable) {
         return List.of();
      }
   }

   /**
    * Распаковывает нативные библиотеки из jar рядом с конфигом и показывает их JNA.
    * Tess4J умеет это сам, но внутри вложенного jar Fabric его поиск по classpath
    * ненадёжен, поэтому берём ресурсы напрямую.
    */
   private void prepareNative() {
      if (this.nativePrepared) {
         return;
      }
      this.nativePrepared = true;
      if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
         return;
      }
      try {
         Path target = this.directory.resolve("native").resolve(RESOURCE_PREFIX);
         Files.createDirectories(target);
         boolean extracted = false;
         for (String library : WINDOWS_LIBRARIES) {
            String resource = "/" + RESOURCE_PREFIX + "/" + library + ".dll";
            Path file = target.resolve(library + ".dll");
            if (Files.exists(file)) {
               extracted = true;
               continue;
            }
            try (InputStream input = CodeOcr.class.getResourceAsStream(resource)) {
               if (input == null) {
                  continue;
               }
               Path temporary = target.resolve(library + ".dll.part");
               try (OutputStream output = Files.newOutputStream(temporary)) {
                  input.transferTo(output);
               }
               Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
               extracted = true;
            }
         }
         if (extracted) {
            String existing = System.getProperty("jna.library.path", "");
            String path = target.toAbsolutePath().toString();
            if (!existing.contains(path)) {
               System.setProperty("jna.library.path", existing.isBlank() ? path : path + java.io.File.pathSeparator + existing);
            }
         }
      } catch (Exception broken) {
         // Не смертельно: JNA ещё может найти системный tesseract.
         this.status = "Нативные библиотеки не распакованы: " + describe(broken);
      }
   }

   /** Понятная подсказка вместо стектрейса, когда OCR не поднялся. */
   private String tessdataHint(Throwable error) {
      return "OCR недоступен (" + describe(error) + "). Положи eng.traineddata в "
            + this.tessdataDirectory().toAbsolutePath();
   }

   @Override
   public synchronized void close() {
      this.engine = null;
      this.engineLanguage = "";
   }

   private static String describe(Throwable error) {
      String message = error.getMessage();
      return error.getClass().getSimpleName() + (message == null || message.isBlank() ? "" : ": " + message);
   }
}
