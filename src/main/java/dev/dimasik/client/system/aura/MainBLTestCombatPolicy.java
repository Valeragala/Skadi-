package dev.dimasik.client.system.aura;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Range, close-combat and charge rules used by Skadi DLC's AuraAttacker. */
public final class MainBLTestCombatPolicy {
   private MainBLTestCombatPolicy() {}

   public static double distanceSquared(Vec3 eye, AABB box) {
      double x = Mth.clamp(eye.x, box.minX, box.maxX) - eye.x;
      double y = Mth.clamp(eye.y, box.minY, box.maxY) - eye.y;
      double z = Mth.clamp(eye.z, box.minZ, box.maxZ) - eye.z;
      return x * x + y * y + z * z;
   }

   public static boolean inReach(Vec3 eye, AABB box, double reach) {
      return reach >= 0.0 && Double.isFinite(reach) && distanceSquared(eye, box) <= reach * reach;
   }

   public static boolean needsAimCheck(Vec3 eye, Vec3 playerPosition, AABB box) {
      Vec3 center = box.getCenter();
      double x = center.x - playerPosition.x;
      double z = center.z - playerPosition.z;
      return distanceSquared(eye, box) > 6.25 && x * x + z * z > 2.25;
   }

   public static boolean charged(float charge, int ticksSinceAttack, boolean itemCooling,
         boolean flightLike, boolean creativeFlight, boolean criticalPossible, double fallDistance, boolean mace) {
      if (itemCooling) return false;
      if (flightLike) return charge >= (criticalPossible ? 0.90F : 0.99F) && ticksSinceAttack >= 2;
      if (creativeFlight) return charge >= 0.90F && ticksSinceAttack >= 10;
      // The short falling delay is for mace smashes, not uncharged sword/axe hits.
      if (mace && fallDistance > 1.5) return ticksSinceAttack > 3;
      if (mace) return charge >= 0.90F;
      return charge >= 0.90F && ticksSinceAttack >= 10;
   }

   public static boolean requiresCritical(boolean critOnly, boolean onlyInJump, boolean onGround, boolean jumpRequested) {
      // "Only in jump" permits ordinary ground attacks, but still requires crits during a jump.
      return critOnly && (!onlyInJump || !onGround || jumpRequested);
   }

   public static boolean criticalReady(boolean required, boolean criticalPossible, float charge) {
      // Player.attack uses a strict > 0.9 check; exactly 0.9 is an ordinary hit.
      return !required || (criticalPossible && charge > 0.90F);
   }

   public static boolean sprintAllowsCritical(boolean required, boolean sprinting, boolean wasSprinting) {
      return !required || (!sprinting && !wasSprinting);
   }
}
