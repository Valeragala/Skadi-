package dev.dimasik.client.system.event;


import lombok.Generated;

public class BetterEvent extends CancellableEvent implements ClientEvent {
   private final float f_6280;
   private final float f_6281;
   private final int f_6282;
   private final boolean f_6283;

   @Generated
   public float m_2413() {
      return this.f_6280;
   }

   @Generated
   public float m_2414() {
      return this.f_6281;
   }

   @Generated
   public int m_2415() {
      return this.f_6282;
   }

   @Generated
   public BetterEvent(float var1, float var2, int var3, boolean var4) {
      this.f_6280 = var1;
      this.f_6281 = var2;
      this.f_6282 = var3;
      this.f_6283 = var4;
   }

   @Generated
   public boolean m_2416() {
      return this.f_6283;
   }
}
