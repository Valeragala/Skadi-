package dev.dimasik.client.system.aura;

import java.util.Locale;

/**
 * Experimental reverse sprint-knockback timing, not a verified Grim bypass.
 * Uses a normal movement update to turn away, one attack at the start of the
 * next tick, then the next normal movement update to restore aim.
 */
public final class ReverseKnockbackExperiment {
   private enum Phase { IDLE, PREPARED, ARMED, RECOVERING }
   private Phase phase = Phase.IDLE;
   private Object session;
   private Object target;
   private int preparedTick;
   private float yaw;
   private Object waitingSession;
   private Object waitingTarget;
   private int waitingTick;
   public enum AttackRoute { NORMAL, WAIT, REVERSE }

   /** Give preparation two movement updates; an unavailable experiment must not starve Aura. */
   public AttackRoute route(boolean enabled, boolean eligible, boolean aligned, Object session, Object target, int tick) {
      if (this.isPending()) {
         return enabled && eligible && aligned && this.canAttack(session, target, tick)
            ? AttackRoute.REVERSE : AttackRoute.WAIT;
      }
      if (!enabled || !eligible) {
         this.clearWaiting();
         return AttackRoute.NORMAL;
      }
      if (this.waitingSession != session || this.waitingTarget != target || tick < this.waitingTick) {
         this.waitingSession = session;
         this.waitingTarget = target;
         this.waitingTick = tick;
      }
      return (long)tick - this.waitingTick >= 2L ? AttackRoute.NORMAL : AttackRoute.WAIT;
   }

   public void normalAttackCompleted() { this.clearWaiting(); }

   private void clearWaiting() {
      this.waitingSession = null;
      this.waitingTarget = null;
      this.waitingTick = 0;
   }

   public static boolean supportsAddress(String address) {
      if (address == null) return false;
      String host = address.trim().toLowerCase(Locale.ROOT);
      int colon = host.indexOf(':');
      if (colon >= 0) host = host.substring(0, colon);
      if (host.endsWith(".")) host = host.substring(0, host.length() - 1);
      return host.equals("mc.reallyworld.me") || host.equals("localhost") || host.equals("127.0.0.1");
   }

   public static float pullYaw(double targetDeltaX, double targetDeltaZ) {
      if (!Double.isFinite(targetDeltaX) || !Double.isFinite(targetDeltaZ)
            || Math.hypot(targetDeltaX, targetDeltaZ) < 1.0E-4) return Float.NaN;
      return wrap((float)Math.toDegrees(Math.atan2(-targetDeltaX, targetDeltaZ)) + 180.0F);
   }

   public static boolean isPullAligned(float yaw, double targetDeltaX, double targetDeltaZ) {
      float desired = pullYaw(targetDeltaX, targetDeltaZ);
      return Float.isFinite(yaw) && Float.isFinite(desired) && Math.abs(wrap(yaw - desired)) <= 20.0F;
   }

   public boolean prepare(Object session, Object target, int tick, float reverseYaw) {
      if (this.phase != Phase.IDLE || session == null || target == null || !Float.isFinite(reverseYaw)) return false;
      this.session = session;
      this.target = target;
      this.preparedTick = tick;
      this.yaw = wrap(reverseYaw);
      this.phase = Phase.PREPARED;
      return true;
   }

   public void movementSent(Object session, Object target, int tick, float sentYaw) {
      if (this.phase == Phase.PREPARED && this.session == session && this.target == target
            && this.preparedTick == tick && Float.isFinite(sentYaw) && Math.abs(wrap(sentYaw - this.yaw)) < 0.01F) {
         this.phase = Phase.ARMED;
      } else if (this.phase != Phase.IDLE && (this.session != session || this.target != target
            || this.preparedTick != tick || this.phase == Phase.PREPARED
            || !Float.isFinite(sentYaw) || Math.abs(wrap(sentYaw - this.yaw)) >= 0.01F)) {
         // A failed preparation or the normal return movement expires the attack window.
         this.reset();
      }
   }

   public boolean canAttack(Object session, Object target, int tick) {
      return this.phase == Phase.ARMED && this.session == session && this.target == target
         && (long)tick - this.preparedTick == 1L;
   }

   public boolean consume(Object session, Object target, int tick) {
      if (!this.canAttack(session, target, tick)) return false;
      this.phase = Phase.RECOVERING;
      return true;
   }

   public interface AttackAccess {
      float localYaw();
      void localYaw(float yaw);
      void sprint(boolean sprinting);
      void attack();
   }

   public boolean attack(Object session, Object target, int tick, AttackAccess access) {
      if (!this.consume(session, target, tick)) return false;
      float originalYaw = access.localYaw();
      try {
         access.localYaw(this.yaw);
         access.sprint(true);
         access.attack();
         return true;
      } finally {
         try {
            access.localYaw(originalYaw);
         } finally {
            access.sprint(false);
         }
      }
   }

   public boolean isPending() { return this.phase != Phase.IDLE; }
   public float yaw() { return this.yaw; }

   public void reset() {
      this.clearWaiting();
      this.phase = Phase.IDLE;
      this.session = null;
      this.target = null;
      this.preparedTick = 0;
      this.yaw = 0;
   }

   private static float wrap(float angle) {
      float result = angle % 360.0F;
      if (result >= 180.0F) result -= 360.0F;
      if (result < -180.0F) result += 360.0F;
      return result;
   }
}
