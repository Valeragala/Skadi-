package dev.dimasik.client.system.rotation;

import java.util.Random;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public final class FtTestRotation extends RotationStrategy {
   private final Random random = new Random();
   private final FtTestTurn turn = new FtTestTurn(random);
   private final HitboxAimPoint aim = new HitboxAimPoint(random);
   private LivingEntity target;
   private Vec3 lastRelativeHit;
   private int lastTurnTick = Integer.MIN_VALUE;
   private double attackReach;

   public FtTestRotation() {
      super(null, Speed.SLOW);
   }

   public void track(LivingEntity next, double reach) {
      if (next != target) {
         m_1801();
         target = next;
      }
      attackReach = reach;
      setTargetPosition(aim.sample(next.getBoundingBox(), f_11537.player.tickCount));
   }

   @Override
   public Vector2f calculateRotation(Vector2f current, Vector2f desired) {
      var player = f_11537.player;
      if (f_25114 || target == null || player == null || !target.isAlive() || player.level() != target.level()) {
         return new Vector2f(desired);
      }
      if (lastTurnTick == player.tickCount) return new Vector2f(current);
      lastTurnTick = player.tickCount;
      double tempo = FtTestTurn.tempo(player.distanceTo(target), attackReach, player.getDeltaMovement().horizontalDistance(),
            player.fallDistance, player.getAttackAnim(1.0F));
      double gain = RotationSensitivity.currentSensitivityGain();
      Vector2f delta = turn.step(current, desired, tempo, RotationSensitivity.mouseStepsToDegrees(1L, gain));
      return new Vector2f(current.x + RotationSensitivity.quantizeWithGain(delta.x, gain),
            Math.clamp(current.y + RotationSensitivity.quantizeWithGain(delta.y, gain), -90.0F, 90.0F));
   }

   /** A hit is compared in the target's own box, so translating the entity cannot fake a new spot. */
   public Vec3 attackPoint(LivingEntity entity, Vec3 eye, Vector2f sent, double reach, boolean throughWalls) {
      if (target != entity || target == null || !target.isAlive() || eye == null || sent == null) return null;
      AABB box = target.getBoundingBox();
      Vec3 hit = HitboxAimPoint.rayIntersection(eye, sent, box, reach).orElse(null);
      if (hit == null) return null;
      if (box.contains(eye)) {
         // Entry is always the eye when the boxes overlap. Compare the forward exit instead.
         Vec3 end = eye.add(Vec3.directionFromRotation(sent.y, sent.x).scale(reach));
         hit = box.clip(end, eye).orElse(end);
      }
      if (!throughWalls && f_11537.level.clip(new ClipContext(eye, hit, ClipContext.Block.OUTLINE,
            ClipContext.Fluid.NONE, f_11537.player)).getType() != HitResult.Type.MISS) return null;
      if (box.getXsize() <= 0 || box.getYsize() <= 0 || box.getZsize() <= 0) return null;
      Vec3 relative = new Vec3((hit.x - box.minX) / box.getXsize(), (hit.y - box.minY) / box.getYsize(),
            (hit.z - box.minZ) / box.getZsize());
      return lastRelativeHit == null || lastRelativeHit.distanceToSqr(relative) >= 0.0001 ? relative : null;
   }

   public void recordAttack(Vec3 relativeHit) {
      lastRelativeHit = relativeHit;
      aim.retarget(f_11537.player.tickCount);
   }

   @Override
   public void m_1801() {
      target = null;
      targetPosition = null;
      lastRelativeHit = null;
      lastTurnTick = Integer.MIN_VALUE;
      aim.reset();
      turn.reset();
   }
}
