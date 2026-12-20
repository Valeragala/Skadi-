package dev.dimasik.client.system.codes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Один сервер в настройках CodesFarm: публичный канал, адреса, по которым код можно
 * активировать, regex кода и шаблон команды.
 *
 * <p>Профили лежат в {@code config/skadi/codesfarm/profiles.json} и редактируются руками,
 * поэтому все поля нормализуются здесь, а не в месте использования.
 */
public record CodeProfile(String name, String channel, List<String> ips, String codeRegex, String commandTemplate) {
   /** Разрешённые символы кода. Всё, что не проходит эту проверку, никогда не уйдёт на сервер. */
   public static final Pattern CODE_WHITELIST = Pattern.compile("^[A-Za-z0-9_-]{3,32}$");
   public static final String DEFAULT_CODE_REGEX = "(?i)/code\\s+([A-Za-z0-9_-]{3,32})";
   public static final String DEFAULT_COMMAND = "code {code}";
   public static final String CODE_PLACEHOLDER = "{code}";
   /** Имя профиля, который берёт канал, IP и команду из настроек модуля. */
   public static final String CUSTOM_NAME = "Свой канал";

   public CodeProfile {
      name = name == null || name.isBlank() ? "Без имени" : name.strip();
      channel = normalizeChannel(channel);
      ips = normalizeAddresses(ips);
      codeRegex = codeRegex == null || codeRegex.isBlank() ? DEFAULT_CODE_REGEX : codeRegex.strip();
      commandTemplate = commandTemplate == null || commandTemplate.isBlank() ? DEFAULT_COMMAND : commandTemplate.strip();
   }

   public static CodeProfile of(String name, String channel, List<String> ips) {
      return new CodeProfile(name, channel, ips, DEFAULT_CODE_REGEX, DEFAULT_COMMAND);
   }

   /** Профиль CobraGrief. Юзернейм канала заполняется владельцем клиента. */
   public static CodeProfile cobraGrief() {
      return new CodeProfile("CobraGrief", "", List.of("mc.cobragrief.xyz", "mc.cobragrief.space"),
            DEFAULT_CODE_REGEX, DEFAULT_COMMAND);
   }

   public CodeProfile withChannel(String value) {
      return new CodeProfile(this.name, value, this.ips, this.codeRegex, this.commandTemplate);
   }

   public CodeProfile withIps(List<String> value) {
      return new CodeProfile(this.name, this.channel, value, this.codeRegex, this.commandTemplate);
   }

   public CodeProfile withCommandTemplate(String value) {
      return new CodeProfile(this.name, this.channel, this.ips, this.codeRegex, value);
   }

   public boolean hasChannel() {
      return !this.channel.isEmpty();
   }

   /** Канал без @ и без https://t.me/, в нижнем регистре: то, что подставляется в URL источника. */
   public static String normalizeChannel(String raw) {
      if (raw == null) {
         return "";
      }
      String value = raw.strip();
      if (value.isEmpty()) {
         return "";
      }
      int scheme = value.indexOf("//");
      if (scheme >= 0) {
         value = value.substring(scheme + 2);
      }
      value = value.replaceFirst("^(?i)(t\\.me|telegram\\.me|telegram\\.dog)/", "");
      value = value.replaceFirst("^(?i)s/", "");
      if (value.startsWith("@")) {
         value = value.substring(1);
      }
      int cut = value.indexOf('/');
      if (cut >= 0) {
         value = value.substring(0, cut);
      }
      cut = value.indexOf('?');
      if (cut >= 0) {
         value = value.substring(0, cut);
      }
      value = value.toLowerCase(Locale.ROOT);
      return value.matches("[a-z0-9_]{3,64}") ? value : "";
   }

   /** Хост без схемы, порта и завершающей точки. */
   public static String normalizeAddress(String raw) {
      if (raw == null) {
         return "";
      }
      String host = raw.strip().toLowerCase(Locale.ROOT);
      int scheme = host.indexOf("//");
      if (scheme >= 0) {
         host = host.substring(scheme + 2);
      }
      int slash = host.indexOf('/');
      if (slash >= 0) {
         host = host.substring(0, slash);
      }
      int colon = host.indexOf(':');
      if (colon >= 0) {
         host = host.substring(0, colon);
      }
      while (host.endsWith(".")) {
         host = host.substring(0, host.length() - 1);
      }
      return host.matches("[a-z0-9.-]{3,253}") && host.indexOf('.') > 0 ? host : "";
   }

   public static List<String> normalizeAddresses(List<String> raw) {
      if (raw == null) {
         return List.of();
      }
      List<String> result = new ArrayList<>(raw.size());
      for (String entry : raw) {
         String host = normalizeAddress(entry);
         if (!host.isEmpty() && !result.contains(host)) {
            result.add(host);
         }
      }
      return List.copyOf(result);
   }

   /** Разбирает список адресов, записанный одной строкой через запятую или пробел. */
   public static List<String> parseAddressList(String raw) {
      return raw == null || raw.isBlank() ? List.of() : normalizeAddresses(List.of(raw.split("[,;\\s]+")));
   }

   /** Профиль без адресов не активирует код нигде: проверка сервера обязательна. */
   public boolean matchesAddress(String serverAddress) {
      String host = normalizeAddress(serverAddress);
      if (host.isEmpty() || this.ips.isEmpty()) {
         return false;
      }
      for (String ip : this.ips) {
         if (host.equals(ip) || host.endsWith("." + ip)) {
            return true;
         }
      }
      return false;
   }

   /** Скомпилированный regex кода; при ошибке в пользовательском regex — встроенный. */
   public Pattern compiledCodePattern() {
      try {
         return Pattern.compile(this.codeRegex);
      } catch (PatternSyntaxException broken) {
         return Pattern.compile(DEFAULT_CODE_REGEX);
      }
   }

   /**
    * Готовая команда для кода. Код проверяется по белому списку символов, шаблон —
    * только из локального файла профилей, поэтому текст из канала командой стать не может.
    *
    * @return команда без ведущего слэша или {@code null}, если код не прошёл проверку
    */
   public String command(String code) {
      if (code == null || !CODE_WHITELIST.matcher(code).matches()) {
         return null;
      }
      String template = this.commandTemplate;
      if (!template.contains(CODE_PLACEHOLDER)) {
         template = template + " " + CODE_PLACEHOLDER;
      }
      String command = template.replace(CODE_PLACEHOLDER, code).strip();
      while (command.startsWith("/")) {
         command = command.substring(1).strip();
      }
      // Одна команда, одна строка: ни переносов, ни управляющих символов.
      if (command.isEmpty() || command.chars().anyMatch(c -> c < ' ' || c == 127 || c == '\u00a7')) {
         return null;
      }
      return command;
   }

   @Override
   public String toString() {
      return this.name + (this.hasChannel() ? " (@" + this.channel + ")" : " (канал не задан)");
   }
}
