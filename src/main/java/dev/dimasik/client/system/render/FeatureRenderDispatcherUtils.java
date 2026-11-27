package dev.dimasik.client.system.render;

import dev.dimasik.client.system.world.PlayerComponent2;

import dev.dimasik.client.system.hud.HudComponent;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;

public class FeatureRenderDispatcherUtils {
   private static final List<PlayerComponent2> f_6410 = new ArrayList<>();

   public static PlayerComponent2 m_2450() {
      if (!f_6410.isEmpty()) {
         PlayerComponent2 var0 = f_6410.getFirst();
         f_6410.remove(var0);
         return var0;
      } else {
         return new PlayerComponent2(
            false,
            0.0F,
            Minecraft.getInstance().player,
            InteractionHand.MAIN_HAND,
            false,
            HudComponent.f_32100,
            0.0F,
            0.0F,
            0.0F,
            false,
            false,
            false,
            false,
            false,
            false,
            Items.AIR.getDefaultInstance()
         );
      }
   }

   public static void m_2451(PlayerComponent2 var0, ItemStack var1) {
      if (!var1.isEmpty() && var1.getUseAnimation() != ItemUseAnimation.BLOCK && var1.getUseAnimation() != ItemUseAnimation.TRIDENT) {
         f_6410.add(var0);
      }
   }

   public static void m_2452() {
      f_6410.clear();
   }
}
