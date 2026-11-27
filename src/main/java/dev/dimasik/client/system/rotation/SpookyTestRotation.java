package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * "СпукиТест" — порт {@code SPAngle} / "Спуки 1.21".
 *
 * <p>Каждый тик скорость плавно подстраивается под дистанцию и наличие луча до
 * хитбокса, а сама скорость дополнительно дрейфует на микроскопическую величину:
 * сначала {@code +3e-32}, затем {@code -3e-32}, и так по кругу, пока есть цель.
 * Как только луч уже внутри хитбокса, pitch удерживается ("pitch hold"), чтобы
 * прицел не проскакивал цель. После пропажи цели — быстрый smoothback к камере.
 */
public final class SpookyTestRotation extends RotationStrategy {
   /** Требуемый дрейф скорости за тик (ровно как в ТЗ). */
   private static final double SPEED_DRIFT = 3.0E-32;

   private static final float SMOOTHBACK_DONE_DEGREES = 1.0F;
   private static final long SMOOTHBACK_MAX_MS = 1500L;
   private static final float SMOOTHBACK_SPEED = 35.0F;

   private static final float PITCH_BASE_SPEED = 7.0F;
   private static final float PITCH_APPROACH = 0.35F;

   private float slowPitchTicks = 1.0F;
   private float slowYawTicks = 1.0F;

   private long smoothbackShakeStartMs = -1L;
   private boolean hadTarget;
   private boolean smoothbackActive;

   private float heldPitch;
   private boolean pitchHeld;
   private int heldTargetId = -1;

   private float yawVelocity;
   private float pitchVelocity;

   /** Накопленный дрейф скорости; чередует знак каждый тик. */
   private double speedDrift;
   private boolean driftPositive = true;

   public SpookyTestRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.SLOW);
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f targetRotation) {
      if (f_11537.player == null || f_11537.level == null) {
         return new Vector2f(current);
      }

      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura == null ? null : aura.m_1114();

      if (this.f_25114) {
         return this.processSmoothback(current, targetRotation);
      }

      if (aura != null && aura.m_776() && target != null) {
         this.smoothbackShakeStartMs = -1L;
         this.hadTarget = true;
         this.smoothbackActive = false;

         if (this.heldTargetId != target.getId()) {
            this.heldTargetId = target.getId();
            this.pitchHeld = false;
            this.yawVelocity = 0.0F;
            this.pitchVelocity = 0.0F;
         }

         float range = aura.getMainBlAttackReach();
         AABB hitbox = target.getBoundingBox();

         if (this.aimsAtBox(current, range, hitbox)) {
            this.heldPitch = current.y;
            this.pitchHeld = true;
            this.yawVelocity = Mth.lerp(0.4F, this.yawVelocity, 0.0F);
            this.pitchVelocity = Mth.lerp(0.4F, this.pitchVelocity, 0.0F);
            return new Vector2f(current);
         }

         Vector2f next = this.processSpooky121(current, targetRotation, aura, target, hitbox);
         return this.applyPitchHold(current, next, targetRotation, target, range, hitbox);
      }

      if (this.hadTarget) {
         this.hadTarget = false;
         this.smoothbackActive = true;
         this.smoothbackShakeStartMs = System.currentTimeMillis();
         this.pitchHeld = false;
         this.heldTargetId = -1;
         this.yawVelocity = 0.0F;
         this.pitchVelocity = 0.0F;
      }

      if (!this.smoothbackActive) {
         return new Vector2f(current);
      }

      return this.processSmoothback(current, DimasikClient.m_9057().m_9052().m_6342().getCameraRotation());
   }

   /** "Спуки 1.21": дистанционная скорость, сглаживание и синусоидальный дрейф прицела. */
   private Vector2f processSpooky121(Vector2f currentAngle, Vector2f targetAngle, Aura aura,
                                     LivingEntity target, AABB hitbox) {
      float yawDelta = Mth.wrapDegrees(targetAngle.x - currentAngle.x);
      float pitchDelta = targetAngle.y - currentAngle.y;

      float auraDistance = Math.max(aura.getMainBlAttackReach(), 0.1F);
      float distanceToTarget = (float) f_11537.player.position().distanceTo(target.position());
      float distanceFactor = Mth.clamp(0.3F + 0.7F * (distanceToTarget / auraDistance), 0.0F, 1.0F);

      boolean hasTrace = this.aimsAtBox(currentAngle, auraDistance, hitbox);

      if (hasTrace) {
         this.slowYawTicks = Mth.lerp(0.35F, this.slowYawTicks, 0.7F);
         this.slowPitchTicks = Mth.lerp(0.35F, this.slowPitchTicks, 0.5F);
      } else {
         this.slowYawTicks = Mth.lerp(0.35F, this.slowYawTicks, 1.0F);
         this.slowPitchTicks = Mth.lerp(0.35F, this.slowPitchTicks, 1.0F);
      }

      // +3e-32, затем -3e-32, затем снова +3e-32 ... пока есть цель.
      this.speedDrift = this.driftPositive ? SPEED_DRIFT : -SPEED_DRIFT;
      this.driftPositive = !this.driftPositive;

      float randomSpeedFactor = this.random(0.55F, 0.75F);
      double yawSpeed = (double) this.random(26.0F, 32.0F) * this.slowYawTicks + this.speedDrift;
      double pitchSpeed = (double) this.random(8.0F, 12.0F) * this.slowPitchTicks + this.speedDrift;

      long timeMs = System.currentTimeMillis();
      yawDelta += (float) (Math.cos(timeMs / 50.0) * (2.8F * distanceFactor));
      pitchDelta += (float) (Math.sin(timeMs / 60.0) * (4.2F * distanceFactor));

      double clampedYaw = Math.max(-yawSpeed, Math.min(yawSpeed, (double) yawDelta)) * randomSpeedFactor;
      double clampedPitch = Math.max(-pitchSpeed, Math.min(pitchSpeed, (double) pitchDelta))
            * randomSpeedFactor * (hasTrace ? 0.6F : 1.0F);

      return new Vector2f(
            currentAngle.x + (float) clampedYaw,
            Mth.clamp(currentAngle.y + (float) clampedPitch, -89.5F, 89.5F)
      );
   }

   /** Держит pitch, как только луч попал в хитбокс, чтобы не проскочить цель. */
   private Vector2f applyPitchHold(Vector2f currentAngle, Vector2f nextAngle, Vector2f targetAngle,
                                   LivingEntity target, float range, AABB hitbox) {
      float distanceFactor = this.distanceFactor(target);
      float response = Mth.clamp(0.22F + 0.28F * distanceFactor, 0.25F, 0.85F);

      float yawTarget = Mth.wrapDegrees(nextAngle.x - currentAngle.x);
      this.yawVelocity = Mth.lerp(response, this.yawVelocity, yawTarget);
      float newYaw = currentAngle.x + this.yawVelocity;

      float frozenPitch = this.pitchHeld ? this.heldPitch : currentAngle.y;
      if (this.aimsAtBox(new Vector2f(newYaw, frozenPitch), range, hitbox)) {
         this.heldPitch = frozenPitch;
         this.pitchHeld = true;
         this.pitchVelocity = Mth.lerp(0.4F, this.pitchVelocity, 0.0F);
         return new Vector2f(newYaw, frozenPitch);
      }

      float remaining = Mth.wrapDegrees(targetAngle.y - currentAngle.y);
      float maxSpeed = PITCH_BASE_SPEED * distanceFactor;
      float desired = Mth.clamp(remaining * PITCH_APPROACH, -maxSpeed, maxSpeed);

      this.pitchVelocity = Mth.lerp(response, this.pitchVelocity, desired);
      float newPitch = Mth.clamp(currentAngle.y + this.pitchVelocity, -89.5F, 89.5F);

      this.heldPitch = newPitch;
      this.pitchHeld = true;
      return new Vector2f(newYaw, newPitch);
   }

   private boolean aimsAtBox(Vector2f angle, float range, AABB box) {
      if (f_11537.player == null || box == null) {
         return false;
      }
      Vec3 eye = f_11537.player.getEyePosition();
      double yaw = Math.toRadians(angle.x);
      double pitch = Math.toRadians(angle.y);
      double horizontal = Math.cos(pitch);
      Vec3 direction = new Vec3(-Math.sin(yaw) * horizontal, -Math.sin(pitch), Math.cos(yaw) * horizontal);
      return box.clip(eye, eye.add(direction.scale(range))).isPresent();
   }

   private float distanceFactor(LivingEntity target) {
      float distance = f_11537.player.distanceTo(target);
      return Mth.clamp(3.5F / Math.max(distance, 0.75F), 0.4F, 2.2F);
   }

   /** Возврат к камере игрока после пропажи цели (порт SPAngle#processSmoothback). */
   private Vector2f processSmoothback(Vector2f currentAngle, Vector2f cameraRotation) {
      if (this.smoothbackShakeStartMs < 0L) {
         this.smoothbackShakeStartMs = System.currentTimeMillis();
      }

      float yawDelta = Mth.wrapDegrees(cameraRotation.x - currentAngle.x);
      float pitchDelta = cameraRotation.y - currentAngle.y;
      float difference = Math.max((float) Math.hypot(Math.abs(yawDelta), Math.abs(pitchDelta)), 1.0E-4F);

      boolean timedOut = System.currentTimeMillis() - this.smoothbackShakeStartMs > SMOOTHBACK_MAX_MS;
      if (difference <= SMOOTHBACK_DONE_DEGREES || timedOut) {
         this.smoothbackActive = false;
         this.smoothbackShakeStartMs = -1L;
         return new Vector2f(currentAngle.x + yawDelta, cameraRotation.y);
      }

      float straightLineYaw = Math.abs(yawDelta / difference) * SMOOTHBACK_SPEED;
      float straightLinePitch = Math.abs(pitchDelta / difference) * SMOOTHBACK_SPEED;

      return new Vector2f(
            Mth.lerp(1.0F, currentAngle.x, currentAngle.x + Mth.clamp(yawDelta, -straightLineYaw, straightLineYaw)),
            Mth.lerp(1.0F, currentAngle.y, currentAngle.y + Mth.clamp(pitchDelta, -straightLinePitch, straightLinePitch))
      );
   }

   /** Attack gate: the rotation that was actually sent must reach the hitbox. */
   public boolean isAligned(LivingEntity target, Vec3 eye, Vector2f rotation, double reach) {
      if (target == null || eye == null || rotation == null || f_11537.level == null) {
         return false;
      }
      return HitboxAimPoint.rayIntersection(eye, rotation, target.getBoundingBox(), reach)
            .filter(hit -> f_11537.level.clip(new ClipContext(eye, hit,
                  ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player)).getType() == HitResult.Type.MISS)
            .isPresent();
   }

   @Override
   public void m_1801() {
      this.hadTarget = false;
      this.smoothbackActive = false;
      this.smoothbackShakeStartMs = -1L;
      this.pitchHeld = false;
      this.heldTargetId = -1;
      this.heldPitch = 0.0F;
      this.yawVelocity = 0.0F;
      this.pitchVelocity = 0.0F;
      this.slowYawTicks = 1.0F;
      this.slowPitchTicks = 1.0F;
      this.speedDrift = 0.0;
      this.driftPositive = true;
   }

   private float random(float min, float max) {
      return min + (float) Math.random() * (max - min);
   }
}
