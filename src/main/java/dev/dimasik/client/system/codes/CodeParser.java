package dev.dimasik.client.system.codes;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Разбор поста канала: код, количество активаций, награда, IP, сервер и анонс
 * «через N мин. слив кода». Класс намеренно без Minecraft и без сети — он целиком
 * покрыт {@code verifyCodeParser}.
 */
public final class CodeParser {
   /** Сколько кодов берём из одного поста. */
   private static final int MAX_CODES_PER_POST = 5;
   private static final int MAX_REWARD_LENGTH = 80;

   private static final Pattern ACTIVATIONS =
         Pattern.compile("(\\d{1,6})\\s*(?:шт\\.?\\s*)?актив[\\p{L}]*", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern ACTIVATIONS_SUFFIX =
         Pattern.compile("актив[\\p{L}]*\\s*[:\\-—–]?\\s*(\\d{1,6})", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern REWARD_LABEL = Pattern.compile(
         "(?:награда|нагорода|приз|бонус|подарок|подарунок|выдаёт|выдает)\\s*[:\\-—–]?\\s*([^\\n]{2,80})",
         Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern REWARD_AMOUNT = Pattern.compile(
         "(\\d[\\d\\s.,]{0,12}\\s*(?:кк|кк|kk|к|k|млн|m)?\\s*"
               + "(?:монет[\\p{L}]*|коин[\\p{L}]*|койн[\\p{L}]*|денег|рубл[\\p{L}]*|руб\\.?|голд[\\p{L}]*|gold|coins"
               + "|алмаз[\\p{L}]*|ключ[\\p{L}]*|кейс[\\p{L}]*|донат[\\p{L}]*|опыт[\\p{L}]*))",
         Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern SERVER_LABEL = Pattern.compile(
         "(?:сервер|сервак|server)\\s*[:\\-—–]?\\s*([\\p{L}\\d .\\-_]{2,32})",
         Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern HOST = Pattern.compile(
         "\\b((?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,24})\\b", Pattern.CASE_INSENSITIVE);
   private static final Pattern UNIT_TAIL = Pattern.compile("(?=[\\s.,;:!)\\]]|$)");

   /** «через 5 мин. слив кода» и «слив кода через 5 минут». */
   private static final Pattern DROP_FORWARD = Pattern.compile(
         "через\\s+(\\d{1,3})\\s*(секунд[\\p{L}]*|сек|хвилин[\\p{L}]*|минут[\\p{L}]*|мин|хв|с|м)(?=[\\s.,;:!)\\]]|$)"
               + "[^\\n]{0,60}?(?:слив|злив|розда[\\p{L}]*|раздач[\\p{L}]*|выдач[\\p{L}]*|дроп|drop)",
         Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
   private static final Pattern DROP_BACKWARD = Pattern.compile(
         "(?:слив|злив|розда[\\p{L}]*|раздач[\\p{L}]*|выдач[\\p{L}]*|дроп|drop)[^\\n]{0,60}?"
               + "через\\s+(\\d{1,3})\\s*(секунд[\\p{L}]*|сек|хвилин[\\p{L}]*|минут[\\p{L}]*|мин|хв|с|м)(?=[\\s.,;:!)\\]]|$)",
         Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

   /** Домены, которые никогда не являются адресом сервера. */
   private static final Set<String> IGNORED_HOSTS = Set.of(
         "t.me", "telegram.me", "telegram.org", "telegram.dog", "telesco.pe", "cdn-telegram.org",
         "vk.com", "vk.ru", "youtube.com", "youtu.be", "discord.gg", "discord.com", "discordapp.com",
         "boosty.to", "donationalerts.com", "donationalerts.ru", "tiktok.com", "instagram.com",
         "twitch.tv", "github.com", "google.com", "gmail.com", "mail.ru", "yandex.ru");
   /** Расширения файлов, похожие на домены: «banner.png» не адрес. */
   private static final Set<String> FILE_TAILS = Set.of(
         "png", "jpg", "jpeg", "gif", "webp", "svg", "mp4", "webm", "js", "css", "html", "php", "json", "txt");

   private CodeParser() {
   }

   /**
    * Результат разбора одного поста.
    *
    * @param codes  найденные коды (из текста)
    * @param dropIn через сколько обещан слив кода, {@code null} — анонса нет
    */
   public record Result(List<CodeAnnouncement> codes, Duration dropIn) {
      public Result {
         codes = codes == null ? List.of() : List.copyOf(codes);
      }

      public boolean isEmpty() {
         return this.codes.isEmpty() && this.dropIn == null;
      }
   }

   public static Result parse(CodeProfile profile, ChannelPost post) {
      String text = post == null ? "" : post.text();
      int activations = activations(text);
      String reward = reward(text);
      List<String> ips = addresses(text);
      Duration dropIn = dropIn(text);
      List<CodeAnnouncement> found = new ArrayList<>();
      for (String code : codes(profile.compiledCodePattern(), text)) {
         String server = server(text, code, profile.name());
         found.add(CodeAnnouncement.fromText(code, server, activations, reward, ips, post, profile.channel()));
      }
      return new Result(found, dropIn);
   }

   /** Коды из произвольного текста: пост, подпись или строка, вернувшаяся из OCR. */
   public static List<String> codes(Pattern pattern, String text) {
      if (text == null || text.isBlank()) {
         return List.of();
      }
      Set<String> codes = new LinkedHashSet<>();
      Matcher matcher = pattern.matcher(text);
      while (matcher.find() && codes.size() < MAX_CODES_PER_POST) {
         String code = matcher.groupCount() >= 1 && matcher.group(1) != null ? matcher.group(1) : matcher.group();
         code = code.strip();
         if (CodeProfile.CODE_WHITELIST.matcher(code).matches()) {
            codes.add(code);
         }
      }
      return List.copyOf(codes);
   }

   public static int activations(String text) {
      if (text == null) {
         return 0;
      }
      Matcher matcher = ACTIVATIONS.matcher(text);
      if (matcher.find()) {
         return number(matcher.group(1));
      }
      matcher = ACTIVATIONS_SUFFIX.matcher(text);
      return matcher.find() ? number(matcher.group(1)) : 0;
   }

   public static String reward(String text) {
      if (text == null) {
         return "";
      }
      Matcher matcher = REWARD_LABEL.matcher(text);
      if (matcher.find()) {
         String value = clean(matcher.group(1));
         if (!value.isEmpty()) {
            return value;
         }
      }
      matcher = REWARD_AMOUNT.matcher(text);
      // «на 150 активаций» — это не награда.
      while (matcher.find()) {
         String value = clean(matcher.group(1));
         if (!value.isEmpty()) {
            return value;
         }
      }
      return "";
   }

   /** Адреса серверов из текста поста, без доменов соцсетей и имён файлов. */
   public static List<String> addresses(String text) {
      if (text == null) {
         return List.of();
      }
      Set<String> hosts = new LinkedHashSet<>();
      Matcher matcher = HOST.matcher(text);
      while (matcher.find()) {
         String host = CodeProfile.normalizeAddress(matcher.group(1));
         if (host.isEmpty() || IGNORED_HOSTS.contains(host)) {
            continue;
         }
         String tail = host.substring(host.lastIndexOf('.') + 1);
         if (FILE_TAILS.contains(tail)) {
            continue;
         }
         hosts.add(host);
      }
      return List.copyOf(hosts);
   }

   /**
    * Имя сервера: из явного упоминания, иначе из префикса кода
    * («CobraGrief-Q3B2» → «CobraGrief»), иначе имя профиля.
    */
   public static String server(String text, String code, String fallback) {
      if (text != null) {
         Matcher matcher = SERVER_LABEL.matcher(text);
         if (matcher.find()) {
            String value = clean(matcher.group(1));
            if (value.length() >= 2) {
               return value;
            }
         }
      }
      if (code != null) {
         int cut = indexOfAny(code, '-', '_');
         if (cut >= 3) {
            String prefix = code.substring(0, cut);
            if (prefix.chars().anyMatch(Character::isLetter)) {
               return prefix;
            }
         }
      }
      return fallback == null ? "" : fallback;
   }

   /** Через сколько обещан слив кода, или {@code null}, если анонса в посте нет. */
   public static Duration dropIn(String text) {
      if (text == null || text.isBlank()) {
         return null;
      }
      Matcher forward = DROP_FORWARD.matcher(text);
      if (forward.find()) {
         return duration(forward.group(1), forward.group(2));
      }
      Matcher backward = DROP_BACKWARD.matcher(text);
      if (backward.find()) {
         return duration(backward.group(1), backward.group(2));
      }
      return null;
   }

   private static Duration duration(String amount, String unit) {
      int value = number(amount);
      if (value <= 0) {
         return null;
      }
      String normalized = unit.toLowerCase(Locale.ROOT);
      boolean seconds = normalized.equals("с") || normalized.startsWith("сек");
      Duration result = seconds ? Duration.ofSeconds(value) : Duration.ofMinutes(value);
      // Анонс дольше шести часов — почти наверняка не про слив кода.
      return result.compareTo(Duration.ofHours(6)) > 0 ? null : result;
   }

   private static int number(String raw) {
      try {
         return Integer.parseInt(raw.strip());
      } catch (NumberFormatException broken) {
         return 0;
      }
   }

   private static int indexOfAny(String value, char... characters) {
      for (int i = 0; i < value.length(); i++) {
         for (char candidate : characters) {
            if (value.charAt(i) == candidate) {
               return i;
            }
         }
      }
      return -1;
   }

   private static String clean(String raw) {
      if (raw == null) {
         return "";
      }
      String value = raw.replaceAll("[\\p{Cntrl}]", " ").replaceAll("\\s+", " ").strip();
      value = value.replaceAll("^[\\-—–:,.]+", "").replaceAll("[\\-—–:,.]+$", "").strip();
      if (value.length() > MAX_REWARD_LENGTH) {
         value = value.substring(0, MAX_REWARD_LENGTH).strip() + "…";
      }
      return value;
   }

   /** Строка таймера вида {@code 1:05} для оставшегося времени до слива. */
   public static String formatCountdown(Duration left) {
      if (left == null || left.isNegative()) {
         return "0:00";
      }
      long total = left.toSeconds();
      return total >= 3600
            ? String.format(Locale.ROOT, "%d:%02d:%02d", total / 3600, total % 3600 / 60, total % 60)
            : String.format(Locale.ROOT, "%d:%02d", total / 60, total % 60);
   }
}
