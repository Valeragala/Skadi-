package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.aura.MainBLTestCombatPolicy;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/** Repairs an attack ray after the normal DLC rotation has been rounded to mouse steps. */
public final class MainBLTestAttackAim {
   private MainBLTestAttackAim() {}

   public static boolean isAligned(Vec3 eye, AABB box, Vector2f rotation, double reach, Predicate<Vec3> clearLineOfSight) {
      if (!MainBLTestCombatPolicy.inReach(eye, box, reach)) return false;
      return HitboxAimPoint.rayIntersection(eye, rotation, box, reach).filter(clearLineOfSight).isPresent();
   }

   public static Optional<Vector2f> resolve(Vec3 eye, AABB box, double reach, Vector2f preferred,
         double sensitivity, UnaryOperator<Vector2f> rotate) {
      if (!MainBLTestCombatPolicy.inReach(eye, box, reach)) return Optional.empty();
      if (HitboxAimPoint.rayIntersection(eye, preferred, box, reach).isPresent()) {
         return Optional.of(new Vector2f(preferred));
      }

      // A point may be beyond reach while the ray to it enters the front of the box in reach.
      // Start inside the nearest face, then reduce the inset for very small reachable corners.
      double step = mouseStep(sensitivity);
      for (double inset : new double[]{0.1, 0.02, 0.002, 0.0}) {
         double dx = Math.min(inset, (box.maxX - box.minX) * 0.25);
         double dy = Math.min(inset, (box.maxY - box.minY) * 0.25);
         double dz = Math.min(inset, (box.maxZ - box.minZ) * 0.25);
         Vec3 point = new Vec3(Mth.clamp(eye.x, box.minX + dx, box.maxX - dx),
               Mth.clamp(eye.y, box.minY + dy, box.maxY - dy),
               Mth.clamp(eye.z, box.minZ + dz, box.maxZ - dz));
         Vector2f desired = HitboxAimPoint.rotationTo(eye, point);
         // Ceil rounding can push a ray outside a distant edge. Check adjacent mouse steps
         // through the same limiter and rounding as the rotation that will actually be sent.
         for (int yawOffset : new int[]{0, -1, 1}) {
            for (int pitchOffset : new int[]{0, -1, 1}) {
               Vector2f candidate = rotate.apply(new Vector2f((float)(desired.x + yawOffset * step),
                     Mth.clamp((float)(desired.y + pitchOffset * step), -90.0F, 90.0F)));
               if (HitboxAimPoint.rayIntersection(eye, candidate, box, reach).isPresent()) {
                  return Optional.of(candidate);
               }
            }
         }
      }
      return Optional.empty();
   }

   static double mouseStep(double sensitivity) {
      double sens = sensitivity * 0.6000000498956214D + 0.19999998556632664D;
      return sens * sens * sens * 8.0D * 0.15000006556510925D;
   }

   static float quantizeRelative(float previous, float desired, double sensitivity) {
      double sens = sensitivity * 0.6000000498956214D + 0.19999998556632664D;
      double gcd = sens * sens * sens * 8.0D;
      return (float)(previous + Math.ceil(((double)(desired - previous) / gcd) / 0.15000006556510925D)
            * gcd * 0.15000006556510925D);
   }
}
