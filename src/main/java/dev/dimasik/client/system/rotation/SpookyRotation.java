package dev.dimasik.client.system.rotation;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * Spooky aura rotation: full two axis acquisition with a hard lock.
 * The aim is owned by the rotation itself (the aura only decides when to hit).
 */
public final class SpookyRotation extends RotationStrategy {
   private final SpookyAim aim = new SpookyAim(new Random());

   public SpookyRotation(Vec3 targetPosition) {
      super(targetPosition, Speed.SLOW);
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f targetRotation) {
      if (f_11537.player == null) {
         return new Vector2f(current);
      }
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      boolean test = aura != null && aura.isSpTestEnabled();
      RotationManager manager = DimasikClient.m_9057().m_9052().m_6342();
      float mouseStep = RotationSensitivity.currentMinimumStep();
      if (this.f_25114) {
         // The rotation was released: settle back into the player's own view.
         this.aim.reset();
         return this.aim.returnTo(current, targetRotation, mouseStep);
      }

      LivingEntity target = aura == null ? null : aura.m_1114();
      if (target == null) {
         this.aim.reset();
         return new Vector2f(current);
      }

      return this.aim.updateWithCamera(
            current,
            manager.getCameraRotation(),
            f_11537.player.getEyePosition(),
            this.aimEye(),
            target.getBoundingBox(),
            target.getDeltaMovement().subtract(f_11537.player.getDeltaMovement()),
            target.getId(),
            f_11537.player.tickCount,
            aura.getMainBlAttackReach(),
            mouseStep,
            test
      );
   }

   /**
    * The rotation is computed at the head of the tick, but the attack is validated against
    * the position that is actually sent after the movement. Aim from that position.
    */
   private Vec3 aimEye() {
      Vec3 base = f_11537.player.getEyePosition();
      Vec3 motion = f_11537.player.getDeltaMovement();
      if (motion.lengthSqr() > 9.0) {
         return base;
      }
      double vertical = f_11537.player.onGround() ? 0.0 : motion.y;
      return base.add(motion.x, vertical, motion.z);
   }

   @Override
   public void m_1801() {
      this.aim.reset();
   }

   public boolean isManualAimOnTarget(Vector2f camera) {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      return f_11537.player != null && aura != null && aura.isSpTestEnabled() && aura.m_1114() != null
            && HitboxAimPoint.rayIntersection(f_11537.player.getEyePosition(), camera,
                  aura.m_1114().getBoundingBox(), aura.getMainBlAttackReach()).isPresent();
   }

   /** True while the crosshair is travelling to a freshly picked point of the hitbox. */
   public boolean isAcquiring() {
      return this.aim.isAcquiring();
   }

   public boolean isAligned(LivingEntity target, Vec3 eye, Vector2f rotation, double reach) {
      if (target == null || f_11537.player == null || f_11537.level == null) return false;
      boolean aligned = HitboxAimPoint.rayIntersection(eye, rotation, target.getBoundingBox(), reach)
            .filter(hit -> f_11537.level.clip(new ClipContext(eye, hit,
                  ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player)).getType() == HitResult.Type.MISS)
            .isPresent();
      if (!aligned) {
         // Locked, but the rotation that was actually sent cannot hit: correct on the next
         // tick instead of freezing on a stale aim.
         this.aim.invalidate();
      }
      return aligned;
   }
}
