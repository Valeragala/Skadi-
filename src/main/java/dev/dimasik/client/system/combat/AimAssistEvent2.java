package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;

public class AimAssistEvent2 implements ClientEvent {
   private float f_18994;
   private float f_18995;

   @Generated
   public float m_6348() {
      return this.f_18994;
   }

   @Generated
   public AimAssistEvent2(float var1, float var2) {
      this.f_18994 = var1;
      this.f_18995 = var2;
   }

   @Generated
   public void m_6349(float var1) {
      this.f_18994 = var1;
   }

   @Generated
   public void m_6350(float var1) {
      this.f_18995 = var1;
   }

   @Generated
   public float m_6351() {
      return this.f_18995;
   }
}
