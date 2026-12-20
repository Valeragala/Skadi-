package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.DimasikClient;

import dev.dimasik.client.system.combat.AimbotEvent2;
import dev.dimasik.client.system.combat.PvEvent;
import dev.dimasik.client.system.bot.setting.ButtonSetting;
import dev.dimasik.client.system.bot.setting.Setting;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotPhase;
import dev.dimasik.client.system.bot.client.ChatMessage;
import dev.dimasik.client.system.bot.modules.BotModuleManager;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.via.BotVia;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.BotLog;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.ChatComponent.State;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen.Reason;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchStartPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.CommonPlayerSpawnInfo;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.server.RunningOnDifferentThreadException;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.slf4j.Logger;

public final class BotAttach {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static volatile BotBridgeConnection active;
   private static String returnWorldId;
   private static ServerData returnServer;
   private static boolean switching;
   private static boolean leavingDirect;
   private static volatile BotAttach.ParkedSession parked;
   private static final ThreadLocal<Boolean> mainSessionContext = ThreadLocal.withInitial(() -> false);
   private static BotAttach.MainTransitionReturn mainTransitionReturn;
   private static State mainChatState;
   private static final Map<String, BotAttach.ModuleState> mainModuleSnapshot = new HashMap<>();
   private static final Map<BotClient, Map<String, BotAttach.ModuleState>> botModuleSnapshots = new WeakHashMap<>();
   private static BotClient moduleOwner;
   private static volatile AutoBuyState mainAutoBuyState;
   private static final Map<BotClient, AutoBuyState> botAutoBuyStates = new WeakHashMap<>();
   private static volatile BotClient pendingReattach;
   /** Зеркалить ли чат ботов, в которых игрок не сидит; включает модуль Bots. */
   private static volatile boolean mirrorChat;
   private static volatile boolean mirrorOnlySystem;

   public static void showBotChat(BotClient client, Component message) {
      showBotChat(client, message, false);
   }

   /**
    * Чат бота в чате клиента. Когда игрок «сидит» в этом боте, строка идёт как есть;
    * иначе — только если включено зеркало чата в модуле Bots, и с ником бота впереди.
    */
   public static void showBotChat(BotClient client, Component message, boolean playerMessage) {
      if (client == null || message == null) {
         return;
      }

      Minecraft.getInstance().execute(() -> {
         BotBridgeConnection bridge = active;
         Minecraft mc = Minecraft.getInstance();
         if (mc.gui == null || mc.gui.hud == null || mc.gui.hud.getChat() == null) {
            return;
         }

         boolean inside = bridge != null
            && !bridge.closed
            && bridge.client == client
            && mc.getConnection() != null
            && mc.getConnection().getConnection() == bridge;
         if (!inside) {
            if (!mirrorChat || mirrorOnlySystem && playerMessage) {
               return;
            }

            Component line = Component.literal("[" + client.getName() + "] ").append(message);
            if (playerMessage) {
               mc.gui.hud.getChat().addPlayerMessage(line, null, null);
            } else {
               mc.gui.hud.getChat().addServerSystemMessage(line);
            }

            return;
         }

         if (playerMessage) {
            mc.gui.hud.getChat().addPlayerMessage(message, null, null);
         } else {
            mc.gui.hud.getChat().addServerSystemMessage(message);
         }
      });
   }

   public static void setMirrorChat(boolean enabled) {
      mirrorChat = enabled;
   }

   public static boolean isMirrorChat() {
      return mirrorChat;
   }

   public static void setMirrorOnlySystem(boolean enabled) {
      mirrorOnlySystem = enabled;
   }

   /**
    * Профиль модуля для bots.json. В Brokke, пока игрок сидел в боте, настройки
    * переносились из одноимённого модуля клиента; у Skadi настройки модулей устроены
    * иначе, поэтому у бота всегда свои.
    */
   public static JsonObject moduleProfile(BotClient client, BotModule module) {
      return module.save();
   }

   public static List<String> enabledFunctions(BotClient client) {
      if (client == null) {
         return List.of();
      } else {
         List<String> labels = new ArrayList<>();

         for (BotModule module : client.getModules().getModules()) {
            if (botModuleEnabled(client, module.getName())) {
               labels.add(module.getName());
            }
         }

         return List.copyOf(labels);
      }
   }

   public static BotClient getModuleOwner() {
      return moduleOwner;
   }

   public record AutoBuyState(boolean moduleEnabled, boolean buying) {}

   public static AutoBuyState mainAutoBuyState() {
      return mainAutoBuyState;
   }

   private static void switchAutoBuyOwner(BotClient next) {
      if (moduleOwner == next) return;
      if (DimasikClient.m_9057() == null || DimasikClient.m_9057().m_9049() == null) return;
      if (next != null && next.auction == null) {
         var main = DimasikClient.m_9057().m_9049().m_2801().m_3503();
         var config = next.loadAuctionSettings();
         if (config == null) {
            config = main.m_782();
            config.addProperty("State", false);
            config.getAsJsonObject("Settings").addProperty("Авто-бай", false);
         }
         next.auction = new dev.dimasik.client.module.autobuy.AutoBuy(next, main.getTelegram());
         next.auction.m_791(config);
      }
      moduleOwner = next;
   }

   /** Снимок настроек клиента не ведётся: синхронизация модулей не перенесена. */
   public static BotAttach.ModuleState mainConfigState(String name) {
      return null;
   }

   /**
    * В Brokke, пока игрок сидел в боте, часть модулей клиента отключалась. Skadi своими
    * модулями при этом не управляет, поэтому разрешены все.
    */
   public static boolean allowsModule(String name) {
      return true;
   }

   private static boolean isPrivacyModule(String name) {
      return name.equals("StreamerMode") || name.equals("NameProtect");
   }

   private static String botModuleName(String name) {
      return name.equals("PvP Sell") ? "PvPSell" : name;
   }

   public static boolean botModuleEnabled(BotClient client, String name) {
      if (client == null) {
         return false;
      }

      BotModule module = client.getModules().getModule(name);
      return module != null && module.isEnabled();
   }

   public static void setBotModuleEnabled(BotClient client, String name, boolean enabled) {
      Minecraft.getInstance().execute(() -> {
         {
            client.execute(() -> client.getModules().setEnabled(name, enabled));
         }
      });
   }

   public static void setBotModuleSetting(BotClient client, String name, String settingName, String value) {
      Minecraft.getInstance().execute(() -> {
         client.execute(() -> {
            BotModule nativeModule = client.getModules().getModule(name);
            if (nativeModule != null) {
               for (Setting<?> settingx : nativeModule.getSettings()) {
                  if (settingx.name().equals(settingName)) {
                     settingx.deserialize(value);
                  }
               }
            }
         });
      });
   }

   public static boolean isProcessingMainSession() {
      return mainSessionContext.get();
   }

   /** В Brokke это были модули, которые всегда работают от главного аккаунта. */
   private static boolean isMainSessionModule(Object target) {
      return target instanceof dev.dimasik.client.module.misc.BaseFinder;
   }

   public static boolean shouldDispatch(Object target) {
      if (parked == null) {
         return true;
      } else {
         boolean mainOnly = isMainSessionModule(target);
         return isProcessingMainSession() ? mainOnly : !mainOnly;
      }
   }

   public static void executeForMainSession(Runnable action) {
      Minecraft.getInstance().execute(() -> {
         BotAttach.ParkedSession p = parked;
         if (p != null && !isProcessingMainSession()) {
            withMainSession(p, action);
         } else {
            action.run();
         }
      });
   }

   public static boolean isParked(Connection connection) {
      BotAttach.ParkedSession p = parked;
      return p != null && p.connection() == connection;
   }

   public static boolean onParkedPacket(Connection connection, Packet<?> packet) {
      BotAttach.ParkedSession p = parked;
      if (p != null && p.connection() == connection) {
         if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> child : bundle.subPackets()) {
               if (!onParkedPacket(connection, child)) {
                  Minecraft.getInstance().execute(() -> {
                     if (Minecraft.getInstance().getConnection() == p.listener()) {
                        BotConnection.handlePacket(child, p.listener());
                     }
                  });
               }
            }

            return true;
         } else if (packet instanceof ClientboundKeepAlivePacket keepAlive) {
            connection.send(new ServerboundKeepAlivePacket(keepAlive.getId()));
            return true;
         } else if (packet instanceof ClientboundPingPacket ping) {
            p.buffer().add(ping);
            return true;
         } else if (packet instanceof ClientboundChunkBatchStartPacket || packet instanceof ClientboundChunkBatchFinishedPacket) {
            p.buffer().add(packet);
            return true;
         } else if (requiresMainSession(packet, p.player().getId())) {
            p.resuming().set(true);
            Minecraft.getInstance().execute(() -> {
               if (parked == p) {
                  BotClient controlled = active != null ? active.client : moduleOwner;
                  if (!(packet instanceof ClientboundDisconnectPacket) && controlled != null) {
                     mainTransitionReturn = new BotAttach.MainTransitionReturn(controlled, p.listener(), p.level(), System.currentTimeMillis() + 30000L);
                  }

                  LOGGER.info("[BotAttach] основной аккаунт требуется для {}", packet.getClass().getSimpleName());
                  pendingReattach = null;
                  if (active != null) {
                     leave();
                  } else {
                     restoreParkedSession();
                  }
               }

               if (Minecraft.getInstance().getConnection() == p.listener()) {
                  BotConnection.handlePacket(packet, p.listener());
               }
            });
            return true;
         } else {
            p.buffer().add(packet);
            return true;
         }
      } else {
         return false;
      }
   }

   static boolean requiresMainSession(Packet<?> packet, int playerId) {
      return packet instanceof ClientboundStartConfigurationPacket
         || packet instanceof ClientboundTransferPacket
         || packet instanceof ClientboundDisconnectPacket
         || packet instanceof ClientboundLoginPacket
         || packet instanceof ClientboundRespawnPacket;
   }

   public static void tickParkedSession() {
      BotAttach.ParkedSession p = parked;
      if (p == null) {
         resumeBotAfterMainTransition();
      } else if (!p.resuming().get() && p.connection().isConnected()) {
         withMainSession(p, () -> {
            drainParked(p);
            p.gameMode().tick();
            if (p.player().isPassenger()) {
               p.player().rideTick();
            } else {
               p.player().tick();
            }

            p.level().tick(() -> true);
            if (p.screen().get() != null) {
               p.screen().get().tick();
            }
         });
      }
   }

   private static void resumeBotAfterMainTransition() {
      BotAttach.MainTransitionReturn pending = mainTransitionReturn;
      if (pending != null) {
         if (System.currentTimeMillis() <= pending.deadline() && pending.bot().getConnection() != null && pending.bot().getConnection().isOpen()) {
            Minecraft mc = Minecraft.getInstance();
            ClientPacketListener listener = mc.getConnection();
            if (mc.level != null
               && mc.player != null
               && listener != null
               && !(listener.getConnection() instanceof BotBridgeConnection)
               && !(mc.gui.screen() instanceof LevelLoadingScreen)
               && (listener != pending.listener() || mc.level != pending.level())
               && pending.bot().isJoined()) {
               mainTransitionReturn = null;
               attach(pending.bot());
            }
         } else {
            mainTransitionReturn = null;
         }
      }
   }

   // $VF: Could not verify finally blocks. A semaphore variable has been added to preserve control flow.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private static void withMainSession(BotAttach.ParkedSession p, Runnable action) {
      if (parked == p && !isProcessingMainSession()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel visibleLevel = mc.level;
         LocalPlayer visiblePlayer = mc.player;
         MultiPlayerGameMode visibleGameMode = mc.gameMode;
         Screen visibleScreen = mc.gui.screen();
         boolean visibleMouseGrabbed = mc.mouseHandler.isMouseGrabbed();
         State visibleChat = mc.gui.hud.getChat().storeState();
         KeyMapping[] keys = new KeyMapping[]{
            mc.options.keyUp,
            mc.options.keyDown,
            mc.options.keyLeft,
            mc.options.keyRight,
            mc.options.keyJump,
            mc.options.keyShift,
            mc.options.keySprint,
            mc.options.keyAttack,
            mc.options.keyUse
         };
         boolean[] down = new boolean[keys.length];

         for (int i = 0; i < keys.length; i++) {
            down[i] = keys[i].isDown();
            keys[i].setDown(false);
         }

         mainSessionContext.set(true);
         mc.level = p.level();
         mc.player = p.player();
         mc.gameMode = p.gameMode();
         mc.gui.screen = p.screen().get();
         if (mainChatState != null) {
            mc.gui.hud.getChat().restoreState(mainChatState);
         }

         boolean var20 = false /* VF: Semaphore variable */;

         label178: {
            try {
               var20 = true;
               action.run();
               var20 = false;
               break label178;
            } catch (RuntimeException var21) {
               LOGGER.error("[BotAttach] ошибка обновления основного аккаунта в фоне", (Throwable)var21);
               var20 = false;
            } finally {
               if (var20) {
                  p.screen().set(mc.gui.screen());
                  mainChatState = mc.gui.hud.getChat().storeState();
                  mc.level = visibleLevel;
                  mc.player = visiblePlayer;
                  mc.gameMode = visibleGameMode;
                  mc.gui.screen = visibleScreen;
                  mc.gui.hud.getChat().restoreState(visibleChat);

                  for (int i = 0; i < keys.length; i++) {
                     keys[i].setDown(down[i]);
                  }

                  mainSessionContext.remove();
                  if (visibleMouseGrabbed && !mc.mouseHandler.isMouseGrabbed()) {
                     mc.mouseHandler.grabMouse();
                  } else if (!visibleMouseGrabbed && mc.mouseHandler.isMouseGrabbed()) {
                     mc.mouseHandler.releaseMouse();
                  }
               }
            }

            p.screen().set(mc.gui.screen());
            mainChatState = mc.gui.hud.getChat().storeState();
            mc.level = visibleLevel;
            mc.player = visiblePlayer;
            mc.gameMode = visibleGameMode;
            mc.gui.screen = visibleScreen;
            mc.gui.hud.getChat().restoreState(visibleChat);

            for (int i = 0; i < keys.length; i++) {
               keys[i].setDown(down[i]);
            }

            mainSessionContext.remove();
            if (visibleMouseGrabbed && !mc.mouseHandler.isMouseGrabbed()) {
               mc.mouseHandler.grabMouse();
               return;
            }

            if (!visibleMouseGrabbed && mc.mouseHandler.isMouseGrabbed()) {
               mc.mouseHandler.releaseMouse();
            }

            return;
         }

         p.screen().set(mc.gui.screen());
         mainChatState = mc.gui.hud.getChat().storeState();
         mc.level = visibleLevel;
         mc.player = visiblePlayer;
         mc.gameMode = visibleGameMode;
         mc.gui.screen = visibleScreen;
         mc.gui.hud.getChat().restoreState(visibleChat);

         for (int i = 0; i < keys.length; i++) {
            keys[i].setDown(down[i]);
         }

         mainSessionContext.remove();
         if (visibleMouseGrabbed && !mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.grabMouse();
         } else if (!visibleMouseGrabbed && mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
         }
      }
   }

   private static void parkMainSession(Minecraft mc) {
      ClientPacketListener main = mc.getConnection();
      if (main != null) {
         mainChatState = mc.gui.hud.getChat().storeState();
         parked = new BotAttach.ParkedSession(
            main,
            main.getConnection(),
            mc.level,
            mc.player,
            mc.gameMode,
            new ConcurrentLinkedQueue<>(),
            new AtomicBoolean(),
            mc.player.input,
            new AtomicReference<>()
         );
         mc.player.input = new ParkedMainInput();
         mc.level = null;
         mc.player = null;
         mc.gameMode = null;
         LOGGER.info("[BotAttach] основной аккаунт оставлен в фоне с обслуживанием соединения");
      }
   }

   private static boolean restoreParkedSession() {
      switchAutoBuyOwner(null);
      BotAttach.ParkedSession p = parked;
      if (p == null) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (!p.connection().isConnected()) {
            parked = null;
            LOGGER.info("[BotAttach] основной аккаунт отключился, пока был заморожен");
            return false;
         } else {
            mc.setLevel(p.level());
            mc.player = p.player();
            mc.gameMode = p.gameMode();
            mc.player.input = p.originalInput();
            if (mainChatState != null) {
               mc.gui.hud.getChat().restoreState(mainChatState);
               mainChatState = null;
            }

            mc.gui.setScreen(null);
            parked = null;
            int count = drainParked(p);
            mc.execute(() -> drainParked(p));
            LOGGER.info("[BotAttach] основной аккаунт возвращён, применено {} накопленных пакетов", count);
            return true;
         }
      }
   }

   private static int drainParked(BotAttach.ParkedSession p) {
      int count = 0;

      Packet<?> packet;
      while ((packet = p.buffer().poll()) != null) {
         count++;

         try {
            if (isProcessingMainSession() && DimasikClient.m_9057() != null) {
               // модули клиента должны видеть пакеты, пришедшие пока аккаунт в фоне
               AimbotEvent2 event = new AimbotEvent2(packet);
               DimasikClient.m_9057().m_9051().m_9708(event);
               if (event.m_1581()) {
                  continue;
               }

               DimasikClient.m_9057().m_9051().m_9708(new PvEvent(packet));
            }

            BotConnection.handlePacket(packet, p.listener());
         } catch (RunningOnDifferentThreadException var4) {
         } catch (Throwable var5) {
            LOGGER.warn("[BotAttach] основной клиент не смог обработать накопленный {}", packet.getClass().getSimpleName(), var5);
         }
      }

      return count;
   }

   private BotAttach() {
   }

   public static BotBridgeConnection getActive() {
      return active;
   }

   public static boolean isAttached(BotClient client) {
      BotBridgeConnection b = active;
      return b != null && b.client == client && !b.closed;
   }

   public static void attach(BotClient client) {
      Minecraft mc = Minecraft.getInstance();
      BotConnection bot = client.getConnection();
      BotPlayHandler handler = client.getPlayHandler();
      if (bot != null
         && handler != null
         && bot.isOpen()
         && client.getPhase() == BotPhase.PLAY
         && handler.lastLogin != null
         && client.getWorld() != null
         && client.getPlayer() != null) {
         LOGGER.info(
            "[BotAttach] attach {} (фаза={}, открыт={}, pending={})",
            client.getName(),
            client.getPhase(),
            bot != null && bot.isOpen(),
            pendingReattach == client
         );
         if (!isAttached(client)) {
            boolean reattach = pendingReattach == client;
            pendingReattach = null;
            boolean parkedNow = false;
            if (active == null && !reattach && parked == null && mc.level != null && !mc.hasSingleplayerServer() && mc.getConnection() != null) {
               returnWorldId = null;
               returnServer = null;
               parkMainSession(mc);
               parkedNow = true;
            }

            if (active == null && !reattach && !parkedNow && parked == null) {
               returnWorldId = null;
               returnServer = null;
               if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
                  Path root = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
                  if (root.getFileName() != null) {
                     returnWorldId = root.getFileName().toString();
                  }
               } else if (mc.getCurrentServer() != null) {
                  returnServer = mc.getCurrentServer();
               }
            }

            switchAutoBuyOwner(client);
            if (mc.level != null && !parkedNow) {
               switching = true;

               try {
                  mc.level.disconnect(Component.literal("Переход в бота " + client.getName()));
                  mc.disconnectWithSavingScreen();
               } finally {
                  switching = false;
               }
            }

            BotBridgeConnection bridge = new BotBridgeConnection(client, bot);
            BotVia.bindBridge(bridge, bot.channel, bot.viaProtocolVersion);
            BotConnectionState state = handler.connectionState;
            LevelLoadTracker tracker = new LevelLoadTracker();
            ServerData serverData = new ServerData(client.getName(), bot.address != null ? bot.address.toString() : "bot", Type.OTHER);
            CommonListenerCookie cookie = new CommonListenerCookie(
               tracker,
               handler.getProfile(),
               mc.getTelemetryManager().createWorldSessionManager(false, null, null, null),
               state.receivedRegistries(),
               state.enabledFeatures(),
               state.brand(),
               serverData,
               new TitleScreen(),
               state.serverCookies() != null ? new HashMap<>(state.serverCookies()) : new HashMap<>(),
               null,
               state.customReportDetails() != null ? state.customReportDetails() : Map.of(),
               state.serverLinks(),
               new HashMap<>(),
               false
            );
            ClientPacketListener listener = new ClientPacketListener(mc, bridge, cookie);
            bridge.listener = listener;
            active = bridge;
            mc.gui.setScreen(new LevelLoadingScreen(tracker, Reason.OTHER));
            client.execute(() -> startForwarding(bridge));
            LOGGER.info(
               "[BotAttach] клиент создан для {}, возврат: мир={} сервер={}", client.getName(), returnWorldId, returnServer != null ? returnServer.ip : null
            );
         }
      } else {
         client.systemMessage("§cБот ещё не в игре — зайти за него нельзя");
      }
   }

   private static void startForwarding(BotBridgeConnection bridge) {
      if (!bridge.closed) {
         BotClient client = bridge.client;
         bridge.bot.bridge = bridge;

         try {
            client.packetProcessor.processQueuedPackets();
         } catch (Throwable var6) {
            BotLog.swallow(var6);
         }

         List<Packet<?>> replay;
         try {
            replay = buildReplay(client);
         } catch (Throwable var5) {
            LOGGER.error("Bot {} attach replay failed", client.getName(), var5);
            Minecraft.getInstance().execute(() -> bridge.disconnect(Component.literal("Не удалось перенести мир бота: " + var5)));
            return;
         }

         LOGGER.info("[BotAttach] перенос состояния {}: {} пакетов", client.getName(), replay.size());

         for (Packet<?> packet : replay) {
            forward(bridge, packet, true);
         }

         List<ChatMessage> history = client.getChatLog();
         Minecraft.getInstance().execute(() -> {
            if (active == bridge && !bridge.closed) {
               ChatComponent chat = Minecraft.getInstance().gui.hud.getChat();
               chat.clearMessages(false);

               for (ChatMessage message : history) {
                  chat.addClientSystemMessage(message.text());
               }
            }
         });
      }
   }

   public static void forwardLive(BotBridgeConnection bridge, Packet<?> packet) {
      bridge.client.execute(() -> forward(bridge, packet));
   }

   private static void forward(BotBridgeConnection bridge, Packet<?> packet) {
      forward(bridge, packet, false);
   }

   private static void forward(BotBridgeConnection bridge, Packet<?> receivedPacket, boolean replay) {
      if (!(receivedPacket instanceof ClientboundBundlePacket bundle)) {
         Packet<?> copiedPacket = copyInventoryPacket(receivedPacket);
         Minecraft.getInstance().execute(() -> {
            Packet<?> packet = copiedPacket;
            ClientPacketListener listener = bridge.listener;
            if (!bridge.closed && listener != null) {
               if (!replay && DimasikClient.m_9057() != null) {
                  if (bridge.client.auction != null) bridge.client.auction.handleAuctionPacket(copiedPacket);
                  AimbotEvent2 event = new AimbotEvent2(copiedPacket);
                  DimasikClient.m_9057().m_9051().m_9708(event);
                  if (event.m_1581()) {
                     return;
                  }

                  DimasikClient.m_9057().m_9051().m_9708(new PvEvent(copiedPacket));
               }

               if (packet instanceof ClientboundPlayerChatPacket chat) {
                  if (chat.signature() != null) {
                     listener.markMessageAsProcessed(chat.signature(), true);
                  }
               } else if (!(packet instanceof ClientboundDisguisedChatPacket) && !(packet instanceof ClientboundSystemChatPacket chat && !chat.overlay())) {
                  try {
                     bridge.replaying = replay;
                     if (!replay && (packet instanceof ClientboundLoginPacket || packet instanceof ClientboundRespawnPacket)) {
                        bridge.onRespawn();
                     }

                     BotConnection.handlePacket(packet, listener);
                  } catch (RunningOnDifferentThreadException var10) {
                  } catch (Throwable var11) {
                     LOGGER.warn("[BotAttach] клиент не смог обработать {}", packet.getClass().getSimpleName(), var11);
                  } finally {
                     bridge.replaying = false;
                  }
               }
            }
         });
      } else {
         for (Packet<?> child : bundle.subPackets()) {
            forward(bridge, child, replay);
         }
      }
   }

   private static Packet<?> copyInventoryPacket(Packet<?> packet) {
      if (packet instanceof ClientboundContainerSetSlotPacket slot) {
         return new ClientboundContainerSetSlotPacket(slot.getContainerId(), slot.getStateId(), slot.getSlot(), slot.getItem().copy());
      } else if (!(packet instanceof ClientboundContainerSetContentPacket content)) {
         if (packet instanceof ClientboundSetPlayerInventoryPacket inventory) {
            return new ClientboundSetPlayerInventoryPacket(inventory.slot(), inventory.contents().copy());
         } else if (packet instanceof ClientboundSetCursorItemPacket cursor) {
            return new ClientboundSetCursorItemPacket(cursor.contents().copy());
         } else {
            return (Packet<?>)(packet instanceof ClientboundSetEquipmentPacket equipment
               ? new ClientboundSetEquipmentPacket(
                  equipment.getEntity(), equipment.getSlots().stream().map(pair -> Pair.of(pair.getFirst(), pair.getSecond().copy())).toList()
               )
               : packet);
         }
      } else {
         NonNullList<ItemStack> items = NonNullList.create();

         for (ItemStack stack : content.items()) {
            items.add(stack.copy());
         }

         return new ClientboundContainerSetContentPacket(content.containerId(), content.stateId(), items, content.carriedItem().copy());
      }
   }

   private static List<Packet<?>> buildReplay(BotClient client) {
      BotPlayHandler handler = client.getPlayHandler();
      BotWorld world = client.getWorld();
      BotPlayer player = client.getPlayer();
      ClientboundLoginPacket login = handler.lastLogin;
      CommonPlayerSpawnInfo spawn = handler.lastSpawnInfo != null ? handler.lastSpawnInfo : login.commonPlayerSpawnInfo();
      List<Packet<?>> out = new ArrayList<>();
      out.add(
         new ClientboundLoginPacket(
            player.getId(),
            login.hardcore(),
            login.levels(),
            login.maxPlayers(),
            login.chunkRadius(),
            login.simulationDistance(),
            login.reducedDebugInfo(),
            login.showDeathScreen(),
            login.doLimitedCrafting(),
            spawn,
            login.onlineMode(),
            login.enforcesSecureChat()
         )
      );

      for (Packet<?> packet : handler.replayLog.snapshot()) {
         if (!(packet instanceof ClientboundSetObjectivePacket)
            && !(packet instanceof ClientboundSetScorePacket)
            && !(packet instanceof ClientboundResetScorePacket)
            && !(packet instanceof ClientboundSetDisplayObjectivePacket)
            && !(packet instanceof ClientboundSetPlayerTeamPacket)) {
            out.add(packet);
         }
      }

      Scoreboard scoreboard = handler.getScoreboard();

      for (PlayerTeam team : scoreboard.getPlayerTeams()) {
         out.add(ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, true));
      }

      for (Objective objective : scoreboard.getObjectives()) {
         out.add(new ClientboundSetObjectivePacket(objective, 0));

         for (PlayerScoreEntry score : scoreboard.listPlayerScores(objective)) {
            out.add(
               new ClientboundSetScorePacket(
                  score.owner(), objective.getName(), score.value(), Optional.ofNullable(score.display()), Optional.ofNullable(score.numberFormatOverride())
               )
            );
         }
      }

      for (DisplaySlot slot : DisplaySlot.values()) {
         Objective objective = scoreboard.getDisplayObjective(slot);
         if (objective != null) {
            out.add(new ClientboundSetDisplayObjectivePacket(slot, objective));
         }
      }

      out.add(new ClientboundSetChunkCacheCenterPacket(player.chunkPosition().x(), player.chunkPosition().z()));

      for (LevelChunk chunk : world.getChunkSource().getLoadedChunks()) {
         try {
            out.add(new ClientboundLevelChunkWithLightPacket(chunk, world.getChunkSource().getLightEngine(), null, null));
         } catch (Throwable var20) {
            LOGGER.debug("Bot {} skipped chunk {} during attach", client.getName(), chunk.getPos(), var20);
         }
      }

      for (Entity entity : world.entitiesForRendering()) {
         if (entity != player && !entity.isRemoved()) {
            try {
               int data = 0;
               BlockPos pos = entity.blockPosition();
               if (entity instanceof HangingEntity hanging) {
                  data = hanging.getDirection().get3DDataValue();
                  pos = hanging.getPos();
               } else if (entity instanceof FallingBlockEntity falling) {
                  data = Block.getId(falling.getBlockState());
               }

               out.add(new ClientboundAddEntityPacket(entity, data, pos));
               List<DataValue<?>> values = entity.getEntityData().getNonDefaultValues();
               if (values != null && !values.isEmpty()) {
                  out.add(new ClientboundSetEntityDataPacket(entity.getId(), values));
               }

               if (entity instanceof LivingEntity living) {
                  List<Pair<EquipmentSlot, ItemStack>> equipment = new ArrayList<>();

                  for (EquipmentSlot slotx : EquipmentSlot.values()) {
                     ItemStack stack = living.getItemBySlot(slotx);
                     if (!stack.isEmpty()) {
                        equipment.add(Pair.of(slotx, stack.copy()));
                     }
                  }

                  if (!equipment.isEmpty()) {
                     out.add(new ClientboundSetEquipmentPacket(entity.getId(), equipment));
                  }
               }
            } catch (Throwable var21) {
               LOGGER.debug("Bot {} skipped entity {} during attach", client.getName(), entity, var21);
            }
         }
      }

      List<DataValue<?>> self = player.getEntityData().getNonDefaultValues();
      if (self != null && !self.isEmpty()) {
         out.add(new ClientboundSetEntityDataPacket(player.getId(), self));
      }

      NonNullList<ItemStack> inventory = NonNullList.create();

      for (Slot slotxx : player.inventoryMenu.slots) {
         inventory.add(slotxx.getItem().copy());
      }

      out.add(new ClientboundContainerSetContentPacket(0, player.inventoryMenu.getStateId(), inventory, player.inventoryMenu.getCarried().copy()));
      out.add(new ClientboundSetHeldSlotPacket(player.getInventory().getSelectedSlot()));
      out.add(new ClientboundPlayerPositionPacket(-1337, PositionMoveRotation.of(player), Set.of()));
      out.add(new ClientboundGameEventPacket(ClientboundGameEventPacket.LEVEL_CHUNKS_LOAD_START, 0.0F));
      return out;
   }

   /** Explicit return must also cancel a pending automatic return to the bot. */
   public static void leaveManually() {
      if (active != null) {
         mainTransitionReturn = null;
         pendingReattach = null;
         leave();
      } else {
         cancelReattach();
      }
   }

   public static void leave() {
      LOGGER.info("[BotAttach] выход из бота");
      Minecraft mc = Minecraft.getInstance();
      if (active != null) {
         leavingDirect = true;

         try {
            if (mc.level != null) {
               mc.level.disconnect(Component.literal("Возврат из бота"));
            }

            mc.disconnect(new GenericMessageScreen(Component.literal("Возврат из бота...")), parked != null);
         } finally {
            leavingDirect = false;
         }

         returnToPrevious();
      }
   }

   private static void scheduleReturn() {
      CompletableFuture.runAsync(
         () -> Minecraft.getInstance().execute(BotAttach::returnToPrevious), CompletableFuture.delayedExecutor(300L, TimeUnit.MILLISECONDS)
      );
   }

   private static void returnToPrevious() {
      LOGGER.info(
         "[BotAttach] returnToPrevious: мир={} сервер={}", returnWorldId, returnServer != null ? returnServer.ip : null, new Throwable("кто вызвал возврат")
      );
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null && active == null) {
         switchAutoBuyOwner(null);
         if (!restoreParkedSession()) {
            String worldId = returnWorldId;
            ServerData server = returnServer;
            returnWorldId = null;
            returnServer = null;
            if (worldId != null) {
               mc.createWorldOpenFlows().openWorld(worldId, () -> mc.gui.setScreen(new TitleScreen()));
            } else if (server != null) {
               ConnectScreen.startConnecting(new JoinMultiplayerScreen(new TitleScreen()), mc, ServerAddress.parseString(server.ip), server, false, null);
            } else {
               mc.gui.setScreen(new TitleScreen());
            }
         }
      }
   }

   static void onServerReconfigure(BotBridgeConnection bridge) {
      LOGGER.info("[BotAttach] сервер начал переконфигурацию для {} — жду нового входа бота", bridge.client.getName());
      bridge.closed = true;
      if (bridge.bot.bridge == bridge) {
         bridge.bot.bridge = null;
      }

      if (active == bridge) {
         active = null;
      }

      pendingReattach = bridge.client;
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.getConnection() != null && mc.getConnection().getConnection() == bridge) {
            mc.clearClientLevel(new GenericMessageScreen(Component.literal("Переход между серверами... (" + bridge.client.getName() + ")")));
         }
      });
   }

   public static void onBotLogin(BotClient client) {
      LOGGER.info("[BotAttach] бот {} вошёл в мир (ждём переподключения клиента: {})", client.getName(), pendingReattach == client);
      if (pendingReattach == client) {
         Minecraft.getInstance().execute(() -> {
            if (pendingReattach == client) {
               attach(client);
            }
         });
      }
   }

   static void onBotConnectionLost(BotConnection connection) {
      LOGGER.info(
         "[BotAttach] соединение бота потеряно: {}", connection.disconnectionInfo != null ? connection.disconnectionInfo.reason().getString() : "без причины"
      );
      BotClient pending = pendingReattach;
      if (pending != null && pending.getConnection() == connection) {
         pendingReattach = null;
         Minecraft mc = Minecraft.getInstance();
         mc.execute(() -> {
            if (mc.level == null && active == null) {
               returnToPrevious();
            }
         });
      }
   }

   public static boolean isWaitingForReattach() {
      return pendingReattach != null || mainTransitionReturn != null;
   }

   public static void cancelReattach() {
      mainTransitionReturn = null;
      if (pendingReattach != null) {
         pendingReattach = null;
         returnToPrevious();
      }
   }

   static void onBridgeClosed(BotBridgeConnection bridge) {
      LOGGER.info("[BotAttach] onBridgeClosed {} (уже закрыт={}, switching={})", bridge.client.getName(), bridge.closed, switching);
      if (!bridge.closed) {
         synchronized (bridge.client.getRenderStateLock()) {
            bridge.client.movementSyncPending = true;
         }

         bridge.closed = true;
         if (!switching) {
         }

         if (bridge.bot.bridge == bridge) {
            bridge.bot.bridge = null;
         }

         if (active == bridge) {
            active = null;
         }

         LocalPlayer local = Minecraft.getInstance().player;
         if (local != null) {
            List<ItemStack> inventory = new ArrayList<>();

            for (int slot = 0; slot < local.getInventory().getContainerSize(); slot++) {
               inventory.add(local.getInventory().getItem(slot).copy());
            }

            int selectedSlot = local.getInventory().getSelectedSlot();
            double x = local.getX();
            double y = local.getY();
            double z = local.getZ();
            float yaw = local.getYRot();
            float pitch = local.getXRot();
            boolean onGround = local.onGround();
            boolean sprinting = local.isSprinting();
            boolean shifted = local.isShiftKeyDown();
            boolean horizontalCollision = local.horizontalCollision;
            Vec3 movement = local.getDeltaMovement();
            Input input = local.input.keyPresses;
            bridge.client.execute(() -> {
               try {
                  BotPlayer botPlayer = bridge.client.getPlayer();
                  if (botPlayer != null) {
                     for (int slot = 0; slot < inventory.size(); slot++) {
                        botPlayer.getInventory().setItem(slot, inventory.get(slot));
                     }

                     botPlayer.getInventory().setSelectedSlot(selectedSlot);
                     botPlayer.syncPosition(x, y, z, yaw, pitch);
                     botPlayer.setDeltaMovement(movement);
                     botPlayer.setOnGround(onGround);
                     botPlayer.setSprinting(sprinting);
                     botPlayer.setShiftKeyDown(shifted);
                     botPlayer.horizontalCollision = horizontalCollision;
                     botPlayer.lastOnGround = onGround;
                     botPlayer.lastHorizontalCollision = horizontalCollision;
                     botPlayer.lastSprinting = sprinting;
                     botPlayer.lastSneaking = shifted;
                     botPlayer.lastPlayerInput = input;
                     botPlayer.lastJumpPressed = input.jump();
                     botPlayer.loadedSent = !bridge.awaitingLoaded;
                     botPlayer.ticksSinceLastPositionPacketSent = 20;
                     botPlayer.containerMenu = botPlayer.inventoryMenu;
                     BotPlayHandler handler = bridge.client.getPlayHandler();
                     if (handler != null) {
                        handler.currentScreenSyncId = -1;
                        handler.gameMode.lastSelectedSlot = selectedSlot;
                     }
                  }
               } finally {
                  bridge.client.movementSyncPending = false;
               }
            });
         } else {
            bridge.client.movementSyncPending = false;
         }

         if (!switching && !leavingDirect) {
            scheduleReturn();
         }
      }
   }

   public static void onBotDisconnected(BotBridgeConnection bridge, DisconnectionDetails details) {
      bridge.remoteClosed(details);
      if (bridge.bot.bridge == bridge) {
         bridge.bot.bridge = null;
      }

      if (active == bridge) {
         active = null;
      }

      Minecraft mc = Minecraft.getInstance();
      LOGGER.info("Bot {} disconnected while attached: {}", bridge.client.getName(), details.reason().getString());
      mc.execute(() -> {
         if (mc.getConnection() != null && mc.getConnection().getConnection() == bridge) {
            mc.disconnect(new GenericMessageScreen(Component.literal("Бот отключён, возврат...")), parked != null);
         }

         returnToPrevious();
      });
   }

   private record MainTransitionReturn(BotClient bot, ClientPacketListener listener, ClientLevel level, long deadline) {
   }

   public record ModuleState(boolean enabled, Map<String, String> settings) {
   }

   private record ParkedSession(
      ClientPacketListener listener,
      Connection connection,
      ClientLevel level,
      LocalPlayer player,
      MultiPlayerGameMode gameMode,
      ConcurrentLinkedQueue<Packet<?>> buffer,
      AtomicBoolean resuming,
      ClientInput originalInput,
      AtomicReference<Screen> screen
   ) {
   }
}
