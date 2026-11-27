package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * Spooky Duel — порт {@code USpookyTimeRotation} из Toshiba. Полностью
 * self-contained: цель берётся из {@link Aura#m_1114()}, прицел ведёт сама
 * ротация, а аура только решает, когда бить.
 */
public final class SpookyDuelRotation extends RotationStrategy {
   private static final float DISTANCE_LIMIT = 2.7F;
   private static final long MIN_ADJUST_INTERVAL = 240_000L;
   private static final long MAX_ADJUST_INTERVAL = 420_000L;
   private static final float ADJUST_AMOUNT_MIN = 0.5F;
   private static final float ADJUST_AMOUNT_MAX = 1.5F;

   private static final double[][] SPOOKY_PRESET = {
         {0.0, 0.94, 0.0}, {0.0, 0.86, 0.0}, {0.0, 0.78, 0.0}, {0.0, 0.7, 0.0},
         {0.0, 0.62, 0.0}, {0.0, 0.54, 0.0}, {0.0, 0.46, 0.0},
         {0.24, 0.86, 0.0}, {-0.24, 0.86, 0.0}, {0.0, 0.86, 0.24}, {0.0, 0.86, -0.24},
         {0.24, 0.78, 0.24}, {0.24, 0.78, -0.24}, {-0.24, 0.78, 0.24}, {-0.24, 0.78, -0.24},
         {0.36, 0.7, 0.0}, {-0.36, 0.7, 0.0}, {0.0, 0.7, 0.36}, {0.0, 0.7, -0.36},
         {0.22, 0.62, 0.22}, {0.22, 0.62, -0.22}, {-0.22, 0.62, 0.22}, {-0.22, 0.62, -0.22}
   };

   // ── Speed range drift ─────────────────────────────────────────────────────
   private float currentYawMin = 34.0F;
   private float currentYawMax = 37.0F;
   private float currentPitchMin = 18.0F;
   private float currentPitchMax = 20.0F;
   private long nextAdjustTime = System.currentTimeMillis() + randomAdjustInterval();

   // ── Smooth-back to the camera ─────────────────────────────────────────────
   private static final long SMOOTHBACK_DURATION_MS = 100L;
   private long smoothbackShakeStartMs = -1L;
   private float releaseFromYaw;
   private float releaseFromPitch;
   private boolean hasReleaseFrom;
   private float releaseToYaw;
   private float releaseToPitch;
   private boolean hasReleaseTo;

   // ── Target / acquisition state ────────────────────────────────────────────
   private LivingEntity trackedTarget;
   private float startYaw;
   private float startPitch;
   private float targetStartYaw;
   private float targetStartPitch;
   private float initialRotationDistance;
   private boolean hasRotationStart;

   // ── Aim noise ─────────────────────────────────────────────────────────────
   private Vec3 aimOffset = Vec3.ZERO;
   private float speedNoiseYaw = 1.0F;
   private float speedNoisePitch = 1.0F;
   private int noiseTick;
   private static final float AIM_OFFSET_RANGE = 0.08F;
   private static final float SPEED_NOISE_RANGE = 0.10F;
   private static final int NOISE_UPDATE_INTERVAL = 3;
   private static final float JITTER_YAW_AMP = 6.0F;
   private static final float JITTER_PITCH_AMP = 2.0F;
   private static final long JITTER_PERIOD_MS = 65L;

   public SpookyDuelRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.SLOW);
   }

   private static long randomAdjustInterval() {
      return MIN_ADJUST_INTERVAL + (long) (Math.random() * (MAX_ADJUST_INTERVAL - MIN_ADJUST_INTERVAL));
   }

   private static float randomValue(float min, float max) {
      return min + ThreadLocalRandom.current().nextFloat() * (max - min);
   }

   private void adjustSpeedRangesIfNeeded() {
      long now = System.currentTimeMillis();
      if (now >= this.nextAdjustTime) {
         float yawDelta = randomValue(ADJUST_AMOUNT_MIN, ADJUST_AMOUNT_MAX);
         float pitchDelta = randomValue(ADJUST_AMOUNT_MIN, ADJUST_AMOUNT_MAX);
         if (Math.random() < 0.5) {
            yawDelta = -yawDelta;
         }
         if (Math.random() < 0.5) {
            pitchDelta = -pitchDelta;
         }

         this.currentYawMin = Math.max(30.0F, Math.min(40.0F, this.currentYawMin + yawDelta));
         this.currentYawMax = Math.max(30.0F, Math.min(40.0F, this.currentYawMax + yawDelta));
         this.currentPitchMin = Math.max(15.0F, Math.min(25.0F, this.currentPitchMin + pitchDelta));
         this.currentPitchMax = Math.max(15.0F, Math.min(25.0F, this.currentPitchMax + pitchDelta));

         if (this.currentYawMin > this.currentYawMax) {
            float tmp = this.currentYawMin;
            this.currentYawMin = this.currentYawMax;
            this.currentYawMax = tmp;
         }
         if (this.currentPitchMin > this.currentPitchMax) {
            float tmp = this.currentPitchMin;
            this.currentPitchMin = this.currentPitchMax;
            this.currentPitchMax = tmp;
         }

         this.nextAdjustTime = now + randomAdjustInterval();
      }
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f targetRotation) {
      if (f_11537.player == null) {
         return new Vector2f(current);
      }
      if (this.f_25114) {
         return this.smoothBack(current, targetRotation);
      }

      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura == null ? null : aura.m_1114();
      if (target == null) {
         this.resetState();
         return new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      }

      // A live rotation cancels any pending return.
      this.smoothbackShakeStartMs = -1L;
      this.hasReleaseFrom = false;
      this.hasReleaseTo = false;

      float attackDist = aura.attackReach();
      float rotateDist = aura.m_1021().m_8768();
      boolean maceTracking = aura.shouldTrackMaceTarget();
      float trackingDist = maceTracking
            ? Math.max(attackDist + rotateDist, aura.getRotationReach() + f_11537.player.getEyeHeight())
            : attackDist + rotateDist;
      boolean throughWalls = aura.f_738.m_7145("Обход через стены");
      Vec3 point = this.selectAimPoint(target, trackingDist, throughWalls);
      if (point == null) {
         return new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      }

      Vec3 eyePos = f_11537.player.getEyePosition();
      float distanceToTarget = (float) eyePos.distanceTo(point);
      if (!maceTracking && distanceToTarget >= DISTANCE_LIMIT) {
         return new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      }

      boolean canAttack = distanceToTarget <= attackDist;

      this.adjustSpeedRangesIfNeeded();

      this.noiseTick++;
      if (this.noiseTick % NOISE_UPDATE_INTERVAL == 0) {
         this.speedNoiseYaw = 1.0F + randomValue(-SPEED_NOISE_RANGE, SPEED_NOISE_RANGE);
         this.speedNoisePitch = 1.0F + randomValue(-SPEED_NOISE_RANGE, SPEED_NOISE_RANGE);
      }

      Vec3 adjustedPoint = point.add(this.aimOffset);
      Vec3 directionVec = adjustedPoint.subtract(eyePos);
      float targetYaw = (float) Math.toDegrees(Math.atan2(-directionVec.x, directionVec.z));
      float targetPitch = (float) Mth.clamp(
            -Math.toDegrees(Math.atan2(directionVec.y, Math.hypot(directionVec.x, directionVec.z))),
            -90.0, 90.0
      );

      float currentYaw = f_11537.player.getYRot();
      float currentPitch = f_11537.player.getXRot();

      boolean isNewRotation = false;
      if (this.trackedTarget != target) {
         isNewRotation = true;
      } else if (!this.hasRotationStart) {
         isNewRotation = true;
      } else {
         float yawShift = Math.abs(Mth.wrapDegrees(targetYaw - this.targetStartYaw));
         float pitchShift = Math.abs(targetPitch - this.targetStartPitch);
         if (yawShift > 8.0F || pitchShift > 5.0F) {
            isNewRotation = true;
         }
      }

      if (isNewRotation) {
         this.trackedTarget = target;
         this.startYaw = currentYaw;
         this.startPitch = currentPitch;
         this.targetStartYaw = targetYaw;
         this.targetStartPitch = targetPitch;
         this.hasRotationStart = true;

         float startDeltaYaw = Mth.wrapDegrees(targetYaw - this.startYaw);
         float startDeltaPitch = targetPitch - this.startPitch;
         this.initialRotationDistance = (float) Math.max(
               Math.hypot(Math.abs(startDeltaYaw), Math.abs(startDeltaPitch)), 1e-4
         );

         this.aimOffset = new Vec3(
               randomValue(-AIM_OFFSET_RANGE, AIM_OFFSET_RANGE),
               randomValue(-AIM_OFFSET_RANGE * 0.5F, AIM_OFFSET_RANGE * 0.5F),
               randomValue(-AIM_OFFSET_RANGE, AIM_OFFSET_RANGE)
         );
      }

      float deltaYaw = Mth.wrapDegrees(targetYaw - currentYaw);
      float deltaPitch = targetPitch - currentPitch;

      float currentDeltaYaw = Mth.wrapDegrees(targetYaw - currentYaw);
      float currentDeltaPitch = targetPitch - currentPitch;
      float currentDistance = (float) Math.max(
            Math.hypot(Math.abs(currentDeltaYaw), Math.abs(currentDeltaPitch)), 1e-4
      );

      float rotationProgress = this.initialRotationDistance > 1e-4
            ? Mth.clamp(1.0F - (currentDistance / this.initialRotationDistance), 0.0F, 1.0F)
            : 1.0F;

      float maxDist = trackingDist + 2.0F;
      float distanceFactor = 1.0F - Mth.clamp(distanceToTarget / maxDist, 0.0F, 1.0F);

      float combinedProgress = rotationProgress * 0.65F + distanceFactor * 0.35F;
      combinedProgress = Mth.clamp(combinedProgress, 0.0F, 1.0F);
      float easedProgress = combinedProgress * combinedProgress * (3.0F - 2.0F * combinedProgress);

      float baseYawSpeed = randomValue(this.currentYawMin, this.currentYawMax);
      float basePitchSpeed = randomValue(this.currentPitchMin, this.currentPitchMax);

      float speedMultiplier = 1.0F + 1.2F * easedProgress;
      if (!canAttack) {
         speedMultiplier *= 0.7F;
      }

      float yawMaxSpeed = baseYawSpeed * speedMultiplier * this.speedNoiseYaw;
      float pitchMaxSpeed = basePitchSpeed * speedMultiplier * this.speedNoisePitch;

      if (rotationProgress > 0.88F) {
         float precisionFactor = 1.0F - (rotationProgress - 0.88F) / 0.12F * 0.35F;
         yawMaxSpeed *= Math.max(precisionFactor, 0.65F);
         pitchMaxSpeed *= Math.max(precisionFactor, 0.65F);
      }

      // Jitter only while not attacking and while moving.
      boolean w = f_11537.options.keyUp.isDown();
      boolean s = f_11537.options.keyDown.isDown();
      boolean a = f_11537.options.keyLeft.isDown();
      boolean d = f_11537.options.keyRight.isDown();
      float forwardInput = (w ? 1.0F : 0.0F) - (s ? 1.0F : 0.0F);
      float strafeInput = (a ? 1.0F : 0.0F) - (d ? 1.0F : 0.0F);
      boolean isMoving = forwardInput != 0.0F || strafeInput != 0.0F;

      float jitterYaw = 0.0F;
      float jitterPitch = 0.0F;
      if (!canAttack && isMoving) {
         long time = System.currentTimeMillis();
         jitterYaw = (float) (JITTER_YAW_AMP * Math.sin(time / (double) JITTER_PERIOD_MS));
         jitterPitch = (float) (JITTER_PITCH_AMP * Math.cos(time / (double) JITTER_PERIOD_MS));
      }

      float newYaw = currentYaw + Mth.clamp(deltaYaw, -yawMaxSpeed, yawMaxSpeed) + jitterYaw;
      float newPitch = Mth.clamp(
            currentPitch + Mth.clamp(deltaPitch, -pitchMaxSpeed, pitchMaxSpeed) + jitterPitch,
            -90.0F, 90.0F
      );

      // URotations.updateRotation clamps the final delta (jitter included) to the turn speed.
      newYaw = currentYaw + Mth.clamp(Mth.wrapDegrees(newYaw - currentYaw), -yawMaxSpeed, yawMaxSpeed);
      newPitch = currentPitch + Mth.clamp(newPitch - currentPitch, -pitchMaxSpeed, pitchMaxSpeed);

      // Mouse-consistent steps (URotations handled this on the Toshiba side).
      newYaw = currentYaw + RotationSensitivity.quantizeDelta(newYaw - currentYaw);
      newPitch = currentPitch + RotationSensitivity.quantizeDelta(newPitch - currentPitch);

      return new Vector2f(newYaw, Mth.clamp(newPitch, -90.0F, 90.0F));
   }

   /** Порт {@code USpookyTimeRotation.smoothBack}: возврат прицела к камере. */
   private Vector2f smoothBack(Vector2f current, Vector2f camera) {
      float currentYaw = f_11537.player.getYRot();
      float currentPitch = f_11537.player.getXRot();

      if (this.smoothbackShakeStartMs < 0L) {
         this.smoothbackShakeStartMs = System.currentTimeMillis();
         this.releaseFromYaw = currentYaw;
         this.releaseFromPitch = currentPitch;
         this.hasReleaseFrom = true;
         this.releaseToYaw = camera.x;
         this.releaseToPitch = camera.y;
         this.hasReleaseTo = true;
      } else if (this.hasReleaseTo) {
         this.releaseToYaw = camera.x;
         this.releaseToPitch = camera.y;
      }

      float toYaw = this.hasReleaseTo ? this.releaseToYaw : camera.x;
      float toPitch = this.hasReleaseTo ? this.releaseToPitch : camera.y;

      float t = this.smoothbackShakeStartMs >= 0L
            ? Mth.clamp((float) (System.currentTimeMillis() - this.smoothbackShakeStartMs) / SMOOTHBACK_DURATION_MS, 0.0F, 1.0F)
            : 1.0F;

      float tEased = 1.0F - (float) Math.pow(1.0F - t, 3.0);

      float deltaYaw = Mth.wrapDegrees(toYaw - currentYaw);
      float deltaPitch = toPitch - currentPitch;
      float hypot = (float) Math.max(Math.hypot(Math.abs(deltaYaw), Math.abs(deltaPitch)), 1e-4);

      float yawSpeed = Mth.lerp(tEased, 18.0F, 35.0F);
      float pitchSpeed = Mth.lerp(tEased, 16.0F, 28.0F);

      float maxYaw = Math.abs(deltaYaw / hypot) * yawSpeed;
      float maxPitch = Math.abs(deltaPitch / hypot) * pitchSpeed;

      float lerpK = Mth.lerp(tEased, 0.28F, 0.35F);

      float newYaw = Mth.lerp(lerpK, currentYaw, currentYaw + Mth.clamp(deltaYaw, -maxYaw, maxYaw));
      float newPitch = Mth.clamp(
            Mth.lerp(lerpK, currentPitch, currentPitch + Mth.clamp(deltaPitch, -maxPitch, maxPitch)),
            -90.0F, 90.0F
      );

      if (this.smoothbackShakeStartMs >= 0L && this.hasReleaseFrom) {
         newYaw = Mth.rotLerp(tEased, this.releaseFromYaw, newYaw);
         newPitch = Mth.lerp(tEased, this.releaseFromPitch, newPitch);

         if (t >= 1.0F) {
            this.hasReleaseFrom = false;
            this.hasReleaseTo = false;
         }
      }

      boolean done = t >= 1.0F && Math.abs(deltaYaw) < 1.0F && Math.abs(deltaPitch) < 1.0F;
      if (done) {
         return new Vector2f(camera);
      }

      newYaw = currentYaw + RotationSensitivity.quantizeDelta(newYaw - currentYaw);
      newPitch = currentPitch + RotationSensitivity.quantizeDelta(newPitch - currentPitch);
      return new Vector2f(newYaw, Mth.clamp(newPitch, -90.0F, 90.0F));
   }

   /** Порт {@code AttackAura.getAttackPoint}: ближайший валидный пресет хитбокса. */
   private Vec3 selectAimPoint(LivingEntity target, float range, boolean throughWalls) {
      AABB box = target.getBoundingBox();
      Vec3 center = box.getCenter();
      Vec3 eyePos = f_11537.player.getEyePosition();
      List<Vec3> candidates = new ArrayList<>();
      double halfX = (box.maxX - box.minX) * 0.5;
      double halfZ = (box.maxZ - box.minZ) * 0.5;
      double heightY = box.maxY - box.minY;

      for (double[] preset : SPOOKY_PRESET) {
         Vec3 p = new Vec3(
               center.x + halfX * preset[0],
               box.minY + heightY * preset[1],
               center.z + halfZ * preset[2]
         );
         if (this.isValidPoint(p, range, throughWalls)) {
            candidates.add(p);
         }
      }

      if (candidates.isEmpty()) {
         return target.getEyePosition();
      }

      float currentYaw = f_11537.player.getYRot();
      float currentPitch = f_11537.player.getXRot();
      Vec3 best = null;
      double bestAngle = Double.MAX_VALUE;
      for (Vec3 p : candidates) {
         Vec3 dir = p.subtract(eyePos);
         float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
         float pitch = (float) Math.toDegrees(-Math.atan2(dir.y, Math.hypot(dir.x, dir.z)));
         double angle = Math.hypot(Mth.wrapDegrees(yaw - currentYaw), pitch - currentPitch);
         if (angle < bestAngle) {
            bestAngle = angle;
            best = p;
         }
      }
      return best != null ? best : target.getEyePosition();
   }

   private boolean isValidPoint(Vec3 point, float range, boolean ignoreWalls) {
      Vec3 eyePos = f_11537.player.getEyePosition();
      if (eyePos.distanceTo(point) > range) {
         return false;
      }
      if (!ignoreWalls) {
         return f_11537.level.clip(new ClipContext(
               eyePos, point, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player
         )).getType() == HitResult.Type.MISS;
      }
      return true;
   }

   private void resetState() {
      this.smoothbackShakeStartMs = -1L;
      this.hasReleaseFrom = false;
      this.hasReleaseTo = false;
      this.hasRotationStart = false;
      this.trackedTarget = null;
      this.aimOffset = Vec3.ZERO;
      this.speedNoiseYaw = 1.0F;
      this.speedNoisePitch = 1.0F;
      this.noiseTick = 0;
   }

   @Override
   public void m_1801() {
      this.resetState();
   }
}

