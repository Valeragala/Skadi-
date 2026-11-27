package dev.dimasik.client.system.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Fast rotation used while flying with Elytra. */
public class ElytraRotation extends RotationStrategy {
   private static final float MAX_STEP = 999.0F;

   public ElytraRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.FAST);
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f target) {
      double yawDelta = Mth.wrapDegrees(target.x - current.x);
      double pitchDelta = target.y - current.y;
      float yawStep = (float)Math.max(Math.min(yawDelta, MAX_STEP), -MAX_STEP);
      float pitchStep = (float)Math.max(Math.min(pitchDelta, MAX_STEP), -MAX_STEP);
      float yaw = current.x + yawStep;
      float pitch = Math.max(-90.0F, Math.min(90.0F, current.y + pitchStep));
      return new Vector2f(RotationSensitivity.quantize(yaw), RotationSensitivity.quantize(pitch));
   }
}
