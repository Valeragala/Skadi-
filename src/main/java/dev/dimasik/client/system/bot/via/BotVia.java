package dev.dimasik.client.system.bot.via;

import dev.dimasik.client.system.bot.net.BotBridgeConnection;
import com.mojang.logging.LogUtils;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelPipeline;
import io.netty.util.AttributeKey;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.slf4j.Logger;

public final class BotVia {
   private static final Logger LOGGER = LogUtils.getLogger();
   public static final int NATIVE_PROTOCOL = SharedConstants.getCurrentVersion().protocolVersion();
   private static volatile Boolean available;
   private static Class<?> protocolVersionClass;
   private static Class<?> userConnectionClass;
   private static Method getProtocol;
   private static Method createUserConnection;
   private static AttributeKey<Object> targetVersionKey;
   private static final AttributeKey<Object> BOT_USER_KEY = AttributeKey.valueOf("brokke_bot_via_user");
   private static volatile List<BotProtocolVersions_Entry> cachedVersions;
   private static final Pattern RELEASE_NAME = Pattern.compile("^(1|2[0-9])[.][0-9]+([.][0-9]+)?([.]x)?(-(1|2[0-9])[.][0-9]+([.][0-9]+)?)?$");
   private static final ThreadLocal<Object> THREAD_TARGET = new ThreadLocal<>();
   private static final Map<Integer, Object> VERSION_CACHE = new ConcurrentHashMap<>();

   public static boolean isTranslationNeeded(int protocol) {
      return protocol > 0 && protocol != NATIVE_PROTOCOL;
   }

   public static synchronized boolean ensureInitialized() {
      if (available != null) {
         return available;
      } else {
         try {
            ClassLoader cl = BotVia.class.getClassLoader();
            protocolVersionClass = Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion", true, cl);
            userConnectionClass = Class.forName("com.viaversion.viaversion.api.connection.UserConnection", true, cl);
            getProtocol = protocolVersionClass.getMethod("getProtocol", int.class);
            Class<?> initializer = Class.forName("com.viaversion.viaversion.platform.ViaChannelInitializer", true, cl);
            createUserConnection = initializer.getMethod("createUserConnection", Channel.class, boolean.class);
            Class<?> translation = Class.forName("com.viaversion.viafabricplus.protocoltranslator.ProtocolTranslationImpl", true, cl);
            targetVersionKey = (AttributeKey<Object>)translation.getField("TARGET_VERSION_ATTRIBUTE_KEY").get(null);
            Object manager = Class.forName("com.viaversion.viaversion.api.Via", true, cl).getMethod("getManager").invoke(null);
            available = manager != null;
         } catch (Throwable var4) {
            LOGGER.warn("ViaFabricPlus is not available for bots: {}", var4.toString());
            available = false;
         }

         return available;
      }
   }

   public static void injectPipeline(Channel channel, int protocol) {
      if (ensureInitialized()) {
         try {
            ClassLoader cl = BotVia.class.getClassLoader();
            Object version = getProtocol.invoke(null, protocol);
            channel.attr(targetVersionKey).set(version);
            Object user = createUserConnection.invoke(null, channel, true);
            channel.attr(BOT_USER_KEY).set(user);

            try {
               Object vfpProtocol = Class.forName("com.viaversion.viafabricplus.protocoltranslator.protocol.ViaFabricPlusProtocol", true, cl)
                  .getField("INSTANCE")
                  .get(null);
               Object protocolInfo = userConnectionClass.getMethod("getProtocolInfo").invoke(user);
               Object protocolPipeline = protocolInfo.getClass().getMethod("getPipeline").invoke(protocolInfo);
               Class<?> protocolClass = Class.forName("com.viaversion.viaversion.api.protocol.Protocol", true, cl);
               Class.forName("com.viaversion.viaversion.api.protocol.ProtocolPipeline", true, cl)
                  .getMethod("add", protocolClass)
                  .invoke(protocolPipeline, vfpProtocol);
            } catch (Throwable var13) {
               LOGGER.warn("[BotAttach] не удалось добавить ViaFabricPlusProtocol в соединение бота", var13);
            }

            ChannelPipeline pipeline = channel.pipeline();
            ChannelHandler decoder = (ChannelHandler)Class.forName("com.viaversion.viafabricplus.protocoltranslator.netty.ViaFabricPlusDecoder", true, cl)
               .getConstructor(userConnectionClass)
               .newInstance(user);
            ChannelHandler encoder = (ChannelHandler)Class.forName("com.viaversion.viaversion.platform.ViaEncodeHandler", true, cl)
               .getConstructor(userConnectionClass)
               .newInstance(user);
            pipeline.addBefore("inbound_config", "via-decoder", decoder);
            pipeline.addBefore("encoder", "via-encoder", encoder);
            Class<?> legacyClass = Class.forName("net.raphimc.vialegacy.api.LegacyProtocolVersion", true, cl);
            Object r164 = legacyClass.getField("r1_6_4").get(null);
            boolean preNetty = (Boolean)protocolVersionClass.getMethod("olderThanOrEqualTo", protocolVersionClass).invoke(version, r164);
            if (preNetty) {
               ChannelHandler prepender = (ChannelHandler)Class.forName("net.raphimc.vialegacy.netty.PreNettyLengthPrepender", true, cl)
                  .getConstructor(userConnectionClass)
                  .newInstance(user);
               ChannelHandler remover = (ChannelHandler)Class.forName("net.raphimc.vialegacy.netty.PreNettyLengthRemover", true, cl)
                  .getConstructor(userConnectionClass)
                  .newInstance(user);
               pipeline.addBefore("splitter", "vialegacy-pre-netty-length-prepender", prepender);
               pipeline.addBefore("prepender", "vialegacy-pre-netty-length-remover", remover);
            }

            ChannelHandler flow = (ChannelHandler)Class.forName("com.viaversion.viafabricplus.protocoltranslator.netty.NoReadFlowControlHandler", true, cl)
               .getConstructor()
               .newInstance();
            pipeline.addAfter("via-decoder", "via-flow-control", flow);
         } catch (Throwable var14) {
            LOGGER.error("Failed to inject ViaFabricPlus into bot pipeline (protocol {})", protocol, var14);
         }
      }
   }

   public static Object threadTargetVersion() {
      return THREAD_TARGET.get();
   }

   public static Object contextTargetVersion() {
      Object threadVersion = threadTargetVersion();
      if (threadVersion != null) {
         return threadVersion;
      } else {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft != null && minecraft.isSameThread()) {
            ClientPacketListener connection = minecraft.getConnection();
            if (connection == null) {
               return null;
            } else if (!(connection.getConnection() instanceof BotBridgeConnection bridge && !bridge.closed)) {
               return null;
            } else if (!ensureInitialized()) {
               return null;
            } else {
               if (bridge.bot.channel != null) {
                  Object version = bridge.bot.channel.attr(targetVersionKey).get();
                  if (version != null) {
                     return version;
                  }
               }

               int protocol = bridge.bot.viaProtocolVersion > 0 ? bridge.bot.viaProtocolVersion : NATIVE_PROTOCOL;
               return VERSION_CACHE.computeIfAbsent(protocol, key -> {
                  try {
                     return getProtocol.invoke(null, key);
                  } catch (ReflectiveOperationException var2x) {
                     throw new IllegalStateException("Failed to resolve bot protocol " + key, var2x);
                  }
               });
            }
         } else {
            return null;
         }
      }
   }

   public static void bindThread(int protocol) {
      if (ensureInitialized()) {
         int id = protocol > 0 ? protocol : NATIVE_PROTOCOL;
         Object version = VERSION_CACHE.computeIfAbsent(id, key -> {
            try {
               return getProtocol.invoke(null, key);
            } catch (Throwable var2x) {
               return null;
            }
         });
         if (version != null) {
            THREAD_TARGET.set(version);
         }
      }
   }

   public static void bindBridge(Object bridge, Channel botChannel, int protocol) {
      if (ensureInitialized() && bridge != null) {
         try {
            Object version = getProtocol.invoke(null, protocol > 0 ? protocol : NATIVE_PROTOCOL);
            bridge.getClass().getMethod("viaFabricPlus$setTargetVersion", protocolVersionClass).invoke(bridge, version);
            Object user = botChannel != null ? botChannel.attr(BOT_USER_KEY).get() : null;
            if (user != null) {
               bridge.getClass().getMethod("viaFabricPlus$setUserConnection", userConnectionClass).invoke(bridge, user);
            }

            LOGGER.info("[BotAttach] ViaFabricPlus привязан к мосту: версия {}, userConnection={}", protocol, user != null);
         } catch (Throwable var5) {
            LOGGER.warn("[BotAttach] не удалось привязать ViaFabricPlus к мосту", var5);
         }
      }
   }

   public static List<BotProtocolVersions_Entry> availableVersions() {
      List<BotProtocolVersions_Entry> cached = cachedVersions;
      if (cached != null) {
         return cached;
      } else {
         cached = computeVersions().stream().filter(entry -> entry.protocol() == -1 || entry.protocol() >= 754).toList();
         cachedVersions = cached;
         return cached;
      }
   }

   private static List<BotProtocolVersions_Entry> computeVersions() {
      List<BotProtocolVersions_Entry> out = new ArrayList<>();
      out.add(new BotProtocolVersions_Entry(-1, SharedConstants.getCurrentVersion().name()));
      if (!ensureInitialized()) {
         out.addAll(BotProtocolVersions.ENTRIES.subList(1, BotProtocolVersions.ENTRIES.size()));
         return out;
      } else {
         try {
            List<?> all = (List<?>)protocolVersionClass.getMethod("getProtocols").invoke(null);
            Method getVersion = protocolVersionClass.getMethod("getVersion");
            Method getName = protocolVersionClass.getMethod("getName");
            Method isKnown = protocolVersionClass.getMethod("isKnown");
            List<BotProtocolVersions_Entry> found = new ArrayList<>();

            for (Object v : all) {
               if ((Boolean)isKnown.invoke(v)) {
                  int id = (Integer)getVersion.invoke(v);
                  if (id > 0 && id != NATIVE_PROTOCOL) {
                     String name = (String)getName.invoke(v);
                     if (id >= 47 && RELEASE_NAME.matcher(name).matches()) {
                        found.add(new BotProtocolVersions_Entry(id, name));
                     }
                  }
               }
            }

            Collections.reverse(found);
            out.addAll(found);
         } catch (Throwable var10) {
            LOGGER.warn("Failed to list ViaVersion protocols", var10);
            out.addAll(BotProtocolVersions.ENTRIES.subList(1, BotProtocolVersions.ENTRIES.size()));
         }

         return out;
      }
   }

   public static String label(int protocol) {
      if (protocol <= 0) {
         return SharedConstants.getCurrentVersion().name();
      } else {
         for (BotProtocolVersions_Entry entry : availableVersions()) {
            if (entry.protocol() == protocol) {
               return entry.label();
            }
         }

         return BotProtocolVersions.label(protocol);
      }
   }
}
