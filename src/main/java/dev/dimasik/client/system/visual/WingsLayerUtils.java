package dev.dimasik.client.system.visual;

import dev.dimasik.client.system.animation.AnimationUtils;
import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.graphics.ResourceData;
import dev.dimasik.client.system.graphics.ResourceMode2;
import dev.dimasik.client.system.graphics.ResourceMode3;
import dev.dimasik.client.system.graphics.ResourceMode4;
import dev.dimasik.client.system.graphics.ResourceUtils;
import dev.dimasik.client.system.inventory.ArrowsComponent;
import dev.dimasik.client.system.inventory.ArrowsUtils;

import dev.dimasik.client.DimasikClient;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class WingsLayerUtils {
   private static boolean f_30364;
   private static ResourceMode4 f_30365 = ResourceMode4.ANGEL;
   private static boolean f_30366;
   private static boolean f_30367 = true;
   private static boolean f_30368 = true;
   private static boolean f_30369 = true;
   private static ResourceMode2 f_30370 = ResourceMode2.ABOMINABLE_BLADE;
   private static ResourceMode2 f_30371 = ResourceMode2.ABOMINABLE_BLADE;
   private static boolean f_30372;
   private static String f_30373 = ResourceUtils.m_7322();
   private static boolean f_30374;
   private static ResourceMode3 f_30375 = ResourceMode3.SMILING_SUNGLASSES;
   private static boolean f_30376;
   private static CosmeticCategory f_30377 = CosmeticCategory.LEATHER;
   private static boolean f_30378;
   private static final Map<HatsMode, String> f_30379 = new EnumMap<>(HatsMode.class);
   private static final EnumSet<HatsMode> f_30380 = EnumSet.noneOf(HatsMode.class);
   private static final EnumSet<HatsMode> f_30381 = EnumSet.noneOf(HatsMode.class);
   private static final Map<HatsMode, BoundedAnimation> f_30382 = new EnumMap<>(HatsMode.class);
   private static final BoundedAnimation f_30383 = new BoundedAnimation(0.0F, WingsLayerUtils.f_30391, ArrowsUtils.f_19100);
   private static final BoundedAnimation f_30384 = new BoundedAnimation(0.0F, WingsLayerUtils.f_30392, ArrowsUtils.f_19100);
   private static final BoundedAnimation f_30385 = new BoundedAnimation(0.0F, WingsLayerUtils.f_30393, ArrowsUtils.f_19100);
   private static final BoundedAnimation f_30386 = new BoundedAnimation(0.0F, WingsLayerUtils.f_30394, ArrowsUtils.f_19100);
   private static final BoundedAnimation f_30387 = new BoundedAnimation(0.0F, WingsLayerUtils.f_30395, ArrowsUtils.f_19100);
   private static final String f_30388 = "@";
   private static final String f_30389 = "@";
   private static final float f_30390 = 8.0F;
   private static final float f_30391 = 8.0F;
   private static final float f_30392 = 8.0F;
   private static final float f_30393 = 8.0F;
   private static final float f_30394 = 8.0F;
   private static final float f_30395 = 8.0F;

   public static boolean m_8468() {
      return f_30376;
   }

   public static boolean m_8469() {
      return f_30364;
   }

   public static void m_8470() {
      f_30364 = !f_30364;
   }

   public static void m_8471(HatsMode var0) {
      f_30379.remove(var0);
      f_30380.remove(var0);
   }

   public static String m_8472(HatsMode var0) {
      return f_30379.get(var0);
   }

   public static boolean m_8473(HatsMode var0) {
      return f_30380.contains(var0);
   }

   public static boolean m_8474() {
      return f_30369;
   }

   public static float m_8475(HatsMode var0) {
      return switch (var0) {
         case HATS -> m_8493();
         case MASKS -> m_8509();
         case WINGS -> m_8490();
         case BACKPACKS -> m_8491();
         case PETS -> m_8519();
         case EARS, TAILS, PAWS, STOCKINGS, HEADS -> m_8511(var0);
      };
   }

   public static void m_8476(ResourceData var0) {
      if (var0 != null) {
         m_8523(var0.category(), var0.name());
      }
   }

   public static ResourceData m_8477(Player var0, HatsMode var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player != null && !usesLocalCosmetics(var0, var2)) {
         CosmeticModelManifest var3 = ArrowsComponent.m_9905().m_9923(var0.getUUID(), var0.getGameProfile().name());
         if (var3 != null && var3.valid()) {
            String var4 = var3.models().get(var1.m_2888());
            return var4 != null && !var4.startsWith(f_30388) ? AnimationUtils.m_5698(var1, var4) : null;
         } else {
            return null;
         }
      } else {
         return m_8473(var1) && m_8480(var1) ? m_8516(var1) : null;
      }
   }

   public static boolean m_8478() {
      return f_30367;
   }

   public static boolean m_8479() {
      return f_30378;
   }

   public static boolean m_8480(HatsMode var0) {
      return switch (var0) {
         case HATS -> f_30372;
         case MASKS -> f_30374;
         case WINGS -> f_30364;
         case BACKPACKS -> f_30376;
         case PETS -> f_30378;
         case EARS, TAILS, PAWS, STOCKINGS, HEADS -> f_30381.contains(var0);
      };
   }

   public static ResourceMode2 m_8481() {
      return f_30370;
   }

   public static void m_8482(ResourceMode2 var0) {
      if (var0 != null) {
         f_30371 = var0;
      }
   }

   public static ResourceMode2 m_8483() {
      return f_30371;
   }

   public static ResourceMode4 m_8484() {
      return f_30365;
   }

   public static void m_8485(boolean var0) {
      f_30367 = var0;
   }

   public static void m_8486(ResourceMode2 var0) {
      f_30370 = var0;
   }

   public static void m_8487(boolean var0) {
      f_30369 = var0;
   }

   public static ResourceMode2 m_8488() {
      return f_30370;
   }

   private static boolean isFriend(Player player) {
      return player != null && DimasikClient.m_9057() != null
         && DimasikClient.m_9057().m_9049() != null
         && DimasikClient.m_9057().m_9049().m_2804().m_2877(player.getGameProfile().name());
   }

   private static boolean usesLocalCosmetics(Player player, Minecraft minecraft) {
      return minecraft.player != null
         && (player.getUUID().equals(minecraft.player.getUUID()) || isFriend(player));
   }

   public static boolean m_8489(Player var0, Minecraft var1) {
      if (var1.player != null && var0.getUUID().equals(var1.player.getUUID())) {
         return f_30367;
      }

      if (isFriend(var0)) {
         return f_30368;
      }
      return m_8500(var0) || f_30369;
   }

   public static float m_8490() {
      f_30383.m_9283(f_30364 ? 1.0F : 0.0F);
      return f_30383.m_9288();
   }

   public static float m_8491() {
      f_30386.m_9283(f_30376 ? 1.0F : 0.0F);
      return f_30386.m_9288();
   }

   public static void m_8492(boolean var0) {
      f_30368 = var0;
   }

   public static float m_8493() {
      f_30384.m_9283(f_30372 ? 1.0F : 0.0F);
      return f_30384.m_9288();
   }

   public static void m_8494(ResourceMode2 var0) {
      if (var0 != null) {
         f_30370 = var0;
      }
   }

   public static void m_8495(boolean var0) {
      f_30374 = var0;
   }

   public static boolean m_8496() {
      return f_30366;
   }

   public static boolean m_8497() {
      return f_30368;
   }

   public static CosmeticModelManifest m_8498() {
      HashMap var0 = new HashMap();

      for (HatsMode var4 : HatsMode.values()) {
         if (m_8480(var4) && m_8473(var4)) {
            String var5 = m_8472(var4);
            if (var5 != null && !var5.isBlank()) {
               var0.put(var4.m_2888(), var5);
            }
         }
      }

      if (f_30364 && !m_8473(HatsMode.WINGS)) {
         var0.put(HatsMode.WINGS.m_2888(), f_30388 + f_30365.name());
      }

      if (f_30372 && !m_8473(HatsMode.HATS)) {
         var0.put(HatsMode.HATS.m_2888(), f_30388 + f_30373);
      }

      if (f_30374 && !m_8473(HatsMode.MASKS)) {
         var0.put(HatsMode.MASKS.m_2888(), f_30388 + f_30375.name());
      }

      if (f_30376 && !m_8473(HatsMode.BACKPACKS)) {
         var0.put(HatsMode.BACKPACKS.m_2888(), f_30388 + f_30377.name());
      }

      return new CosmeticModelManifest(1, Map.copyOf(var0));
   }

   private WingsLayerUtils() {
   }

   public static boolean m_8499() {
      return f_30372;
   }

   public static boolean m_8500(Player var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.player != null
         && !usesLocalCosmetics(var0, var1)
         && ArrowsComponent.m_9905().m_9923(var0.getUUID(), var0.getGameProfile().name()) != null;
   }

   public static String m_8501(Player var0, HatsMode var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player != null && !usesLocalCosmetics(var0, var2)) {
         CosmeticModelManifest var3 = ArrowsComponent.m_9905().m_9923(var0.getUUID(), var0.getGameProfile().name());
         if (var3 != null && var3.valid()) {
            String var4 = var3.models().get(var1.m_2888());
            return var4 != null && var4.startsWith(f_30389) ? var4.substring(1) : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static void m_8502(CosmeticCategory var0) {
      if (var0 != null) {
         f_30377 = var0;
         f_30380.remove(HatsMode.BACKPACKS);
      }
   }

   public static void m_8503(boolean var0) {
      f_30376 = var0;
   }

   public static void m_8504(ResourceMode4 var0) {
      f_30365 = var0;
      f_30380.remove(HatsMode.WINGS);
   }

   public static void m_8505(ResourceMode3 var0) {
      if (var0 != null) {
         f_30375 = var0;
         f_30380.remove(HatsMode.MASKS);
      }
   }

   public static String m_8506() {
      return f_30366 ? f_30370.m_7577() : "";
   }

   public static void m_8507(boolean var0) {
      f_30366 = var0;
   }

   public static boolean m_8508() {
      return f_30374;
   }

   public static float m_8509() {
      f_30385.m_9283(f_30374 ? 1.0F : 0.0F);
      return f_30385.m_9288();
   }

   public static ResourceMode3 m_8510() {
      return f_30375;
   }

   private static float m_8511(HatsMode var0) {
      BoundedAnimation var1 = f_30382.computeIfAbsent(var0, var0x -> new BoundedAnimation(0.0F, f_30390, ArrowsUtils.f_19100));
      var1.m_9283(f_30381.contains(var0) ? 1.0F : 0.0F);
      return var1.m_9288();
   }

   public static String m_8512() {
      return f_30373;
   }

   public static void m_8513(HatsMode var0, boolean var1) {
      switch (var0) {
         case HATS:
            m_8521(var1);
            break;
         case MASKS:
            m_8495(var1);
            break;
         case WINGS:
            m_8514(var1);
            break;
         case BACKPACKS:
            m_8503(var1);
            break;
         case PETS:
            m_8520(var1);
            break;
         case EARS:
         case TAILS:
         case PAWS:
         case STOCKINGS:
         case HEADS:
            if (var1) {
               f_30381.add(var0);
            } else {
               f_30381.remove(var0);
            }
      }
   }

   public static void m_8514(boolean var0) {
      f_30364 = var0;
   }

   public static boolean m_8515(Player var0, Minecraft var1) {
      return !f_30364 ? false : m_8489(var0, var1);
   }

   public static ResourceData m_8516(HatsMode var0) {
      String var1 = f_30379.computeIfAbsent(var0, AnimationUtils::m_5696);
      ResourceData var2 = AnimationUtils.m_5698(var0, var1);
      if (var2 != null) {
         return var2;
      }

      String var3 = AnimationUtils.m_5696(var0);
      f_30379.put(var0, var3);
      return AnimationUtils.m_5698(var0, var3);
   }

   public static CosmeticCategory m_8518() {
      return f_30377;
   }

   public static float m_8519() {
      f_30387.m_9283(f_30378 ? 1.0F : 0.0F);
      return f_30387.m_9288();
   }

   public static void m_8520(boolean var0) {
      f_30378 = var0;
   }

   public static void m_8521(boolean var0) {
      f_30372 = var0;
   }

   public static void m_8522(String var0) {
      if (ResourceUtils.m_7324(var0) != null) {
         f_30373 = var0;
         f_30380.remove(HatsMode.HATS);
      }
   }

   public static void m_8523(HatsMode var0, String var1) {
      if (var0 != null && var1 != null && !var1.isEmpty()) {
         f_30379.put(var0, var1);
         f_30380.add(var0);
      }
   }
}
