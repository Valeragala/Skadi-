package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;

public class AimAssistEvent4 extends CancellableEvent implements ClientEvent {
   private float f_15695;
   private float f_15696;

   @Generated
   public AimAssistEvent4(float var1, float var2) {
      this.f_15695 = var1;
      this.f_15696 = var2;
   }

   @Generated
   public float m_5476() {
      return this.f_15696;
   }

   @Generated
   public void m_5477(float var1) {
      this.f_15695 = var1;
   }

   @Generated
   public void m_5478(float var1) {
      this.f_15696 = var1;
   }

   @Generated
   public float m_5479() {
      return this.f_15695;
   }
}
