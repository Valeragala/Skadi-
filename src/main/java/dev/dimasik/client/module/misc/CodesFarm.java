package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ModeSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.codes.CodeAnnouncement;
import dev.dimasik.client.system.codes.CodeHistory;
import dev.dimasik.client.system.codes.CodeOcr;
import dev.dimasik.client.system.codes.CodeParser;
import dev.dimasik.client.system.codes.CodeProfile;
import dev.dimasik.client.system.codes.CodeProfileStore;
import dev.dimasik.client.system.codes.CodesWatcher;
import dev.dimasik.client.system.codes.TelegramWebSource;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ModeSettingMode;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.visual.AmbienceUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.Util;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

/**
 * Следит за публичным Telegram-каналом выбранного сервера, находит промокоды и, если
 * разрешена автоактивация, отправляет команду из профиля.
 *
 * <p>Что делает этот класс: настройки, жизненный цикл фонового опроса
 * ({@link CodesWatcher}) и отправка команды в главном потоке. Разбор постов, OCR,
 * история и источник лежат в {@code dev.dimasik.client.system.codes}.
 *
 * <p>Границы безопасности: команда собирается только из {@code commandTemplate} профиля,
 * код проходит белый список символов, активация идёт лишь на адресах профиля, а каждый
 * код уходит один раз за всё время. Текст из канала никогда не выполняется как команда.
 */
public class CodesFarm extends Module {
   private static final String NAME = "CodesFarm";
   private static final String DESCRIPTION = "Ловит промокоды из Telegram-канала сервера и активирует их";
   private static final String PREFIX = "[CodesFarm] ";
   private static final String NOTIFY_ICON = "I";
   /** Пауза между командами, чтобы не поймать антиспам сервера. */
   private static final long COMMAND_DELAY_MILLIS = 1_500L;
   /** Код живёт недолго: если на нужный сервер так и не зашли, забываем его вместе с историей. */
   private static final long READY_TIMEOUT_MILLIS = CodeHistory.CODE_RETENTION.toMillis();
   /** Одинаковую строку состояния не повторяем чаще. */
   private static final long STATUS_REPEAT_MILLIS = 60_000L;
   private static final int MAX_PENDING = 20;

   private static CodesFarm instance;

   private final MultiChoiceSetting serverProfile =
         new MultiChoiceSetting("Сервер", new ModuleEntry(CodeProfile.cobraGrief().name(), true));
   private final ModeSetting channelOverride = new ModeSetting("Канал (пусто — из profiles.json)", "");
   private final CheckboxSetting openFolder = new CheckboxSetting("Открыть папку конфига", false);
   private final ModeSetting customIps = new ModeSetting("Свои IP через запятую", "");
   private final ModeSetting customCommand = new ModeSetting("Своя команда", CodeProfile.DEFAULT_COMMAND);
   private final CheckboxSetting autoActivate = new CheckboxSetting("Автоактивация", false);
   private final CheckboxSetting ocrEnabled = new CheckboxSetting("Распознавать фото", true);
   private final ModeSetting ocrLanguage = new ModeSetting("Язык tessdata", "eng");
   private final SliderSetting ocrConfidence = new SliderSetting("Порог уверенности OCR", 80.0F, 40.0F, 100.0F).m_828(1.0F);
   private final SliderSetting interval = new SliderSetting("Интервал опроса, с", 15.0F, 3.0F, 300.0F).m_828(1.0F);
   private final SliderSetting fastInterval = new SliderSetting("Интервал перед сливом, с", 3.0F, 3.0F, 60.0F).m_828(1.0F);
   private final CheckboxSetting notifications = new CheckboxSetting("Уведомления", true);
   private final CheckboxSetting chatMessages = new CheckboxSetting("Сообщения в чат", true);
   private final CheckboxSetting showTimer = new CheckboxSetting("Таймер слива на экране", true);
   private final CheckboxSetting botsFarm = new CheckboxSetting("Фармить код ботами", false);
   private final CheckboxSetting botsLaunch = new CheckboxSetting("Запускать ботов самому", true);
   private final CheckboxSetting botsSelf = new CheckboxSetting("Активировать и на моём аккаунте", true);
   private final SliderSetting botsWait = new SliderSetting("Ждать ботов, с", 180.0F, 10.0F, 900.0F).m_828(5.0F);

   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AimAssistEvent> renderListener = this::onRender;

   /** Коды, которые ещё надо активировать на ботах. */
   private final List<BotTask> botTasks = new ArrayList<>();
   private long lastBotCommandTime;

   private final Path directory = FabricLoader.getInstance().getConfigDir().resolve("skadi/codesfarm");
   private final CodeProfileStore profiles = new CodeProfileStore(this.directory.resolve("profiles.json"));
   private final CodeHistory history = new CodeHistory(this.directory.resolve("history.json"));
   private final CodeOcr ocr = new CodeOcr(this.directory);

   /** Коды и состояния, пришедшие из фонового потока. */
   private final ConcurrentLinkedQueue<CodeAnnouncement> incoming = new ConcurrentLinkedQueue<>();
   private final ConcurrentLinkedQueue<Status> statuses = new ConcurrentLinkedQueue<>();
   /** Коды, ждущие подтверждения владельцем клиента. */
   private final Map<String, CodeAnnouncement> pending = new LinkedHashMap<>();
   /** Коды, готовые к отправке: ждут только нужного сервера и паузы между командами. */
   private final List<Ready> ready = new ArrayList<>();

   private CodesWatcher watcher;
   private volatile Instant dropAt;
   private long lastCommandTime;
   private String lastStatus = "";
   private long lastStatusTime;
   private String statusLine = "выключен";
   private boolean waitingReported;

   private record Status(String text, boolean error) {
   }

   private record Ready(CodeAnnouncement announcement, long added) {
   }

   /**
    * Один код на ботах: команда уже проверена профилем, {@code served} — ники ботов,
    * которым она ушла, чтобы один бот не получил код дважды.
    */
   private static final class BotTask {
      private final String code;
      private final String channel;
      private final String command;
      private final long added;
      private final Set<String> served = new HashSet<>();

      private BotTask(String code, String channel, String command, long added) {
         this.code = code;
         this.channel = channel;
         this.command = command;
         this.added = added;
      }
   }

   public CodesFarm() {
      super(NAME, DESCRIPTION, Category.MISC);
      this.channelOverride.m_1345(ModeSettingMode.STRING_WITHOUT_SPACE);
      this.ocrLanguage.m_1345(ModeSettingMode.STRING_WITHOUT_SPACE);
      this.openFolder.onChange(pressed -> {
         // Чекбокс работает кнопкой: открыли папку и сразу вернули его в выключенное
         // состояние, чтобы в конфиге не осталось true.
         if (Boolean.TRUE.equals(pressed)) {
            this.openConfigFolder();
            this.openFolder.m_823(false);
         }
      });
      this.customIps.m_822(this::isCustomProfile);
      this.customCommand.m_822(this::isCustomProfile);
      this.ocrLanguage.m_822(this.ocrEnabled::m_8768);
      this.ocrConfidence.m_822(this.ocrEnabled::m_8768);
      this.botsLaunch.m_822(this.botsFarm::m_8768);
      this.botsSelf.m_822(this.botsFarm::m_8768);
      this.botsWait.m_822(this.botsFarm::m_8768);
      this.m_795(
            this.serverProfile,
            this.channelOverride,
            this.openFolder,
            this.customIps,
            this.customCommand,
            this.autoActivate,
            this.ocrEnabled,
            this.ocrLanguage,
            this.ocrConfidence,
            this.interval,
            this.fastInterval,
            this.notifications,
            this.chatMessages,
            this.showTimer,
            this.botsFarm,
            this.botsLaunch,
            this.botsSelf,
            this.botsWait);
      instance = this;
      this.profiles.load();
      this.refreshProfileEntries();
   }

   public static CodesFarm get() {
      return instance;
   }

   public CodeProfileStore profiles() {
      return this.profiles;
   }

   public CodeHistory history() {
      return this.history;
   }

   public Path directory() {
      return this.directory;
   }

   public Path tessdataDirectory() {
      return this.ocr.tessdataDirectory();
   }

   @Override
   public void m_778() {
      this.profiles.load();
      this.refreshProfileEntries();
      this.history.load();
      this.incoming.clear();
      this.statuses.clear();
      this.pending.clear();
      this.ready.clear();
      this.dropAt = null;
      this.lastStatus = "";
      this.waitingReported = false;
      this.statusLine = "запуск";
      if (!this.profiles.error().isEmpty()) {
         this.report("profiles.json не прочитан: " + this.profiles.error(), true);
      }
      if (!this.history.error().isEmpty()) {
         this.report("history.json не прочитан: " + this.history.error(), true);
      }
      this.botTasks.clear();
      this.lastBotCommandTime = 0L;
      this.watcher = new CodesWatcher(new TelegramWebSource(), this.history, this.ocr,
            this::activeProfile, this::watcherSettings, new WatcherListener());
      this.watcher.start();
      // боты поднимаются заранее: пока придёт код, они успеют зарегистрироваться
      if (this.botsFarm.m_8768() && this.botsLaunch.m_8768()) {
         this.launchBots();
      }
   }

   @Override
   public void m_732() {
      CodesWatcher current = this.watcher;
      this.watcher = null;
      if (current != null) {
         current.close();
      }
      this.incoming.clear();
      this.statuses.clear();
      this.pending.clear();
      this.ready.clear();
      this.botTasks.clear();
      this.dropAt = null;
      this.statusLine = "выключен";
   }

   /** Профиль из настроек: выбранный в списке либо собранный из «Свой канал». */
   public CodeProfile activeProfile() {
      String selected = this.selectedProfileName();
      String override = CodeProfile.normalizeChannel(this.channelOverride.m_8768());
      if (CodeProfile.CUSTOM_NAME.equals(selected)) {
         return new CodeProfile(CodeProfile.CUSTOM_NAME, override,
               CodeProfile.parseAddressList(this.customIps.m_8768()),
               CodeProfile.DEFAULT_CODE_REGEX, this.customCommand.m_8768());
      }
      CodeProfile stored = this.profiles.byName(selected);
      if (stored == null) {
         stored = this.profiles.profiles().isEmpty() ? CodeProfile.cobraGrief() : this.profiles.profiles().getFirst();
      }
      return override.isEmpty() ? stored : stored.withChannel(override);
   }

   /** Сохраняет канал в profiles.json для выбранного профиля. */
   public boolean setProfileChannel(String channel) {
      String normalized = CodeProfile.normalizeChannel(channel);
      if (normalized.isEmpty()) {
         return false;
      }
      String selected = this.selectedProfileName();
      if (CodeProfile.CUSTOM_NAME.equals(selected)) {
         this.channelOverride.m_823(normalized);
         this.restart();
         return true;
      }
      CodeProfile stored = this.profiles.byName(selected);
      if (stored == null) {
         return false;
      }
      this.profiles.put(stored.withChannel(normalized));
      this.channelOverride.m_823("");
      this.restart();
      return true;
   }

   /** Добавляет профиль в profiles.json и выбирает его. */
   public boolean addProfile(String name, String channel, List<String> ips, String command) {
      if (name == null || name.isBlank()) {
         return false;
      }
      CodeProfile profile = new CodeProfile(name, channel, ips, CodeProfile.DEFAULT_CODE_REGEX,
            command == null || command.isBlank() ? CodeProfile.DEFAULT_COMMAND : command);
      this.profiles.put(profile);
      this.refreshProfileEntries();
      this.serverProfile.m_1766(profile.name());
      this.restart();
      return true;
   }

   /** Пересобирает список серверов в настройках по profiles.json. */
   public void refreshProfileEntries() {
      List<ModuleEntry> entries = new ArrayList<>();
      for (CodeProfile profile : this.profiles.profiles()) {
         entries.add(new ModuleEntry(profile.name(), true));
      }
      entries.add(new ModuleEntry(CodeProfile.CUSTOM_NAME, true));
      this.serverProfile.m_7563(entries);
   }

   /**
    * Открывает папку модуля в проводнике: там лежит {@code profiles.json}, в поле
    * {@code channel} которого вписывается ссылка на Telegram-канал.
    */
   public boolean openConfigFolder() {
      try {
         Files.createDirectories(this.directory);
         if (!Files.exists(this.profiles.file())) {
            this.profiles.load();
         }
         Util.getPlatform().openPath(this.directory);
         AiTesterUtils.m_6731(PREFIX + "Папка открыта: " + this.directory.toAbsolutePath());
         AiTesterUtils.m_6731(PREFIX + "Ссылку на канал впиши в profiles.json в поле \"channel\" "
               + "(можно просто t.me/канал) или настройкой «Канал».");
         return true;
      } catch (Exception broken) {
         AiTesterUtils.m_6731(PREFIX + "Папку открыть не удалось: " + this.directory.toAbsolutePath());
         return false;
      }
   }

   public List<CodeAnnouncement> pending() {
      return List.copyOf(this.pending.values());
   }

   /** Подтверждает сомнительный код: он уйдёт на сервер при первой возможности. */
   public CodeAnnouncement confirm(String code) {
      if (code == null) {
         return null;
      }
      for (Map.Entry<String, CodeAnnouncement> entry : this.pending.entrySet()) {
         if (entry.getKey().equalsIgnoreCase(code.strip())) {
            CodeAnnouncement announcement = entry.getValue();
            this.pending.remove(entry.getKey());
            this.ready.add(new Ready(announcement, System.currentTimeMillis()));
            this.queueBots(announcement);
            return announcement;
         }
      }
      return null;
   }

   public boolean reject(String code) {
      if (code == null) {
         return false;
      }
      return this.pending.keySet().removeIf(key -> key.equalsIgnoreCase(code.strip()));
   }

   public void pollNow() {
      CodesWatcher current = this.watcher;
      if (current != null) {
         current.pollNow();
      }
   }

   /** Строка состояния для команды {@code .codes status}. */
   public String statusLine() {
      return this.statusLine;
   }

   public Instant dropAt() {
      return this.dropAt;
   }

   public boolean autoActivateEnabled() {
      return this.autoActivate.m_8768();
   }

   private void restart() {
      if (this.m_776()) {
         this.m_732();
         this.m_778();
      }
   }

   private boolean isCustomProfile() {
      return CodeProfile.CUSTOM_NAME.equals(this.selectedProfileName());
   }

   private String selectedProfileName() {
      if (this.serverProfile.m_7566() != null) {
         return this.serverProfile.m_7566();
      }
      ModuleEntry selected = this.serverProfile.m_7564();
      return selected == null ? "" : selected.m_1181();
   }

   private CodesWatcher.Settings watcherSettings() {
      return new CodesWatcher.Settings(
            (long)(this.interval.m_8768() * 1000.0F),
            (long)(this.fastInterval.m_8768() * 1000.0F),
            this.ocrEnabled.m_8768(),
            this.ocrLanguage.m_8768(),
            this.ocrConfidence.m_8768());
   }

   private void onTick(AhEvent3 event) {
      if (!this.m_776()) {
         return;
      }
      Status status;
      while ((status = this.statuses.poll()) != null) {
         this.report(status.text(), status.error());
      }
      CodeAnnouncement announcement;
      while ((announcement = this.incoming.poll()) != null) {
         this.accept(announcement);
      }
      this.expireDrop();
      this.sendReady();
      this.sendBotCommands();
   }

   /** Решает судьбу найденного кода: в отправку или на подтверждение. */
   private void accept(CodeAnnouncement announcement) {
      if (this.history.isUsed(announcement.code())) {
         return;
      }
      // Код дошёл — обещанный слив состоялся: гасим таймер на экране, чтобы он не
      // продолжал отсчёт по уже пойманному коду.
      this.dropAt = null;
      boolean manual = announcement.needsConfirmation() || !this.autoActivate.m_8768();
      if (manual) {
         if (this.pending.containsKey(announcement.code())) {
            return;
         }
         while (this.pending.size() >= MAX_PENDING) {
            this.pending.remove(this.pending.keySet().iterator().next());
         }
         this.pending.put(announcement.code(), announcement);
         String reason = announcement.needsConfirmation() && !announcement.note().isEmpty()
               ? announcement.note()
               : this.autoActivate.m_8768() ? "нужна проверка" : "автоактивация выключена";
         this.report("Код " + announcement.describe() + " — " + reason
               + ". Активировать: .codes confirm " + announcement.code(), false);
         return;
      }
      this.ready.add(new Ready(announcement, System.currentTimeMillis()));
      this.queueBots(announcement);
      this.report("Код найден: " + announcement.describe(), false);
   }

   /** Отправляет готовые коды: только на адресах профиля и с паузой между командами. */
   private void sendReady() {
      if (this.ready.isEmpty()) {
         return;
      }

      if (!this.botsSelfEnabled()) {
         // код фармится только ботами: свой аккаунт не трогаем
         this.ready.clear();
         return;
      }
      long now = System.currentTimeMillis();
      this.ready.removeIf(entry -> {
         if (now - entry.added() > READY_TIMEOUT_MILLIS) {
            this.report("Код " + entry.announcement().code() + " просрочен: на сервер так и не зашли", true);
            return true;
         }
         return false;
      });
      if (this.ready.isEmpty() || now - this.lastCommandTime < COMMAND_DELAY_MILLIS) {
         return;
      }
      CodeProfile profile = this.activeProfile();
      String address = currentAddress();
      if (address.isEmpty() || !profile.matchesAddress(address)) {
         if (!this.waitingReported) {
            this.waitingReported = true;
            this.report("Есть " + this.ready.size() + " код(ов), но ты не на сервере профиля ("
                  + String.join(", ", profile.ips()) + ")", false);
         }
         return;
      }
      this.waitingReported = false;
      if (f_11537.player == null || f_11537.player.connection == null) {
         return;
      }
      Ready entry = this.ready.getFirst();
      String command = profile.command(entry.announcement().code());
      if (command == null) {
         this.ready.removeFirst();
         this.report("Код " + entry.announcement().code() + " отклонён проверкой символов", true);
         return;
      }
      if (!this.history.markUsed(entry.announcement().code(), profile.name(), entry.announcement().channel(), "sent")) {
         this.ready.removeFirst();
         return;
      }
      this.ready.removeFirst();
      this.lastCommandTime = now;
      f_11537.player.connection.sendCommand(command);
      this.report("Отправлено: /" + command, false);
   }

   /** Включён ли фарм кодов ботами. */
   public boolean botsFarmEnabled() {
      return this.botsFarm.m_8768();
   }

   /** Активировать ли код на аккаунте самого игрока. */
   private boolean botsSelfEnabled() {
      return !this.botsFarm.m_8768() || this.botsSelf.m_8768();
   }

   /** Ставит код в очередь на ботов и, если надо, сам поднимает ботов. */
   private void queueBots(CodeAnnouncement announcement) {
      if (!this.botsFarm.m_8768()) {
         return;
      }

      CodeProfile profile = this.activeProfile();
      String command = profile.command(announcement.code());
      if (command == null) {
         this.report("Код " + announcement.code() + " не отправлен ботам: отклонён проверкой символов", true);
         return;
      }

      for (BotTask queued : this.botTasks) {
         if (queued.code.equalsIgnoreCase(announcement.code())) {
            return;
         }
      }

      this.botTasks.add(new BotTask(announcement.code(), announcement.channel(), command, System.currentTimeMillis()));
      Bots bots = Bots.get();
      if (this.botsLaunch.m_8768() && bots != null && bots.onlineCount() == 0) {
         this.launchBots();
      } else if (bots != null) {
         this.report("Код " + announcement.code() + " уйдёт ботам: в аккаунте " + bots.authenticatedBots().size()
               + ", заходят " + bots.pendingCount(), false);
      }
   }

   /** Запуск ботов функцией: ники и пароль берутся из модуля Bots. */
   private void launchBots() {
      Bots bots = Bots.get();
      if (bots == null) {
         this.report("Модуль Bots недоступен: ботов запустить нечем", true);
         return;
      }

      List<String> launched = bots.launch();
      if (launched.isEmpty()) {
         this.report("Ботов не запустил: проверь настройки модуля Bots (аккаунты, пароль, сервер)", true);
      } else {
         this.report("Запускаю ботов: " + launched.size() + " (" + String.join(", ", launched) + ")", false);
      }
   }

   /**
    * Отправляет код ботам: по одному боту за такт, с той же паузой, что и своему
    * аккаунту. Код уходит только тем, кто уже вошёл в аккаунт.
    */
   private void sendBotCommands() {
      if (this.botTasks.isEmpty()) {
         return;
      }

      long now = System.currentTimeMillis();
      long wait = (long)(this.botsWait.m_8768() * 1000.0F);
      this.botTasks.removeIf(task -> {
         if (now - task.added <= wait) {
            return false;
         }

         this.report("Код " + task.code + ": ботам отправлено " + task.served.size() + ", больше не ждём", task.served.isEmpty());
         return true;
      });
      Bots bots = Bots.get();
      if (this.botTasks.isEmpty() || bots == null || !this.botsFarm.m_8768() || now - this.lastBotCommandTime < COMMAND_DELAY_MILLIS) {
         return;
      }

      BotTask task = this.botTasks.getFirst();
      for (BotClient client : bots.authenticatedBots()) {
         if (task.served.contains(client.getName())) {
            continue;
         }

         if (Bots.send(client, "/" + task.command)) {
            if (task.served.isEmpty()) {
               // код ушёл хотя бы одному боту: в историю, чтобы повторный пост не фармили снова
               this.history.markUsed(task.code, this.activeProfile().name(), task.channel, "bots");
            }

            task.served.add(client.getName());
            this.lastBotCommandTime = now;
            this.report("Код " + task.code + " отправлен боту " + client.getName(), false);
         }

         return;
      }

      if (bots.pendingCount() == 0) {
         this.botTasks.removeFirst();
         if (task.served.isEmpty()) {
            this.report("Код " + task.code + ": ни один бот не в аккаунте, отправлять некому", true);
         } else {
            this.report("Код " + task.code + ": активировал на ботах (" + task.served.size() + ")", false);
         }
      }
   }

   private void expireDrop() {
      Instant moment = this.dropAt;
      if (moment != null && Instant.now().isAfter(moment.plusSeconds(60L))) {
         this.dropAt = null;
      }
   }

   /** Таймер обещанного слива кода по центру сверху. */
   private void onRender(AimAssistEvent event) {
      if (!this.m_776() || !this.showTimer.m_8768()) {
         return;
      }
      Instant moment = this.dropAt;
      if (moment == null || f_11537.player == null || f_11537.level == null) {
         return;
      }
      Duration left = Duration.between(Instant.now(), moment);
      if (left.isNegative()) {
         left = Duration.ZERO;
      }
      String text = "Слив кода: " + CodeParser.formatCountdown(left);
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      int size = 14;
      float paddingX = 9.0F;
      float paddingY = 5.0F;
      float width = font.m_7383().m_2157(text, size, 0.0F) + paddingX * 2.0F;
      float height = AimbotComponent5.m_4823(font, size) + paddingY * 2.0F;
      float x = (f_11537.getWindow().getScreenWidth() - width) / 2.0F;
      float y = f_11537.getWindow().getScreenHeight() * 0.1F;
      float baseline = AimbotComponent5.m_4863(font, text, y + height / 2.0F, size);
      AimbotComponent5.m_4814(new Matrix4f());
      ArrowsUtils2.m_5201(font);

      try {
         ArrowsUtils2.m_5199(x, y, width, height, height / 2.0F, AmbienceUtils.m_2303(12, 12, 16, 190.0));
         ArrowsUtils2.m_5186(font, text, x + paddingX, baseline, size, AmbienceUtils.m_2303(255, 206, 84, 255.0));
      } finally {
         ArrowsUtils2.m_5193(font);
      }
   }

   /** Сообщение в чат и уведомление, с защитой от повторов. */
   private void report(String message, boolean error) {
      if (message == null || message.isBlank()) {
         return;
      }
      this.statusLine = message;
      long now = System.currentTimeMillis();
      if (message.equals(this.lastStatus) && now - this.lastStatusTime < STATUS_REPEAT_MILLIS) {
         return;
      }
      this.lastStatus = message;
      this.lastStatusTime = now;
      if (this.chatMessages.m_8768()) {
         AiTesterUtils.m_6731(PREFIX + message);
      }
      if (this.notifications.m_8768()) {
         ArrowSwapComponent.m_1784(NOTIFY_ICON, Component.literal(NAME + ": " + message), -1, HudMode.OTHER);
      }
   }

   private static String currentAddress() {
      ServerData data = f_11537.getCurrentServer();
      return data == null || data.ip == null ? "" : data.ip;
   }

   /** Мост из фонового потока: только складывает в очереди, ничего не трогает в клиенте. */
   private final class WatcherListener implements CodesWatcher.Listener {
      @Override
      public void onCodes(List<CodeAnnouncement> codes) {
         CodesFarm.this.incoming.addAll(codes);
      }

      @Override
      public void onStatus(String message, boolean error) {
         CodesFarm.this.statuses.add(new Status(message, error));
      }

      @Override
      public void onDrop(Instant moment) {
         CodesFarm.this.dropAt = moment;
         Duration left = Duration.between(Instant.now(), moment);
         CodesFarm.this.statuses.add(new Status("Анонс слива через " + CodeParser.formatCountdown(left)
               + ", опрос ускорен", false));
      }
   }
}
