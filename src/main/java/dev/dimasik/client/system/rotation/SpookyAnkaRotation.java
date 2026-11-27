package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.system.aura.AuraEvent2;

import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * Spooky Anka — порт {@code USpooky2Rotation} из Toshiba (LegitRotation +
 * aim-point машинерия). Цель берётся из {@link Aura#m_1114()}; крит-тайминг
 * живёт в {@link Spooky2CritSystem}, а строгий гейт удара — в
 * {@link #isAimReady(LivingEntity, float)}.
 *
 * <p>Стратегия: locked-aim mini-tracking, anchor HEAD ↔ CHEST, wobble,
 * close-range tracking, engage ease-in, IIR anti-jerk, confirm-gate, retreat
 * к камере при потере цели и step-out из хитбокса.
 */
public final class SpookyAnkaRotation extends RotationStrategy {
   // ── Rotation accumulators ─────────────────────────────────────────────────
   private float adjYaw;
   private float adjPitch;
   private float smoothPrevYawShift;
   private float smoothPrevPitchShift;

   // ── Engage ────────────────────────────────────────────────────────────────
   private int engageTicks;
   private static final int ENGAGE_DURATION_TICKS = 5;
   private static final float ENGAGE_START_FACTOR = 0.78F;

   // ── Locked-aim + confirmation ─────────────────────────────────────────────
   private Vec3 lockedHitOffset = null;
   private int lockedTargetId = -1;
   private int lockEvaluatedAge = -1;
   private Vec3 lockEvaluatedAtPlayerPos = null;
   private int confirmedTicks = 0;
   private static final int MIN_CONFIRM_TICKS = 2;
   private static final int LOCK_REEVAL_INTERVAL = 4;
   private static final double LOCK_REEVAL_MOVE_DIST = 0.4;

   // ── Anchor swap (HEAD ↔ CHEST) ────────────────────────────────────────────
   private static final int ANCHOR_HEAD = 0;
   private static final int ANCHOR_CHEST = 1;
   private int anchorMode = ANCHOR_CHEST;
   private int hitsOnCurrentAnchor = 0;
   private int currentAnchorThreshold = 8;
   private boolean requestAnchorRepick = false;
   private static final int ANCHOR_HITS_MIN = 7;
   private static final int ANCHOR_HITS_MAX = 9;

   // ── Human attention jitter ────────────────────────────────────────────────
   private float trackAdjJitter = 0.0F;
   private int trackJitterRerollAtAge = -1;

   // ── Aim wobble ────────────────────────────────────────────────────────────
   private long wobbleEpochMs = 0L;
   private double wobbleFreqX = 0.55, wobbleFreqY = 0.73, wobbleFreqZ = 0.41;
   private double wobblePhaseX = 0.0, wobblePhaseY = 0.0, wobblePhaseZ = 0.0;
   private double wobbleSignX = 1.0, wobbleSignY = 1.0, wobbleSignZ = 1.0;
   private double prevWobbleFreqX = 0.0, prevWobbleFreqY = 0.0, prevWobbleFreqZ = 0.0;
   private static final double WOBBLE_AMP_X_FRACT = 0.18;
   private static final double WOBBLE_AMP_Y = 0.07;
   private static final double WOBBLE_AMP_Z_FRACT = 0.18;
   private static final double WOBBLE_BBOX_MARGIN = 0.04;

   // ── Close-range tracking ──────────────────────────────────────────────────
   private static final double CLOSE_TRACK_RANGE = 4.0;
   private static final double CLOSE_TRACK_CENTER_BIAS_RANGE = 1.8;
   private static final double CLOSE_RANGE_WOBBLE_FACTOR = 0.6;

   // ── Predict-lead ──────────────────────────────────────────────────────────
   private Vec3 prevTargetPos = null;
   private int prevTargetPosId = -1;

   // ── Retreat ───────────────────────────────────────────────────────────────
   private boolean retreatActive = false;
   private int retreatTicks = 0;
   private float retreatPrevYawStep = 0.0F;
   private float retreatPrevPitchStep = 0.0F;
   private boolean engagementClearedForRetreat = false;
   private static final int RETREAT_MAX_TICKS = 60;
   private static final float RETREAT_DONE_EPS = 0.6F;
   private static final float RETREAT_EASE = 0.18F;
   private static final float RETREAT_START_FACTOR = 0.35F;
   private static final int RETREAT_EASE_IN_TICKS = 6;
   private static final float RETREAT_MAX_STEP_YAW = 14.0F;
   private static final float RETREAT_MAX_STEP_PITCH = 10.0F;

   // ── LegitRotation-константы ───────────────────────────────────────────────
   private static final float YAW_SPEED_BASE = 35.0F;
   private static final float YAW_SPEED_MAX = 50.0F;
   private static final float PITCH_SPEED_BASE = 30.0F;
   private static final float PITCH_SPEED_MAX = 42.0F;
   private static final float URGENT_SPEED_MULT = 1.25F;
   private static final float URGENT_CATCHUP_MULT = 1.4F;
   private static final float SAFE_MAX_DELTA_PER_TICK_YAW = 75.0F;
   private static final float SAFE_MAX_DELTA_PER_TICK_PITCH = 60.0F;
   private static final float SMOOTH_ALPHA_FAR_BIG = 0.85F;
   private static final float SMOOTH_ALPHA_FAR_MID = 0.55F;
   private static final float SMOOTH_ALPHA_FAR_SMALL = 0.40F;
   private static final float SMOOTH_ALPHA_CLOSE_BIG = 0.92F;
   private static final float SMOOTH_ALPHA_CLOSE_MID = 0.80F;
   private static final float SMOOTH_ALPHA_CLOSE_SMALL = 0.70F;

   /** Прицел ещё не подтверждён (raycast не в bbox), но цель есть. */
   private boolean urgentSearch = false;

   public SpookyAnkaRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.SLOW);
   }

   // ── Публичный API ─────────────────────────────────────────────────────────

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f targetRotation) {
      if (f_11537.player == null || f_11537.level == null) {
         return new Vector2f(current);
      }
      if (this.f_25114) {
         return this.smoothBack(current, targetRotation);
      }

      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura == null ? null : aura.m_1114();
      if (target == null) {
         return new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      }

      float attackDist = aura.attackReach();
      float trackingDist = aura.shouldTrackMaceTarget()
            ? Math.max(attackDist, aura.getRotationReach() + f_11537.player.getEyeHeight()) : attackDist;
      boolean throughWalls = aura.f_738.m_7145("Обход через стены");

      this.retreatActive = false;
      this.engagementClearedForRetreat = false;

      this.updateEngage();
      this.updateHumanAttention();
      this.updateSpookyLock(target, trackingDist, throughWalls);
      this.updateSpookyConfirmation(target, attackDist);

      Vector2f result = this.applyRotation(target, target.getEyePosition());
      this.prevTargetPos = posOf(target);
      this.prevTargetPosId = target.getId();
      return result;
   }

   /** Хук выполненного удара: счёт ударов по якорю + HEAD ↔ CHEST. */
   public void onAttack() {
      this.hitsOnCurrentAnchor++;
      if (this.hitsOnCurrentAnchor >= this.currentAnchorThreshold) {
         this.anchorMode = this.anchorMode == ANCHOR_HEAD ? ANCHOR_CHEST : ANCHOR_HEAD;
         this.hitsOnCurrentAnchor = 0;
         this.currentAnchorThreshold = ANCHOR_HITS_MIN
               + ThreadLocalRandom.current().nextInt(ANCHOR_HITS_MAX - ANCHOR_HITS_MIN + 1);
         this.requestAnchorRepick = true;
         this.rerollWobblePattern();
      }
   }

   public void reset() {
      this.clearEngagement();
      this.finishRetreat();
      this.engagementClearedForRetreat = false;
   }

   @Override
   public void m_1801() {
      this.reset();
   }

   private void clearEngagement() {
      this.adjYaw = 0.0F;
      this.adjPitch = 0.0F;
      this.smoothPrevYawShift = 0.0F;
      this.smoothPrevPitchShift = 0.0F;
      this.engageTicks = 0;
      this.resetSpookyLock();
      this.hitsOnCurrentAnchor = 0;
      this.currentAnchorThreshold = ANCHOR_HITS_MIN
            + ThreadLocalRandom.current().nextInt(ANCHOR_HITS_MAX - ANCHOR_HITS_MIN + 1);
      this.anchorMode = ThreadLocalRandom.current().nextBoolean() ? ANCHOR_HEAD : ANCHOR_CHEST;
      this.rerollWobblePattern();
      this.requestAnchorRepick = true;
      this.trackAdjJitter = 0.0F;
      this.trackJitterRerollAtAge = -1;
      this.urgentSearch = false;
      this.prevTargetPos = null;
      this.prevTargetPosId = -1;
   }

   /**
    * Строгий гейт удара: прицел должен реально пересекать хитбокс цели
    * (текущий или предсказанный) и накопить {@link #MIN_CONFIRM_TICKS}
    * подтверждений. Зажимка (глаз ∈ bbox) — удар разрешён сразу.
    */
   public boolean isAimReady(LivingEntity target, float attackDist) {
      if (target == null || f_11537.player == null || f_11537.level == null) {
         return false;
      }
      Vec3 eyePos = f_11537.player.getEyePosition(1.0F);
      AABB bbox = target.getBoundingBox();
      AABB predictedBbox = this.getPredictedTargetBoxForAim(target);

      if (bbox.inflate(0.1).contains(eyePos) || predictedBbox.inflate(0.1).contains(eyePos)) {
         this.urgentSearch = false;
         return true;
      }

      Vec3 lookVec = f_11537.player.getViewVector(1.0F);
      double reach = attackDist + 0.5;
      Vec3 reachVec = eyePos.add(lookVec.scale(reach));
      Optional<Vec3> liveCurrent = bbox.clip(eyePos, reachVec);
      Optional<Vec3> livePredicted = predictedBbox.clip(eyePos, reachVec);
      if (liveCurrent.isEmpty() && livePredicted.isEmpty()) {
         this.confirmedTicks = 0;
         this.urgentSearch = true;
         return false;
      }
      if (this.confirmedTicks >= MIN_CONFIRM_TICKS) {
         this.urgentSearch = false;
         return true;
      }
      this.urgentSearch = true;
      return false;
   }

   /**
    * Защита от входа в хитбокс: если bbox игрока пересекает bbox цели — задаём
    * input движения от цели.
    */
   public void applyStepOut(AuraEvent2 event) {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura == null ? null : aura.m_1114();
      if (target == null || f_11537.player == null) {
         return;
      }
      AABB playerBox = f_11537.player.getBoundingBox();
      AABB targetBox = target.getBoundingBox();
      if (!playerBox.intersects(targetBox)) {
         return;
      }

      Vec3 playerCenter = playerBox.getCenter();
      Vec3 targetCenter = targetBox.getCenter();
      double awayX = playerCenter.x - targetCenter.x;
      double awayZ = playerCenter.z - targetCenter.z;
      double awayLen = Math.hypot(awayX, awayZ);
      if (awayLen < 1.0E-3) {
         double tdx = 0.0;
         double tdz = 0.0;
         if (this.prevTargetPos != null && this.prevTargetPosId == target.getId()) {
            tdx = target.getX() - this.prevTargetPos.x;
            tdz = target.getZ() - this.prevTargetPos.z;
         }
         double tdLen = Math.hypot(tdx, tdz);
         if (tdLen > 1.0E-3) {
            awayX = tdx;
            awayZ = tdz;
            awayLen = tdLen;
         } else {
            event.m_7590(-1.0F);
            return;
         }
      }
      double nx = awayX / awayLen;
      double nz = awayZ / awayLen;

      double yawRad = Math.toRadians(f_11537.player.getYRot());
      double sin = Math.sin(yawRad);
      double cos = Math.cos(yawRad);
      double localForward = -sin * nx + cos * nz;
      double localStrafe = -cos * nx - sin * nz;

      float fwd = (float) Math.signum(localForward);
      float str = (float) Math.signum(localStrafe);
      if (Math.abs(localForward) > Math.abs(localStrafe) * 1.8) {
         str = 0.0F;
      } else if (Math.abs(localStrafe) > Math.abs(localForward) * 1.8) {
         fwd = 0.0F;
      }

      event.m_7590(fwd);
      event.m_7596(str);
   }

   // ── Кривая ротации (порт LegitRotation.updateRotations) ───────────────────

   private Vector2f applyRotation(LivingEntity target, Vec3 fallbackPoint) {
      Vec3 eyePos = f_11537.player.getEyePosition(1.0F);
      Vec3 aimPoint = this.resolveAimPoint(target, eyePos, fallbackPoint);

      Vec3 lookVec = f_11537.player.getViewVector(1.0F);
      Vec3 reachVec = eyePos.add(lookVec.scale(999.0));
      AABB solidBox = this.getPredictedTargetBoxForAim(target);
      double shrinkXZ = 0.1;
      double shrinkY = 0.1;
      solidBox = new AABB(
            solidBox.minX + solidBox.getXsize() * shrinkXZ / 2.0,
            solidBox.minY,
            solidBox.minZ + solidBox.getZsize() * shrinkXZ / 2.0,
            solidBox.maxX - solidBox.getXsize() * shrinkXZ / 2.0,
            solidBox.maxY - solidBox.getYsize() * shrinkY,
            solidBox.maxZ - solidBox.getZsize() * shrinkXZ / 2.0
      );
      Optional<Vec3> hit = solidBox.clip(eyePos, reachVec);
      boolean inside = solidBox.contains(eyePos);

      float adjYawStep;
      float adjPitchStep;
      if (hit.isPresent() || inside) {
         adjYawStep = -ThreadLocalRandom.current().nextFloat(0.005F, 0.02F);
         adjPitchStep = -ThreadLocalRandom.current().nextFloat(0.007F, 0.02F);
      } else if (target.isVisuallySwimming()) {
         adjYawStep = ThreadLocalRandom.current().nextFloat(9.1E-5F, 0.009F);
         adjPitchStep = ThreadLocalRandom.current().nextFloat(9.0E-5F, 9.0E-4F);
      } else {
         adjYawStep = ThreadLocalRandom.current().nextFloat(9.0E-5F, 0.009F);
         adjPitchStep = ThreadLocalRandom.current().nextFloat(9.0E-4F, 0.009F);
      }

      Vector2f targetRot = HitboxAimPoint.rotationTo(eyePos, aimPoint);
      float currentYaw = f_11537.player.getYRot();
      float currentPitch = f_11537.player.getXRot();
      float diffYaw = Mth.wrapDegrees(targetRot.x - currentYaw);
      float diffPitch = Mth.wrapDegrees(targetRot.y - currentPitch);
      float yawDeltaAbs = Math.abs(diffYaw);
      float pitchDeltaAbs = Math.abs(diffPitch);

      float catchUpYaw = computeCatchUpFactor(yawDeltaAbs);
      float catchUpPitch = computeCatchUpFactor(pitchDeltaAbs * 0.6F);
      boolean urgent = this.urgentSearch;
      boolean closeTracking = this.isCloseRangeTracking(target);
      if (urgent && !closeTracking) {
         catchUpYaw *= URGENT_CATCHUP_MULT;
         catchUpPitch *= URGENT_CATCHUP_MULT;
      }
      float engage = this.getEngageFactor();
      catchUpYaw *= engage;
      catchUpPitch *= engage;
      if (adjYawStep > 0.0F) {
         adjYawStep *= catchUpYaw;
      }
      if (adjPitchStep > 0.0F) {
         adjPitchStep *= catchUpPitch;
      }

      this.adjYaw = Mth.clamp(this.adjYaw + adjYawStep, 0.0F, 1.0F);
      this.adjPitch = Mth.clamp(this.adjPitch + adjPitchStep, 0.0F, 1.0F);

      float yawShift = diffYaw * this.adjYaw;
      float pitchShift = diffPitch * this.adjPitch;
      yawShift = Mth.clamp(yawShift, -SAFE_MAX_DELTA_PER_TICK_YAW, SAFE_MAX_DELTA_PER_TICK_YAW);
      pitchShift = Mth.clamp(pitchShift, -SAFE_MAX_DELTA_PER_TICK_PITCH, SAFE_MAX_DELTA_PER_TICK_PITCH);

      boolean pointBlank = target.getBoundingBox().inflate(-0.02).contains(eyePos);
      if (closeTracking) {
         float baseAdj = pointBlank ? 0.72F : 0.82F;
         float adjJitter = this.trackAdjJitter;
         float trackAdj = Mth.clamp(baseAdj + adjJitter, 0.65F, 0.92F);
         this.adjYaw = Math.max(this.adjYaw, trackAdj);
         this.adjPitch = Math.max(this.adjPitch, trackAdj);
         yawShift = diffYaw * this.adjYaw;
         pitchShift = diffPitch * this.adjPitch;
         float maxYawStep = pointBlank ? 30.0F : 44.0F;
         float maxPitchStep = pointBlank ? 19.0F : 27.0F;
         yawShift = Mth.clamp(yawShift, -maxYawStep, maxYawStep);
         pitchShift = Mth.clamp(pitchShift, -maxPitchStep, maxPitchStep);
      }

      float yawAlpha = pickSmoothAlpha(yawDeltaAbs, closeTracking);
      float pitchAlpha = pickSmoothAlpha(pitchDeltaAbs, closeTracking);
      if (!closeTracking) {
         float alphaJitter = ThreadLocalRandom.current().nextFloat(-0.06F, 0.06F);
         yawAlpha = Mth.clamp(yawAlpha + alphaJitter, 0.20F, 0.95F);
         pitchAlpha = Mth.clamp(pitchAlpha + alphaJitter, 0.20F, 0.95F);
      }
      float prevYawShift = this.smoothPrevYawShift;
      float prevPitchShift = this.smoothPrevPitchShift;
      if (Math.signum(yawShift) != 0.0F && Math.signum(prevYawShift) != 0.0F
            && Math.signum(yawShift) != Math.signum(prevYawShift)) {
         prevYawShift = 0.0F;
      }
      if (Math.signum(pitchShift) != 0.0F && Math.signum(prevPitchShift) != 0.0F
            && Math.signum(pitchShift) != Math.signum(prevPitchShift)) {
         prevPitchShift = 0.0F;
      }
      float smoothedYaw = yawAlpha * yawShift + (1.0F - yawAlpha) * prevYawShift;
      float smoothedPitch = pitchAlpha * pitchShift + (1.0F - pitchAlpha) * prevPitchShift;
      this.smoothPrevYawShift = smoothedYaw;
      this.smoothPrevPitchShift = smoothedPitch;
      yawShift = smoothedYaw;
      pitchShift = smoothedPitch;

      float newYaw = currentYaw + yawShift;
      float newPitch = currentPitch + pitchShift;

      // 6. Динамический потолок turn-speed (порт URotations.updateRotation).
      float yawSpeed = computeRotationSpeed(yawDeltaAbs, YAW_SPEED_BASE, YAW_SPEED_MAX);
      float pitchSpeed = computeRotationSpeed(pitchDeltaAbs, PITCH_SPEED_BASE, PITCH_SPEED_MAX);
      if (urgent && !closeTracking) {
         yawSpeed = Math.min(SAFE_MAX_DELTA_PER_TICK_YAW, yawSpeed * URGENT_SPEED_MULT);
         pitchSpeed = Math.min(SAFE_MAX_DELTA_PER_TICK_PITCH, pitchSpeed * URGENT_SPEED_MULT);
      }
      yawSpeed *= engage;
      pitchSpeed *= engage;

      float cappedYawDelta = Mth.clamp(Mth.wrapDegrees(newYaw - currentYaw), -yawSpeed, yawSpeed);
      float cappedPitchDelta = Mth.clamp(newPitch - currentPitch, -pitchSpeed, pitchSpeed);
      newYaw = currentYaw + cappedYawDelta;
      newPitch = currentPitch + cappedPitchDelta;

      // GCD-снап: квантуем к шагу реальной мыши игрока.
      newYaw = currentYaw + RotationSensitivity.quantizeDelta(newYaw - currentYaw);
      newPitch = currentPitch + RotationSensitivity.quantizeDelta(newPitch - currentPitch);

      // Anti-ban: гасим jitter в узких пространствах / 2-блочке / притык.
      boolean hasFreeSpaceAround = f_11537.level.noCollision(
            f_11537.player, f_11537.player.getBoundingBox().inflate(0.55, 0.35, 0.55)
      );
      boolean lowCeiling = Spooky2CritSystem.isLowCeiling();
      float jitterDamp = hasFreeSpaceAround && !lowCeiling && !pointBlank ? 1.0F : 0.05F;
      newYaw += ThreadLocalRandom.current().nextFloat(-0.35F, 0.35F) * jitterDamp;
      newPitch += ThreadLocalRandom.current().nextFloat(-0.18F, 0.18F) * jitterDamp;
      newPitch = Mth.clamp(newPitch, -89.5F, 89.5F);

      return new Vector2f(newYaw, newPitch);
   }

   private Vec3 resolveAimPoint(LivingEntity target, Vec3 eyePos, Vec3 fallbackPoint) {
      Vec3 locked = this.getWobbledLockedWorldPoint(target);
      if (locked != null) {
         return locked;
      }
      AABB predictedBox = this.getPredictedTargetBoxForAim(target);
      if (predictedBox.inflate(0.2).contains(eyePos)) {
         return stableBodyPoint(target);
      }
      Vec3 closest = closestPointOnBox(eyePos, predictedBox);
      if (eyePos.distanceToSqr(closest) < 0.09) {
         return stableBodyPoint(target);
      }
      if (closest != null) {
         return closest;
      }
      return fallbackPoint != null ? fallbackPoint : stableBodyPoint(target);
   }

   private static Vec3 stableBodyPoint(LivingEntity target) {
      AABB box = target.getBoundingBox();
      Vec3 center = box.getCenter();
      return new Vec3(center.x, box.minY + box.getYsize() * 0.7, center.z);
   }

   private static Vec3 closestPointOnBox(Vec3 point, AABB box) {
      double x = Mth.clamp(point.x, box.minX, box.maxX);
      double y = Mth.clamp(point.y, box.minY, box.maxY);
      double z = Mth.clamp(point.z, box.minZ, box.maxZ);
      return new Vec3(x, y, z);
   }

   private static float computeRotationSpeed(float deltaAbs, float baseSpeed, float maxSpeed) {
      if (deltaAbs <= 30.0F) {
         return baseSpeed;
      }
      if (deltaAbs >= 90.0F) {
         return maxSpeed;
      }
      float t = (deltaAbs - 30.0F) / 60.0F;
      return baseSpeed + (maxSpeed - baseSpeed) * t;
   }

   private static float computeCatchUpFactor(float deltaAbs) {
      if (deltaAbs <= 30.0F) {
         return 1.0F;
      }
      if (deltaAbs <= 90.0F) {
         float t = (deltaAbs - 30.0F) / 60.0F;
         return 1.0F + t;
      }
      if (deltaAbs >= 180.0F) {
         return 3.0F;
      }
      float t = (deltaAbs - 90.0F) / 90.0F;
      return 2.0F + t;
   }

   private static float pickSmoothAlpha(float deltaAbs, boolean closeRange) {
      if (closeRange) {
         if (deltaAbs >= 60.0F) {
            return SMOOTH_ALPHA_CLOSE_BIG;
         }
         if (deltaAbs >= 20.0F) {
            return SMOOTH_ALPHA_CLOSE_MID;
         }
         return SMOOTH_ALPHA_CLOSE_SMALL;
      }
      if (deltaAbs >= 60.0F) {
         return SMOOTH_ALPHA_FAR_BIG;
      }
      if (deltaAbs >= 20.0F) {
         return SMOOTH_ALPHA_FAR_MID;
      }
      return SMOOTH_ALPHA_FAR_SMALL;
   }

   // ── Engage / attention ────────────────────────────────────────────────────

   private void updateEngage() {
      if (this.engageTicks < ENGAGE_DURATION_TICKS) {
         this.engageTicks++;
      }
   }

   private float getEngageFactor() {
      if (this.engageTicks <= 0) {
         return ENGAGE_START_FACTOR;
      }
      if (this.engageTicks >= ENGAGE_DURATION_TICKS) {
         return 1.0F;
      }
      float t = (float) this.engageTicks / (float) ENGAGE_DURATION_TICKS;
      float smooth = t * t * (3.0F - 2.0F * t);
      return ENGAGE_START_FACTOR + (1.0F - ENGAGE_START_FACTOR) * smooth;
   }

   private void updateHumanAttention() {
      if (f_11537.player == null) {
         this.trackAdjJitter = 0.0F;
         this.trackJitterRerollAtAge = -1;
         return;
      }
      int age = f_11537.player.tickCount;
      if (this.trackJitterRerollAtAge < 0 || age >= this.trackJitterRerollAtAge) {
         this.trackAdjJitter = ThreadLocalRandom.current().nextFloat(-0.02F, 0.02F);
         this.trackJitterRerollAtAge = age + 4 + ThreadLocalRandom.current().nextInt(6);
      }
   }

   // ── Lock / confirm / aim point ────────────────────────────────────────────

   private void updateSpookyLock(LivingEntity target, float attackDist, boolean throughWalls) {
      if (target == null) {
         this.resetSpookyLock();
         return;
      }
      int targetId = target.getId();
      int currentAge = f_11537.player == null ? 0 : f_11537.player.tickCount;
      boolean targetChanged = targetId != this.lockedTargetId;
      boolean lockExpired = currentAge - this.lockEvaluatedAge >= LOCK_REEVAL_INTERVAL;
      boolean lockMissing = this.lockedHitOffset == null;

      boolean playerMoved = false;
      if (f_11537.player != null && this.lockEvaluatedAtPlayerPos != null) {
         double sqMove = posOf(f_11537.player).distanceToSqr(this.lockEvaluatedAtPlayerPos);
         playerMoved = sqMove > LOCK_REEVAL_MOVE_DIST * LOCK_REEVAL_MOVE_DIST;
      }

      boolean lockInvalid = false;
      if (!targetChanged && !lockMissing) {
         Vec3 worldPoint = this.getCurrentLockedWorldPoint(target);
         if (worldPoint == null) {
            lockInvalid = true;
         } else if (f_11537.player != null) {
            Vec3 eyePos = f_11537.player.getEyePosition(1.0F);
            double sqDist = eyePos.distanceToSqr(worldPoint);
            float maxReach = attackDist;
            if (sqDist > maxReach * maxReach) {
               lockInvalid = true;
            } else if (!throughWalls) {
               net.minecraft.world.phys.BlockHitResult blockHit = f_11537.level.clip(new net.minecraft.world.level.ClipContext(
                     eyePos, worldPoint, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                     net.minecraft.world.level.ClipContext.Fluid.NONE, f_11537.player
               ));
               if (blockHit != null && blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                     && eyePos.distanceToSqr(blockHit.getLocation()) < sqDist - 1.0E-3) {
                  lockInvalid = true;
               }
            }
         }
      }

      if (targetChanged || lockExpired || lockMissing || lockInvalid || playerMoved || this.requestAnchorRepick) {
         boolean anchorSwap = this.requestAnchorRepick;
         this.requestAnchorRepick = false;
         Vec3 hitPoint = this.pickBestHitPoint(target, attackDist, throughWalls);
         if (hitPoint != null) {
            AABB bbox = target.getBoundingBox();
            this.lockedHitOffset = new Vec3(hitPoint.x - bbox.minX, hitPoint.y - bbox.minY, hitPoint.z - bbox.minZ);
            this.lockedTargetId = targetId;
            this.lockEvaluatedAge = currentAge;
            this.lockEvaluatedAtPlayerPos = f_11537.player == null ? null : posOf(f_11537.player);
            if (targetChanged || lockInvalid || anchorSwap) {
               this.confirmedTicks = 0;
            }
         } else {
            this.resetSpookyLock();
         }
      }
   }

   private Vec3 getCurrentLockedWorldPoint(LivingEntity target) {
      if (target == null || this.lockedHitOffset == null || this.lockedTargetId != target.getId()) {
         return null;
      }
      AABB bbox = target.getBoundingBox();
      return new Vec3(
            bbox.minX + this.lockedHitOffset.x,
            bbox.minY + this.lockedHitOffset.y,
            bbox.minZ + this.lockedHitOffset.z
      );
   }

   private void resetSpookyLock() {
      this.lockedHitOffset = null;
      this.lockedTargetId = -1;
      this.lockEvaluatedAge = -1;
      this.lockEvaluatedAtPlayerPos = null;
      this.confirmedTicks = 0;
   }

   private void updateSpookyConfirmation(LivingEntity target, float attackDist) {
      if (target == null || f_11537.player == null) {
         this.confirmedTicks = 0;
         this.urgentSearch = false;
         return;
      }
      Vec3 eyePos = f_11537.player.getEyePosition(1.0F);
      AABB currentBbox = target.getBoundingBox();
      AABB predictedBbox = this.getPredictedTargetBoxForAim(target);

      if (currentBbox.inflate(0.1).contains(eyePos) || predictedBbox.inflate(0.1).contains(eyePos)) {
         this.confirmedTicks = MIN_CONFIRM_TICKS;
         this.urgentSearch = false;
         return;
      }

      Vec3 lookVec = f_11537.player.getViewVector(1.0F);
      double reach = attackDist + 0.5;
      Vec3 reachVec = eyePos.add(lookVec.scale(reach));
      Optional<Vec3> hitCurrent = currentBbox.clip(eyePos, reachVec);
      Optional<Vec3> hitPredicted = predictedBbox.clip(eyePos, reachVec);
      if (hitCurrent.isEmpty() && hitPredicted.isEmpty()) {
         this.confirmedTicks = 0;
         this.urgentSearch = true;
         return;
      }
      this.confirmedTicks = Math.min(this.confirmedTicks + 1, MIN_CONFIRM_TICKS);
      this.urgentSearch = this.confirmedTicks < MIN_CONFIRM_TICKS;
   }

   private Vec3 pickBestHitPoint(LivingEntity target, float attackDist, boolean throughWalls) {
      if (target == null || f_11537.player == null) {
         return null;
      }
      AABB bbox = target.getBoundingBox();
      Vec3 eyePos = f_11537.player.getEyePosition(1.0F);

      if (bbox.inflate(0.1).contains(eyePos)) {
         Vec3 center = bbox.getCenter();
         return new Vec3(center.x, bbox.minY + bbox.getYsize() * 0.7, center.z);
      }

      double minX = bbox.minX, maxX = bbox.maxX;
      double minY = bbox.minY, maxY = bbox.maxY;
      double minZ = bbox.minZ, maxZ = bbox.maxZ;
      double sizeY = maxY - minY;
      Vec3 center = bbox.getCenter();
      double cx = center.x;
      double cz = center.z;

      double inset = 0.05;
      double iMinX = minX + inset, iMaxX = maxX - inset;
      double iMinZ = minZ + inset, iMaxZ = maxZ - inset;

      boolean lowCeiling = Spooky2CritSystem.isLowCeiling();
      double[] yLevels;
      if (lowCeiling) {
         yLevels = new double[]{
               minY + sizeY * 0.10,
               minY + sizeY * 0.25,
               minY + sizeY * 0.40,
               minY + sizeY * 0.50
         };
      } else if (this.anchorMode == ANCHOR_HEAD) {
         yLevels = new double[]{
               minY + sizeY * 0.75,
               minY + sizeY * 0.85,
               minY + sizeY * 0.92,
               minY + sizeY * 0.97
         };
      } else {
         yLevels = new double[]{
               minY + sizeY * 0.55,
               minY + sizeY * 0.65,
               minY + sizeY * 0.75
         };
      }
      double[][] xzPoints = new double[][]{
            {cx, cz},
            {iMinX, iMinZ},
            {iMaxX, iMinZ},
            {iMinX, iMaxZ},
            {iMaxX, iMaxZ}
      };

      float maxReach = attackDist;
      Vec3 best = null;
      double bestSqDist = Double.MAX_VALUE;
      for (double y : yLevels) {
         for (double[] xz : xzPoints) {
            Vec3 candidate = new Vec3(xz[0], y, xz[1]);
            double sqDist = eyePos.distanceToSqr(candidate);
            if (sqDist > maxReach * maxReach) {
               continue;
            }
            if (!throughWalls) {
               net.minecraft.world.phys.BlockHitResult blockHit = f_11537.level.clip(new net.minecraft.world.level.ClipContext(
                     eyePos, candidate, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                     net.minecraft.world.level.ClipContext.Fluid.NONE, f_11537.player
               ));
               if (blockHit != null && blockHit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                     && eyePos.distanceToSqr(blockHit.getLocation()) < sqDist - 1.0E-3) {
                  continue;
               }
            }
            if (sqDist < bestSqDist) {
               bestSqDist = sqDist;
               best = candidate;
            }
         }
      }
      return best;
   }

   private Vec3 getWobbledLockedWorldPoint(LivingEntity target) {
      if (target == null || f_11537.player == null) {
         return null;
      }
      AABB currentBbox = target.getBoundingBox();
      AABB bbox = this.getPredictedTargetBoxForAim(target);
      Vec3 eyePos = f_11537.player.getEyePosition(1.0F);

      double yLevel;
      if (this.lockedHitOffset != null && this.lockedTargetId == target.getId()) {
         yLevel = bbox.minY + this.lockedHitOffset.y;
      } else {
         yLevel = bbox.minY + bbox.getYsize() * 0.7;
      }

      double cx = Mth.clamp(eyePos.x, bbox.minX, bbox.maxX);
      double cz = Mth.clamp(eyePos.z, bbox.minZ, bbox.maxZ);

      Vec3 bboxCenter = bbox.getCenter();
      double centerX = bboxCenter.x;
      double centerZ = bboxCenter.z;
      double horizDistToBox = Math.hypot(cx - eyePos.x, cz - eyePos.z);
      double bias = Mth.clamp(1.0 - horizDistToBox / CLOSE_TRACK_CENTER_BIAS_RANGE, 0.0, 1.0);
      bias = bias * bias;
      cx = cx + (centerX - cx) * bias;
      cz = cz + (centerZ - cz) * bias;

      boolean pointBlank = currentBbox.inflate(-0.02).contains(eyePos);
      if (!pointBlank) {
         Vec3 off = this.getWobbleOffset(target);
         if (this.isCloseRangeTracking(target)) {
            off = off.scale(CLOSE_RANGE_WOBBLE_FACTOR);
         }
         cx += off.x;
         yLevel += off.y;
         cz += off.z;
      }

      double m = WOBBLE_BBOX_MARGIN;
      cx = Mth.clamp(cx, bbox.minX + m, bbox.maxX - m);
      cz = Mth.clamp(cz, bbox.minZ + m, bbox.maxZ - m);
      yLevel = Mth.clamp(yLevel, bbox.minY + m, bbox.maxY - m);

      return new Vec3(cx, yLevel, cz);
   }

   private Vec3 getWobbleOffset(LivingEntity target) {
      if (target == null) {
         return Vec3.ZERO;
      }
      double t = (System.currentTimeMillis() - this.wobbleEpochMs) * 0.001;
      AABB bbox = target.getBoundingBox();
      double halfX = bbox.getXsize() * 0.5;
      double halfZ = bbox.getZsize() * 0.5;
      double ampX = halfX * WOBBLE_AMP_X_FRACT;
      double ampZ = halfZ * WOBBLE_AMP_Z_FRACT;
      double dx = this.wobbleSignX * ampX * Math.sin(2.0 * Math.PI * this.wobbleFreqX * t + this.wobblePhaseX);
      double dy = this.wobbleSignY * WOBBLE_AMP_Y * Math.sin(2.0 * Math.PI * this.wobbleFreqY * t + this.wobblePhaseY);
      double dz = this.wobbleSignZ * ampZ * Math.sin(2.0 * Math.PI * this.wobbleFreqZ * t + this.wobblePhaseZ);
      return new Vec3(dx, dy, dz);
   }

   private void rerollWobblePattern() {
      this.wobbleEpochMs = System.currentTimeMillis();
      this.prevWobbleFreqX = this.wobbleFreqX;
      this.prevWobbleFreqY = this.wobbleFreqY;
      this.prevWobbleFreqZ = this.wobbleFreqZ;
      this.wobbleFreqX = pickFreq(this.prevWobbleFreqX, 0.35, 0.85);
      this.wobbleFreqY = pickFreq(this.prevWobbleFreqY, 0.45, 1.05);
      this.wobbleFreqZ = pickFreq(this.prevWobbleFreqZ, 0.30, 0.75);
      ThreadLocalRandom rnd = ThreadLocalRandom.current();
      this.wobblePhaseX = rnd.nextDouble(0.0, Math.PI * 2.0);
      this.wobblePhaseY = rnd.nextDouble(0.0, Math.PI * 2.0);
      this.wobblePhaseZ = rnd.nextDouble(0.0, Math.PI * 2.0);
      this.wobbleSignX = rnd.nextBoolean() ? 1.0 : -1.0;
      this.wobbleSignY = rnd.nextBoolean() ? 1.0 : -1.0;
      this.wobbleSignZ = rnd.nextBoolean() ? 1.0 : -1.0;
   }

   private static double pickFreq(double prev, double min, double max) {
      ThreadLocalRandom rnd = ThreadLocalRandom.current();
      for (int i = 0; i < 6; i++) {
         double v = rnd.nextDouble(min, max);
         if (Math.abs(v - prev) >= 0.07) {
            return v;
         }
      }
      return rnd.nextDouble(min, max);
   }

   private boolean isCloseRangeTracking(LivingEntity target) {
      if (target == null || f_11537.player == null) {
         return false;
      }
      Vec3 eyePos = f_11537.player.getEyePosition(1.0F);
      AABB bbox = this.getPredictedTargetBoxForAim(target);
      double cx = Mth.clamp(eyePos.x, bbox.minX, bbox.maxX);
      double cy = Mth.clamp(eyePos.y, bbox.minY, bbox.maxY);
      double cz = Mth.clamp(eyePos.z, bbox.minZ, bbox.maxZ);
      double sqDist = eyePos.distanceToSqr(new Vec3(cx, cy, cz));
      return sqDist <= CLOSE_TRACK_RANGE * CLOSE_TRACK_RANGE;
   }

   /** Хитбокс таргета, сдвинутый вперёд по дельте движения (predict-lead). */
   private AABB getPredictedTargetBoxForAim(LivingEntity target) {
      AABB current = target.getBoundingBox();
      if (f_11537.player == null || this.prevTargetPos == null || this.prevTargetPosId != target.getId()) {
         return current;
      }
      double dx = target.getX() - this.prevTargetPos.x;
      double dy = target.getY() - this.prevTargetPos.y;
      double dz = target.getZ() - this.prevTargetPos.z;
      double horizSpeed = Math.hypot(dx, dz);
      if (horizSpeed < 0.10) {
         return current;
      }
      double leadTicks = horizSpeed > 0.30 ? 1.5 : 1.0;
      double scale = Math.min(leadTicks, 1.0 / horizSpeed);
      double useDy = Math.abs(dy) > 0.08 ? dy * scale : 0.0;
      return current.move(dx * scale, useDy, dz * scale);
   }

   // ── Retreat (порт Aura.updateRetreat) ─────────────────────────────────────

   private Vector2f smoothBack(Vector2f current, Vector2f camera) {
      if (f_11537.player == null) {
         return new Vector2f(current);
      }
      if (!this.engagementClearedForRetreat) {
         this.clearEngagement();
         this.engagementClearedForRetreat = true;
      }

      float curYaw = f_11537.player.getYRot();
      float curPitch = f_11537.player.getXRot();
      float yawDiff = Mth.wrapDegrees(camera.x - curYaw);
      float pitchDiff = camera.y - curPitch;

      if (Math.abs(yawDiff) <= RETREAT_DONE_EPS && Math.abs(pitchDiff) <= RETREAT_DONE_EPS) {
         this.finishRetreat();
         return new Vector2f(camera);
      }

      if (!this.retreatActive) {
         this.retreatActive = true;
         this.retreatTicks = 0;
         this.retreatPrevYawStep = 0.0F;
         this.retreatPrevPitchStep = 0.0F;
      }
      this.retreatTicks++;
      if (this.retreatTicks > RETREAT_MAX_TICKS) {
         this.finishRetreat();
         return new Vector2f(camera);
      }

      float easeIn;
      if (this.retreatTicks >= RETREAT_EASE_IN_TICKS) {
         easeIn = 1.0F;
      } else {
         float t = (float) this.retreatTicks / (float) RETREAT_EASE_IN_TICKS;
         float smooth = t * t * (3.0F - 2.0F * t);
         easeIn = RETREAT_START_FACTOR + (1.0F - RETREAT_START_FACTOR) * smooth;
      }

      float ease = RETREAT_EASE * easeIn;
      float yawStep = yawDiff * ease;
      float pitchStep = pitchDiff * ease;

      yawStep = this.retreatPrevYawStep * 0.45F + yawStep * 0.55F;
      pitchStep = this.retreatPrevPitchStep * 0.45F + pitchStep * 0.55F;

      yawStep = Mth.clamp(yawStep, -RETREAT_MAX_STEP_YAW, RETREAT_MAX_STEP_YAW);
      pitchStep = Mth.clamp(pitchStep, -RETREAT_MAX_STEP_PITCH, RETREAT_MAX_STEP_PITCH);

      this.retreatPrevYawStep = yawStep;
      this.retreatPrevPitchStep = pitchStep;

      float newYaw = curYaw + yawStep;
      float newPitch = Mth.clamp(curPitch + pitchStep, -89.5F, 89.5F);
      return new Vector2f(newYaw, newPitch);
   }

   private void finishRetreat() {
      this.retreatActive = false;
      this.retreatTicks = 0;
      this.retreatPrevYawStep = 0.0F;
      this.retreatPrevPitchStep = 0.0F;
   }

   private static Vec3 posOf(net.minecraft.world.entity.Entity entity) {
      return new Vec3(entity.getX(), entity.getY(), entity.getZ());
   }
}

