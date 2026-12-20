package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import java.util.Optional;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** A short eased turn toward a changing point inside the target, followed by a camera return. */
public final class FuntimeSnapRotation extends RotationStrategy {
   private final Random random = new Random();
   private final HitboxAimPoint aimPoint = new HitboxAimPoint(this.random);
   private Entity trackedTarget;
   private Phase phase = Phase.IDLE;
   private Vector2f snapStart;
   private Vector2f returnStart;
   private Vector2f deviationStart;
   private Vector2f lastRotation;
   private int snapStartTick;
   private int snapDuration;
   private int lastSnapEligibleTick = Integer.MIN_VALUE;
   private int returnStartTick;
   private int returnDuration;
   private int holdUntilTick;
   private int deviationStartTick;
   private int deviationDuration;
   private int deviationDirection;
   private final FuntimeAimStability aimStability = new FuntimeAimStability();
   private boolean deviationPending;
   private float yawCurve;
   private float pitchCurve;
   private boolean returnPending;

   public FuntimeSnapRotation(Vec3 targetPosition) {
      super(targetPosition);
   }

   @Override
   public Vector2f getTargetRotation() {
      return f_11537.player != null ? this.getTargetRotation(f_11537.player.getEyePosition()) : this.cameraRotation();
   }

   public Vector2f getTargetRotation(Vec3 eyePosition) {
      if (this.trackedTarget != null) {
         Vec3 point = this.aimPoint.sample(this.trackedTarget.getBoundingBox(), this.currentTick());
         return HitboxAimPoint.rotationTo(eyePosition, point);
      }
      return this.targetPosition != null
         ? HitboxAimPoint.rotationTo(eyePosition, this.targetPosition)
         : this.cameraRotation();
   }

   @Override
   public Vector2f calculateRotation(Vector2f currentRotation, Vector2f targetRotation) {
      if (currentRotation == null || targetRotation == null || f_11537.player == null) {
         return currentRotation != null ? currentRotation : targetRotation;
      }
      if (this.f_25114 || this.trackedTarget == null || !this.trackedTarget.isAlive()) {
         if (this.phase != Phase.RETURN_CAMERA) {
            this.startReturn();
         }
      }

      Vector2f result = switch (this.phase) {
         case SNAP -> this.calculateSnap(currentRotation, targetRotation);
         case HOLD_LAST -> this.holdLast(currentRotation);
         case DEVIATE -> this.calculateDeviation(currentRotation);
         case RETURN_CAMERA -> this.calculateReturn(currentRotation);
         case IDLE -> this.quantizeRelative(currentRotation, this.cameraRotation());
      };
      this.lastRotation = new Vector2f(result);
      return result;
   }

   public void updateTarget(Entity target, int ticksUntilAttack) {
      if (target == null) {
         this.m_1801();
         return;
      }
      if (this.trackedTarget != target) {
         this.m_1801();
         this.trackedTarget = target;
      }
      if (ticksUntilAttack >= 0 && ticksUntilAttack <= 3) {
         this.lastSnapEligibleTick = this.currentTick();
         if (this.phase != Phase.SNAP) {
            this.snapStart = null;
            this.returnStart = null;
            this.deviationPending = false;
            this.phase = Phase.SNAP;
         }
         this.returnPending = false;
      } else if (this.phase == Phase.SNAP && (this.currentTick() < this.lastSnapEligibleTick
            || this.currentTick() - this.lastSnapEligibleTick > 2)) {
         this.startReturn();
      }
   }

   private Vector2f calculateSnap(Vector2f currentRotation, Vector2f targetRotation) {
      if (this.snapStart == null) {
         this.snapStart = new Vector2f(currentRotation);
         this.snapStartTick = this.currentTick();
         float distance = (float)Math.hypot(Mth.wrapDegrees(targetRotation.x - currentRotation.x), targetRotation.y - currentRotation.y);
         this.snapDuration = Math.clamp((int)Math.ceil(distance / 25.0F) + this.random.nextInt(-1, 2), 3, 7);
         this.yawCurve = this.random.nextFloat(-0.35F, 0.35F);
         this.pitchCurve = this.random.nextFloat(-0.22F, 0.22F);
      }
      float progress = Mth.clamp((this.currentTick() - this.snapStartTick + 1.0F) / this.snapDuration, 0.0F, 1.0F);
      float eased = progress * progress * (3.0F - 2.0F * progress);
      float curve = (float)Math.sin(Math.PI * progress);
      float yaw = this.snapStart.x + Mth.wrapDegrees(targetRotation.x - this.snapStart.x) * eased + this.yawCurve * curve;
      float pitch = Mth.lerp(eased, this.snapStart.y, targetRotation.y) + this.pitchCurve * curve;
      return this.quantizeRelative(currentRotation, new Vector2f(yaw, Mth.clamp(pitch, -90.0F, 90.0F)));
   }

   /** Validate the sent ray against the target and the unobstructed reach. */
   public boolean canAttack(Entity target, Vec3 sentEyePosition, Vector2f sentRotation, double reach) {
      return this.canAttack(target, sentEyePosition, sentRotation, reach, false);
   }

   public boolean canAttack(Entity target, Vec3 sentEyePosition, Vector2f sentRotation, double reach, boolean throughWalls) {
      if (this.phase != Phase.SNAP || this.returnPending || this.trackedTarget != target
         || target == null || !target.isAlive() || f_11537.player == null || f_11537.level == null
         || sentEyePosition == null || sentRotation == null) {
         this.resetAlignment();
         return false;
      }
      double attackReach = Math.min(reach, f_11537.player.entityInteractionRange());
      var box = target.getBoundingBox();
      var inner = box.deflate(box.getXsize() * 0.025, box.getYsize() * 0.025, box.getZsize() * 0.025);
      Optional<Vec3> hit = HitboxAimPoint.rayIntersection(sentEyePosition, sentRotation, inner, attackReach);
      if (hit.isEmpty()) {
         this.resetAlignment();
         return false;
      }
      ClipContext trace = new ClipContext(sentEyePosition, hit.get(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f_11537.player);
      if (!throughWalls && f_11537.level.clip(trace).getType() != HitResult.Type.MISS) {
         this.resetAlignment();
         return false;
      }
      return this.aimStability.observe(this.currentTick());
   }

   private void resetAlignment() {
      this.aimStability.reset();
   }

   /** Choose the delay once per attack, after the normal attack checks report ready. */
   public boolean attackDelayElapsed() {
      return this.aimStability.delayElapsed(this.currentTick(), this.random);
   }

   public void beginReturn() {
      this.phase = Phase.HOLD_LAST;
      this.holdUntilTick = this.currentTick() + 1 + this.random.nextInt(2);
      this.returnPending = true;
      this.deviationPending = this.random.nextInt(7) == 0;
      this.deviationStart = null;
      this.resetAlignment();
      this.snapStart = null;
      this.returnStart = null;
      this.aimPoint.retarget(this.currentTick());
   }

   public boolean shouldKeepRotation() {
      return this.returnPending && (this.phase == Phase.HOLD_LAST || this.phase == Phase.DEVIATE || this.phase == Phase.RETURN_CAMERA);
   }

   private Vector2f holdLast(Vector2f currentRotation) {
      if (this.currentTick() >= this.holdUntilTick) {
         if (this.deviationPending && this.trackedTarget != null && this.trackedTarget.isAlive()) {
            this.deviationPending = false;
            this.deviationStart = new Vector2f(currentRotation);
            this.deviationStartTick = this.currentTick();
            this.deviationDuration = 3 + this.random.nextInt(3);
            this.deviationDirection = this.random.nextBoolean() ? 1 : -1;
            this.phase = Phase.DEVIATE;
            return this.calculateDeviation(currentRotation);
         }
         this.startReturn();
         return this.calculateReturn(currentRotation);
      }
      return this.lastRotation != null ? new Vector2f(this.lastRotation) : new Vector2f(currentRotation);
   }

   private Vector2f calculateDeviation(Vector2f currentRotation) {
      if (this.trackedTarget == null || !this.trackedTarget.isAlive()) {
         this.startReturn();
         return this.calculateReturn(currentRotation);
      }
      var box = this.trackedTarget.getBoundingBox();
      Vec3 eye = f_11537.player.getEyePosition();
      Vec3 center = box.getCenter();
      double dx = center.x - eye.x;
      double dz = center.z - eye.z;
      double length = Math.hypot(dx, dz);
      if (length < 1.0E-6) {
         this.startReturn();
         return this.calculateReturn(currentRotation);
      }
      double offset = Math.hypot(box.getXsize(), box.getZsize()) * 0.5 + 0.12;
      Vec3 outside = center.add(-dz / length * offset * this.deviationDirection, 0.0,
         dx / length * offset * this.deviationDirection);
      Vector2f target = HitboxAimPoint.rotationTo(eye, outside);
      float progress = Mth.clamp((this.currentTick() - this.deviationStartTick + 1.0F) / this.deviationDuration, 0.0F, 1.0F);
      float eased = progress * progress * (3.0F - 2.0F * progress);
      Vector2f result = this.quantizeRelative(currentRotation, new Vector2f(
         this.deviationStart.x + Mth.wrapDegrees(target.x - this.deviationStart.x) * eased,
         Mth.lerp(eased, this.deviationStart.y, target.y)
      ));
      if (progress >= 1.0F) this.startReturn();
      return result;
   }

   private void startReturn() {
      this.phase = Phase.RETURN_CAMERA;
      this.returnPending = true;
      this.returnStart = null;
      this.snapStart = null;
   }

   private Vector2f calculateReturn(Vector2f currentRotation) {
      if (this.returnStart == null) {
         this.returnStart = new Vector2f(currentRotation);
         this.returnStartTick = this.currentTick();
         this.returnDuration = 5 + this.random.nextInt(4);
      }
      Vector2f camera = this.cameraRotation();
      float progress = Mth.clamp((this.currentTick() - this.returnStartTick + 1.0F) / this.returnDuration, 0.0F, 1.0F);
      float eased = progress * progress * (3.0F - 2.0F * progress);
      Vector2f result = this.quantizeRelative(currentRotation, new Vector2f(
         this.returnStart.x + Mth.wrapDegrees(camera.x - this.returnStart.x) * eased,
         Mth.lerp(eased, this.returnStart.y, camera.y)
      ));
      if (progress >= 1.0F) {
         this.phase = Phase.IDLE;
         this.returnPending = false;
      }
      return result;
   }

   public void clearReturn() {
      this.phase = Phase.IDLE;
      this.returnPending = false;
      this.snapStart = null;
      this.returnStart = null;
      this.lastRotation = null;
      this.deviationStart = null;
      this.deviationPending = false;
      this.lastSnapEligibleTick = Integer.MIN_VALUE;
      this.resetAlignment();
   }

   @Override
   public void m_1801() {
      this.clearReturn();
      this.trackedTarget = null;
      this.aimPoint.reset();
   }

   private Vector2f quantizeRelative(Vector2f currentRotation, Vector2f desiredRotation) {
      float yaw = currentRotation.x + RotationSensitivity.quantizeDelta(Mth.wrapDegrees(desiredRotation.x - currentRotation.x));
      float pitch = currentRotation.y + RotationSensitivity.quantizeDelta(desiredRotation.y - currentRotation.y);
      return new Vector2f(yaw, Mth.clamp(pitch, -90.0F, 90.0F));
   }

   private int currentTick() {
      return f_11537.level != null ? (int)f_11537.level.getGameTime() : 0;
   }

   private Vector2f cameraRotation() {
      return new Vector2f(DimasikClient.m_9057().m_9052().m_6342().getCameraRotation());
   }

   private enum Phase {
      IDLE,
      SNAP,
      HOLD_LAST,
      DEVIATE,
      RETURN_CAMERA;
   }
}
