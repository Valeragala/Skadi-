package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import java.security.SecureRandom;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** MainBLTEST aiming from Skadi DLC, adapted to Recode's rotation pipeline. */
public final class MainBLTestRotation extends RotationStrategy {
   private static final double[][] AIM_POINTS = {
      {0.0, 0.94, 0.0}, {0.0, 0.86, 0.0}, {0.0, 0.78, 0.0}, {0.0, 0.7, 0.0},
      {0.0, 0.62, 0.0}, {0.0, 0.54, 0.0}, {0.0, 0.46, 0.0},
      {0.24, 0.86, 0.0}, {-0.24, 0.86, 0.0}, {0.0, 0.86, 0.24}, {0.0, 0.86, -0.24},
      {0.24, 0.78, 0.24}, {0.24, 0.78, -0.24}, {-0.24, 0.78, 0.24}, {-0.24, 0.78, -0.24},
      {0.36, 0.7, 0.0}, {-0.36, 0.7, 0.0}, {0.0, 0.7, 0.36}, {0.0, 0.7, -0.36},
      {0.22, 0.62, 0.22}, {0.22, 0.62, -0.22}, {-0.22, 0.62, 0.22}, {-0.22, 0.62, -0.22}
   };
   private final Random random;
   private int returnTicks;

   public MainBLTestRotation(Vec3 targetPosition) {
      this(targetPosition, new SecureRandom());
   }

   MainBLTestRotation(Vec3 targetPosition, Random random) {
      super(targetPosition, Speed.SLOW);
      this.random = random;
   }

   @Override
   public Vector2f getTargetRotation() {
      return getTargetRotation(f_11537.player == null ? Vec3.ZERO : f_11537.player.getEyePosition());
   }

   public Vector2f getTargetRotation(Vec3 eye) {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      double reach = aura.getRotationReach();
      if (aura.shouldTrackMaceTarget() && f_11537.player != null) reach += f_11537.player.getEyeHeight();
      return getTargetRotation(eye, reach);
   }

   private Vector2f getTargetRotation(Vec3 eye, double reach) {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura.m_1114();
      if (target == null || f_11537.player == null) return super.getTargetRotation();
      Vec3 point = selectAimPoint(target.getBoundingBox(), target.getEyePosition(), eye,
            f_11537.player.getYRot(), f_11537.player.getXRot(),
            reach);
      Vec3 direction = point.subtract(eye);
      return new Vector2f((float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0),
            (float)-Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z))));
   }

   // DLC chooses the in-range preset needing the smallest turn, not the box centre.
   static Vec3 selectAimPoint(AABB box, Vec3 targetEye, Vec3 eye, float yaw, float pitch, double reach) {
      Vec3 center = box.getCenter();
      Vec3 best = targetEye;
      double bestAngle = Double.POSITIVE_INFINITY;
      for (double[] preset : AIM_POINTS) {
         Vec3 point = new Vec3(center.x + (box.maxX - box.minX) * 0.5 * preset[0],
               box.minY + (box.maxY - box.minY) * preset[1],
               center.z + (box.maxZ - box.minZ) * 0.5 * preset[2]);
         if (eye.distanceTo(point) > reach) continue;
         Vec3 direction = point.subtract(eye);
         float targetYaw = (float)Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0F;
         float targetPitch = (float)-Math.toDegrees(Math.atan2(direction.y, Math.hypot(direction.x, direction.z)));
         double angle = Math.hypot(Mth.wrapDegrees(targetYaw - yaw), targetPitch - pitch);
         if (angle < bestAngle) {
            bestAngle = angle;
            best = point;
         }
      }
      return best;
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f target) {
      if (f_11537.player == null) return new Vector2f(current);
      // RotationProcessor in DLC starts from the live player angles, not a cached result.
      current = new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      if (this.f_25114 || aura == null || !aura.m_776() || aura.m_1114() == null) {
         return returnToCamera(current, target);
      }
      this.returnTicks = 0;
      return calculateAim(current, target, aura.isMainBlAttackReady(),
            (System.nanoTime() - aura.getLastAuraAttackNanos()) / 1_000_000L,
            System.currentTimeMillis(), aura.getAuraHitCounter());
   }

   Vector2f calculateAim(Vector2f current, Vector2f target, boolean attackReady, long elapsedMillis, long now, int hitCounter) {
      float yawDelta = Mth.wrapDegrees(target.x - current.x);
      float pitchDelta = target.y - current.y;
      float distance = (float)Math.hypot(yawDelta, pitchDelta);
      float yawLimit = distance > 0.0F ? Math.abs(yawDelta / distance) * 180.0F : 0.0F;
      float pitchLimit = distance > 0.0F ? Math.abs(pitchDelta / distance) * 180.0F : 0.0F;
      float yawStep = Mth.clamp(yawDelta, -yawLimit, yawLimit);
      float pitchStep = Mth.clamp(pitchDelta, -pitchLimit, pitchLimit);

      if (attackReady) {
         return apply(current, current.x + yawStep, current.y + pitchStep, 360.0F);
      }

      float smoothing = elapsedMillis < 500L ? -0.2F : (random.nextBoolean() ? 0.4F : 0.2F);
      float yawPhase = (now % 2000L) / 75.0F;
      float pitchPhase = (now % 1000L) / 75.0F;
      float yawWave;
      float pitchWave;
      switch (hitCounter & 3) {
         case 0 -> { yawWave = (float)Math.cos(yawPhase); pitchWave = (float)Math.sin(pitchPhase); }
         case 1 -> { yawWave = (float)Math.sin(yawPhase); pitchWave = (float)Math.cos(pitchPhase); }
         case 2 -> { yawWave = (float)Math.sin(yawPhase); pitchWave = (float)-Math.cos(pitchPhase); }
         default -> { yawWave = (float)-Math.cos(yawPhase); pitchWave = (float)Math.sin(pitchPhase); }
      }

      float yaw = Mth.lerp(Mth.clamp(randomLerp(smoothing, smoothing + 0.2F), 0.0F, 1.0F), current.x, current.x + yawStep);
      float pitch = Mth.lerp(Mth.clamp(randomLerp(smoothing, smoothing + 0.2F), 0.0F, 1.0F), current.y, current.y + pitchStep);
      if (elapsedMillis < 1000L) {
         yaw += randomLerp(6.0F, 12.0F) * yawWave;
         pitch += randomLerp(2.0F, 4.0F) * pitchWave;
      }
      return apply(current, yaw, pitch, 360.0F);
   }

   private float randomLerp(float from, float to) {
      return Mth.lerp(random.nextFloat(), from, to);
   }

   public boolean isAligned(LivingEntity target, Vec3 eye, Vector2f rotation, double reach) {
      if (target == null || f_11537.player == null || f_11537.level == null) return false;
      return MainBLTestAttackAim.isAligned(eye, target.getBoundingBox(), rotation, reach,
            hit -> f_11537.level.clip(new ClipContext(eye, hit,
                  ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player)).getType() == HitResult.Type.MISS);
   }

   public Vector2f attackRotation(Vector2f current, Vec3 eye) {
      // Re-evaluate from the outgoing position when falling/cooldown readiness changes within this tick.
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      double reach = aura.getMainBlAttackReach();
      Vector2f preferred = calculateAim(current, getTargetRotation(eye, reach), true, 0L, 0L, 0);
      if (aura.m_1114() == null) return preferred;
      return MainBLTestAttackAim.resolve(eye, aura.m_1114().getBoundingBox(), reach, preferred,
            f_11537.options.sensitivity().get(), desired -> calculateAim(current, desired, true, 0L, 0L, 0))
            .orElse(preferred);
   }

   private Vector2f returnToCamera(Vector2f current, Vector2f camera) {
      // DLC's lookMode 1 waits one tick, blends on ticks 2..9, then finishes at resetSpeed 220.
      if (++this.returnTicks == 1) return current;
      float yaw = camera.x;
      float pitch = camera.y;
      if (this.returnTicks <= 9) {
         yaw = returnAngle(current.x, yaw);
         pitch = returnAngle(current.y, pitch);
      }
      return apply(current, yaw, pitch, 220.0F);
   }

   private float returnAngle(float start, float end) {
      float delta = Mth.wrapDegrees(end - start);
      if (Math.abs(delta) < 0.5F) return end;
      float stepped = Mth.wrapDegrees(start + delta * randomLerp(0.1F, 0.45F));
      float patched = quantizeRelative(start, stepped, f_11537.options.sensitivity().get());
      return Math.abs(Mth.wrapDegrees(end - patched)) < 0.5F ? end : patched;
   }

   private Vector2f apply(Vector2f current, float yaw, float pitch, float speed) {
      float yawDelta = Mth.wrapDegrees(yaw - current.x);
      float pitchDelta = Mth.clamp(pitch, -90.0F, 90.0F) - current.y;
      float distance = Math.abs(yawDelta) + Math.abs(pitchDelta);
      float yawLimit = distance == 0.0F ? 0.0F : Math.abs(yawDelta / distance) * speed;
      float pitchLimit = distance == 0.0F ? 0.0F : Math.abs(pitchDelta / distance) * speed;
      double sensitivity = f_11537.options.sensitivity().get();
      return new Vector2f(
            quantizeRelative(current.x, current.x + Mth.clamp(yawDelta, -yawLimit, yawLimit), sensitivity),
            Mth.clamp(quantizeRelative(current.y, current.y + Mth.clamp(pitchDelta, -pitchLimit, pitchLimit), sensitivity), -90.0F, 90.0F));
   }

   // Keep DLC's relative ceil quantization and constants; rounding absolute angles changes its steps.
   static float quantizeRelative(float previous, float desired, double sensitivity) {
      return MainBLTestAttackAim.quantizeRelative(previous, desired, sensitivity);
   }

   @Override
   public void m_1801() {
      this.returnTicks = 0;
   }
}

