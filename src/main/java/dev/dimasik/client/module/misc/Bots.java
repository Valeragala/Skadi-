package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ModeSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotPhase;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.bot.modules.BotAutoRegister;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.ui.ModeSettingMode;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;

/**
 * Управление ботами: аккаунты, пароль, прокси и запуск.
 *
 * <p>Сама бот-система перенесена из Brokke и лежит в
 * {@code dev.dimasik.client.system.bot}: это отдельные headless-клиенты со своим
 * соединением, миром и модулями. Этот модуль — её лицо в клиенте: здесь выбираются
 * ники, пароль для {@code /reg}, адрес сервера и прокси, отсюда боты запускаются и
 * останавливаются.
 *
 * <p>Пароль указывается один раз здесь и уходит в модуль бота
 * {@link BotAutoRegister}: бот сам отправляет {@code /reg пароль пароль} и
 * {@code /l пароль}. Текст сервера в команду не попадает.
 *
 * <p>{@link CodesFarm} берёт отсюда аккаунты и пароль, когда сам запускает ботов под
 * фарм кодов: {@link #launch()}, {@link #authenticatedBots()},
 * {@link #sendOnBots(String, int)}.
 */
public class Bots extends Module {
   private static final String NAME = "Bots";
   private static final String DESCRIPTION = "Боты: аккаунты, пароль, запуск";
   private static final String PREFIX = "[Bots] ";
   private static final String NOTIFY_ICON = "I";
   /** Больше ботов за раз Brokke не пускал, оставляем тот же предел. */
   private static final int MAX_BOTS = HeadlessBots.MAX_MASS_CONNECT_BOTS;

   private static Bots instance;

   private final ModeSetting accounts =
         new ModeSetting("Аккаунты (ник или ник:пароль, через запятую)", "");
   private final ModeSetting password = new ModeSetting("Пароль для /reg", "");
   private final ModeSetting address = new ModeSetting("Сервер (ip[:порт], пусто — текущий)", "");
   private final ModeSetting proxy = new ModeSetting("Прокси (host:port[:логин:пароль])", "");
   private final SliderSetting limit = new SliderSetting("Сколько запускать (0 — всех)", 0.0F, 0.0F, 64.0F).m_828(1.0F);
   private final CheckboxSetting autoRegister = new CheckboxSetting("Авторегистрация (/reg, /l)", true);
   private final CheckboxSetting autoSprint = new CheckboxSetting("AutoSprint у ботов", false);
   /**
    * По умолчанию боты в чат основного аккаунта ничего не пишут: их чат виден в панели бота.
    * Название новое намеренно — в старых конфигах прежняя настройка сохранена включённой.
    */
   private final CheckboxSetting mirrorChat = new CheckboxSetting("Дублировать чат ботов в мой чат", false);
   private final CheckboxSetting chatMessages = new CheckboxSetting("Сообщения в чат", true);
   private final CheckboxSetting notifications = new CheckboxSetting("Уведомления", true);
   private final CheckboxSetting launchNow = new CheckboxSetting("Запустить ботов", false);
   private final CheckboxSetting stopNow = new CheckboxSetting("Отключить всех", false);
   private final CheckboxSetting openScreen = new CheckboxSetting("Открыть экран бота", false);
   private final CheckboxSetting attachNow = new CheckboxSetting("Сесть в бота", false);
   private final CheckboxSetting leaveNow = new CheckboxSetting("Вернуться к себе", false);

   private final AhEvent2<AhEvent3> tickListener = this::onTick;

   /** Пароли по нику: из поля «Аккаунты», иначе общий пароль. */
   private final Map<String, String> passwords = new LinkedHashMap<>();
   private boolean statePrepared;
   private long lastStatusTime;
   private String statusLine = "выключен";

   public Bots() {
      super(NAME, DESCRIPTION, Category.MISC);
      this.accounts.m_1345(ModeSettingMode.STRING);
      this.password.m_1345(ModeSettingMode.STRING_WITHOUT_SPACE);
      this.address.m_1345(ModeSettingMode.STRING_WITHOUT_SPACE);
      this.proxy.m_1345(ModeSettingMode.STRING_WITHOUT_SPACE);
      this.launchNow.onChange(pressed -> {
         // чекбокс работает кнопкой: нажали — запустили и вернули его обратно
         if (Boolean.TRUE.equals(pressed)) {
            this.launch();
            this.launchNow.m_823(false);
         }
      });
      this.stopNow.onChange(pressed -> {
         if (Boolean.TRUE.equals(pressed)) {
            this.stopAll();
            this.stopNow.m_823(false);
         }
      });
      this.openScreen.onChange(pressed -> {
         if (Boolean.TRUE.equals(pressed)) {
            this.openControlScreen(null);
            this.openScreen.m_823(false);
         }
      });
      this.attachNow.onChange(pressed -> {
         if (Boolean.TRUE.equals(pressed)) {
            this.attach(null);
            this.attachNow.m_823(false);
         }
      });
      this.leaveNow.onChange(pressed -> {
         if (Boolean.TRUE.equals(pressed)) {
            this.leave();
            this.leaveNow.m_823(false);
         }
      });
      this.mirrorChat.onChange(enabled -> BotAttach.setMirrorChat(Boolean.TRUE.equals(enabled)));
      this.m_795(
            this.accounts,
            this.password,
            this.address,
            this.proxy,
            this.limit,
            this.autoRegister,
            this.autoSprint,
            this.mirrorChat,
            this.chatMessages,
            this.notifications,
            this.launchNow,
            this.stopNow,
            this.openScreen,
            this.attachNow,
            this.leaveNow);
      instance = this;
      // пока игрок сидит в боте, его собственное соединение обслуживает BotAttach
      ClientTickEvents.END_CLIENT_TICK.register(client -> BotAttach.tickParkedSession());
   }

   public static Bots get() {
      return instance;
   }

   /** bots.json читаем один раз, даже если модуль ни разу не включали. */
   public void ensureStateLoaded() {
      if (!this.statePrepared) {
         this.statePrepared = true;
         HeadlessBots.loadPersistentState();
      }
   }

   @Override
   public void m_778() {
      this.ensureStateLoaded();
      BotAttach.setMirrorChat(this.mirrorChat.m_8768());
      this.statusLine = "включён";
      this.report("ботов в списке: " + this.accountNames().size() + ", онлайн: " + this.onlineCount(), false);
   }

   @Override
   public void m_732() {
      this.statusLine = "выключен";
   }

   /** Пароль из настройки модуля; CodesFarm берёт его же. */
   public String password() {
      String value = this.password.m_8768();
      return value == null ? "" : value.trim();
   }

   /** Ники из настройки «Аккаунты», а если она пуста — сохранённые в bots.json. */
   public List<String> accountNames() {
      this.ensureStateLoaded();
      List<String> names = new ArrayList<>();
      this.passwords.clear();
      String raw = this.accounts.m_8768();
      if (raw != null && !raw.isBlank()) {
         for (String entry : raw.split("[,;\\s]+")) {
            String item = entry.trim();
            if (item.isEmpty()) {
               continue;
            }

            String name = item;
            int split = item.indexOf(':');
            if (split > 0) {
               name = item.substring(0, split).trim();
               String own = item.substring(split + 1).trim();
               if (!own.isEmpty()) {
                  this.passwords.put(name.toLowerCase(Locale.ROOT), own);
               }
            }

            if (!name.isEmpty() && !names.contains(name)) {
               names.add(name);
            }
         }
      }

      HeadlessBots.savedBots().forEach(saved -> {
         if (names.stream().noneMatch(name -> name.equalsIgnoreCase(saved.name()))) {
            names.add(saved.name());
         }
      });

      int max = this.limit.m_8768().intValue();
      if (max > 0 && names.size() > max) {
         return new ArrayList<>(names.subList(0, max));
      }

      return names.size() > MAX_BOTS ? new ArrayList<>(names.subList(0, MAX_BOTS)) : names;
   }

   /** Пароль конкретного бота: из пары «ник:пароль», иначе общий. */
   public String passwordFor(String name) {
      String own = this.passwords.get(name == null ? "" : name.toLowerCase(Locale.ROOT));
      return own != null && !own.isEmpty() ? own : this.password();
   }

   /**
    * Адрес, на который идут боты: поле «Сервер», иначе тот, где сидит сам клиент.
    * Пустая строка означает, что идти некуда.
    */
   public String serverAddress() {
      String value = this.address.m_8768();
      if (value != null && !value.isBlank()) {
         return value.trim();
      }

      ServerData data = f_11537.getCurrentServer();
      return data == null || data.ip == null ? "" : data.ip;
   }

   /**
    * Запускает ботов по списку аккаунтов и возвращает их ники.
    *
    * <p>Каждому боту сразу ставится пароль и включается {@link BotAutoRegister}, так
    * что регистрация идёт без участия человека. Подключения разводятся во времени
    * самой бот-системой ({@link HeadlessBots#connectAll}).
    */
   public List<String> launch() {
      List<String> names = this.accountNames();
      if (names.isEmpty()) {
         this.report("список аккаунтов пуст: впиши ники в настройку «Аккаунты»", true);
         return List.of();
      }

      String server = this.serverAddress();
      if (server.isEmpty()) {
         this.report("не указан сервер: впиши ip в настройку «Сервер» или зайди на сервер сам", true);
         return List.of();
      }

      if (this.autoRegister.m_8768() && this.password().isEmpty() && this.passwords.isEmpty()) {
         this.report("не указан пароль: впиши его в настройку «Пароль для /reg»", true);
         return List.of();
      }

      ServerAddress parsed = ServerAddress.parseString(server);
      String host = parsed.getHost();
      int port = parsed.getPort();
      String proxyValue = this.proxy.m_8768() == null ? "" : this.proxy.m_8768().trim();
      List<String> launched = new ArrayList<>();
      for (String name : names) {
         HeadlessBots.add(name);
         if (!proxyValue.isEmpty() && !HeadlessBots.hasProxy(name)) {
            HeadlessBots.setProxy(name, proxyValue);
         }

         if (HeadlessBots.isOnline(name)) {
            this.prepare(HeadlessBots.get(name), name);
            continue;
         }

         BotClient client = HeadlessBots.connect(name, host, port);
         this.prepare(client, name);
         launched.add(name);
      }

      this.report("запускаю ботов: " + launched.size() + " (всего в списке " + names.size() + ") на " + host + ":" + port, false);
      return launched;
   }

   public String panelServer() { return this.address.m_8768(); }
   public void panelServer(String value) { this.address.m_823(value); }
   public String panelProxy() { return this.proxy.m_8768(); }
   public void panelProxy(String value) { this.proxy.m_823(value); }
   public void panelPassword(String value) { this.password.m_823(value); }
   public boolean panelAutoRegister() { return this.autoRegister.m_8768(); }
   public void panelAutoRegister(boolean value) { this.autoRegister.m_823(value); }
   public boolean panelAutoSprint() { return this.autoSprint.m_8768(); }
   public void panelAutoSprint(boolean value) { this.autoSprint.m_823(value); }
   public boolean panelMirrorChat() { return this.mirrorChat.m_8768(); }
   public void panelMirrorChat(boolean value) { this.mirrorChat.m_823(value); }

   /** Preserve legacy account entries while making them visible in the bot list. */
   public void importPanelAccounts() {
      this.ensureStateLoaded();
      String raw = this.accounts.m_8768();
      if (raw != null) for (String entry : raw.split("[,;\\s]+")) {
         String name = entry.split(":", 2)[0];
         if (!name.isBlank()) HeadlessBots.add(name);
      }
   }

   public void removePanelAccount(String name) {
      String raw = this.accounts.m_8768();
      if (raw != null && !raw.isBlank()) {
         List<String> remaining = new ArrayList<>();
         for (String entry : raw.split("[,;\\s]+")) {
            if (!entry.split(":", 2)[0].equalsIgnoreCase(name) && !entry.isBlank()) remaining.add(entry);
         }
         this.accounts.m_823(String.join(",", remaining));
      }
      HeadlessBots.remove(name);
   }

   public boolean launchOne(String name) {
      this.accountNames(); // refresh per-account passwords
      String server = this.serverAddress();
      if (server.isBlank()) server = HeadlessBots.getServerAddress(name);
      if (server.isBlank()) { this.report("Укажи сервер во вкладке Bots", true); return false; }
      if (this.autoRegister.m_8768() && this.passwordFor(name).isEmpty()) {
         this.report("Укажи пароль для авторегистрации или отключи её", true); return false;
      }
      ServerAddress parsed = ServerAddress.parseString(server);
      BotClient client = HeadlessBots.connect(name, parsed.getHost(), parsed.getPort());
      this.prepare(client, name);
      return client != null;
   }

   /** Ставит боту пароль и включает нужные ему модули. */
   private void prepare(BotClient client, String name) {
      if (client == null) {
         return;
      }

      String own = this.passwordFor(name);
      boolean register = this.autoRegister.m_8768();
      boolean sprint = this.autoSprint.m_8768();
      com.google.gson.JsonObject profile = HeadlessBots.PROFILES.get(HeadlessBots.key(name));
      boolean hasRegister = profile != null && profile.has("AutoRegister");
      boolean hasSprint = profile != null && profile.has("AutoSprint");
      client.execute(() -> {
         BotAutoRegister module = client.getModules().getModule(BotAutoRegister.class);
         if (module != null) {
            module.setPassword(own);
            if (!hasRegister) module.setToggled(register);
         }

         if (!hasSprint) client.getModules().setEnabled("AutoSprint", sprint);
      });
   }

   /**
    * Открывает экран управления ботом: мир бота рисуется в окно, туда же идут ввод,
    * инвентарь и чат. Без ника берётся первый бот, который уже в мире.
    */
   public boolean openControlScreen(String name) {
      BotClient target = null;
      if (name != null && !name.isBlank()) {
         target = HeadlessBots.get(name);
      } else {
         for (BotClient client : HeadlessBots.all()) {
            if (client.isJoined()) {
               target = client;
               break;
            }
         }

         if (target == null) {
            for (BotClient client : HeadlessBots.all()) {
               if (client.getPhase() != BotPhase.DISCONNECTED) {
                  target = client;
                  break;
               }
            }
         }
      }

      if (target == null) {
         this.report("нет запущенных ботов: сначала «Запустить ботов»", true);
         return false;
      }

      String bot = target.getName();
      f_11537.execute(() -> f_11537.setScreenAndShow(new BotControlScreen(bot)));
      return true;
   }

   /**
    * Пересаживает игрока в бота: мир бота становится его миром, свой аккаунт остаётся
    * в фоне с обслуживанием соединения. Без ника берётся первый бот, который в мире.
    */
   public boolean attach(String name) {
      boolean named = name != null && !name.isBlank();
      BotClient target = named ? HeadlessBots.get(name) : null;
      if (!named) {
         for (BotClient client : HeadlessBots.all()) {
            if (client.isJoined()) {
               target = client;
               break;
            }
         }
      }

      if (target == null || !target.isJoined()) {
         this.report(named ? "бот " + name + " ещё не в мире" : "нет бота в мире: сначала запусти ботов и дождись входа", true);
         return false;
      }

      BotClient bot = target;
      f_11537.execute(() -> BotAttach.attach(bot));
      this.report("пересаживаюсь в " + bot.getName() + " (назад: Ctrl+Alt+B или .bots leave)", false);
      return true;
   }

   /** Возвращает игрока на его аккаунт. */
   public void leave() {
      f_11537.execute(BotAttach::leaveManually);
      this.report("возвращаюсь на свой аккаунт", false);
   }

   public void stopAll() {
      int online = this.onlineCount();
      HeadlessBots.disconnectAll();
      this.report("отключил ботов: " + online, false);
   }

   public boolean stop(String name) {
      return HeadlessBots.disconnect(name);
   }

   public Collection<BotClient> bots() {
      return HeadlessBots.all();
   }

   public int onlineCount() {
      int count = 0;
      for (BotClient client : HeadlessBots.all()) {
         if (client.getPhase() != BotPhase.DISCONNECTED) {
            count++;
         }
      }

      return count;
   }

   /** Боты, которые уже в мире и вошли в аккаунт (или вход им не нужен). */
   public List<BotClient> authenticatedBots() {
      List<BotClient> ready = new ArrayList<>();
      for (BotClient client : HeadlessBots.all()) {
         if (!client.isJoined()) {
            continue;
         }

         BotAutoRegister register = client.getModules().getModule(BotAutoRegister.class);
         if (register == null || !register.isEnabled() || register.isAuthenticated()) {
            ready.add(client);
         }
      }

      return ready;
   }

   /** Боты, которые ещё заходят или логинятся. */
   public int pendingCount() {
      int pending = 0;
      for (BotClient client : HeadlessBots.all()) {
         if (client.getPhase() == BotPhase.DISCONNECTED) {
            continue;
         }

         BotAutoRegister register = client.getModules().getModule(BotAutoRegister.class);
         if (!client.isJoined() || register != null && register.isEnabled() && !register.isAuthenticated()) {
            pending++;
         }
      }

      return pending;
   }

   /**
    * Отправляет команду на ботах, по одному за вызов до {@code max} штук.
    *
    * @param command команда без ведущего слэша
    * @param max сколько ботов обслужить за этот вызов
    * @return ники ботов, которым команда ушла
    */
   public List<String> sendOnBots(String command, int max) {
      List<String> sent = new ArrayList<>();
      if (command == null || command.isBlank() || max <= 0) {
         return sent;
      }

      for (BotClient client : this.authenticatedBots()) {
         if (sent.size() >= max) {
            break;
         }

         if (send(client, "/" + command)) {
            sent.add(client.getName());
         }
      }

      return sent;
   }

   /**
    * Строка в чат бота. Пакет собирается в потоке самого бота ({@code client.execute}):
    * подпись чата и счётчик сообщений принадлежат ему, а зовут этот метод из главного
    * потока клиента.
    *
    * @return {@code true}, если бот в мире и команда поставлена в его очередь
    */
   public static boolean send(BotClient client, String message) {
      if (client == null || message == null || message.isBlank() || !client.isJoined()) {
         return false;
      }

      client.execute(() -> client.sendChat(message));
      return true;
   }

   public String statusLine() {
      return this.statusLine;
   }

   private void onTick(AhEvent3 event) {
      if (!this.m_776()) {
         return;
      }

      long now = System.currentTimeMillis();
      if (now - this.lastStatusTime < 5000L) {
         return;
      }

      this.lastStatusTime = now;
      this.statusLine = "онлайн " + this.onlineCount() + ", в аккаунте " + this.authenticatedBots().size()
            + ", заходят " + this.pendingCount();
   }

   private void report(String message, boolean error) {
      this.statusLine = message;
      if (this.chatMessages.m_8768()) {
         AiTesterUtils.m_6731(PREFIX + message);
      }

      if (this.notifications.m_8768()) {
         ArrowSwapComponent.m_1784(NOTIFY_ICON, Component.literal(NAME + ": " + message), -1, HudMode.OTHER);
      }
   }
}
