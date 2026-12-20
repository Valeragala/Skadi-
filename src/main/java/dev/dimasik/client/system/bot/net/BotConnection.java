package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.system.bot.client.BotPhase;
import dev.dimasik.client.system.bot.via.BotVia;
import dev.dimasik.client.system.bot.world.BotPlayer;
import com.google.common.base.Suppliers;
import com.google.common.collect.Queues;
import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mojang.logging.LogUtils;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelException;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.proxy.ProxyHandler;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.TimeoutException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.UnknownHostException;
import java.nio.channels.ClosedChannelException;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.crypto.Cipher;
import net.minecraft.SharedConstants;
import net.minecraft.client.multiplayer.resolver.ResolvedServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerAddressResolver;
import net.minecraft.client.multiplayer.resolver.ServerRedirectHandler;
import net.minecraft.network.CipherDecoder;
import net.minecraft.network.CipherEncoder;
import net.minecraft.network.CompressionDecoder;
import net.minecraft.network.CompressionEncoder;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.PacketBundlePacker;
import net.minecraft.network.PacketBundleUnpacker;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.SkipPacketDecoderException;
import net.minecraft.network.SkipPacketEncoderException;
import net.minecraft.network.TickablePacketListener;
import net.minecraft.network.UnconfiguredPipelineHandler;
import net.minecraft.network.UnconfiguredPipelineHandler.InboundConfigurationTask;
import net.minecraft.network.UnconfiguredPipelineHandler.OutboundConfigurationTask;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.BundlerInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.handshake.ClientIntent;
import net.minecraft.network.protocol.handshake.ClientIntentionPacket;
import net.minecraft.network.protocol.login.ClientLoginPacketListener;
import net.minecraft.network.protocol.login.LoginProtocols;
import net.minecraft.server.RunningOnDifferentThreadException;
import org.slf4j.Logger;

public final class BotConnection extends SimpleChannelInboundHandler<Packet<?>> {
   public static final Logger LOGGER = LogUtils.getLogger();
   public static final int READ_TIMEOUT_SECONDS = 30;
   public static final Supplier<NioEventLoopGroup> IO_GROUP = Suppliers.memoize(
      () -> new NioEventLoopGroup(0, new ThreadFactoryBuilder().setNameFormat("Bot Netty IO #%d").setDaemon(true).build())
   );
   public final Queue<Consumer<BotConnection>> queuedTasks = Queues.newConcurrentLinkedQueue();
   public Channel channel;
   public SocketAddress address;
   public volatile PacketListener prePlayStateListener;
   public volatile PacketListener packetListener;
   public DisconnectionDetails disconnectionInfo;
   public volatile DisconnectionDetails pendingDisconnectionInfo;
   public boolean encrypted;
   public boolean disconnected;
   public boolean errored;
   public int viaProtocolVersion = -1;
   public volatile BotBridgeConnection bridge;

   protected void channelRead0(ChannelHandlerContext var1, Packet<?> var2) {
      if (this.channel != null && this.channel.isOpen()) {
         PacketListener packetlistener = this.packetListener;
         if (packetlistener == null) {
            throw new IllegalStateException("Received a packet before the packet listener was initialized");
         }

         if (packetlistener.shouldHandleMessage(var2)) {
            if (packetlistener instanceof BotPlayHandler playHandler && var2 instanceof ClientboundStartConfigurationPacket) {
               playHandler.client.setPhase(BotPhase.CONFIGURATION);
            }

            if (packetlistener instanceof BotCommonHandler botcommonhandler) {
               botcommonhandler.firePacketEvent(var2);
            }

            if (var2 instanceof ClientboundDisconnectPacket kick) {
               LOGGER.info("[BotAttach] сервер кикнул бота (bridge={}): {}", this.bridge != null, kick.reason().getString());
            }

            if (var2 instanceof ClientboundStartConfigurationPacket) {
               LOGGER.info("[BotAttach] сервер прислал StartConfiguration (bridge={})", this.bridge != null);
            }

            if (packetlistener instanceof BotPlayHandler playHandler) {
               playHandler.replayLog.record(var2);
               BotBridgeConnection activeBridge = this.bridge;
               if (activeBridge != null && !activeBridge.closed) {
                  if (var2 instanceof ClientboundStartConfigurationPacket) {
                     BotAttach.onServerReconfigure(activeBridge);
                  } else {
                     BotAttach.forwardLive(activeBridge, var2);
                  }
               }
            }

            if (packetlistener instanceof BotPlayHandler playHandlerx
               && !(var2 instanceof ClientboundStartConfigurationPacket)
               && !(var2 instanceof ClientboundDisconnectPacket)) {
               playHandlerx.client.execute(() -> {
                  if (this.packetListener == playHandlerx) {
                     try {
                        handlePacket(var2, playHandlerx);
                     } catch (RunningOnDifferentThreadException var4x) {
                     } catch (RuntimeException var5x) {
                        LOGGER.error("[BotAttach] бот не смог обработать {} — пропускаю", var2.getClass().getSimpleName(), var5x);
                     }
                  }
               });
               return;
            }

            try {
               handlePacket(var2, packetlistener);
            } catch (RunningOnDifferentThreadException var6) {
            } catch (RejectedExecutionException var7) {
               this.disconnect(Component.translatable("multiplayer.disconnect.server_shutdown"));
            } catch (ClassCastException var8) {
               LOGGER.error("Received {} that couldn't be processed", var2.getClass(), var8);
               this.disconnect(Component.translatable("multiplayer.disconnect.invalid_packet"));
            } catch (RuntimeException var9) {
               LOGGER.error("[BotAttach] бот не смог обработать {} — пропускаю", var2.getClass().getSimpleName(), var9);
            }
         }
      }
   }

   public static BotConnection connect(String var0, int var1, String var2) throws UnknownHostException {
      return connect(var0, var1, var2, -1);
   }

   public static BotConnection connect(String var0, int var1, String var2, int var3) throws UnknownHostException {
      BotConnection botconnection = new BotConnection();
      if (BotVia.isTranslationNeeded(var3)) {
         if (BotVia.ensureInitialized()) {
            botconnection.viaProtocolVersion = var3;
         } else {
            LOGGER.warn("ViaVersion unavailable, connecting to {}:{} with native protocol", var0, var1);
         }
      }

      ServerAddress serverAddress = ServerAddress.parseString(var0);
      String host = serverAddress.getHost();
      int port = var1 > 0 && var1 <= 65535 ? var1 : serverAddress.getPort();
      if (port <= 0) {
         port = 25565;
      }

      BotProxy botproxy = null;
      if (var2 != null && !var2.isBlank()) {
         try {
            botproxy = BotProxy.parse(var2);
         } catch (Exception var13) {
            LOGGER.warn("Failed to parse proxy: {}", var2, var13);
         }
      }

      if (botproxy == null) {
         InetSocketAddress inetsocketaddress = resolve(host, port);
         botconnection.bootstrap(null).connect(inetsocketaddress.getAddress(), inetsocketaddress.getPort()).syncUninterruptibly();
      } else {
         ProxyHandler proxyhandler = botproxy.createHandler();

         InetSocketAddress targetAddress;
         try {
            targetAddress = resolve(host, port);
         } catch (Exception var12) {
            targetAddress = InetSocketAddress.createUnresolved(host, port);
         }

         botconnection.bootstrap(proxyhandler).connect(targetAddress).syncUninterruptibly();
         proxyhandler.connectFuture().syncUninterruptibly();
      }

      return botconnection;
   }

   public static InetSocketAddress resolve(String var0, int var1) throws UnknownHostException {
      ServerAddress serveraddress = new ServerAddress(var0, var1 <= 0 ? 25565 : var1);
      Optional<ServerAddress> redirect = ServerRedirectHandler.createDnsSrvRedirectHandler().lookupRedirect(serveraddress);
      if (redirect.isPresent()) {
         Optional<ResolvedServerAddress> resolved = ServerAddressResolver.SYSTEM.resolve(redirect.get());
         if (resolved.isPresent()) {
            return resolved.get().asInetSocketAddress();
         }
      }

      return ServerAddressResolver.SYSTEM
         .resolve(serveraddress)
         .map(ResolvedServerAddress::asInetSocketAddress)
         .orElseThrow(() -> new UnknownHostException(var0));
   }

   public Bootstrap bootstrap(ProxyHandler var1) {
      return new Bootstrap().group(IO_GROUP.get()).channel(NioSocketChannel.class).handler(new BotConnection.ConnectionChannelInitializer(this, var1));
   }

   public void addFlowControlHandler(ChannelPipeline var1) {
      var1.addLast("packet_handler", this);
   }

   public void startLogin(String var1, int var2, ClientLoginPacketListener var3) {
      this.prePlayStateListener = var3;
      this.submit(var3xx -> {
         var3xx.setupInboundProtocol(LoginProtocols.CLIENTBOUND, var3);
         var3xx.sendImmediately(new ClientIntentionPacket(SharedConstants.getCurrentVersion().protocolVersion(), var1, var2, ClientIntent.LOGIN), null, true);
         var3xx.setupOutboundProtocol(LoginProtocols.SERVERBOUND);
      });
   }

   @Override
   public void channelActive(ChannelHandlerContext var1) throws Exception {
      super.channelActive(var1);
      this.channel = var1.channel();
      this.address = this.channel.remoteAddress();
      DisconnectionDetails disconnectioninfo = this.pendingDisconnectionInfo;
      if (disconnectioninfo != null) {
         this.disconnect(disconnectioninfo);
      }
   }

   @Override
   public void channelInactive(ChannelHandlerContext var1) {
      this.disconnect(Component.translatable("disconnect.endOfStream"));
   }

   @Override
   public void exceptionCaught(ChannelHandlerContext var1, Throwable var2) {
      LOGGER.error("[BotAttach] исключение в канале бота (bridge={}, via={})", this.bridge != null, this.viaProtocolVersion, var2);
      if (!(var2 instanceof SkipPacketEncoderException) && !(var2 instanceof SkipPacketDecoderException)) {
         boolean flag = !this.errored;
         this.errored = true;
         if (this.channel != null && this.channel.isOpen()) {
            if (var2 instanceof TimeoutException) {
               LOGGER.debug("Timeout", var2);
               this.disconnect(Component.translatable("disconnect.timeout"));
            } else {
               MutableComponent mutabletext = Component.translatable("disconnect.genericReason", "Internal Exception: " + var2);
               PacketListener packetlistener = this.packetListener;
               DisconnectionDetails disconnectioninfo = packetlistener != null
                  ? packetlistener.createDisconnectionInfo(mutabletext, var2)
                  : new DisconnectionDetails(mutabletext);
               if (flag) {
                  LOGGER.debug("Failed to send packet", var2);
                  this.disconnect(disconnectioninfo);
                  this.tryDisableAutoRead();
               } else {
                  LOGGER.debug("Double fault", var2);
                  this.disconnect(disconnectioninfo);
               }
            }
         }
      } else {
         LOGGER.debug("Skipping packet due to errors", var2.getCause());
      }
   }

   public static <T extends PacketListener> void handlePacket(Packet<T> var0, PacketListener var1) {
      var0.handle((T)var1);
   }

   public <T extends PacketListener> void setupInboundProtocol(ProtocolInfo<T> protocolInfo, T listener) {
      Objects.requireNonNull(listener, "packetListener");
      if (protocolInfo.flow() != PacketFlow.CLIENTBOUND) {
         throw new IllegalStateException("Invalid inbound protocol: " + protocolInfo.id());
      } else if (protocolInfo.id() != listener.protocol()) {
         throw new IllegalStateException("Listener protocol (" + listener.protocol() + ") does not match requested one " + protocolInfo);
      } else {
         this.packetListener = listener;
         this.prePlayStateListener = null;
         InboundConfigurationTask decodertransitioner = UnconfiguredPipelineHandler.setupInboundProtocol(protocolInfo);
         BundlerInfo packetbundlehandler = protocolInfo.bundlerInfo();
         if (packetbundlehandler != null) {
            PacketBundlePacker packetbundler = new PacketBundlePacker(packetbundlehandler);
            decodertransitioner = decodertransitioner.andThen(var1x -> var1x.pipeline().addAfter("decoder", "bundler", packetbundler));
         }

         syncUninterruptibly(this.channel.writeAndFlush(decodertransitioner));
      }
   }

   public void setupOutboundProtocol(ProtocolInfo<?> protocolInfo) {
      if (protocolInfo.flow() != PacketFlow.SERVERBOUND) {
         throw new IllegalStateException("Invalid outbound protocol: " + protocolInfo.id());
      } else {
         OutboundConfigurationTask encodertransitioner = UnconfiguredPipelineHandler.setupOutboundProtocol(protocolInfo);
         BundlerInfo packetbundlehandler = protocolInfo.bundlerInfo();
         if (packetbundlehandler != null) {
            PacketBundleUnpacker packetunbundler = new PacketBundleUnpacker(packetbundlehandler);
            encodertransitioner = encodertransitioner.andThen(var1x -> var1x.pipeline().addAfter("encoder", "unbundler", packetunbundler));
         }

         syncUninterruptibly(this.channel.writeAndFlush(encodertransitioner));
      }
   }

   public <T extends PacketListener> void transitionInbound(ProtocolInfo<T> protocolInfo, T listener) {
      this.setupInboundProtocol(protocolInfo, listener);
   }

   public void transitionOutbound(ProtocolInfo<?> protocolInfo) {
      this.setupOutboundProtocol(protocolInfo);
   }

   public static void syncUninterruptibly(ChannelFuture var0) {
      try {
         var0.syncUninterruptibly();
      } catch (Exception var2) {
         if (!(var2 instanceof ClosedChannelException)) {
            throw var2;
         }

         LOGGER.info("Connection closed during protocol change");
      }
   }

   public void send(Packet<?> var1) {
      this.send(var1, null);
   }

   public void send(Packet<?> var1, ChannelFutureListener var2) {
      this.send(var1, var2, true);
   }

   public void send(Packet<?> var1, ChannelFutureListener var2, boolean var3) {
      BotBridgeConnection activeBridge = this.bridge;
      if (activeBridge == null || activeBridge.closed) {
         if (this.isOpen()) {
            this.handleQueuedTasks();
            this.sendImmediately(var1, var2, var3);
         } else {
            this.queuedTasks.add(var3xx -> var3xx.sendImmediately(var1, var2, var3));
         }
      }
   }

   public void sendFromBridge(Packet<?> packet) {
      if (this.isOpen()) {
         this.handleQueuedTasks();
         this.sendImmediately(packet, null, true);
      }
   }

   public void sendFromBridge(Packet<?> packet, BotBridgeConnection source) {
      PacketListener expectedListener = this.packetListener;
      if (this.bridge == source && !source.closed && expectedListener instanceof BotPlayHandler && this.isOpen()) {
         this.sendImmediately(packet, null, true, expectedListener);
      }
   }

   public void submit(Consumer<BotConnection> var1) {
      if (this.isOpen()) {
         this.handleQueuedTasks();
         var1.accept(this);
      } else {
         this.queuedTasks.add(var1);
      }
   }

   public void sendImmediately(Packet<?> var1, ChannelFutureListener var2, boolean var3) {
      this.sendImmediately(var1, var2, var3, this.packetListener);
   }

   public void sendFromHandler(Packet<?> packet, PacketListener expectedListener) {
      BotBridgeConnection activeBridge = this.bridge;
      if (activeBridge == null || activeBridge.closed) {
         if (this.isOpen() && this.packetListener == expectedListener) {
            this.sendImmediately(packet, null, true, expectedListener);
         }
      }
   }

   private void sendImmediately(Packet<?> packet, ChannelFutureListener listener, boolean flush, PacketListener expectedListener) {
      if (expectedListener instanceof BotPlayHandler play) {
         BotPlayer player = play.client.getPlayer();
         int targetId = packet instanceof ServerboundInteractPacket interact
            ? interact.entityId()
            : (packet instanceof ServerboundAttackPacket attack ? attack.entityId() : Integer.MIN_VALUE);
         if (player != null && targetId == player.getId()) {
            return;
         }
      }

      Runnable writePacket = () -> {
         if (this.packetListener == expectedListener && this.isOpen()) {
            this.sendInternal(packet, listener, flush);
         }
      };
      if (this.channel.eventLoop().inEventLoop()) {
         writePacket.run();
      } else {
         this.channel.eventLoop().execute(writePacket);
      }
   }

   public void sendInternal(Packet<?> var1, ChannelFutureListener var2, boolean var3) {
      ChannelFuture channelfuture = var3 ? this.channel.writeAndFlush(var1) : this.channel.write(var1);
      if (var2 != null) {
         channelfuture.addListener(var2);
      }

      channelfuture.addListener(ChannelFutureListener.FIRE_EXCEPTION_ON_FAILURE);
   }

   public void handleQueuedTasks() {
      if (this.channel != null && this.channel.isOpen()) {
         Consumer<BotConnection> consumer;
         synchronized (this.queuedTasks) {
            while ((consumer = this.queuedTasks.poll()) != null) {
               consumer.accept(this);
            }
         }
      }
   }

   public void tick() {
      this.handleQueuedTasks();
      if (this.packetListener instanceof TickablePacketListener tickablepacketlistener) {
         tickablepacketlistener.tick();
      }

      if (!this.isOpen() && !this.disconnected) {
         this.handleDisconnection();
      }

      if (this.channel != null) {
         this.channel.flush();
      }
   }

   public void disconnect(Component var1) {
      this.disconnect(new DisconnectionDetails(var1));
   }

   public void disconnect(DisconnectionDetails var1) {
      LOGGER.info("[BotAttach] BotConnection.disconnect: {}", var1.reason().getString(), new Throwable("кто закрыл соединение бота"));
      if (this.channel == null) {
         this.pendingDisconnectionInfo = var1;
      }

      if (this.isOpen()) {
         this.channel.close().awaitUninterruptibly();
         this.disconnectionInfo = var1;
      }
   }

   public void setupEncryption(Cipher var1, Cipher var2) {
      this.encrypted = true;
      this.channel.pipeline().addBefore("splitter", "decrypt", new CipherDecoder(var1));
      this.channel.pipeline().addBefore("prepender", "encrypt", new CipherEncoder(var2));
   }

   public boolean isEncrypted() {
      return this.encrypted;
   }

   public void setCompressionThreshold(int var1, boolean var2) {
      if (var1 >= 0) {
         if (this.channel.pipeline().get("decompress") instanceof CompressionDecoder compressiondecoder) {
            compressiondecoder.setThreshold(var1, var2);
         } else {
            this.channel.pipeline().addAfter("splitter", "decompress", new CompressionDecoder(var1, var2));
         }

         if (this.channel.pipeline().get("compress") instanceof CompressionEncoder compressionencoder) {
            compressionencoder.setThreshold(var1);
         } else {
            this.channel.pipeline().addAfter("prepender", "compress", new CompressionEncoder(var1));
         }
      } else {
         if (this.channel.pipeline().get("decompress") instanceof CompressionDecoder) {
            this.channel.pipeline().remove("decompress");
         }

         if (this.channel.pipeline().get("compress") instanceof CompressionEncoder) {
            this.channel.pipeline().remove("compress");
         }
      }
   }

   public void handleDisconnection() {
      if (this.channel != null && !this.channel.isOpen()) {
         if (this.disconnected) {
            LOGGER.warn("handleDisconnection() called twice");
            return;
         }

         this.disconnected = true;
         BotAttach.onBotConnectionLost(this);
         BotBridgeConnection activeBridge = this.bridge;
         if (activeBridge != null) {
            BotAttach.onBotDisconnected(
               activeBridge,
               Objects.requireNonNullElseGet(this.disconnectionInfo, () -> new DisconnectionDetails(Component.translatable("multiplayer.disconnect.generic")))
            );
         }

         PacketListener packetlistener = this.packetListener;
         PacketListener packetlistener1 = packetlistener != null ? packetlistener : this.prePlayStateListener;
         if (packetlistener1 != null) {
            DisconnectionDetails disconnectiondetails = Objects.requireNonNullElseGet(
               this.disconnectionInfo, () -> new DisconnectionDetails(Component.translatable("multiplayer.disconnect.generic"))
            );
            packetlistener1.onDisconnect(disconnectiondetails);
         }
      }
   }

   public void tryDisableAutoRead() {
      if (this.channel != null) {
         this.channel.config().setAutoRead(false);
      }
   }

   public boolean isOpen() {
      return this.channel != null && this.channel.isOpen();
   }

   public PacketListener getPacketListener() {
      return this.packetListener;
   }

   public DisconnectionDetails getDisconnectionInfo() {
      return this.disconnectionInfo;
   }

   public SocketAddress getAddress() {
      return this.address;
   }

   private static final class ConnectionChannelInitializer extends ChannelInitializer<Channel> {
      private final BotConnection connection;
      private final ProxyHandler proxyHandler;

      private ConnectionChannelInitializer(BotConnection connection, ProxyHandler proxyHandler) {
         this.connection = connection;
         this.proxyHandler = proxyHandler;
      }

      @Override
      protected void initChannel(Channel channel) {
         try {
            channel.config().setOption(ChannelOption.TCP_NODELAY, true);
         } catch (ChannelException var3) {
         }

         ChannelPipeline pipeline = channel.pipeline();
         pipeline.addLast("timeout", new ReadTimeoutHandler(30));
         if (this.proxyHandler != null) {
            pipeline.addLast("proxy", this.proxyHandler);
         }

         Connection.configureSerialization(pipeline, PacketFlow.CLIENTBOUND, false, null);
         this.connection.addFlowControlHandler(pipeline);
         if (this.connection.viaProtocolVersion > 0) {
            BotVia.injectPipeline(channel, this.connection.viaProtocolVersion);
         }
      }
   }
}
