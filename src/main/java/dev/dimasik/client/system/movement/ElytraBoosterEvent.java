package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.world.entity.LivingEntity;

public class ElytraBoosterEvent implements ClientEvent {
   private LivingEntity f_16079;
   private float f_16080;
   private float f_16081;
   private float f_16082;

   @Generated
   public float m_5607() {
      return this.f_16082;
   }

   @Generated
   public LivingEntity m_5608() {
      return this.f_16079;
   }

   @Generated
   public void m_5609(float var1) {
      this.f_16080 = var1;
   }

   public ElytraBoosterEvent(float var1, float var2, float var3) {
      this(null, var1, var2, var3);
   }

   public ElytraBoosterEvent(LivingEntity var1, float var2, float var3, float var4) {
      this.f_16079 = var1;
      this.f_16080 = var2;
      this.f_16081 = var3;
      this.f_16082 = var4;
   }

   @Generated
   public void m_5610(LivingEntity var1) {
      this.f_16079 = var1;
   }

   @Generated
   public void m_5611(float var1) {
      this.f_16081 = var1;
   }

   @Generated
   public void m_5612(float var1) {
      this.f_16082 = var1;
   }

   @Generated
   public float m_5613() {
      return this.f_16081;
   }

   @Generated
   public float m_5614() {
      return this.f_16080;
   }
}
