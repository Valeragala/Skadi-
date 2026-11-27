package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.world.phys.Vec3;

public class ElytraMotionEvent implements ClientEvent {
   private Vec3 f_11125;

   @Generated
   public void m_3883(Vec3 var1) {
      this.f_11125 = var1;
   }

   @Generated
   public ElytraMotionEvent(Vec3 var1) {
      this.f_11125 = var1;
   }

   @Generated
   public Vec3 m_3884() {
      return this.f_11125;
   }
}
