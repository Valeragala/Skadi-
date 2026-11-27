package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.core.BlockPos;

public class AutoExplosionEvent3 extends CancellableEvent implements ClientEvent {
   public BlockPos f_24798;

   @Generated
   public AutoExplosionEvent3(BlockPos var1) {
      this.f_24798 = var1;
   }

   @Generated
   public BlockPos m_7402() {
      return this.f_24798;
   }
}
