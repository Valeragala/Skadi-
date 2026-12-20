package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.event.BotPacketEvent;
import com.mojang.logging.LogUtils;
import java.net.URI;
import java.util.ArrayList;
import java.util.Map;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientCommonPacketListener;
import net.minecraft.network.protocol.common.ClientboundClearDialogPacket;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundCustomReportDetailsPacket;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ClientboundServerLinksPacket;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.network.protocol.common.ClientboundStoreCookiePacket;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket.Action;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerLinks;
import net.minecraft.server.ServerLinks.Entry;
import net.minecraft.server.ServerLinks.UntrustedEntry;
import net.minecraft.util.Util;
import org.slf4j.Logger;

public abstract class BotCommonHandler implements ClientCommonPacketListener {
   public static final Logger LOGGER = LogUtils.getLogger();
   protected final BotClient client;
   protected final BotConnection connection;
   protected final Map<Identifier, byte[]> serverCookies;
   protected String brand;
   protected Map<String, String> customReportDetails;
   protected ServerLinks serverLinks;

   protected BotCommonHandler(BotClient var1, BotConnection var2, BotConnectionState var3) {
      this.client = var1;
      this.connection = var2;
      this.brand = var3.brand();
      this.serverCookies = var3.serverCookies();
      this.customReportDetails = var3.customReportDetails();
      this.serverLinks = var3.serverLinks();
   }

   public boolean isConnectionOpen() {
      return this.connection.isOpen();
   }

   final void firePacketEvent(Packet<?> var1) {
      if (this.client.auction != null && this.connection.bridge == null) {
         this.client.execute(() -> {
            if (this.client.auction != null && this.connection.bridge == null) this.client.auction.handleAuctionPacket(var1);
         });
      }
      this.client.getEventBus().call(new BotPacketEvent(this.client, var1));
   }

   @Override
   public PacketFlow flow() {
      return PacketFlow.CLIENTBOUND;
   }

   @Override
   public boolean isAcceptingMessages() {
      return this.connection.isOpen();
   }

   @Override
   public void onPacketError(Packet packet, Exception exception) {
      LOGGER.error(
         "Bot {} failed to handle packet {}, disconnecting", this.client.getName(), packet == null ? "null" : packet.getClass().getSimpleName(), exception
      );
      this.connection.disconnect(Component.translatable("disconnect.packetError"));
   }

   @Override
   public void handleKeepAlive(ClientboundKeepAlivePacket packet) {
      this.send(new ServerboundKeepAlivePacket(packet.getId()));
   }

   @Override
   public void handlePing(ClientboundPingPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.send(new ServerboundPongPacket(packet.getId()));
   }

   @Override
   public void handleCustomPayload(ClientboundCustomPayloadPacket packet) {
      CustomPacketPayload custompayload = packet.payload();
      if (!(custompayload instanceof DiscardedPayload)) {
         PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
         if (custompayload instanceof BrandPayload brandcustompayload) {
            this.brand = brandcustompayload.brand();
         } else {
            this.onCustomPayload(custompayload);
         }
      }
   }

   protected void onCustomPayload(CustomPacketPayload var1) {
      LOGGER.debug("Bot {} ignored custom payload {}", this.client.getName(), var1.type().id());
   }

   @Override
   public void handleDisconnect(ClientboundDisconnectPacket packet) {
      this.connection.disconnect(packet.reason());
   }

   @Override
   public void handleResourcePackPush(ClientboundResourcePackPushPacket packet) {
      this.connection.send(new ServerboundResourcePackPacket(packet.id(), Action.ACCEPTED));
      this.connection.send(new ServerboundResourcePackPacket(packet.id(), Action.DOWNLOADED));
      this.connection.send(new ServerboundResourcePackPacket(packet.id(), Action.SUCCESSFULLY_LOADED));
   }

   @Override
   public void handleResourcePackPop(ClientboundResourcePackPopPacket packet) {
   }

   @Override
   public void handleUpdateTags(ClientboundUpdateTagsPacket packet) {
   }

   @Override
   public void handleRequestCookie(ClientboundCookieRequestPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.connection.send(new ServerboundCookieResponsePacket(packet.key(), this.serverCookies.get(packet.key())));
   }

   @Override
   public void handleStoreCookie(ClientboundStoreCookiePacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.serverCookies.put(packet.key(), packet.payload());
   }

   @Override
   public void handleCustomReportDetails(ClientboundCustomReportDetailsPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.customReportDetails = packet.details();
   }

   @Override
   public void handleServerLinks(ClientboundServerLinksPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      ArrayList<Entry> arraylist = new ArrayList<>(packet.links().size());

      for (UntrustedEntry stringifiedentry : packet.links()) {
         try {
            URI uri = Util.parseAndValidateUntrustedUri(stringifiedentry.link());
            arraylist.add(new Entry(stringifiedentry.type(), uri));
         } catch (Exception var6) {
            LOGGER.warn("Bot {} received invalid server link {}: {}", this.client.getName(), stringifiedentry.type(), stringifiedentry.link());
         }
      }

      this.serverLinks = new ServerLinks(arraylist);
   }

   @Override
   public void handleTransfer(ClientboundTransferPacket packet) {
      this.connection.disconnect(Component.literal("Bot transfer not supported"));
   }

   @Override
   public void handleClearDialog(ClientboundClearDialogPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
   }

   @Override
   public void handleShowDialog(ClientboundShowDialogPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      LOGGER.debug("Bot {} ignored server dialog {}", this.client.getName(), packet.dialog());
   }

   @Override
   public void onDisconnect(DisconnectionDetails info) {
      this.client.onConnectionTerminated(info);
   }

   public void send(Packet<?> var1) {
      this.sendPacket(var1);
   }

   public void sendPacket(Packet<?> var1) {
      if (this.connection.getPacketListener() == this) {
         this.connection.sendFromHandler(var1, this);
      }
   }

   public String getBrand() {
      return this.brand == null ? "" : this.brand;
   }

   public BotConnection getConnection() {
      return this.connection;
   }
}
