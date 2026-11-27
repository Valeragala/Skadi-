package dev.dimasik.client.system.rotation;

import java.util.ArrayDeque;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Pitch-only acquisition. A real hit always takes precedence over the sampled destination. */
public final class SpookyPitchAim {
   private final Random random;
   private final ArrayDeque<Vec3> recent = new ArrayDeque<>();
   private Vec3 fraction;
   private int targetId = -1;
   private int lastTick = Integer.MIN_VALUE;
   private boolean acquiring;
   private float velocity;
   private float speedLimit;
   private float response;
   private float speedNoise;
   private double lead;

   public SpookyPitchAim(Random random) {
      this.random = random;
   }

   public void reset() {
      this.targetId = -1;
      this.lastTick = Integer.MIN_VALUE;
      this.acquiring = false;
      this.velocity = 0.0F;
      this.fraction = null;
      // Keep recent destinations across target switches and re-enabling the mode.
   }

   public Vector2f update(Vector2f current, Vec3 eye, AABB box, Vec3 relativeMotion,
         int entityId, int tick, double reach, float mouseStep) {
      if (entityId != this.targetId || tick < this.lastTick) {
         reset();
         this.targetId = entityId;
      }
      if (HitboxAimPoint.rayIntersection(eye, current, box, reach).isPresent()) {
         this.acquiring = false;
         this.velocity = 0.0F;
         this.lastTick = tick;
         return new Vector2f(current);
      }
      if (tick == this.lastTick) return new Vector2f(current);
      this.lastTick = tick;

      // Intersect the horizontal ray with the X/Z footprint. Pitch cannot repair a yaw miss.
      double yaw = Math.toRadians(current.x);
      double dx = -Math.sin(yaw);
      double dz = Math.cos(yaw);
      double near = 0.001;
      double far = reach;
      double[] origins = {eye.x, eye.z};
      double[] directions = {dx, dz};
      double[] minimums = {box.minX, box.minZ};
      double[] maximums = {box.maxX, box.maxZ};
      for (int axis = 0; axis < 2; axis++) {
         if (Math.abs(directions[axis]) < 1.0E-8) {
            if (origins[axis] < minimums[axis] || origins[axis] > maximums[axis]) {
               return pause(current);
            }
         } else {
            double a = (minimums[axis] - origins[axis]) / directions[axis];
            double b = (maximums[axis] - origins[axis]) / directions[axis];
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
         }
      }
      if (near > far) return pause(current);
      double closestY = Mth.clamp(eye.y, box.minY, box.maxY);
      if (Math.hypot(near, closestY - eye.y) > reach) return pause(current);

      if (!this.acquiring) beginAcquisition();
      double depth = near + (far - near) * this.fraction.z;
      depth = Mth.clamp(depth + (relativeMotion.x * dx + relativeMotion.z * dz) * this.lead,
            near + (far - near) * 0.08, far - (far - near) * 0.08);
      double height = box.maxY - box.minY;
      double y = Mth.clamp(box.minY + height * this.fraction.y + relativeMotion.y * this.lead,
            box.minY + height * 0.08, box.maxY - height * 0.08);
      // Clamp prediction to the reachable part of the actual box, never to a phantom future box.
      double verticalReach = Math.sqrt(Math.max(0.0, reach * reach - near * near));
      y = Mth.clamp(y, Math.max(box.minY, eye.y - verticalReach), Math.min(box.maxY, eye.y + verticalReach));
      depth = Math.min(depth, Math.sqrt(Math.max(0.0, reach * reach - (y - eye.y) * (y - eye.y))));
      Vec3 point = new Vec3(eye.x + dx * depth, y, eye.z + dz * depth);
      float error = HitboxAimPoint.rotationTo(eye, point).y - current.y;
      this.speedNoise = Mth.lerp(0.28F, this.speedNoise, random.nextFloat() * 1.4F - 0.7F);
      float catchup = (float)Math.min(2.5, relativeMotion.length() * 4.0);
      float limit = Mth.clamp(this.speedLimit + catchup + this.speedNoise, 3.5F, 11.5F);
      float desired = Math.copySign(Math.min(Math.abs(error), limit), error);
      this.velocity = Mth.lerp(this.response, this.velocity, desired);
      if (this.velocity * error < 0.0F) this.velocity = 0.0F;
      float step = Math.copySign(Math.min(Math.abs(error), Math.abs(this.velocity)), error);
      float quantum = Math.max(mouseStep, 0.001F);
      int steps = Math.max(1, Math.round(Math.abs(step) / quantum));
      float direction = Math.signum(error);
      Vector2f result = new Vector2f(current);
      // Test every reachable mouse step so a fast transition cannot jump over a thin hitbox.
      for (int i = 1; i <= steps; i++) {
         result.y = Mth.clamp(current.y + direction * quantum * i, -90.0F, 90.0F);
         if (HitboxAimPoint.rayIntersection(eye, result, box, reach).isPresent()) {
            this.acquiring = false;
            this.velocity = 0.0F;
            break;
         }
      }
      return result;
   }

   private Vector2f pause(Vector2f current) {
      this.acquiring = false;
      this.velocity = 0.0F;
      return new Vector2f(current);
   }

   private void beginAcquisition() {
      Vec3 best = null;
      double bestDistance = -1.0;
      for (int attempt = 0; attempt < 48; attempt++) {
         Vec3 candidate = new Vec3(0.5, 0.18 + random.nextDouble() * 0.64, 0.12 + random.nextDouble() * 0.76);
         double distance = 1.0;
         for (Vec3 previous : this.recent) distance = Math.min(distance, candidate.distanceToSqr(previous));
         if (this.fraction != null && Math.abs(candidate.y - this.fraction.y) < 0.20) continue;
         if (distance > bestDistance) {
            best = candidate;
            bestDistance = distance;
         }
      }
      if (best == null) best = new Vec3(0.5, this.fraction.y < 0.5 ? 0.80 : 0.20, 0.2 + random.nextDouble() * 0.6);
      this.fraction = best;
      this.recent.addLast(best);
      if (this.recent.size() > 8) this.recent.removeFirst();
      float previousLimit = this.speedLimit;
      do {
         this.speedLimit = 4.0F + random.nextFloat() * 4.5F;
      } while (Math.abs(this.speedLimit - previousLimit) < 0.45F);
      this.response = 0.28F + random.nextFloat() * 0.24F;
      this.lead = 0.35 + random.nextDouble() * 0.55;
      this.speedNoise = 0.0F;
      this.velocity = 0.0F;
      this.acquiring = true;
   }
}
