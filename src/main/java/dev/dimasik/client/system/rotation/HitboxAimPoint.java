package dev.dimasik.client.system.rotation;

import java.util.Optional;
import java.util.Random;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Moves the aim point smoothly through the interior of a moving hitbox. */
public final class HitboxAimPoint {
   private final Random random;
   private Vec3 current;
   private Vec3 start;
   private Vec3 goal;
   private int segmentStartTick;
   private int segmentDuration;
   private int lastSampleTick = Integer.MIN_VALUE;

   public HitboxAimPoint(Random random) {
      this.random = random;
   }

   public Vec3 sample(AABB box, int tick) {
      if (this.current == null || tick < this.lastSampleTick) {
         this.current = this.randomPoint();
         this.retarget(tick);
      }
      if (tick != this.lastSampleTick) {
         double progress = Math.clamp((tick - this.segmentStartTick) / (double)this.segmentDuration, 0.0, 1.0);
         double eased = progress * progress * (3.0 - 2.0 * progress);
         this.current = this.start.lerp(this.goal, eased);
         if (progress >= 1.0) {
            this.retarget(tick);
         }
         this.lastSampleTick = tick;
      }
      return new Vec3(
         box.minX + (box.maxX - box.minX) * this.current.x,
         box.minY + (box.maxY - box.minY) * this.current.y,
         box.minZ + (box.maxZ - box.minZ) * this.current.z
      );
   }

   public void retarget(int tick) {
      if (this.current == null) {
         return;
      }
      this.start = this.current;
      this.goal = this.randomPoint();
      for (int attempt = 0; attempt < 8 && this.goal.distanceToSqr(this.start) < 0.0144; attempt++) {
         this.goal = this.randomPoint();
      }
      if (this.goal.distanceToSqr(this.start) < 0.0144) {
         this.goal = new Vec3(this.start.x < 0.5 ? 0.66 : 0.34, 0.6, 0.5);
      }
      this.segmentStartTick = tick;
      this.segmentDuration = 8 + this.random.nextInt(8);
   }

   public void reset() {
      this.current = null;
      this.start = null;
      this.goal = null;
      this.lastSampleTick = Integer.MIN_VALUE;
   }

   private Vec3 randomPoint() {
      return new Vec3(
         0.32 + this.random.nextDouble() * 0.36,
         0.42 + this.random.nextDouble() * 0.34,
         0.32 + this.random.nextDouble() * 0.36
      );
   }

   public static Vector2f rotationTo(Vec3 eye, Vec3 point) {
      Vec3 direction = point.subtract(eye);
      double horizontal = Math.hypot(direction.x, direction.z);
      return new Vector2f(
         (float)Math.toDegrees(Math.atan2(-direction.x, direction.z)),
         (float)-Math.toDegrees(Math.atan2(direction.y, horizontal))
      );
   }

   /** Uses the real box and reach, without client hitbox expansion or angle tolerance. */
   public static Optional<Vec3> rayIntersection(Vec3 eye, Vector2f rotation, AABB box, double reach) {
      if (!Float.isFinite(rotation.x) || !Float.isFinite(rotation.y)
         || !Double.isFinite(reach) || reach <= 0.0
         || !Double.isFinite(eye.x) || !Double.isFinite(eye.y) || !Double.isFinite(eye.z)) {
         return Optional.empty();
      }
      if (box.contains(eye)) {
         return Optional.of(eye);
      }
      double yaw = Math.toRadians(rotation.x);
      double pitch = Math.toRadians(rotation.y);
      double horizontal = Math.cos(pitch);
      Vec3 direction = new Vec3(-Math.sin(yaw) * horizontal, -Math.sin(pitch), Math.cos(yaw) * horizontal);
      return box.clip(eye, eye.add(direction.scale(reach)));
   }
}
