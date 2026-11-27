package dev.dimasik.client.system.world;

import dev.dimasik.client.system.combat.AutoTotemStrategy;

import net.minecraft.world.effect.MobEffects;

public class WorldTotemStrategy extends AutoTotemStrategy {
   private static final String f_3814 = "Золотые сердца";

   @Override
   public boolean m_1753() {
      float var1 = f_11537.player.isFallFlying() ? this.f_34675.m_9523().m_8768() : this.f_34675.m_9514().m_8768();
      return this.m_1754() <= var1;
   }

   private float m_1754() {
      float var1 = f_11537.player.getHealth();
      if (this.f_34675.m_9524().m_7145(f_3814) && f_11537.player.hasEffect(MobEffects.ABSORPTION)) {
         var1 += f_11537.player.getAbsorptionAmount();
      }

      return var1;
   }
}
