package dev.dimasik.client.system.aura;

import dev.dimasik.client.system.event.ClientEvent;


import lombok.Generated;

public final class CrystalAuraEvent implements ClientEvent {
   private final int f_6284;
   private boolean f_6285;

   @Generated
   public int m_2417() {
      return this.f_6284;
   }

   @Generated
   public void m_2418(boolean var1) {
      this.f_6285 = var1;
   }

   @Generated
   public boolean m_2419() {
      return this.f_6285;
   }

   public CrystalAuraEvent(int var1) {
      this.f_6284 = var1;
   }
}
