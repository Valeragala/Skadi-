package dev.dimasik.client.system.rotation;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Smooth, sensitivity-stepped aim for Aura's HolyWorld mode. */
public final class HolyWorldRotation extends RotationStrategy {
   private static final float MAX_YAW_STEP = 36.0F;
   private static final float MAX_PITCH_STEP = 22.0F;
   private LivingEntity targetEntity;
   private double reach;
   private boolean throughWalls;

   public HolyWorldRotation() {
      super(null);
   }

   public void track(LivingEntity target, double reach, boolean throughWalls) {
      this.targetEntity = target;
      this.reach = reach;
      this.throughWalls = throughWalls;
      this.setTargetPosition(target.getBoundingBox().getCenter());
   }

   public Vector2f aimFrom(Vec3 eye, Vector2f current) {
      if (this.targetEntity == null || !this.targetEntity.isAlive() || this.targetEntity.level() != f_11537.level) {
         return current;
      }

      AABB box = this.targetEntity.getBoundingBox();
      if (box.contains(eye)) return current;
      double insetX = box.getXsize() * 0.25;
      double insetZ = box.getZsize() * 0.25;
      double x = Mth.clamp(eye.x, box.minX + insetX, box.maxX - insetX);
      double z = Mth.clamp(eye.z, box.minZ + insetZ, box.maxZ - insetZ);
      double height = box.getYsize();
      double torsoY = Mth.clamp(eye.y, box.minY + height * 0.55, box.minY + height * 0.78);
      Vector2f torso = this.aimAt(eye, current, new Vec3(x, torsoY, z));

      if (!f_11537.player.onGround() && f_11537.player.fallDistance > 0.0 && !f_11537.player.isFallFlying()) {
         Vector2f unchangedPitch = new Vector2f(torso.x, current.y);
         if (this.hasClearRay(eye, box, unchangedPitch)) return unchangedPitch;
      }
      if (this.hasClearRay(eye, box, torso)) return torso;

      // The near side of the box can stay reachable when the torso is above or below the player.
      double nearY = Mth.clamp(eye.y, box.minY + height * 0.08, box.maxY - height * 0.08);
      if (nearY == torsoY) return torso;
      Vector2f nearest = this.aimAt(eye, current, new Vec3(x, nearY, z));
      return this.hasClearRay(eye, box, nearest) ? nearest : torso;
   }

   private Vector2f aimAt(Vec3 eye, Vector2f current, Vec3 point) {
      Vector2f desired = HitboxAimPoint.rotationTo(eye, point);
      if (Math.hypot(point.x - eye.x, point.z - eye.z) < 1.0E-5) desired.x = current.x;
      return this.smoothRotation(current, desired);
   }

   private boolean hasClearRay(Vec3 eye, AABB box, Vector2f rotation) {
      return HitboxAimPoint.rayIntersection(eye, rotation, box, this.reach)
         .filter(hit -> this.throughWalls || f_11537.level.clip(new ClipContext(eye, hit,
            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player)).getType() == HitResult.Type.MISS)
         .isPresent();
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f target) {
      // Calculate the tracked aim during the tick update, before input, jumping and travel.
      if (!this.m_7463() && this.targetEntity != null && f_11537.player != null) {
         return this.aimFrom(f_11537.player.getEyePosition(), current);
      }
      return this.smoothRotation(current, target);
   }

   private Vector2f smoothRotation(Vector2f current, Vector2f target) {
      double gain = RotationSensitivity.currentSensitivityGain();
      float yawDelta = Mth.wrapDegrees(target.x - current.x);
      float pitchDelta = target.y - current.y;
      float yawStep = turnStep(yawDelta, MAX_YAW_STEP, gain);
      float pitchStep = turnStep(pitchDelta, MAX_PITCH_STEP, gain);
      return new Vector2f(current.x + yawStep, Mth.clamp(current.y + pitchStep, -90.0F, 90.0F));
   }

   private static float turnStep(float error, float maxStep, double gain) {
      float distance = Math.abs(error);
      float minimum = RotationSensitivity.mouseStepsToDegrees(1L, gain);
      // Small errors should converge to the closest mouse step instead of stalling early.
      float step = Math.min(distance, Mth.clamp(distance * 0.45F, minimum, maxStep));
      return RotationSensitivity.quantizeWithGain(Math.copySign(step, error), gain);
   }

   @Override
   public void m_1801() {
      this.targetEntity = null;
      this.setTargetPosition(null);
   }
}
