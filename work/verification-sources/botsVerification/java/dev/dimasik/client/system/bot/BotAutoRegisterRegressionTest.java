package dev.dimasik.client.system.bot;

import dev.dimasik.client.system.bot.client.BotClientConfig;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotClientEvents;
import dev.dimasik.client.system.bot.event.BotChatEvent;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.event.BotWorldJoinEvent;
import net.minecraft.network.chat.Component;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import org.lwjgl.glfw.GLFW;
import dev.dimasik.client.system.bot.modules.BotAutoRegister;
import dev.dimasik.client.system.bot.modules.BotAutoRegister.Hint;
import dev.dimasik.client.system.bot.modules.BotAutoRegister.Stage;
import dev.dimasik.client.system.bot.net.BotProxy;
import dev.dimasik.client.system.bot.util.BotAnarchyUtil;
import dev.dimasik.client.system.bot.util.BotText;
import dev.dimasik.client.system.bot.util.BotTimer;
import java.util.UUID;

/**
 * Регрессии бот-системы без запуска игры: сборка команд регистрации, разбор подсказок
 * сервера, офлайн-UUID, строка прокси, текстовые помощники, номер анархии и таймер
 * модулей ботов. Запуск: {@code gradlew verifyBots}.
 */
public final class BotAutoRegisterRegressionTest {
   private static int checks;

   public static void main(String[] args) throws Exception {
      commandBuilding();
      badPasswords();
      serverHints();
      registrationWaitsForServer();
      chatSubmitKeys();
      offlineIdentity();
      proxyParsing();
      textHelpers();
      anarchyNumbers();
      timer();
      System.out.println("Bots: " + checks + " checks passed.");
   }

   /** Текстовые помощники, на которых стоят BotAutoCase и чат ботов. */
   private static void textHelpers() {
      assertEquals("Остротa", BotText.stripFormatting("§6Остротa"), "коды цвета убраны");
      assertEquals("", BotText.stripFormatting(null), "строки нет");
      assertEquals(150L, BotText.parseDigits("на 150 активаций"), "цифры из строки");
      assertEquals(-1L, BotText.parseDigits("без цифр"), "цифр нет");
      assertEquals("1.500.000", BotText.formatPrice(1_500_000L), "цена с разделителями");
   }

   /** Номер анархии из строк сайдбара и вкладок меню выбора. */
   private static void anarchyNumbers() {
      assertEquals(12, BotAnarchyUtil.parseNumber("Анархия 12"), "«анархия N»");
      assertEquals(7, BotAnarchyUtil.parseNumber("лайт 7"), "«лайт N»");
      assertEquals(-1, BotAnarchyUtil.parseNumber("Сервер HolyWorld"), "номера нет");
      assertEquals(-1, BotAnarchyUtil.parseNumber(""), "пустая строка");
      assertEquals(0, BotAnarchyUtil.getGroupIndex(9), "первая вкладка");
      assertEquals(1, BotAnarchyUtil.getGroupIndex(10), "вторая вкладка");
      assertEquals(3, BotAnarchyUtil.getGroupIndex(36), "последняя вкладка");
      assertEquals(20, BotAnarchyUtil.getGroupStart(25), "начало третьей вкладки");
   }

   /** Таймер модулей ботов. */
   private static void timer() throws Exception {
      BotTimer timer = new BotTimer();
      assertTrue(!timer.finished(10_000L), "свежий таймер ещё не истёк");
      Thread.sleep(25L);
      assertTrue(timer.finished(10L), "через 25 мс пауза 10 мс прошла");
      assertTrue(timer.getElapsedTime() >= 20L, "прошедшее время считается");
      timer.reset();
      assertTrue(!timer.finished(1_000L), "после сброса отсчёт заново");
   }

   /** Пароль подставляется в шаблон, слэш в шаблоне не обязателен. */
   private static void commandBuilding() {
      assertEquals("reg hunter2 hunter2", BotAutoRegister.build("reg {pass} {pass}", "hunter2"), "регистрация");
      assertEquals("l hunter2", BotAutoRegister.build("l {pass}", "hunter2"), "вход");
      assertEquals("login hunter2", BotAutoRegister.build("/login {password}", "hunter2"), "слэш убран, {password} тоже работает");
      assertEquals("reg a a", BotAutoRegister.build("  reg {pass} {pass}  ", "a"), "пробелы вокруг шаблона");
   }

   /** Полукоманда в чат не уходит: пустой пароль, пароль с пробелом и пустой шаблон — отказ. */
   private static void badPasswords() {
      assertTrue(BotAutoRegister.build("reg {pass} {pass}", "") == null, "пустой пароль");
      assertTrue(BotAutoRegister.build("reg {pass} {pass}", null) == null, "пароля нет");
      assertTrue(BotAutoRegister.build("reg {pass} {pass}", "two words") == null, "пароль с пробелом");
      assertTrue(BotAutoRegister.build("", "hunter2") == null, "пустой шаблон");
      assertTrue(BotAutoRegister.build(null, "hunter2") == null, "шаблона нет");
   }

   /** Подсказки сервера: что делать дальше на каждом этапе. */
   private static void serverHints() {
      assertEquals(Hint.REGISTER, BotAutoRegister.readHint("Зарегистрируйтесь: /reg <пароль> <пароль>", Stage.WAITING), "просьба зарегистрироваться");
      assertEquals(Hint.LOGIN, BotAutoRegister.readHint("Войдите: /l <пароль>", Stage.WAITING), "просьба войти");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("Этот ник уже зарегистрирован", Stage.REGISTERING), "без запроса вход не отправляем");
      assertEquals(Hint.DONE, BotAutoRegister.readHint("Вы успешно вошли в аккаунт", Stage.LOGGING_IN), "вход подтверждён");
      assertEquals(Hint.DONE, BotAutoRegister.readHint("Регистрация успешна", Stage.REGISTERING), "регистрация подтверждена");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("Игрок Steve зашёл на сервер", Stage.WAITING), "обычная болтовня");
      assertEquals(Hint.LOGIN, BotAutoRegister.readHint("Войдите: /l <пароль>", Stage.DONE), "после смены мира логинимся снова");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("Зарегистрируйтесь", Stage.DONE), "второй раз не регистрируемся");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("Зарегистрируйтесь", Stage.LOGGING_IN), "во время входа регистрация не нужна");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("", Stage.WAITING), "пустая строка");
      assertEquals(Hint.NONE, BotAutoRegister.readHint(null, Stage.WAITING), "строки нет");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("Сначала пройдите капчу, потом /reg <пароль>", Stage.WAITING), "капча имеет приоритет");
      assertEquals(Hint.NONE, BotAutoRegister.readHint("[Сервер] Команда /reg отключена", Stage.WAITING), "упоминание команды — не запрос");
      assertEquals(Hint.REGISTER, BotAutoRegister.readHint("/register <password> <password>", Stage.WAITING), "команда с подсказкой аргументов");
      assertEquals(Hint.LOGIN, BotAutoRegister.readHint("/login <пароль>", Stage.WAITING), "запрос команды входа");
   }

   private static void chatSubmitKeys() {
      assertTrue(BotControlScreen.isChatSubmitKey(GLFW.GLFW_KEY_ENTER), "обычный Enter отправляет чат");
      assertTrue(BotControlScreen.isChatSubmitKey(GLFW.GLFW_KEY_KP_ENTER), "Enter на цифровой клавиатуре отправляет чат");
      assertTrue(!BotControlScreen.isChatSubmitKey(GLFW.GLFW_KEY_DOWN), "стрелка вниз не отправляет чат");
      assertTrue(!BotControlScreen.isChatSubmitKey(GLFW.GLFW_KEY_ESCAPE), "Escape не отправляет чат");
   }

   private static void registrationWaitsForServer() throws Exception {
      BotClient bot = new BotClient(BotClientConfig.offline("ChosenNick", "localhost", 25565, ""), new BotClientEvents() {});
      BotAutoRegister register = bot.getModules().getModule(BotAutoRegister.class);
      register.setPassword("hunter2");
      register.reportToChat.setValue(false);
      bot.setPhase(dev.dimasik.client.system.bot.client.BotPhase.PLAY);
      register.onJoin(new BotWorldJoinEvent(bot, null, null));
      java.lang.reflect.Field pending = BotAutoRegister.class.getDeclaredField("pending");
      pending.setAccessible(true);
      for (int i = 0; i < 10; i++) register.onTick(new BotTickEvent(bot, null, null));
      assertEquals(Stage.WAITING, register.getStage(), "без чата ждём, а не отправляем по таймеру");
      assertEquals(Hint.NONE, pending.get(register), "без запроса нет отложенной команды");
      register.onChat(new BotChatEvent(bot, Component.literal("Зарегистрируйтесь: /reg <пароль>"), false));
      assertEquals(Hint.NONE, pending.get(register), "сообщение игрока не запускает регистрацию");
      register.onChat(new BotChatEvent(bot, Component.literal("Зарегистрируйтесь: /reg <пароль>"), true));
      assertEquals(Hint.REGISTER, pending.get(register), "запрос сервера ставит регистрацию в очередь");
      register.onChat(new BotChatEvent(bot, Component.literal("Пройдите капчу"), true));
      assertEquals(Stage.WAITING_CAPTCHA, register.getStage(), "капча ожидает ручного решения");
      assertEquals(Hint.NONE, pending.get(register), "капча отменяет отложенную команду");
      register.onChat(new BotChatEvent(bot, Component.literal("Войдите: /login <пароль>"), true));
      assertEquals(Hint.LOGIN, pending.get(register), "новый запрос сервера после капчи учитывается");
      assertEquals("ChosenNick", bot.config.name(), "у клиента используется введённый ник");
   }

   /** Офлайн-UUID бота считается как в ванили: один ник — всегда один аккаунт. */
   private static void offlineIdentity() {
      BotClientConfig config = BotClientConfig.offline("TestBot", "mc.example.com", 25565, "");
      assertEquals(UUID.nameUUIDFromBytes("OfflinePlayer:TestBot".getBytes()), config.uuid(), "офлайн-uuid");
      assertEquals("TestBot", config.name(), "ник");
      assertEquals("mc.example.com", config.host(), "хост");
      assertEquals(25565, config.port(), "порт");
      assertEquals(-1, config.protocolVersion(), "родная версия протокола");
      assertEquals(config.uuid(), BotClientConfig.offline("TestBot", "other", 1, "").uuid(), "uuid зависит только от ника");
   }

   /** Строка прокси из настройки модуля Bots: {@code host:port[:user:pass]} или {@code user:pass@host:port}. */
   private static void proxyParsing() {
      BotProxy plain = BotProxy.parse("1.2.3.4:1080");
      assertEquals("1.2.3.4", plain.host(), "хост прокси");
      assertEquals(1080, plain.port(), "порт прокси");
      assertTrue(plain.username() == null, "логина нет");

      BotProxy tail = BotProxy.parse("1.2.3.4:1080:user:pass");
      assertEquals("user", tail.username(), "логин после порта");
      assertEquals("pass", tail.password(), "пароль после логина");

      BotProxy at = BotProxy.parse("user:pass@1.2.3.4:1080");
      assertEquals("1.2.3.4", at.host(), "хост из формы user:pass@host:port");
      assertEquals(1080, at.port(), "порт из формы user:pass@host:port");
      assertEquals("user", at.username(), "логин из формы user:pass@host:port");

      BotProxy scheme = BotProxy.parse("socks5://1.2.3.4:1080");
      assertEquals("1.2.3.4", scheme.host(), "схема socks5:// отбрасывается");

      assertTrue(BotProxy.parse("") == null, "пустая строка — без прокси");
      assertTrue(BotProxy.parse(null) == null, "строки нет — без прокси");
   }

   private static void assertEquals(Object expected, Object actual, String what) {
      if (expected == null ? actual != null : !expected.equals(actual)) {
         throw new AssertionError(what + ": ожидалось «" + expected + "», получено «" + actual + "»");
      }

      checks++;
   }

   private static void assertTrue(boolean value, String what) {
      if (!value) {
         throw new AssertionError(what);
      }

      checks++;
   }
}
