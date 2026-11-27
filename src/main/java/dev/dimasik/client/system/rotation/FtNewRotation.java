package dev.dimasik.client.system.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public final class FtNewRotation extends RotationStrategy {
   private static final float MAX_YAW_STEP = 42.0F;
   private static final float MAX_PITCH_STEP = 24.0F;

   public FtNewRotation() {
      super(null, Speed.SLOW);
   }

   public void track(AABB box, Vec3 eye) {
      if (box.contains(eye)) {
         setTargetPosition(eye);
         return;
      }
      // Follow the near side of the torso while keeping the aim point inside the box.
      setTargetPosition(new Vec3(
         Mth.clamp(eye.x, box.minX + box.getXsize() * 0.25, box.maxX - box.getXsize() * 0.25),
         Mth.clamp(eye.y, box.minY + box.getYsize() * 0.42, box.minY + box.getYsize() * 0.72),
         Mth.clamp(eye.z, box.minZ + box.getZsize() * 0.25, box.maxZ - box.getZsize() * 0.25)
      ));
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f desired) {
      float yawError = Mth.wrapDegrees(desired.x - current.x);
      float pitchError = desired.y - current.y;
      if (!m_7463() && targetPosition != null) {
         Vec3 offset = targetPosition.subtract(f_11537.player.getEyePosition());
         if (offset.horizontalDistanceSqr() < 1.0E-10) {
            yawError = 0.0F;
            if (Math.abs(offset.y) < 1.0E-5) pitchError = 0.0F;
         }
      }

      // A shared fraction keeps diagonal turns on course. Pitch has a lower speed limit.
      double ticksAtFullSpeed = Math.hypot(yawError / MAX_YAW_STEP, pitchError / MAX_PITCH_STEP);
      double error = Math.hypot(yawError, pitchError);
      if (error == 0.0) return new Vector2f(m_7463() ? desired : current);
      double fraction = Math.min(1.0, Math.min(1.0 / ticksAtFullSpeed, 0.42 + 1.5 / error));
      // Finish at the camera's exact angle even when its yaw crosses the +/-180 seam.
      if (m_7463() && fraction == 1.0) return new Vector2f(desired);
      double gain = RotationSensitivity.currentSensitivityGain();
      float yawStep = RotationSensitivity.quantizeWithGain((float)(yawError * fraction), gain);
      float pitchStep = RotationSensitivity.quantizeWithGain((float)(pitchError * fraction), gain);
      return new Vector2f(current.x + yawStep, Mth.clamp(current.y + pitchStep, -90.0F, 90.0F));
   }

   @Override
   public void m_1801() {
      setTargetPosition(null);
   }
}
