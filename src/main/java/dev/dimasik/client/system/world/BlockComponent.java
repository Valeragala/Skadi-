package dev.dimasik.client.system.world;

import dev.dimasik.client.system.core.AutoJoinerProfile;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;

import net.minecraft.core.BlockPos;

public class BlockComponent extends AutoJoinerProfile {
   private boolean f_5095;
   private final AhEvent2<AhEvent3> f_5096 = this::m_2080;

   private void m_2080(AhEvent3 var1) {
      if (f_11537.player != null) {
         if (f_11537.player.getHealth() <= 0.0F) {
            if (!this.f_5095) {
               this.f_5095 = true;
               BlockPos var2 = f_11537.player.blockPosition();
               AiTesterUtils.m_6731("" + var2.getX() + var2.getY() + var2.getZ());
            }
         } else {
            this.f_5095 = false;
         }
      }
   }
}
