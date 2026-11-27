package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.world.phys.Vec3;

public class FlyEvent extends CancellableEvent implements ClientEvent {
   private Vec3 f_7078;

   @Generated
   public Vec3 m_2544() {
      return this.f_7078;
   }

   @Generated
   public void m_2545(Vec3 var1) {
      this.f_7078 = var1;
   }

   @Generated
   public FlyEvent(Vec3 var1) {
      this.f_7078 = var1;
   }
}
