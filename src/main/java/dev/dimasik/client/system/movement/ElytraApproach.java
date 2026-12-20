package dev.dimasik.client.system.movement;

/** Distances are in blocks and speeds in blocks per tick. */
public final class ElytraApproach {
   private ElytraApproach() {}

   public static double leadTicks(double gap, double flightSpeed, double radialSpeed,
                                  double targetSpeed, double width, double maxTicks) {
      // Discard interpolation noise and discontinuities such as teleports.
      if (!(targetSpeed > 0.01 && targetSpeed <= 1.5) || maxTicks <= 0) return 0;
      double closingSpeed = Math.max(0.5, flightSpeed - radialSpeed);
      double travel = Math.max(0, gap) / closingSpeed;
      // In reach, keep the aim inside the current box even during a sideways sprint.
      double limit = Math.min(3.0, width * 0.32 + Math.max(0, gap) * 0.5);
      double ticks = Math.min(maxTicks, Math.min(travel + 1.0, limit / targetSpeed));
      return Double.isFinite(ticks) ? ticks : 0;
   }
}
