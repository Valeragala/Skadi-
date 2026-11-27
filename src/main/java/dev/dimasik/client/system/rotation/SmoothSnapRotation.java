package dev.dimasik.client.system.rotation;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Rotation used by the Smooth and Snap Aura modes while the player is on the ground. */
public class SmoothSnapRotation extends RotationStrategy {
   private static final double MAX_YAW_STEP = 360.0;
   private static final double MAX_PITCH_STEP = 360.0;
   private static final float YAW_JITTER = 5.0F;
   private static final float PITCH_JITTER = 4.0F;
   private static final float FPS_SCALE = 20.0F;
   private static final double RANDOM_STEPS = 20.0;
   private static final double RANDOM_CENTER = 0.5;
   private static final double YAW_NOISE_DIVISOR = 900.0;
   private static final double PITCH_NOISE_DIVISOR = 100.0;

   public SmoothSnapRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.SLOW);
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f target) {
      double yawDelta = Mth.wrapDegrees(target.x - current.x);
      double pitchDelta = target.y - current.y;
      double distance = Math.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
      if (distance == 0.0) {
         return new Vector2f(current.x, current.y);
      }

      double maxYaw = MAX_YAW_STEP * Math.abs(yawDelta / distance);
      double maxPitch = MAX_PITCH_STEP * Math.abs(pitchDelta / distance);
      float yawStep = (float)Math.max(Math.min(yawDelta, maxYaw), -maxYaw);
      float pitchStep = (float)Math.max(Math.min(pitchDelta, maxPitch), -maxPitch);
      float yawJitter = !this.f_25114 ? this.m_4026(YAW_JITTER) : 0.0F;
      float pitchJitter = !this.f_25114 ? this.m_4026(PITCH_JITTER) : 0.0F;
      float yaw = current.x + yawStep + yawJitter;
      float pitch = current.y + pitchStep + pitchJitter;

      for (int index = 1; index <= (int)(Minecraft.getInstance().getFps() / FPS_SCALE + Math.random() * RANDOM_STEPS); index++) {
         if (Math.abs(yawStep) + Math.abs(pitchStep) > 1.0F) {
            yaw += (float)((Math.random() - RANDOM_CENTER) / YAW_NOISE_DIVISOR);
            pitch -= (float)(Math.random() / PITCH_NOISE_DIVISOR);
         }
         pitch = Math.max(-90.0F, Math.min(90.0F, pitch));
      }
      return new Vector2f(RotationSensitivity.quantize(yaw), RotationSensitivity.quantize(pitch));
   }
}
