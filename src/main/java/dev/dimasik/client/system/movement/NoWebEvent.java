package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public class NoWebEvent extends CancellableEvent implements ClientEvent {
   private final Vec3 f_5283;
   private final BlockPos f_5284;

   @Generated
   public Vec3 m_2103() {
      return this.f_5283;
   }

   @Generated
   public NoWebEvent(Vec3 var1, BlockPos var2) {
      this.f_5283 = var1;
      this.f_5284 = var2;
   }

   @Generated
   public BlockPos m_2104() {
      return this.f_5284;
   }
}
