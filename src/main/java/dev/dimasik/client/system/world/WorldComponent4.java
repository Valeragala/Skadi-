package dev.dimasik.client.system.world;

import dev.dimasik.client.system.animation.AnimationMath;
import dev.dimasik.client.system.animation.PositionAnimationController;

import net.minecraft.world.phys.Vec3;

public final class WorldComponent4 implements PositionAnimationController {
   private float f_5167;
   private float f_5168;
   private float f_5169;
   private float f_5170;
   private static final float f_5171 = 0.05F;
   private static final float f_5172 = 0.05F;
   private static final float f_5173 = 1.2F;
   private static final double f_5174 = 35.0;
   private static final double f_5175 = 42.0;
   private static final float f_5176 = 0.4F;

   public Vec3 m_2093(float var1) {
      return new Vec3(0.0, Math.sin(AnimationMath.m_4031(this.f_5169, this.f_5170, var1)) * f_5174 - f_5175, 0.0);
   }

   @Override
   public void m_2094() {
      this.f_5167 = f_5173;
   }

   public WorldComponent4() {
      this.f_5167 = f_5171;
   }

   @Override
   public void m_2095() {
      this.f_5167 = f_5172;
   }

   @Override
   public void m_2096() {
      this.m_2094();
   }

   @Override
   public void m_2097() {
      this.m_2094();
   }

   @Override
   public void m_2098() {
      this.f_5169 = this.f_5170;
      this.f_5170 = this.f_5170 + this.f_5168;
      this.f_5168 = this.f_5168 + (this.f_5167 - this.f_5168) * f_5176;
   }

   @Override
   public void m_2099() {
      this.m_2095();
   }
}
