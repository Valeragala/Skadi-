package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.hud.HudMode;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Feedback for a failed bound-item request. */
public final class ItemUseNotice {
   private ItemUseNotice() {}

   public static void missing(String name, ItemStack icon) {
      show(name + " — предмета нет", icon);
   }

   public static void cooldown(String name, ItemStack icon) {
      show(name + " — предмет на КД", icon);
   }

   private static void show(String message, ItemStack icon) {
      ArrowSwapComponent.m_1791(Component.literal(message), icon, 0xFFFF5555, HudMode.SELF_USE);
   }
}
