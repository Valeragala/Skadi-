package dev.dimasik.client.system.world;

import dev.dimasik.client.system.combat.AutoTotemStrategy;

import net.minecraft.world.item.AirItem;
import net.minecraft.world.item.ItemStack;

public class WorldTotemStrategy2 extends AutoTotemStrategy {
   private static final String f_5094 = "Броня";

   @Override
   public boolean m_1753() {
      if (!this.f_34675.m_9524().m_7145(f_5094)) {
         return false;
      }

      for (ItemStack var2 : EntityUtils.m_2800(f_11537.player)) {
         if (var2.getItem() instanceof AirItem) {
            return true;
         }
      }

      return false;
   }
}
