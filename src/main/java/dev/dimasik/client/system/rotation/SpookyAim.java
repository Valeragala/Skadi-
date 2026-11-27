package dev.dimasik.client.system.rotation;

import java.util.ArrayDeque;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * Spooky acquisition.
 *
 * <p>Behaviour contract:
 * <ul>
 *    <li>crosshair already on the hitbox -&gt; the rotation is not touched at all;</li>
 *    <li>the target left the crosshair -&gt; one dynamic flick to a brand new point inside
 *        the box (different from every previous point), then a hard lock again;</li>
 *    <li>every flick has its own speed profile, so two flicks never look alike;</li>
 *    <li>no move is perfectly axis aligned: a pitch move always carries a little yaw and
 *        a yaw move always carries a little pitch, like a real mouse path.</li>
 * </ul>
 */
public final class SpookyAim {
   /** Minimal distance (in box fractions) between two consecutive destinations. */
   private static final float MIN_POINT_SPACING = 0.155F;
   private static final int POINT_HISTORY = 32;

   private final Random random;
   private final ArrayDeque<Vec3> history = new ArrayDeque<>();

   private int targetId = -1;
   private int lastTick = Integer.MIN_VALUE;
   private boolean acquiring;
   private Vec3 fraction;
   private int acquiredTick;
   private int expectedTicks = 4;

   private float yawVelocity;
   private float pitchVelocity;
   private float yawSpeed = 13.0F;
   private float pitchSpeed = 8.0F;
   private float lastYawSpeed;
   private float lastPitchSpeed;
   private float response = 0.45F;
   private float yawNoisePhase;
   private float pitchNoisePhase;
   private float yawNoiseFrequency = 0.45F;
   private float pitchNoiseFrequency = 0.55F;
   private float yawNoiseAmplitude = 0.3F;
   private float pitchNoiseAmplitude = 0.3F;
   private float creepYaw;
   private float creepPitch;
   private float overshoot = 0.7F;
   private float lead = 0.5F;
   /** Set when an authoritative check missed while we believed the crosshair was locked. */
   private boolean forceFlick;

   public SpookyAim(Random random) {
      this.random = random;
   }

   /** Drops the current flick but keeps the destination history (points must never repeat). */
   public void reset() {
      this.targetId = -1;
      this.lastTick = Integer.MIN_VALUE;
      this.acquiring = false;
      this.fraction = null;
      this.yawVelocity = 0.0F;
      this.pitchVelocity = 0.0F;
      this.forceFlick = false;
   }

   /** True while the aim is travelling to a freshly picked point. */
   public boolean isAcquiring() {
      return this.acquiring;
   }

   /**
    * Called when the authoritative sent rotation missed even though the aim thought it was
    * locked (the player moved between the tick aim and the packet). Forces one fresh flick
    * instead of freezing on a rotation that can no longer hit.
    */
   public void invalidate() {
      if (!this.acquiring) {
         this.forceFlick = true;
      }
   }

   public Vector2f update(Vector2f current, Vec3 eye, AABB box, Vec3 relativeMotion,
         int entityId, int tick, double reach, float mouseStep) {
      return update(current, eye, box, relativeMotion, entityId, tick, reach, mouseStep, false);
   }

   /** Sp test reads the visible crosshair but never writes it. Misses use normal silent aiming. */
   public Vector2f updateWithCamera(Vector2f current, Vector2f camera, Vec3 eye, Vec3 predictedEye,
         AABB box, Vec3 relativeMotion, int entityId, int tick, double reach, float mouseStep, boolean test) {
      if (test && HitboxAimPoint.rayIntersection(eye, camera, box, reach).isPresent()) {
         return update(camera, eye, box, relativeMotion, entityId, tick, reach, mouseStep, true);
      }
      return update(current, predictedEye, box, relativeMotion, entityId, tick, reach, mouseStep);
   }

   public Vector2f update(Vector2f current, Vec3 eye, AABB box, Vec3 relativeMotion,
         int entityId, int tick, double reach, float mouseStep, boolean stopOnHit) {
      if (entityId != this.targetId || tick < this.lastTick) {
         reset();
         this.targetId = entityId;
      }
      // Sp test: manual aim wins even during a flick, after invalidation, or within this tick.
      if (stopOnHit && HitboxAimPoint.rayIntersection(eye, current, box, reach).isPresent()) {
         lock();
         this.forceFlick = false;
         this.lastTick = tick;
         return new Vector2f(current);
      }
      if (tick == this.lastTick) {
         return new Vector2f(current);
      }
      this.lastTick = tick;

      float step = mouseStep > 0.0F && Float.isFinite(mouseStep) ? mouseStep : 0.05F;
      boolean forced = this.forceFlick;
      this.forceFlick = false;

      // RULE 1: the crosshair is on the target - freeze completely.
      if (!forced && HitboxAimPoint.rayIntersection(eye, current, box, reach).isPresent()) {
         this.acquiring = false;
         this.yawVelocity = 0.0F;
         this.pitchVelocity = 0.0F;
         return new Vector2f(current);
      }

      // Out of reach: hold still instead of flicking at empty air.
      if (Math.sqrt(Math.max(0.0, box.getCenter().distanceToSqr(eye))) > reach + 0.85) {
         this.acquiring = false;
         this.yawVelocity = 0.0F;
         this.pitchVelocity = 0.0F;
         return new Vector2f(current);
      }

      // The destination is sampled first, so this very tick already travels toward it.
      boolean freshFlick = !this.acquiring;
      if (freshFlick) {
         beginAcquisition(step);
      }

      Vec3 goal = destination(box, relativeMotion);
      Vector2f desired = HitboxAimPoint.rotationTo(eye, goal);
      this.acquiredTick++;

      float yawDelta = Mth.wrapDegrees(desired.x - current.x);
      float pitchDelta = desired.y - current.y;
      if (freshFlick) {
         float angular = Math.abs(yawDelta) + Math.abs(pitchDelta) * 1.2F;
         this.expectedTicks = Mth.clamp(Math.round(angular / Math.max(2.0F, this.yawSpeed * 0.55F)), 3, 10);
      }

      // RULE 2: a flick is a short human move - it ramps up and settles down again.
      float progress = Mth.clamp(this.acquiredTick / (float)this.expectedTicks, 0.0F, 1.0F);
      float profile = 0.60F + 0.55F * Mth.sin((float)Math.PI * progress);
      float distance = (float)Math.sqrt(Math.max(0.0, box.getCenter().distanceToSqr(eye)));
      float distanceScale = Mth.clamp(3.2F / Math.max(0.75F, distance), 0.45F, 1.55F);

      float yawLimit = this.yawSpeed * profile * distanceScale * this.yawNoise(this.acquiredTick, true);
      float pitchLimit = this.pitchSpeed * profile * distanceScale * this.yawNoise(this.acquiredTick, false);

      float yawStep = Mth.clamp(yawDelta, -yawLimit, yawLimit);
      float pitchStep = Mth.clamp(pitchDelta, -pitchLimit, pitchLimit);

      // Long flicks slightly overshoot and settle back on the next tick, like a real hand.
      if (Math.abs(yawDelta) > 12.0F) {
         yawStep += Math.copySign(Math.min(1.7F, Math.abs(yawDelta) * 0.05F), yawDelta) * this.overshoot;
      }
      if (Math.abs(pitchDelta) > 9.0F) {
         pitchStep += Math.copySign(Math.min(1.1F, Math.abs(pitchDelta) * 0.04F), pitchDelta) * this.overshoot;
      }

      this.yawVelocity = Mth.lerp(this.response, this.yawVelocity, yawStep);
      this.pitchVelocity = Mth.lerp(this.response, this.pitchVelocity, pitchStep);
      if (this.yawVelocity * yawDelta < 0.0F) {
         this.yawVelocity *= 0.25F;
      }
      if (this.pitchVelocity * pitchDelta < 0.0F) {
         this.pitchVelocity *= 0.25F;
      }
      yawStep = this.yawVelocity;
      pitchStep = this.pitchVelocity;

      // RULE 3: never a clean yaw-only or pitch-only line - real hands always drag the
      // other axis a little. The creep direction and ratio are re-rolled on every
      // acquisition, so no two flicks share the same diagonal.
      float yawShare = Math.abs(yawStep) / Math.max(0.001F, yawLimit);
      float pitchShare = Math.abs(pitchStep) / Math.max(0.001F, pitchLimit);
      if (pitchShare > 0.5F && yawShare < 0.4F) {
         yawStep += this.creepYaw * Math.max(Math.abs(pitchStep), step * 1.4F);
      }
      if (yawShare > 0.5F && pitchShare < 0.4F) {
         pitchStep += this.creepPitch * Math.max(Math.abs(yawStep), step * 1.4F);
      }
      yawStep += (this.random.nextFloat() - 0.5F) * step * 0.7F;
      pitchStep += (this.random.nextFloat() - 0.5F) * step * 0.7F;

      // RULE 4: the outgoing rotation must look like real mouse input - whole mouse steps.
      yawStep = snapToMouse(yawStep, step, yawDelta);
      pitchStep = snapToMouse(pitchStep, step, pitchDelta);

      Vector2f result = new Vector2f(
            current.x + yawStep,
            Mth.clamp(current.y + pitchStep, -89.5F, 89.5F)
      );

      if (HitboxAimPoint.rayIntersection(eye, result, box, reach).isPresent()) {
         lock();
         return result;
      }

      // One step left and still missing: finish exactly on the destination instead of
      // grinding at the edge of the box (this is the only non quantised correction).
      if (Math.abs(yawDelta) <= step * 1.5F && Math.abs(pitchDelta) <= step * 1.5F) {
         Vector2f exact = new Vector2f(
               current.x + yawDelta,
               Mth.clamp(current.y + pitchDelta, -89.5F, 89.5F)
         );
         if (HitboxAimPoint.rayIntersection(eye, exact, box, reach).isPresent()) {
            lock();
            return exact;
         }
         // Unreachable destination (blocked or stale) - start a fresh flick next tick.
         this.acquiring = false;
         this.yawVelocity = 0.0F;
         this.pitchVelocity = 0.0F;
      }
      return result;
   }

   /** Smooth return to the player's own view once the target is gone. */
   public Vector2f returnTo(Vector2f current, Vector2f view, float mouseStep) {
      float step = mouseStep > 0.0F && Float.isFinite(mouseStep) ? mouseStep : 0.05F;
      float yawDelta = Mth.wrapDegrees(view.x - current.x);
      float pitchDelta = view.y - current.y;
      float limit = Math.max(this.yawSpeed * 0.75F, 6.5F);
      float yawStep = snapToMouse(Mth.clamp(yawDelta, -limit, limit), step, yawDelta);
      float pitchStep = snapToMouse(Mth.clamp(pitchDelta, -limit * 0.7F, limit * 0.7F), step, pitchDelta);
      return new Vector2f(
            current.x + yawStep,
            Mth.clamp(current.y + pitchStep, -89.5F, 89.5F)
      );
   }

   private void beginAcquisition(float step) {
      this.fraction = sampleFraction();
      this.lead = 0.25F + this.random.nextFloat() * 0.60F;
      rollSpeeds();

      this.response = 0.34F + this.random.nextFloat() * 0.28F;
      this.yawNoisePhase = this.random.nextFloat() * (float)Math.PI * 2.0F;
      this.pitchNoisePhase = this.random.nextFloat() * (float)Math.PI * 2.0F;
      this.yawNoiseFrequency = 0.25F + this.random.nextFloat() * 0.50F;
      this.pitchNoiseFrequency = 0.28F + this.random.nextFloat() * 0.55F;
      this.yawNoiseAmplitude = 0.16F + this.random.nextFloat() * 0.26F;
      this.pitchNoiseAmplitude = 0.16F + this.random.nextFloat() * 0.28F;
      this.overshoot = 0.35F + this.random.nextFloat() * 0.70F;

      float yawSign = this.random.nextBoolean() ? 1.0F : -1.0F;
      float pitchSign = this.random.nextBoolean() ? 1.0F : -1.0F;
      this.creepYaw = yawSign * (0.045F + this.random.nextFloat() * 0.085F);
      this.creepPitch = pitchSign * (0.045F + this.random.nextFloat() * 0.085F);

      this.acquiredTick = 0;
      this.expectedTicks = 4;
      this.yawVelocity = 0.0F;
      this.pitchVelocity = 0.0F;
      this.acquiring = true;
   }

   private void lock() {
      this.acquiring = false;
      this.yawVelocity = 0.0F;
      this.pitchVelocity = 0.0F;
   }

   /** Two out of phase sines: the speed never repeats the same curve twice. */
   private float yawNoise(int tick, boolean yaw) {
      float phase = yaw ? this.yawNoisePhase : this.pitchNoisePhase;
      float frequency = yaw ? this.yawNoiseFrequency : this.pitchNoiseFrequency;
      float amplitude = yaw ? this.yawNoiseAmplitude : this.pitchNoiseAmplitude;
      return 1.0F
            + amplitude * Mth.sin(phase + tick * frequency)
            + amplitude * 0.45F * Mth.sin(phase * 1.7F + tick * frequency * 2.0F);
   }

   private void rollSpeeds() {
      float yaw;
      float pitch;
      int guard = 0;
      do {
         yaw = 11.0F + this.random.nextFloat() * 13.0F;
         pitch = 6.5F + this.random.nextFloat() * 8.0F;
      } while (guard++ < 24
            && Math.abs(yaw - this.lastYawSpeed) < 1.25F
            && Math.abs(pitch - this.lastPitchSpeed) < 0.9F);
      this.lastYawSpeed = yaw;
      this.lastPitchSpeed = pitch;
      this.yawSpeed = yaw;
      this.pitchSpeed = pitch;
   }

   /** A fresh destination: far from every point used before, preferably in the far half. */
   private Vec3 sampleFraction() {
      Vec3 best = null;
      double bestSpacing = -1.0;
      for (int attempt = 0; attempt < 48; attempt++) {
         Vec3 candidate = new Vec3(
               0.20 + this.random.nextDouble() * 0.60,
               0.18 + this.random.nextDouble() * 0.64,
               0.20 + this.random.nextDouble() * 0.60
         );
         double nearest = 4.0;
         boolean tooClose = false;
         for (Vec3 previous : this.history) {
            double distance = candidate.distanceTo(previous);
            if (distance < MIN_POINT_SPACING) {
               tooClose = true;
               break;
            }
            nearest = Math.min(nearest, distance);
         }
         if (tooClose) {
            continue;
         }
         if (nearest > bestSpacing) {
            bestSpacing = nearest;
            best = candidate;
         }
         if (bestSpacing > 0.52) {
            break;
         }
      }
      if (best == null) {
         best = new Vec3(
               0.22 + this.random.nextDouble() * 0.56,
               0.20 + this.random.nextDouble() * 0.60,
               0.22 + this.random.nextDouble() * 0.56
         );
      }
      this.history.addLast(best);
      while (this.history.size() > POINT_HISTORY) {
         this.history.removeFirst();
      }
      return best;
   }

   /** Box fraction to world position, with a short lead so the flick lands where the
    * target is going to be, then clamped back inside the real box. */
   private Vec3 destination(AABB box, Vec3 relativeMotion) {
      if (this.fraction == null) {
         this.fraction = sampleFraction();
      }
      double x = box.minX + (box.maxX - box.minX) * this.fraction.x + relativeMotion.x * this.lead;
      double y = box.minY + (box.maxY - box.minY) * this.fraction.y + relativeMotion.y * this.lead;
      double z = box.minZ + (box.maxZ - box.minZ) * this.fraction.z + relativeMotion.z * this.lead;
      double marginX = (box.maxX - box.minX) * 0.20;
      double marginY = (box.maxY - box.minY) * 0.16;
      double marginZ = (box.maxZ - box.minZ) * 0.20;
      return new Vec3(
            Mth.clamp(x, box.minX + marginX, box.maxX - marginX),
            Mth.clamp(y, box.minY + marginY, box.maxY - marginY),
            Mth.clamp(z, box.minZ + marginZ, box.maxZ - marginZ)
      );
   }

   /**
    * Rounds a step to a whole number of mouse steps, so the packet rotation can be
    * reproduced by real mouse movement. The final correction is allowed to be shorter.
    */
   private static float snapToMouse(float step, float quantum, float remaining) {
      if (!Float.isFinite(step) || quantum <= 0.0F) {
         return step;
      }
      float magnitude = Math.abs(step);
      if (magnitude < quantum * 0.35F) {
         return Math.abs(remaining) < quantum * 0.35F ? remaining : 0.0F;
      }
      float snapped = Math.round(magnitude / quantum) * quantum;
      if (snapped <= 0.0F) {
         snapped = quantum;
      }
      return Math.copySign(snapped, step);
   }
}
