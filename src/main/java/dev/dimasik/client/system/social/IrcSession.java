package dev.dimasik.client.system.social;

import dev.dimasik.client.system.network.EncryptionPacket;
import dev.dimasik.client.system.network.NetworkComponent2;
import dev.dimasik.client.system.network.NetworkComponent3;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.ChannelPromise;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.LengthFieldBasedFrameDecoder;
import io.netty.handler.codec.LengthFieldPrepender;
import io.netty.util.ReferenceCountUtil;
import io.netty.util.concurrent.DefaultThreadFactory;
import io.netty.util.concurrent.ScheduledFuture;
import java.nio.channels.ClosedChannelException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public class IrcSession implements AutoCloseable {
   private static volatile IrcSession f_34371;
   private final IrcComponent7 f_34372 = new IrcComponent7();
   private final NetworkComponent2 f_34373 = new NetworkComponent2();
   private final EventLoopGroup f_34374 = new NioEventLoopGroup(1, new DefaultThreadFactory("dimasik-irc", true));
   private final String f_34375;
   private final int f_34376;
   private volatile Channel f_34377;
   private volatile boolean f_34378;
   private volatile boolean f_34379;
   private volatile boolean f_34380;
   private volatile String f_34381 = "";
   private boolean f_34382;
   private int f_34383;
   private ScheduledFuture<?> f_34384;

   public IrcSession(String var1, int var2, String var3, String var4) {
      this(var1, var2, var3, var4, true);
   }

   public String m_9314() {
      return this.f_34381;
   }

   public boolean m_9315() {
      return !this.f_34379 && !this.f_34380 && this.f_34378 && this.f_34377 != null && this.f_34377.isActive();
   }

   private void m_9316() {
      if (!this.f_34379 && !this.f_34380 && !this.f_34382 && (this.f_34377 == null || !this.f_34377.isActive())) {
         if (this.f_34384 != null) {
            this.f_34384.cancel(false);
         }

         this.f_34384 = null;
         this.f_34382 = true;
         this.f_34378 = false;
         ((Bootstrap)((Bootstrap)((Bootstrap)((Bootstrap)new Bootstrap().group(this.f_34374)).channel(NioSocketChannel.class))
                  .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000))
               .handler(
                  new ChannelInitializer<NioSocketChannel>() {
                     protected void initChannel(final NioSocketChannel var1) {
                        if (!IrcSession.this.f_34379 && !IrcSession.this.f_34380) {
                           IrcSession.this.f_34377 = var1;
                           IrcSession.this.f_34373.m_5920(var1);
                           final ChannelPipeline var2 = var1.pipeline();
                           IrcSession.this.f_34373.m_5921(var2);
                           var2.addLast("pause", new ChannelDuplexHandler() {
                              public void channelRead(ChannelHandlerContext var1, Object var2x) throws Exception {
                                 if (!IrcSession.this.f_34380 && !IrcSession.this.f_34379) {
                                    super.channelRead(var1, var2x);
                                 } else {
                                    ReferenceCountUtil.release(var2x);
                                 }
                              }

                              public void write(ChannelHandlerContext var1, Object var2x, ChannelPromise var3) throws Exception {
                                 if (!IrcSession.this.f_34380 && !IrcSession.this.f_34379) {
                                    super.write(var1, var2x, var3);
                                 } else {
                                    ReferenceCountUtil.release(var2x);
                                    var3.tryFailure(new ClosedChannelException());
                                 }
                              }
                           });
                           var2.addLast(new ChannelHandler[]{new LengthFieldBasedFrameDecoder(1048576, 0, 4, 0, 4)});
                           var2.addLast(new ChannelHandler[]{new LengthFieldPrepender(4)});
                           var2.addLast("inbound", new IrcComponent3());
                           var2.addLast(
                              "connection",
                              new ChannelInboundHandlerAdapter() {
                                 public ScheduledFuture<?> f_34366;

                                 public void channelActive(ChannelHandlerContext var1x) throws Exception {
                                    if (!IrcSession.this.f_34379 && !IrcSession.this.f_34380) {
                                       this.f_34366 = var1x.executor().schedule(() -> {
                                          if (!IrcSession.this.f_34378) {
                                             IrcSession.this.f_34381 = "IRC authorization timed out";
                                             var1x.close();
                                          }
                                       }, 15L, TimeUnit.SECONDS);
                                       super.channelActive(var1x);
                                    } else {
                                       var1x.close();
                                    }
                                 }

                                 public void channelInactive(ChannelHandlerContext var1x) throws Exception {
                                    if (this.f_34366 != null) {
                                       this.f_34366.cancel(false);
                                    }

                                    if (IrcSession.this.f_34377 == var1) {
                                       IrcSession.this.f_34378 = false;
                                       IrcSession.this.f_34382 = false;
                                       IrcSession.this.m_9324();
                                    }

                                    super.channelInactive(var1x);
                                 }

                                 public void channelRead(ChannelHandlerContext var1x, Object var2x) throws Exception {
                                    if (!IrcSession.this.f_34380 && !IrcSession.this.f_34379) {
                                       super.channelRead(var1x, var2x);
                                       if (var2x instanceof EncryptionPacket
                                          && var2.get("encrypt") != null
                                          && var2.get("decrypt") != null
                                          && var1.isActive()
                                          && !IrcSession.this.f_34380
                                          && !IrcSession.this.f_34379) {
                                          IrcSession.this.f_34378 = true;
                                          IrcSession.this.f_34381 = "";
                                          IrcSession.this.f_34383 = 0;
                                          if (this.f_34366 != null) {
                                             this.f_34366.cancel(false);
                                          }
                                       }
                                    } else {
                                       ReferenceCountUtil.release(var2x);
                                    }
                                 }
                              }
                           );
                           var2.addLast("main", new IrcOutboundHandler());
                           var2.addLast("custom", new IrcInboundHandler());
                           var2.addLast("outbound", new NetworkComponent3());
                           var2.addLast("errors", new ChannelInboundHandlerAdapter() {
                              public void exceptionCaught(ChannelHandlerContext var1, Throwable var2x) {
                                 IrcSession.this.f_34381 = var2x.getClass().getSimpleName() + ": " + var2x.getMessage();
                                 var1.close();
                              }
                           });
                        } else {
                           var1.close();
                        }
                     }
                  }
               ))
            .connect(this.f_34375, this.f_34376)
            .addListener(var1 -> {
               this.f_34382 = false;
               if (!var1.isSuccess()) {
                  this.f_34381 = String.valueOf(var1.cause());
                  this.m_9324();
               }
            });
      }
   }

   public void m_9317(boolean var1) {
      if (!this.f_34379 && this.f_34380 != var1) {
         this.f_34380 = var1;
         if (!var1) {
            this.m_9321();
         } else {
            this.f_34378 = false;

            try {
               this.f_34374.next().execute(() -> {
                  if (this.f_34380) {
                     if (this.f_34384 != null) {
                        this.f_34384.cancel(false);
                     }

                     this.f_34384 = null;
                     if (this.f_34377 != null) {
                        this.f_34377.close();
                     }
                  }
               });
            } catch (RejectedExecutionException var3) {
               if (!this.f_34379) {
                  throw var3;
               }
            }
         }
      }
   }

   public boolean m_9318() {
      return this.f_34380;
   }

   public IrcComponent7 m_9319() {
      return this.f_34372;
   }

   public static IrcSession m_9320() {
      return f_34371;
   }

   public void m_9321() {
      if (!this.f_34379 && !this.f_34380) {
         try {
            this.f_34374.next().execute(this::m_9316);
         } catch (RejectedExecutionException var2) {
            if (!this.f_34379) {
               throw var2;
            }
         }
      }
   }

   public NetworkComponent2 m_9322() {
      return this.f_34373;
   }

   public Channel m_9323() {
      return this.f_34380 ? null : this.f_34377;
   }

   private void m_9324() {
      if (!this.f_34379 && !this.f_34380 && (this.f_34384 == null || this.f_34384.isDone())) {
         long var1 = Math.min(30L, 1L << Math.min(this.f_34383++, 5));
         this.f_34384 = this.f_34374.next().schedule(this::m_9316, var1, TimeUnit.SECONDS);
      }
   }

   @Override
   public void close() {
      this.f_34379 = true;
      this.f_34378 = false;
      if (this.f_34377 != null) {
         this.f_34377.close();
      }

      this.f_34374.shutdownGracefully(0L, 2L, TimeUnit.SECONDS);
   }

   public IrcSession(String var1, int var2, String var3, String var4, boolean var5) {
      this.f_34375 = var1;
      this.f_34376 = var2;
      this.f_34373.m_5918(var3);
      this.f_34373.m_5919(var4);
      IrcSession var6 = f_34371;
      if (var6 != null) {
         var6.close();
      }

      f_34371 = this;
      if (var5) {
         this.m_9321();
      }
   }
}
