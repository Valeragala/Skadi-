package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.world.BotPlayer;
import com.mojang.logging.LogUtils;
import io.netty.channel.ChannelFutureListener;
import java.net.SocketAddress;
import java.util.function.Consumer;
import javax.crypto.Cipher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import org.slf4j.Logger;

public final class BotBridgeConnection extends Connection {
   public static final int SYNTHETIC_TELEPORT_ID = -1337;
   private static final Logger LOGGER = LogUtils.getLogger();
   public final BotClient client;
   public final BotConnection bot;
   public volatile ClientPacketListener listener;
   public volatile boolean closed;
   boolean replaying;
   boolean awaitingLoaded;
   private boolean serverSprinting;
   private volatile DisconnectionDetails details;
   private boolean disconnectHandled;

   public BotBridgeConnection(BotClient client, BotConnection bot) {
      super(PacketFlow.CLIENTBOUND);
      this.client = client;
      this.bot = bot;
      BotPlayer player = client.getPlayer();
      this.serverSprinting = player != null && player.lastSprinting;
   }

   @Override
   public void send(Packet<?> packet) {
      this.send(packet, null, true);
   }

   @Override
   public void send(Packet<?> packet, ChannelFutureListener listener) {
      this.send(packet, listener, true);
   }

   @Override
   public void send(Packet<?> packet, ChannelFutureListener listener, boolean flush) {
      if (!this.closed && !this.replaying) {
         if (packet instanceof ServerboundPlayerLoadedPacket) {
            if (!this.awaitingLoaded) {
               return;
            }

            this.awaitingLoaded = false;
         }

         LocalPlayer player = Minecraft.getInstance().player;
         int targetId = packet instanceof ServerboundInteractPacket interact
            ? interact.entityId()
            : (packet instanceof ServerboundAttackPacket attack ? attack.entityId() : Integer.MIN_VALUE);
         if (player == null || targetId != player.getId()) {
            if (!(packet instanceof ServerboundAcceptTeleportationPacket accept && accept.getId() == -1337)) {
               if (packet instanceof ServerboundContainerClosePacket close) {
                  int containerId = close.getContainerId();
                  this.client.execute(() -> {
                     BotPlayHandler handler = this.client.getPlayHandler();
                     BotPlayer botPlayer = this.client.getPlayer();
                     if (handler != null && botPlayer != null && handler.getCurrentScreenSyncId() == containerId) {
                        botPlayer.closeScreen();
                     }
                  });
               }
               if (packet instanceof ServerboundSetCarriedItemPacket selected) {
                  int slot = selected.getSlot();
                  this.client.execute(() -> {
                     BotPlayer botPlayer = this.client.getPlayer();
                     BotPlayHandler handler = this.client.getPlayHandler();
                     if (botPlayer != null && slot >= 0 && slot < 9) {
                        botPlayer.getInventory().setSelectedSlot(slot);
                        if (handler != null) {
                           handler.gameMode.lastSelectedSlot = slot;
                        }
                     }
                  });
               }

               if (packet instanceof ServerboundPlayerCommandPacket command) {
                  Action action = command.getAction();
                  if (action == Action.START_SPRINTING || action == Action.STOP_SPRINTING) {
                     boolean sprinting = action == Action.START_SPRINTING;
                     if (this.serverSprinting == sprinting) {
                        return;
                     }

                     this.serverSprinting = sprinting;
                  }
               }

               this.bot.sendFromBridge(packet, this);
            }
         }
      }
   }

   void onRespawn() {
      this.awaitingLoaded = true;
      this.serverSprinting = false;
   }

   @Override
   public boolean isConnected() {
      return !this.closed && this.bot.isOpen();
   }

   @Override
   public boolean isConnecting() {
      return false;
   }

   @Override
   public boolean isMemoryConnection() {
      return false;
   }

   @Override
   public void tick() {
      ClientPacketListener l = this.listener;
      if (l != null && !this.closed) {
         l.tick();
      }
   }

   @Override
   public SocketAddress getRemoteAddress() {
      return this.bot.address;
   }

   @Override
   public String getLoggableAddress(boolean logIps) {
      return "bot:" + this.client.getName();
   }

   @Override
   public void disconnect(Component reason) {
      this.disconnect(new DisconnectionDetails(reason));
   }

   @Override
   public void disconnect(DisconnectionDetails details) {
      LOGGER.info("[BotAttach] bridge.disconnect для {}: {}", this.client.getName(), details.reason().getString(), new Throwable("кто вызвал disconnect"));
      if (this.details == null) {
         this.details = details;
      }

      BotAttach.onBridgeClosed(this);
   }

   public void remoteClosed(DisconnectionDetails details) {
      LOGGER.info("[BotAttach] соединение бота {} закрыто: {}", this.client.getName(), details.reason().getString());
      this.details = details;
      this.closed = true;
   }

   @Override
   public PacketListener getPacketListener() {
      return this.listener;
   }

   @Override
   public DisconnectionDetails getDisconnectionDetails() {
      return this.details;
   }

   @Override
   public void handleDisconnection() {
      LOGGER.info(
         "[BotAttach] handleDisconnection для {} (closed={}, botOpen={})",
         this.client.getName(),
         this.closed,
         this.bot.isOpen(),
         new Throwable("кто вызвал handleDisconnection")
      );
      if (!this.disconnectHandled) {
         this.disconnectHandled = true;
         ClientPacketListener l = this.listener;
         if (l != null) {
            DisconnectionDetails d = this.details != null ? this.details : new DisconnectionDetails(Component.translatable("multiplayer.disconnect.generic"));
            l.onDisconnect(d);
         }
      }
   }

   @Override
   public void flushChannel() {
   }

   @Override
   public void setReadOnly() {
   }

   @Override
   public void runOnceConnected(Consumer<Connection> action) {
      action.accept(this);
   }

   @Override
   public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> protocolInfo, T listener) {
      LOGGER.info("[BotAttach] setupInboundProtocol {} listener={}", protocolInfo.id(), listener.getClass().getName(), new Throwable("кто сменил протокол"));
      if (listener instanceof ClientPacketListener cpl) {
         this.listener = cpl;
      } else {
         this.disconnect(Component.literal("Сервер сменил фазу соединения"));
      }
   }

   @Override
   public void setupOutboundProtocol(ProtocolInfo<?> protocolInfo) {
   }

   @Override
   public void setupCompression(int threshold, boolean validate) {
   }

   @Override
   public void setEncryptionKey(Cipher decrypt, Cipher encrypt) {
   }
}
