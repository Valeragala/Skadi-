package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.rotation.RotationStrategy;

import dev.dimasik.client.system.rotation.RotationSensitivity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class AppleFarmerRotation extends RotationStrategy {
   private final Vector2f f_8254 = new Vector2f();
   private static final float f_8255 = -90.0F;
   private static final float f_8256 = 90.0F;
   private static final float f_8257 = 75.0F;
   private static final float f_8258 = 45.0F;
   private static final float f_8259 = -90.0F;
   private static final float f_8260 = 90.0F;

   @Override
   public Vector2f calculateRotation(Vector2f currentRotation, Vector2f targetRotation) {
      float var3 = Mth.wrapDegrees(targetRotation.x - currentRotation.x);
      float var4 = targetRotation.y - currentRotation.y;
      float var5 = f_8257;
      float var6 = f_8258;
      float var7 = currentRotation.x + Mth.clamp(var3, -var5, var5);
      float var8 = currentRotation.y + Mth.clamp(var4, -var6, var6);
      var8 = Mth.clamp(var8, f_8259, f_8260);
      return new Vector2f(RotationSensitivity.quantizeDelta(var7), RotationSensitivity.quantizeDelta(var8));
   }

   @Override
   public Vector2f getTargetRotation() {
      return new Vector2f(this.f_8254);
   }

   public AppleFarmerRotation() {
      super(Vec3.ZERO);
   }

   public void m_2950(float var1, float var2) {
      this.f_8254.set(Mth.wrapDegrees(var1), Mth.clamp(var2, f_8255, f_8256));
      this.f_25114 = false;
   }
}
