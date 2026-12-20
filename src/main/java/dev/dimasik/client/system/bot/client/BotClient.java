package dev.dimasik.client.system.bot.client;

import dev.dimasik.client.system.bot.event.BotChatEvent;
import dev.dimasik.client.system.bot.event.BotDisconnectEvent;
import dev.dimasik.client.system.bot.event.BotRespawnEvent;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.event.BotWorldJoinEvent;
import dev.dimasik.client.system.bot.modules.BotChatHelper;
import dev.dimasik.client.system.bot.modules.BotModuleManager;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.bot.net.BotConnection;
import dev.dimasik.client.system.bot.net.BotLoginHandler;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.via.BotVia;
import dev.dimasik.client.system.bot.view.BotRemoteControl;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.util.BotAnarchyUtil;
import com.mojang.logging.LogUtils;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketProcessor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.login.ServerboundHelloPacket;
import net.minecraft.util.Util;
import net.minecraft.util.thread.ReentrantBlockableEventLoop;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;
import org.slf4j.Logger;

public final class BotClient extends ReentrantBlockableEventLoop<Runnable> {
   public static final Logger LOGGER = LogUtils.getLogger();
   public static final long TICK_LENGTH_MS = 50L;
   public static final long MAX_IDLE_PARK_NANOS = 2000000L;
   public static final DateTimeFormatter CHAT_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
   public static final int CHAT_LOG_LIMIT = 200;
   public final BotClientConfig config;
   public final BotClientEvents events;
   public final Thread thread;
   public final PacketProcessor packetProcessor;
   public final BotEventBus eventBus = new BotEventBus();
   public final BotModuleManager modules;
   public final dev.dimasik.client.module.autobuy.BotBackgroundAutoBuy backgroundAutoBuy = new dev.dimasik.client.module.autobuy.BotBackgroundAutoBuy(this);
   public volatile dev.dimasik.client.module.autobuy.AutoBuy auction;
   private java.nio.file.Path auctionSettingsPath() {
      String name = this.getName().replaceAll("[^A-Za-z0-9_-]", "_");
      return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("skadi/bot-autobuy").resolve(name + ".json");
   }
   public boolean saveAuctionSettings(com.google.gson.JsonObject settings) {
      try {
         var path = auctionSettingsPath();
         java.nio.file.Files.createDirectories(path.getParent());
         java.nio.file.Files.writeString(path, settings.toString(), java.nio.charset.StandardCharsets.UTF_8);
         return true;
      } catch (java.io.IOException error) {
         LOGGER.error("Could not save AutoBuy settings for {}", this.getName(), error);
         return false;
      }
   }
   public com.google.gson.JsonObject loadAuctionSettings() {
      try {
         var path = auctionSettingsPath();
         return java.nio.file.Files.exists(path) ? com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(path)).getAsJsonObject() : null;
      } catch (java.io.IOException | RuntimeException error) {
         LOGGER.error("Could not load AutoBuy settings for {}", this.getName(), error);
         return null;
      }
   }
   public final BotRctService rct = new BotRctService(this);
   public final Deque<ChatMessage> chatLog = new ArrayDeque<>();
   public final List<String> sentMessages = new ArrayList<>();
   public final AtomicBoolean running = new AtomicBoolean(true);
   public final AtomicBoolean disconnectNotified = new AtomicBoolean();
   public final Object phaseLock = new Object();
   public final Object renderStateLock = new Object();
   public volatile long nextTickAtMs = Util.getMillis();
   public volatile long lastTickEndMs = Util.getMillis();
   public volatile boolean movementSyncPending;
   public volatile BotPhase phase = BotPhase.CONNECTING;
   public volatile BotConnection connection;
   public volatile BotPlayHandler playHandler;
   public volatile BotWorld world;
   public volatile BotPlayer player;
   public volatile BotRemoteControl remoteControl;
   public volatile long tickCounter;
   private volatile String coinsLabel;
   private volatile String anarchyLabel;

   public BotClient(BotClientConfig var1, BotClientEvents var2) {
      super("BotClient/" + var1.name(), true);
      this.config = var1;
      this.events = var2;
      this.modules = new BotModuleManager(this);
      this.thread = new Thread(this::run, "bot-client-" + var1.name());
      this.thread.setDaemon(true);
      this.packetProcessor = new PacketProcessor(this.thread);
   }

   public static BotClient start(BotClientConfig var0, BotClientEvents var1) {
      BotClient botclient = new BotClient(var0, var1);
      botclient.thread.start();
      return botclient;
   }

   public void run() {
      try {
         BotConnection botconnection = BotConnection.connect(this.config.host(), this.config.port(), this.config.proxy(), this.config.protocolVersion());
         this.connection = botconnection;
         if (!this.running.get()) {
            botconnection.disconnect(Component.literal("connection cancelled"));
            return;
         }

         BotLoginHandler botloginhandler = new BotLoginHandler(this, botconnection);
         this.setPhase(BotPhase.LOGIN);
         botconnection.startLogin(this.config.host(), this.config.port(), botloginhandler);
         botconnection.send(new ServerboundHelloPacket(this.config.name(), this.config.uuid()));
      } catch (Exception var7) {
         LOGGER.warn("Bot {} connect failed", this.config.name(), var7);
         this.finishDisconnect(Component.literal(describeFailure(var7)));
         return;
      }

      this.nextTickAtMs = Util.getMillis();
      this.lastTickEndMs = this.nextTickAtMs;

      while (this.running.get()) {
         BotConnection activeConnection = this.connection;
         BotVia.bindThread(activeConnection != null ? activeConnection.viaProtocolVersion : -1);
         this.packetProcessor.processQueuedPackets();
         long j = Util.getMillis();

         while (j < this.nextTickAtMs && this.pollTask()) {
            j = Util.getMillis();
         }

         if (j >= this.nextTickAtMs) {
            this.nextTickAtMs += 50L;
            synchronized (this.renderStateLock) {
               this.tick();
               this.lastTickEndMs = Util.getMillis();
            }

            if (this.lastTickEndMs >= this.nextTickAtMs) {
               this.nextTickAtMs = this.lastTickEndMs + 50L;
            }
         } else {
            LockSupport.parkNanos(this, Math.min((this.nextTickAtMs - j) * 1000000L, 2000000L));
         }
      }

      this.shutdownConnection();
      this.packetProcessor.close();
      this.finishDisconnect(Component.literal("bot client stopped"));
   }

   public void tick() {
      this.tickCounter++;
      if (this.tickCounter % 10L == 0L) {
         this.coinsLabel = this.readCoinsString();
         this.anarchyLabel = this.readAnarchyString();
      }

      BotConnection botconnection = this.connection;
      BotVia.bindThread(botconnection != null ? botconnection.viaProtocolVersion : -1);
      if (botconnection != null) {
         if (botconnection.isOpen()) {
            botconnection.tick();
         } else {
            botconnection.handleDisconnection();
         }
      }

      if (this.phase == BotPhase.PLAY
         && this.world != null
         && this.player != null
         && botconnection != null
         && botconnection.getPacketListener() == this.playHandler) {
         try {
            this.world.tick(() -> true);
            this.world.runQueuedChunkUpdates();
            boolean controlled = this.movementSyncPending || this.playHandler != null && this.playHandler.isMuted();
            if (this.playHandler != null && !controlled) {
               this.playHandler.gameMode.tick();
            }

            if (!controlled) {
               this.onBotUpdate(this.world, this.player);
               if (this.auction != null) this.auction.tickAuction();
               this.player.tick();
            }

            this.world.tickEntities();
            if (!controlled && this.phase == BotPhase.PLAY && this.playHandler != null) {
               this.playHandler.send(new ServerboundClientTickEndPacket());
            }
         } catch (Throwable var3) {
            LOGGER.error("Bot {} tick error", this.config.name(), var3);
         }
      }
   }

   public void shutdownConnection() {
      BotConnection botconnection = this.connection;
      if (botconnection != null) {
         if (botconnection.isOpen()) {
            botconnection.disconnect(Component.literal("bot client stopped"));
         }

         botconnection.handleDisconnection();
      }
   }

   public static String describeFailure(Exception var0) {
      String s = var0.getMessage();
      return s != null && !s.isBlank() ? s : var0.getClass().getSimpleName();
   }

   public String getName() {
      return this.config.name();
   }

   public BotClientConfig getConfig() {
      return this.config;
   }

   public BotPhase getPhase() {
      return this.phase;
   }

   public boolean isJoined() {
      return this.phase == BotPhase.PLAY;
   }

   public float getTickDelta() {
      float f = (float)(Util.getMillis() - this.lastTickEndMs) / 50.0F;
      return f < 0.0F ? 0.0F : Math.min(f, 1.0F);
   }

   public Object getRenderStateLock() {
      return this.renderStateLock;
   }

   public PacketProcessor getPacketApplyBatcher() {
      return this.packetProcessor;
   }

   public PacketProcessor getPacketProcessor() {
      return this.packetProcessor;
   }

   public BotWorld getWorld() {
      return this.world;
   }

   public BotPlayer getPlayer() {
      return this.player;
   }

   public long getTickCounter() {
      return this.tickCounter;
   }

   public void attachRemoteControl(BotRemoteControl var1) {
      this.remoteControl = var1;
   }

   public void detachRemoteControl(BotRemoteControl var1) {
      if (this.remoteControl == var1) {
         this.remoteControl = null;
      }
   }

   public BotPlayHandler getPlayHandler() {
      return this.playHandler;
   }

   public BotConnection getConnection() {
      return this.connection;
   }

   public BotEventBus getEventBus() {
      return this.eventBus;
   }

   public BotModuleManager getModules() {
      return this.modules;
   }

   public BotRctService getRct() {
      return this.rct;
   }

   public String getAddress() {
      return this.config.host() + ":" + this.config.port();
   }

   public List<ChatMessage> getChatLog() {
      synchronized (this.chatLog) {
         return new ArrayList<>(this.chatLog);
      }
   }

   public List<String> getSentMessages() {
      synchronized (this.sentMessages) {
         return new ArrayList<>(this.sentMessages);
      }
   }

   public void addSentMessage(String var1) {
      synchronized (this.sentMessages) {
         if (this.sentMessages.isEmpty() || !this.sentMessages.get(this.sentMessages.size() - 1).equals(var1)) {
            this.sentMessages.add(var1);
         }
      }
   }

   public void systemMessage(String var1) {
      this.onChat(Component.literal("§7[§f" + this.config.name() + "§7] §e" + var1), true, false, false);
   }

   public boolean sendChat(String var1) {
      BotPlayHandler botplayhandler = this.playHandler;
      if (this.isJoined() && botplayhandler != null) {
         if (var1.startsWith("/")) {
            botplayhandler.sendCommand(var1.substring(1));
         } else {
            botplayhandler.sendChat(var1);
         }

         return true;
      } else {
         return false;
      }
   }

   public void disconnect(String var1) {
      BotConnection botconnection = this.connection;
      if (botconnection != null && botconnection.isOpen()) {
         botconnection.disconnect(Component.literal(var1));
      }

      if (this.running.compareAndSet(true, false)) {
         LockSupport.unpark(this.thread);
      }
   }

   public void setPhase(BotPhase var1) {
      BotPhase botphase;
      synchronized (this.phaseLock) {
         botphase = this.phase;
         if (botphase == var1 || botphase == BotPhase.DISCONNECTED) {
            return;
         }

         this.phase = var1;
      }

      this.notifyEvents(() -> this.events.onPhaseChanged(this, botphase, var1), "onPhaseChanged");
   }

   public void setPlayHandler(BotPlayHandler var1) {
      this.playHandler = var1;
   }

   public void onGameJoin(BotWorld var1, BotPlayer var2) {
      this.world = var1;
      this.player = var2;
      this.setPhase(BotPhase.PLAY);
      this.eventBus.call(new BotWorldJoinEvent(this, var1, var2));
      this.notifyEvents(() -> this.events.onJoined(this), "onJoined");
   }

   public void onRespawn(BotWorld var1, BotPlayer var2) {
      boolean flag = this.world != var1;
      this.world = var1;
      this.player = var2;
      if (flag) {
         this.eventBus.call(new BotWorldJoinEvent(this, var1, var2));
      } else {
         this.eventBus.call(new BotRespawnEvent(this, var1, var2));
      }
   }

   public void onBotUpdate(BotWorld var1, BotPlayer var2) {
      this.rct.tick(var1, var2);
      BotTickEvent event13 = new BotTickEvent(this, var1, var2);
      this.eventBus.call(event13);
      BotRemoteControl botremotecontrol = this.remoteControl;
      if (botremotecontrol != null && botremotecontrol.isAttached()) {
         botremotecontrol.onBotUpdate(event13);
      }
   }

   public void onWorldUnload() {
      this.coinsLabel = null;
      this.anarchyLabel = null;
      this.world = null;
      this.player = null;
   }

   public void onChat(Component var1) {
      this.onChat(var1, true);
   }

   public void onChat(Component var1, boolean display) {
      this.onChat(var1, display, false, true);
   }

   public void onPlayerChat(Component message) {
      this.onChat(message, true, true, false);
   }

   private void onChat(Component var1, boolean display, boolean playerMessage, boolean serverMessage) {
      BotChatHelper helper = this.modules.getModule(BotChatHelper.class);
      if (helper != null && helper.incoming(var1, playerMessage)) {
         display = false;
      }

      synchronized (this.chatLog) {
         if (display) {
            this.chatLog.addLast(new ChatMessage(LocalTime.now().format(CHAT_TIME_FORMAT), var1));
         }

         while (this.chatLog.size() > 200) {
            this.chatLog.removeFirst();
         }
      }

      if (display) {
         BotAttach.showBotChat(this, var1, playerMessage);
      }

      this.rct.onGameMessage(var1);
      if (serverMessage) this.backgroundAutoBuy.onChat(var1.getString());
      this.eventBus.call(new BotChatEvent(this, var1, serverMessage));
      this.notifyEvents(() -> this.events.onChat(this, var1), "onChat");
   }

   public void onConnectionTerminated(DisconnectionDetails var1) {
      this.finishDisconnect(var1.reason());
      if (this.running.compareAndSet(true, false)) {
         LockSupport.unpark(this.thread);
      }
   }

   public void finishDisconnect(Component var1) {
      if (this.disconnectNotified.compareAndSet(false, true)) {
         this.setPhase(BotPhase.DISCONNECTED);
         this.eventBus.call(new BotDisconnectEvent(this, var1));

         try {
            this.modules.disableAll();
         } catch (RuntimeException var3) {
            LOGGER.error("Bot {} module shutdown failed", this.config.name(), var3);
         }

         this.world = null;
         this.player = null;
         this.notifyEvents(() -> this.events.onDisconnected(this, var1), "onDisconnected");
      }
   }

   public void notifyEvents(Runnable var1, String var2) {
      try {
         var1.run();
      } catch (RuntimeException var4) {
         LOGGER.error("Bot {} events callback {} failed", this.config.name(), var2, var4);
      }
   }

   @Override
   public Runnable wrapRunnable(Runnable runnable) {
      return () -> {
         synchronized (this.renderStateLock) {
            try {
               runnable.run();
            } catch (LinkageError | RuntimeException var5) {
               LOGGER.error("Bot {} queued task failed", this.config.name(), var5);
            }
         }
      };
   }

   public Runnable createTask(Runnable runnable) {
      return this.wrapRunnable(runnable);
   }

   @Override
   protected boolean shouldRun(Runnable task) {
      return true;
   }

   public String getCoinsString() {
      return this.coinsLabel;
   }

   public String getAnarchyString() {
      return this.anarchyLabel;
   }

   private Objective sidebar(Scoreboard scoreboard) {
      if (this.player != null) {
         PlayerTeam team = scoreboard.getPlayersTeam(this.player.getScoreboardName());
         if (team != null) {
            TeamColor color = team.getColor().orElse(null);
            if (color != null && color.displaySlot() != null) {
               Objective objective = scoreboard.getDisplayObjective(color.displaySlot());
               if (objective != null) {
                  return objective;
               }
            }
         }
      }

      return scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
   }

   private String readCoinsString() {
      if (this.playHandler == null) {
         return null;
      } else {
         Scoreboard sb = this.playHandler.getScoreboard();
         if (sb == null) {
            return null;
         } else {
            Objective obj = this.sidebar(sb);
            if (obj == null) {
               return null;
            } else {
               for (PlayerScoreEntry entry : sb.listPlayerScores(obj)) {
                  if (!entry.isHidden()) {
                     PlayerTeam team = sb.getPlayersTeam(entry.owner());
                     String raw = PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString().replaceAll("§.", "").replaceAll("\\p{Cf}", "").trim();
                     String coins = BotScoreboardInfo.coins(raw);
                     if (coins != null) {
                        return coins;
                     }
                  }
               }

               return null;
            }
         }
      }
   }

   private String readAnarchyString() {
      if (this.playHandler == null) {
         return null;
      } else {
         Scoreboard sb = this.playHandler.getScoreboard();
         if (sb == null) {
            return null;
         } else {
            Objective obj = this.sidebar(sb);
            if (obj == null) {
               return null;
            } else {
               String title = obj.getDisplayName().getString().replaceAll("§.", "").trim();
               int titleNum = BotAnarchyUtil.parseNumber(title);
               if (titleNum != -1) {
                  String lower = title.toLowerCase(Locale.ROOT);
                  String prefix = !lower.contains("лайт") && !lower.contains("lite") ? "Анархия #" : "Лайт #";
                  return prefix + titleNum;
               } else {
                  for (PlayerScoreEntry entry : sb.listPlayerScores(obj)) {
                     if (!entry.isHidden()) {
                        PlayerTeam team = sb.getPlayersTeam(entry.owner());
                        String raw = PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString().replaceAll("§.", "").trim();
                        int num = BotAnarchyUtil.parseNumber(raw);
                        if (num != -1) {
                           String lower = raw.toLowerCase(Locale.ROOT);
                           String prefix = !lower.contains("лайт") && !lower.contains("lite") ? "Анархия #" : "Лайт #";
                           return prefix + num;
                        }
                     }
                  }

                  return null;
               }
            }
         }
      }
   }

   @Override
   protected Thread getRunningThread() {
      return this.thread;
   }
}
