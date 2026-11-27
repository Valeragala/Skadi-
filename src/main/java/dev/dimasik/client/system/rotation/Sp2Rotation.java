package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Toshiba SpookyTime rotation adapted to Skadi's rotation manager. */
public final class Sp2Rotation extends RotationStrategy {
   private LivingEntity target;
   private float aimYaw, aimPitch, yawMomentum, pitchMomentum, strength;
   private boolean decelerating;
   private int attackTicks;
   private long lastAttackNanos;
   private double phase;
   private Vec3 pointOffset = Vec3.ZERO;
   private Vec3 pointVelocity = Vec3.ZERO;

   public Sp2Rotation() { super(null, Speed.SLOW); }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f ignored) {
      if (f_25114 || f_11537.player == null || f_11537.level == null) {
         m_1801();
         return new Vector2f(ignored);
      }
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity entity = aura == null ? null : aura.m_1114();
      if (entity == null || !entity.isAlive()) {
         m_1801();
         return new Vector2f(current);
      }
      Vec3 eye = f_11537.player.getEyePosition();
      Vec3 point = multipoint(entity, eye, current);
      point = DimasikClient.m_9057().m_9049().m_2801().m_3574().m_5099(entity, point);
      Vec3 diff = point.subtract(eye);
      Vector2f rotation = new Vector2f((float)Math.toDegrees(Math.atan2(-diff.x, diff.z)),
            (float)-Math.toDegrees(Math.atan2(diff.y, Math.hypot(diff.x, diff.z))));
      if (target != entity) {
         target = entity;
         aimYaw = rotation.x;
         aimPitch = rotation.y;
         yawMomentum = pitchMomentum = 0.0F;
      }
      AABB box = entity.getBoundingBox().inflate(0.05);
      Vec3 previous = new Vec3(f_11537.player.xo, f_11537.player.yo, f_11537.player.zo);
      boolean inside = box.contains(eye) || f_11537.player.getBoundingBox().intersects(box)
            || f_11537.player.isFallFlying() && box.clip(previous, f_11537.player.position()).isPresent();
      float proximity = smooth(1.0F - Mth.clamp((float)(distanceToBox(eye, box) / 0.9), 0.0F, 1.0F));
      if (inside) proximity = 1.0F;
      if (proximity > 0.0F) {
         float dy = Mth.wrapDegrees(rotation.x - aimYaw);
         float dp = rotation.y - aimPitch;
         float yawStep = dy * Mth.lerp(proximity, 0.74F, 0.39F) + Math.signum(dy) * Math.min(dy * dy * 0.0025F, 0.45F);
         float pitchStep = dp * Mth.lerp(proximity, 0.66F, 0.29F) + Math.signum(dp) * Math.min(dp * dp * 0.003F, 0.16F);
         float yawLimit = Mth.lerp(proximity, 8.0F, 2.15F);
         float pitchLimit = Mth.lerp(proximity, 2.8F, 0.52F);
         aimYaw += Mth.clamp(yawStep, -yawLimit, yawLimit);
         aimPitch += Mth.clamp(pitchStep, -pitchLimit, pitchLimit);
      } else {
         aimYaw = rotation.x;
         aimPitch = rotation.y;
      }
      float yawDiff = Mth.clamp(Mth.wrapDegrees(aimYaw - current.x), -45.0F, 45.0F);
      float pitchDiff = Mth.clamp(aimPitch - current.y, -30.0F, 30.0F);
      float yawMagnitude = Math.abs(yawDiff), pitchMagnitude = Math.abs(pitchDiff);
      if (decelerating) {
         strength -= yawMagnitude > 30.0F ? 0.012F : 0.022F;
         if (strength <= 0.0F) { strength = 0.0F; decelerating = false; }
      } else {
         strength = Math.min(0.24F, strength + 0.003F);
         if (strength == 0.24F) decelerating = true;
      }
      float factor = strength * Mth.clamp((yawMagnitude + pitchMagnitude) / 30.0F, 0.15F, 1.0F);
      factor *= Mth.lerp(proximity, 1.0F, 0.76F);
      if (f_11537.player.hurtTime > 0) factor *= 0.6F;
      if (attackTicks > 0) { attackTicks--; factor *= 0.65F; }
      float response = smooth(Mth.clamp(strength / 0.03F, 0.0F, 1.0F));
      boolean moving = f_11537.player.getDeltaMovement().horizontalDistanceSqr() > 0.003
            && entity.getDeltaMovement().horizontalDistanceSqr() > 0.003;
      boolean onTarget = HitboxAimPoint.rayIntersection(eye, current, box, 6.0).isPresent();
      if (onTarget && yawMagnitude < 3.5F && pitchMagnitude < 3.0F) {
         yawMomentum *= Mth.lerp(response, 0.72F, 0.987F);
         pitchMomentum *= 0.985F;
      } else {
         float inertia = moving ? 0.32F : 0.25F;
         ThreadLocalRandom random = ThreadLocalRandom.current();
         yawMomentum = yawMomentum * inertia + (yawDiff + (float)random.nextGaussian() * 0.055F) * factor * (1.0F - inertia) * 1.2F;
         pitchMomentum = pitchMomentum * inertia + (pitchDiff + (float)random.nextGaussian() * 0.028F) * factor * (1.0F - inertia);
      }
      phase++;
      AABB original = entity.getBoundingBox();
      double dx = eye.x - Mth.clamp(eye.x, original.minX, original.maxX);
      double dz = eye.z - Mth.clamp(eye.z, original.minZ, original.maxZ);
      float closeMultiplier = strength <= 0.0F ? 0.65F : Math.hypot(dx, dz) <= 0.9 ? 0.93F : 1.0F;
      float yawStep = yawMomentum * response + (float)Math.sin(phase) * 0.1F * closeMultiplier * response;
      float pitchStep = pitchMomentum * 0.85F;
      float limit = moving ? 10.8F : 15.6F;
      if (yawMagnitude < 10.0F) limit = Math.min(limit, yawMagnitude * 1.32F + 1.2F);
      yawStep = Mth.clamp(yawStep, -limit, limit);
      pitchStep = Mth.clamp(pitchStep, -limit * 0.14F, limit * 0.14F);
      if (response == 0.0F) yawStep = 0.0F;
      float gcd = RotationSensitivity.currentMinimumStep();
      return new Vector2f(current.x + Math.round(yawStep / gcd) * gcd,
            Mth.clamp(current.y + Math.round(pitchStep / gcd) * gcd, -90.0F, 90.0F));
   }

   public void onAttack() {
      long now = System.nanoTime();
      if (lastAttackNanos == 0L || now - lastAttackNanos >= 150_000_000L) {
         lastAttackNanos = now;
         attackTicks = 1;
         decelerating = false;
         strength = Math.max(strength, 0.12F);
         yawMomentum *= 0.88F;
         pitchMomentum *= 0.86F;
      }
   }

   private Vec3 multipoint(LivingEntity entity, Vec3 eye, Vector2f current) {
      AABB box = entity.getBoundingBox();
      ThreadLocalRandom random = ThreadLocalRandom.current();
      if (pointVelocity.equals(Vec3.ZERO)) pointVelocity = new Vec3(random.nextDouble(-0.02, 0.02), random.nextDouble(-0.02, 0.02), random.nextDouble(-0.02, 0.02));
      if (pointOffset.equals(Vec3.ZERO)) pointOffset = new Vec3(0, box.getYsize() * 0.5, 0);
      pointOffset = pointOffset.add(pointVelocity);
      double vx = pointVelocity.x, vy = pointVelocity.y, vz = pointVelocity.z;
      if (pointOffset.x >= (box.getXsize() - 0.1) / 2) vx = -random.nextDouble(0.005, 0.015);
      else if (pointOffset.x <= -(box.getXsize() - 0.1) / 2) vx = random.nextDouble(0.005, 0.015);
      if (pointOffset.y >= box.getYsize() * 0.75) vy = -random.nextDouble(0.0015, 0.015);
      else if (pointOffset.y <= box.getYsize() * 0.3) vy = random.nextDouble(0.0015, 0.015);
      if (pointOffset.z >= (box.getZsize() - 0.1) / 2) vz = -random.nextDouble(0.005, 0.015);
      else if (pointOffset.z <= -(box.getZsize() - 0.1) / 2) vz = random.nextDouble(0.005, 0.015);
      pointVelocity = new Vec3(vx, vy, vz);
      if (HitboxAimPoint.rayIntersection(eye, current, box, 128.0).isEmpty()) {
         float bound = (float)(box.getXsize() / 2.0) * 0.8F;
         for (float x = -bound; x <= bound; x += 0.1F)
            for (float z = -bound; z <= bound; z += 0.1F)
               for (float y = (float)(box.getYsize() * 0.9); y >= box.getYsize() * 0.3; y -= 0.1F) {
                  Vec3 candidate = entity.position().add(x, y, z);
                  Vec3 d = candidate.subtract(eye);
                  Vector2f angle = new Vector2f((float)Math.toDegrees(Math.atan2(-d.x, d.z)), (float)-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
                  if (HitboxAimPoint.rayIntersection(eye, angle, box, 128.0).isPresent()) {
                     pointOffset = new Vec3(x, y, z);
                     return candidate;
                  }
               }
      }
      return entity.position().add(pointOffset);
   }

   private static double distanceToBox(Vec3 p, AABB b) {
      double x = p.x - Mth.clamp(p.x, b.minX, b.maxX);
      double y = p.y - Mth.clamp(p.y, b.minY, b.maxY);
      double z = p.z - Mth.clamp(p.z, b.minZ, b.maxZ);
      return Math.sqrt(x*x + y*y + z*z);
   }
   private static float smooth(float x) { x = Mth.clamp(x, 0.0F, 1.0F); return x*x*(3.0F-2.0F*x); }
   @Override public void m_1801() {
      target = null; strength = yawMomentum = pitchMomentum = 0.0F;
      decelerating = false; attackTicks = 0; lastAttackNanos = 0L;
      phase = ThreadLocalRandom.current().nextDouble(Math.PI * 2.0);
      pointOffset = pointVelocity = Vec3.ZERO;
   }
}
