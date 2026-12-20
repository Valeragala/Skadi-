package dev.dimasik.client.system.codes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.jsoup.Jsoup;

/**
 * Регрессии CodesFarm: разбор поста, адреса, таймер слива, сборка команды, чтение
 * текста из HTML канала, история и правила OCR. Запуск: {@code gradlew verifyCodeParser}.
 */
public final class CodeParserRegressionTest {
   private static final CodeProfile COBRA = CodeProfile.cobraGrief().withChannel("cobragrief_news");
   private static int checks;

   public static void main(String[] args) throws Exception {
      examplePost();
      activationsAndReward();
      addresses();
      dropTimer();
      commandBuilding();
      channelNormalization();
      addressMatching();
      htmlText();
      history();
      historyRetention();
      ocrRules();
      imagePreparation();
      System.out.println("CodesFarm: " + checks + " checks passed.");
   }

   /** Пример из задачи: «⚡ Код на 150 активаций:\n\n/code CobraGrief-Q3B2». */
   private static void examplePost() {
      ChannelPost post = new ChannelPost(1001L, "\u26a1 Код на 150 активаций:\n\n/code CobraGrief-Q3B2",
            List.of(), Instant.parse("2026-12-07T10:15:00Z"));
      CodeParser.Result result = CodeParser.parse(COBRA, post);
      assertEquals(1, result.codes().size(), "в посте один код");
      CodeAnnouncement found = result.codes().getFirst();
      assertEquals("CobraGrief-Q3B2", found.code(), "код из текста");
      assertEquals(150, found.activations(), "количество активаций");
      assertEquals("CobraGrief", found.server(), "сервер из префикса кода");
      assertEquals("", found.reward(), "награды в посте нет");
      assertTrue(result.dropIn() == null, "анонса слива в посте нет");
      assertTrue(!found.fromPhoto(), "код взят из текста, не с фото");
      assertTrue(!found.needsConfirmation(), "текстовый код не требует подтверждения");
      assertEquals(1001L, found.postId(), "номер поста сохранён");
      assertEquals("cobragrief_news", found.channel(), "канал сохранён");
      assertEquals("CobraGrief-Q3B2 | CobraGrief | 150 актив.", found.describe(), "строка для чата");
   }

   private static void activationsAndReward() {
      assertEquals(150, CodeParser.activations("Код на 150 активаций"), "«на N активаций»");
      assertEquals(50, CodeParser.activations("Активаций: 50"), "«активаций: N»");
      assertEquals(1, CodeParser.activations("1 активация, успей первым"), "одна активация");
      assertEquals(0, CodeParser.activations("Код для всех"), "количества нет");
      assertEquals("500к монет", CodeParser.reward("Награда: 500к монет\nСпешите"), "награда по метке");
      assertEquals("1000 монет", CodeParser.reward("Дадим 1000 монет каждому"), "награда по сумме");
      assertEquals("", CodeParser.reward("Код на 150 активаций"), "активации не награда");
      // Многострочная метка не должна утащить следующую строку.
      assertEquals("алмазный сет", CodeParser.reward("Приз — алмазный сет\n/code TEST-1"), "награда до конца строки");
   }

   private static void addresses() {
      assertEquals(List.of("mc.cobragrief.xyz"), CodeParser.addresses("Заходи на mc.cobragrief.xyz и активируй"),
            "адрес сервера из текста");
      assertEquals(List.of("mc.cobragrief.xyz", "mc.cobragrief.space"),
            CodeParser.addresses("IP: mc.cobragrief.xyz / mc.cobragrief.space"), "два адреса по порядку");
      assertEquals(List.of(), CodeParser.addresses("Подписывайся: https://t.me/channel и vk.com/group"),
            "соцсети не адреса сервера");
      assertEquals(List.of(), CodeParser.addresses("Смотри banner.png"), "имя файла не адрес");
   }

   private static void dropTimer() {
      assertEquals(Duration.ofMinutes(5), CodeParser.dropIn("Через 5 мин. слив кода!"), "«через N мин. слив»");
      assertEquals(Duration.ofMinutes(10), CodeParser.dropIn("через 10 минут раздача кода"), "«через N минут раздача»");
      assertEquals(Duration.ofSeconds(30), CodeParser.dropIn("Слив кода через 30 сек"), "обратный порядок, секунды");
      assertEquals(Duration.ofMinutes(2), CodeParser.dropIn("Злив коду через 2 хв"), "украинский вариант");
      assertTrue(CodeParser.dropIn("Через 5 минут стрим") == null, "без слова про слив таймера нет");
      assertTrue(CodeParser.dropIn("Код на 150 активаций") == null, "в обычном посте таймера нет");
      assertTrue(CodeParser.dropIn("Слив кода через 500 минут") == null, "слишком далёкий анонс игнорируется");
      assertEquals("5:00", CodeParser.formatCountdown(Duration.ofMinutes(5)), "формат таймера");
      assertEquals("0:09", CodeParser.formatCountdown(Duration.ofSeconds(9)), "формат секунд");
      assertEquals("0:00", CodeParser.formatCountdown(Duration.ofSeconds(-5)), "просроченный таймер");
   }

   private static void commandBuilding() {
      assertEquals("code CobraGrief-Q3B2", COBRA.command("CobraGrief-Q3B2"), "команда из шаблона профиля");
      assertEquals("code ABC", COBRA.withCommandTemplate("/code {code}").command("ABC"), "слэш в шаблоне убирается");
      assertEquals("promo use ABC", COBRA.withCommandTemplate("promo use {code}").command("ABC"), "свой шаблон");
      assertEquals("code ABC", COBRA.withCommandTemplate("code").command("ABC"), "шаблон без {code}");
      assertTrue(COBRA.command("ab") == null, "слишком короткий код отклонён");
      assertTrue(COBRA.command("code ABC") == null, "пробел в коде отклонён");
      assertTrue(COBRA.command("say привет") == null, "текст из канала командой не станет");
      assertTrue(COBRA.command("ABC\nsay hi") == null, "перенос строки отклонён");
      assertTrue(COBRA.command("ABC\u00a7c") == null, "цветовой код отклонён");
      assertTrue(COBRA.command(null) == null, "пустой код отклонён");
      assertTrue(COBRA.command("A".repeat(33)) == null, "слишком длинный код отклонён");
      // Код из поста всегда проходит тот же белый список, что и команда.
      ChannelPost nasty = new ChannelPost(7L, "/code ../../etc/passwd\n/code OK-CODE", List.of(), null);
      List<CodeAnnouncement> codes = CodeParser.parse(COBRA, nasty).codes();
      assertEquals(1, codes.size(), "мусорный код не проходит regex");
      assertEquals("OK-CODE", codes.getFirst().code(), "нормальный код рядом найден");
   }

   private static void channelNormalization() {
      assertEquals("cobragrief_news", CodeProfile.normalizeChannel("@CobraGrief_News"), "@ и регистр");
      assertEquals("cobragrief", CodeProfile.normalizeChannel("https://t.me/s/CobraGrief"), "ссылка на веб-превью");
      assertEquals("cobragrief", CodeProfile.normalizeChannel("t.me/CobraGrief?before=10"), "ссылка с параметром");
      assertEquals("", CodeProfile.normalizeChannel("   "), "пустой канал");
      assertEquals("", CodeProfile.normalizeChannel("не-канал"), "недопустимые символы");
      assertTrue(!CodeProfile.cobraGrief().hasChannel(), "у профиля CobraGrief канал пустой до настройки");
      assertEquals(List.of("mc.cobragrief.xyz", "mc.cobragrief.space"), CodeProfile.cobraGrief().ips(),
            "адреса профиля CobraGrief");
      assertEquals("code {code}", CodeProfile.cobraGrief().commandTemplate(), "команда профиля CobraGrief");
   }

   private static void addressMatching() {
      assertTrue(COBRA.matchesAddress("mc.cobragrief.xyz"), "точное совпадение адреса");
      assertTrue(COBRA.matchesAddress("MC.CobraGrief.XYZ:25565"), "регистр и порт не мешают");
      assertTrue(COBRA.matchesAddress("play.mc.cobragrief.space"), "поддомен профиля подходит");
      assertTrue(!COBRA.matchesAddress("mc.funtime.su"), "чужой сервер не подходит");
      assertTrue(!COBRA.matchesAddress(""), "без адреса активации нет");
      assertTrue(!COBRA.withIps(List.of()).matchesAddress("mc.cobragrief.xyz"), "профиль без IP не активирует нигде");
   }

   /** Текст поста: спойлер читается как обычный текст, {@code <br>} — как перенос строки. */
   private static void htmlText() {
      String html = "<div class=\"tgme_widget_message_text\">\u26a1 Код на 150 активаций:<br><br>"
            + "<tg-spoiler>/code CobraGrief-Q3B2</tg-spoiler>&nbsp;<i>успей</i></div>";
      String text = TelegramWebSource.plainText(Jsoup.parse(html).selectFirst(".tgme_widget_message_text"));
      assertEquals("\u26a1 Код на 150 активаций:\n\n/code CobraGrief-Q3B2 успей", text, "текст со спойлером и <br>");
      ChannelPost post = new ChannelPost(5L, text, List.of(), null);
      assertEquals("CobraGrief-Q3B2", CodeParser.parse(COBRA, post).codes().getFirst().code(), "код из спойлера");
   }

   private static void history() throws Exception {
      Path file = Files.createTempFile("skadi-codes-history", ".json");
      Files.delete(file);
      try {
         CodeHistory history = new CodeHistory(file);
         history.load();
         ChannelPost first = new ChannelPost(10L, "привет", List.of(), null);
         ChannelPost second = new ChannelPost(11L, "Код на 150 активаций", List.of(), null);

         assertTrue(!history.isPrimed("chan"), "канал ещё не проходил первый запуск");
         assertEquals(2, history.prime("chan", List.of(first, second)), "первый запуск запоминает посты");
         assertTrue(history.isPrimed("chan"), "после первого запуска канал известен");
         assertEquals(0, history.selectFresh("chan", List.of(first, second)).size(),
               "старые посты после первого запуска не новые");

         ChannelPost third = new ChannelPost(12L, "/code NEW-CODE", List.of(), null);
         assertEquals(1, history.selectFresh("chan", List.of(second, third)).size(), "новый пост виден один раз");
         assertEquals(0, history.selectFresh("chan", List.of(second, third)).size(), "повторно тот же пост не новый");

         // Код дописали в старый пост: id тот же, содержимое другое.
         ChannelPost edited = new ChannelPost(11L, "Код на 150 активаций\n/code EDIT-CODE", List.of(), null);
         List<ChannelPost> fresh = history.selectFresh("chan", List.of(edited, third));
         assertEquals(1, fresh.size(), "правка старого поста считается новой");
         assertEquals(11L, fresh.getFirst().id(), "именно отредактированный пост");

         assertTrue(history.markUsed("NEW-CODE", "CobraGrief", "chan", "sent"), "код записан в историю");
         assertTrue(history.isUsed("new-code"), "регистр кода не важен");
         assertTrue(!history.markUsed("NEW-CODE", "CobraGrief", "chan", "sent"), "второй раз код не уходит");

         CodeHistory reloaded = new CodeHistory(file);
         reloaded.load();
         assertTrue(reloaded.isUsed("NEW-CODE"), "история пережила перезапуск");
         assertTrue(reloaded.isPrimed("chan"), "первый запуск канала пережил перезапуск");
         assertEquals(1, reloaded.size(), "в истории один код");

         reloaded.forgetChannel("chan");
         assertTrue(!reloaded.isPrimed("chan"), "канал можно забыть");
      } finally {
         Files.deleteIfExists(file);
      }
   }

   /** Записи о кодах живут в конфиге не дольше пяти минут. */
   private static void historyRetention() throws Exception {
      assertEquals(Duration.ofMinutes(5), CodeHistory.CODE_RETENTION, "срок хранения кода");
      Path file = Files.createTempFile("skadi-codes-retention", ".json");
      try {
         long old = System.currentTimeMillis() - Duration.ofMinutes(6).toMillis();
         long fresh = System.currentTimeMillis() - Duration.ofMinutes(1).toMillis();
         Files.writeString(file, "{\"codes\":["
               + "{\"code\":\"OLD-CODE\",\"profile\":\"CobraGrief\",\"channel\":\"chan\",\"time\":" + old
               + ",\"status\":\"sent\"},"
               + "{\"code\":\"NEW-CODE\",\"profile\":\"CobraGrief\",\"channel\":\"chan\",\"time\":" + fresh
               + ",\"status\":\"sent\"}],\"channels\":{}}");

         CodeHistory history = new CodeHistory(file);
         history.load();
         assertTrue(!history.isUsed("OLD-CODE"), "код старше пяти минут забыт");
         assertTrue(history.isUsed("NEW-CODE"), "свежий код ещё в истории");
         assertEquals(1, history.size(), "в истории остался один код");
         assertTrue(!Files.readString(file).contains("OLD-CODE"), "старый код убран и из файла");

         // Забытый код снова можно отправить: коды живут минуты и успевают закончиться.
         assertTrue(history.markUsed("OLD-CODE", "CobraGrief", "chan", "sent"), "забытый код пишется заново");
         assertEquals(2, history.size(), "теперь в истории два кода");
      } finally {
         Files.deleteIfExists(file);
      }
   }

   private static void ocrRules() {
      assertTrue(CodeOcr.hasConfusable("CODE-0O"), "ноль и O похожи");
      assertTrue(CodeOcr.hasConfusable("ABC-l1"), "l и 1 похожи");
      assertTrue(!CodeOcr.hasConfusable("ABC-XYZ"), "без похожих символов");
      assertEquals("C0BRA-Q3B2", CodeOcr.canonical("CobRa-q3b2"), "каноничный вид кода");
      assertEquals(CodeOcr.canonical("CODE-I1"), CodeOcr.canonical("CODE-11"), "I и 1 неразличимы");
      assertEquals(List.of("CobraGrief-Q3B2"), CodeOcr.tokens("ваш код CobraGrief-Q3B2 на сегодня"),
            "код с дефисом без «/code»");
      assertEquals(List.of("A1B2C3D4"), CodeOcr.tokens("код A1B2C3D4"), "код из букв и цифр");
      assertEquals(List.of(), CodeOcr.tokens("просто текст без кодов"), "в обычном тексте кодов нет");
      // Без слэша строгий regex не срабатывает, а смягчённый — да.
      assertEquals(List.of(), CodeParser.codes(COBRA.compiledCodePattern(), "code CobraGrief-Q3B2"),
            "строгий regex требует /code");
      assertEquals(List.of("CobraGrief-Q3B2"), CodeParser.codes(CodeOcr.relaxed(COBRA.codeRegex()), "code CobraGrief-Q3B2"),
            "смягчённый regex читает код без слэша");
   }

   /** Подготовка картинки: ×3, оттенки серого, порог Оцу, обычный и инвертированный вариант. */
   private static void imagePreparation() {
      BufferedImage source = new BufferedImage(40, 20, BufferedImage.TYPE_INT_RGB);
      Graphics2D graphics = source.createGraphics();
      try {
         graphics.setColor(Color.WHITE);
         graphics.fillRect(0, 0, 40, 20);
         graphics.setColor(Color.BLACK);
         graphics.fillRect(4, 4, 12, 12);
      } finally {
         graphics.dispose();
      }

      BufferedImage scaled = CodeImagePrep.upscale(source, CodeImagePrep.SCALE);
      assertEquals(120, scaled.getWidth(), "ширина выросла в три раза");
      assertEquals(60, scaled.getHeight(), "высота выросла в три раза");
      assertTrue(CodeImagePrep.upscale(source, 1) == source, "без увеличения картинка та же");

      BufferedImage gray = CodeImagePrep.grayscale(scaled);
      assertEquals(BufferedImage.TYPE_BYTE_GRAY, gray.getType(), "оттенки серого");
      int threshold = CodeImagePrep.otsuThreshold(gray);
      assertTrue(threshold > 0 && threshold < 255, "порог Оцу между чёрным и белым (" + threshold + ")");

      List<CodeImagePrep.Variant> variants = CodeImagePrep.variants(source);
      assertEquals(2, variants.size(), "два варианта: бинаризация и инверсия");
      BufferedImage direct = variants.getFirst().image();
      BufferedImage inverted = variants.get(1).image();
      // Один и тот же пиксель в прямом и инвертированном варианте должен отличаться.
      assertTrue((direct.getRGB(20, 20) & 0xFFFFFF) != (inverted.getRGB(20, 20) & 0xFFFFFF),
            "инверсия меняет пиксель внутри тёмного пятна");
      assertEquals(0, direct.getRGB(20, 20) & 0xFFFFFF, "тёмное пятно осталось чёрным");
      assertEquals(0xFFFFFF, direct.getRGB(110, 55) & 0xFFFFFF, "фон остался белым");

      // Tess4J должен быть на classpath: без него OCR собрался бы, но не работал.
      try {
         Class.forName("net.sourceforge.tess4j.Tesseract");
         assertTrue(true, "Tess4J доступен в сборке");
      } catch (ClassNotFoundException missing) {
         assertTrue(false, "Tess4J нет на classpath: проверь зависимости в build.gradle");
      }
   }

   private static void assertEquals(Object expected, Object actual, String message) {
      assertTrue(expected == null ? actual == null : expected.equals(actual),
            message + " (expected " + expected + ", got " + actual + ")");
   }

   private static void assertEquals(long expected, long actual, String message) {
      assertTrue(expected == actual, message + " (expected " + expected + ", got " + actual + ")");
   }

   private static void assertTrue(boolean condition, String message) {
      checks++;
      if (!condition) {
         throw new AssertionError(message);
      }
   }

   private CodeParserRegressionTest() {
   }
}
