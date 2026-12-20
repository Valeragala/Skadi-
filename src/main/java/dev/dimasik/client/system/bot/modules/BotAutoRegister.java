package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.event.BotChatEvent;
import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.event.BotWorldJoinEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.setting.BooleanSetting;
import dev.dimasik.client.system.bot.setting.NumberSetting;
import dev.dimasik.client.system.bot.setting.StringSetting;
import java.util.Locale;

/**
 * Авторегистрация бота на сервере: {@code /reg пароль пароль}, затем {@code /l пароль}.
 *
 * <p>Пароль приходит из функции Bots (настройка «Пароль»), а не из чата сервера, и в
 * команду подставляется только он: шаблон команды задан настройкой, текст сервера
 * никогда не исполняется. Модуль смотрит на подсказки сервера («зарегистрируйтесь»,
 * «войдите»). Без запроса сервера команды не отправляются.
 *
 * <p>CodesFarm спрашивает {@link #isAuthenticated()}: пока бот не вошёл в аккаунт,
 * команда активации кода ему не отправляется.
 */
public final class BotAutoRegister extends BotModule {
   /** Что ищем в чате сервера. Только для выбора команды, не для её сборки. */
   private static final String[] REGISTER_HINTS = {
      "зарегистрируй", "зарегистрируйтесь", "зарегистрируйся", "please register", "please sign up", "придумайте пароль"
   };
   private static final String[] LOGIN_HINTS = {
      "войдите", "авторизуйтесь", "please login", "please log in", "введите пароль"
   };
   private static final String[] CAPTCHA_HINTS = { "captcha", "капч", "капча", "капчу", "робот ли вы" };
   private static final String[] SUCCESS_HINTS = {
      "успешн", "добро пожаловать", "вы вошли", "logged in", "welcome", "авторизация пройдена"
   };

   public final StringSetting password = new StringSetting("Пароль", "");
   public final StringSetting registerCommand = new StringSetting("Команда регистрации", "reg {pass} {pass}");
   public final StringSetting loginCommand = new StringSetting("Команда входа", "l {pass}");
   public final NumberSetting firstDelay = new NumberSetting("Пауза после входа, с", 2.0, 0.0, 30.0, 0.5);
   public final NumberSetting retryDelay = new NumberSetting("Пауза между попытками, с", 4.0, 1.0, 60.0, 0.5);
   public final NumberSetting attemptLimit = new NumberSetting("Попыток", 4.0, 1.0, 20.0, 1.0);
   public final BooleanSetting reportToChat = new BooleanSetting("Писать в чат бота", true);

   private Stage stage = Stage.IDLE;
   private long stageSince;
   private long lastCommand;
   private int attempts;
   private String lastError = "";
   private Hint pending = Hint.NONE;

   /** Что модуль делает прямо сейчас. */
   public enum Stage {
      IDLE,
      WAITING,
      WAITING_CAPTCHA,
      REGISTERING,
      LOGGING_IN,
      DONE,
      FAILED
   }

   public BotAutoRegister() {
      super("AutoRegister", "Регистрирует и логинит бота по паролю из функции Bots");
      this.addSettings(
         this.password, this.registerCommand, this.loginCommand, this.firstDelay, this.retryDelay, this.attemptLimit, this.reportToChat
      );
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.reset();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.reset();
   }

   public void reset() {
      this.stage = Stage.IDLE;
      this.stageSince = 0L;
      this.lastCommand = 0L;
      this.attempts = 0;
      this.lastError = "";
      this.pending = Hint.NONE;
   }

   /** Пароль этого бота; его ставит функция Bots при запуске. */
   public void setPassword(String value) {
      this.password.setValue(value == null ? "" : value.trim());
   }

   public String getPassword() {
      return this.password.get() == null ? "" : this.password.get().trim();
   }

   public Stage getStage() {
      return this.stage;
   }

   /** Бот вошёл в аккаунт: сервер подтвердил вход или ника уже хватило. */
   public boolean isAuthenticated() {
      return this.stage == Stage.DONE;
   }

   public String getStatus() {
      return switch (this.stage) {
         case IDLE -> "ожидание";
         case WAITING -> "ожидание запроса сервера";
         case WAITING_CAPTCHA -> "ожидание ручного прохождения капчи";
         case REGISTERING -> "регистрируется";
         case LOGGING_IN -> "входит";
         case DONE -> "в аккаунте";
         case FAILED -> this.lastError.isEmpty() ? "не удалось" : this.lastError;
      };
   }

   @BotEventTarget
   public void onJoin(BotWorldJoinEvent event) {
      // уже вошли — при респавне и смене мира заново не регистрируемся;
      // если сервер всё же попросит войти, это разберёт onChat
      boolean authenticated = this.stage == Stage.DONE;
      this.reset();
      this.stage = authenticated ? Stage.DONE : Stage.WAITING;
      this.stageSince = System.currentTimeMillis();
   }

   @BotEventTarget
   public void onTick(BotTickEvent event) {
      if (this.bot == null || this.pending == Hint.NONE || !this.bot.isJoined()) return;
      long now = System.currentTimeMillis();
      if (now - this.lastCommand < 1000L) return;
      Hint requested = this.pending;
      this.pending = Hint.NONE;
      if (requested == Hint.REGISTER) this.sendRegister(now);
      else if (requested == Hint.LOGIN) this.sendLogin(now);
   }

   @BotEventTarget
   public void onChat(BotChatEvent event) {
      if (this.bot == null || !event.serverMessage || event.text == null || this.getPassword().isEmpty()) return;
      String text = event.text.getString();
      if (contains(text.toLowerCase(Locale.ROOT), CAPTCHA_HINTS)) {
         this.pending = Hint.NONE;
         this.stage = Stage.WAITING_CAPTCHA;
         this.report("сервер запросил капчу — ожидаю ручного прохождения");
         return;
      }
      switch (readHint(text, this.stage)) {
         case DONE -> {
            this.pending = Hint.NONE;
            this.stage = Stage.DONE;
            this.stageSince = System.currentTimeMillis();
            this.report("вход выполнен");
         }
         case LOGIN -> this.pending = Hint.LOGIN;
         case REGISTER -> this.pending = Hint.REGISTER;
         case NONE -> { }
      }
   }

   /** Что сказал сервер. Отделено от отправки, чтобы разбор подсказок можно было проверить. */
   public enum Hint {
      NONE,
      REGISTER,
      LOGIN,
      DONE
   }

   /**
    * Разбирает строку чата сервера: что делать дальше на этом этапе.
    *
    * <p>Порядок важен: сначала подтверждение входа, затем просьба войти и только затем просьба
    * зарегистрироваться. Просьбу войти слушаем и после удачного входа: сессия на
    * сервере могла слететь при смене мира. Регистрироваться второй раз не пробуем.
    */
   public static Hint readHint(String rawText, Stage stage) {
      if (rawText == null || rawText.isBlank()) {
         return Hint.NONE;
      }

      String text = rawText.toLowerCase(Locale.ROOT);
      if (contains(text, CAPTCHA_HINTS)) return Hint.NONE;
      if (contains(text, SUCCESS_HINTS) && (stage == Stage.LOGGING_IN || stage == Stage.REGISTERING)) {
         return Hint.DONE;
      }

      if (contains(text, LOGIN_HINTS) || commandPrompt(text, false)) {
         return Hint.LOGIN;
      }

      return (contains(text, REGISTER_HINTS) || commandPrompt(text, true)) && stage != Stage.LOGGING_IN && stage != Stage.DONE ? Hint.REGISTER : Hint.NONE;
   }

   private static boolean commandPrompt(String text, boolean registration) {
      String command = registration ? "(?<![a-z])/(?:register|reg)(?![a-z])" : "(?<![a-z])/(?:login|log|l)(?![a-z])";
      java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(command).matcher(text);
      if (!matcher.find()) return false;
      String arguments = text.substring(matcher.end()).stripLeading();
      return arguments.startsWith("<") || arguments.startsWith("[") || arguments.startsWith("парол") || arguments.startsWith("password");
   }

   private void sendRegister(long now) {
      if (now - this.lastCommand < 1000L) {
         return;
      }

      String command = build(this.registerCommand.get(), this.getPassword());
      if (command == null) {
         this.fail("команда регистрации пустая");
         return;
      }

      if (this.bot.sendChat("/" + command)) {
         this.stage = Stage.REGISTERING;
         this.stageSince = this.lastCommand = now;
         this.attempts++;
         this.report("отправил регистрацию");
      }
   }

   private void sendLogin(long now) {
      if (now - this.lastCommand < 1000L) {
         return;
      }

      String command = build(this.loginCommand.get(), this.getPassword());
      if (command == null) {
         this.fail("команда входа пустая");
         return;
      }

      if (this.bot.sendChat("/" + command)) {
         this.stage = Stage.LOGGING_IN;
         this.stageSince = this.lastCommand = now;
         this.attempts++;
         this.report("отправил вход");
      }
   }

   /**
    * Команда собирается только из шаблона настройки и пароля: {@code {pass}} меняется
    * на пароль, ведущий слэш убирается. Пустой пароль или пароль с пробелом — отказ,
    * чтобы в чат не ушла половина команды.
    */
   public static String build(String template, String password) {
      if (template == null || template.isBlank()) {
         return null;
      }

      if (password == null || password.isEmpty() || password.contains(" ")) {
         return null;
      }

      String command = template.strip();
      if (command.startsWith("/")) {
         command = command.substring(1);
      }

      return command.replace("{pass}", password).replace("{password}", password);
   }

   private void fail(String reason) {
      this.stage = Stage.FAILED;
      this.lastError = reason;
      this.stageSince = System.currentTimeMillis();
      this.report(reason);
   }

   private void report(String message) {
      if (this.reportToChat.getValue() && this.bot != null) {
         this.bot.systemMessage("[AutoRegister] " + message);
      }
   }

   private static boolean contains(String text, String[] hints) {
      for (String hint : hints) {
         if (text.contains(hint)) {
            return true;
         }
      }

      return false;
   }
}
