package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.graphics.ResourceMode2;
import dev.dimasik.client.system.visual.WingsLayerUtils;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ItemInHandUtils2 {
   public static ItemStack m_9508(ItemStack var0) {
      if (var0 == null || var0.isEmpty()) {
         return var0;
      }

      if (!WingsLayerUtils.m_8496()) {
         return var0;
      }

      ResourceMode2 var1;
      if (var0.is(Items.MACE)) {
         var1 = WingsLayerUtils.m_8483();
      } else {
         if (!var0.is(ItemTags.SWORDS)) {
            return var0;
         }

         var1 = WingsLayerUtils.m_8488();
      }

      ItemStack var2 = var0.copy();
      var2.set(DataComponents.ITEM_MODEL, var1.m_7578());
      return var2;
   }

   private ItemInHandUtils2() {
   }
}
