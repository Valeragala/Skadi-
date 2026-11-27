package dev.dimasik.client.system.network;

import dev.dimasik.client.system.world.LivingEntityMixinUtils;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.network.proxy.ProxyManager;
import dev.dimasik.client.ui.screen.ProxyScreen;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class ProxyUtils {
   private static final String f_2201 = "Via";
   private static final String f_2207 = "com.viaversion.viafabricplus.screen.impl.ProtocolSelectionScreen";
   private static final String f_2208 = "INSTANCE";
   private static final String f_2209 = "open";
   private static final String f_2210 = "prevScreen";

   public static boolean m_1373() {
      return true;
   }

   public static void m_1375() {
      ProxyManager.load();
   }

   public static String m_1376() {
      var settings = ProxyManager.settings();
      return settings.enabled() ? settings.address() : "Прокси: выкл";
   }

   private ProxyUtils() {
   }

   public static String m_1377() {
      try {
         ProtocolVersion var0 = LivingEntityMixinUtils.m_5424();
         if (var0 != null && var0.getName() != null && !var0.getName().isBlank()) {
            return var0.getName();
         }
      } catch (Throwable var1) {
      }

      return f_2201;
   }

   public static boolean m_1378(Screen var0) {
      if (DimasikClient.m_9057() != null && DimasikClient.m_9057().m_9049() != null && DimasikClient.m_9057().m_9049().m_2806().m_4507()) {
         try {
            Class var1 = Class.forName(f_2207);
            Object var2 = var1.getField(f_2208).get(null);
            Method var3 = m_1380(var1, f_2209, Screen.class);
            if (var3 != null) {
               var3.setAccessible(true);
               var3.invoke(var2, var0);
               return true;
            }

            Field var4 = m_1383(var1, f_2210);
            if (var4 != null) {
               var4.setAccessible(true);
               var4.set(var2, var0);
            }

            Minecraft.getInstance().gui.setScreen((Screen)var2);
            return true;
         } catch (Throwable var5) {
            return false;
         }
      } else {
         return false;
      }
   }

   private static Method m_1380(Class<?> var0, String var1, Class<?>... var2) {
      for (Class var3 = var0; var3 != null; var3 = var3.getSuperclass()) {
         try {
            return var3.getDeclaredMethod(var1, var2);
         } catch (NoSuchMethodException var5) {
         }
      }

      return null;
   }

   public static void m_1381() {
      m_1375();
   }

   public static boolean m_1382(Screen var0) {
      Minecraft.getInstance().gui.setScreen(new ProxyScreen(var0));
      return true;
   }
   private static Field m_1383(Class<?> var0, String var1) {
      for (Class var2 = var0; var2 != null; var2 = var2.getSuperclass()) {
         try {
            return var2.getDeclaredField(var1);
         } catch (NoSuchFieldException var4) {
         }
      }

      return null;
   }
}
