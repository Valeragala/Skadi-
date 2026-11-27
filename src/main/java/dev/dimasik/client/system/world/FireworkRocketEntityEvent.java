package dev.dimasik.client.system.world;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;

public class FireworkRocketEntityEvent implements ClientEvent {
   private float f_10124;
   private float f_10125;

   @Generated
   public void m_3375(float var1) {
      this.f_10125 = var1;
   }

   @Generated
   public float m_3376() {
      return this.f_10124;
   }

   @Generated
   public FireworkRocketEntityEvent(float var1, float var2) {
      this.f_10124 = var1;
      this.f_10125 = var2;
   }

   @Generated
   public void m_3377(float var1) {
      this.f_10124 = var1;
   }

   @Generated
   public float m_3378() {
      return this.f_10125;
   }
}
