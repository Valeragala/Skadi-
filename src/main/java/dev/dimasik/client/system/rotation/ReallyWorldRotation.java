package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import java.security.SecureRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class ReallyWorldRotation extends RotationStrategy {
   private static final SecureRandom RANDOM = new SecureRandom();
   private static final float MAX_STEP = 180.0F;

   public ReallyWorldRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.SLOW);
   }

   @Override
   public Vector2f getTargetRotation() {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura != null ? aura.m_1114() : null;
      if (target == null || f_11537.player == null) {
         return super.getTargetRotation();
      }

      Vec3 direction = target.getBoundingBox().getCenter().subtract(f_11537.player.getEyePosition());
      float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
      float pitch = Mth.clamp((float)-Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z))), -90.0F, 90.0F);
      return new Vector2f(yaw, pitch);
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f target) {
      float deltaYaw = Mth.wrapDegrees(target.x - current.x);
      float deltaPitch = target.y - current.y;
      float distance = (float)Math.max(Math.hypot(deltaYaw, deltaPitch), 1.0E-4);
      float maxYawStep = Math.abs(deltaYaw / distance) * MAX_STEP;
      float maxPitchStep = Math.abs(deltaPitch / distance) * MAX_STEP;
      float yawStep = Mth.clamp(deltaYaw, -maxYawStep, maxYawStep);
      float pitchStep = Mth.clamp(deltaPitch, -maxPitchStep, maxPitchStep);

      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      boolean attacking = aura != null && aura.isReallyWorldAttackReady();
      float factor = attacking ? 1.0F + RANDOM.nextFloat() * 0.2F : 1.0F;
      long time = System.currentTimeMillis();
      float yawOffset = attacking || f_25114 ? 0.0F : (float)(-3.0 * Math.cos(time / 90.0));
      float pitchOffset = attacking || f_25114 ? 0.0F : (float)(3.0 * Math.sin(time / 90.0));
      float yaw = current.x + yawStep * factor + yawOffset;
      float pitch = Mth.clamp(current.y + pitchStep * factor + pitchOffset, -90.0F, 90.0F);
      return new Vector2f(RotationSensitivity.quantize(yaw), RotationSensitivity.quantize(pitch));
   }
}
