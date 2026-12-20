package dev.dimasik.client.system.aura;

public final class WallHitV3Test {
   private static void check(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }

   private static void phase(WallHitV3.Phase expected, WallHitV3.Phase actual, String message) {
      if (expected != actual) throw new AssertionError(message + ": expected " + expected + ", got " + actual);
   }

   public static void main(String[] args) {
      Object player = new Object(), connection = new Object(), level = new Object(), target = new Object();
      WallHitV3 v3 = new WallHitV3();
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, connection, level, target, "block", 10, 7), "Initial attempt");
      v3.attempted(10); // An outgoing packet cancelled by another module never arms a hit.
      phase(WallHitV3.Phase.WAIT, v3.phase(player, connection, level, target, "block", 10, 8), "Cancelled stop");
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, connection, level, target, "block", 11, 8), "Retry next tick");

      v3.attempted(11);
      v3.arm(player, connection, level, target, "block", 11, 8);
      check(v3.hasPending(), "Accepted block action must arm the attack");
      phase(WallHitV3.Phase.WAIT, v3.phase(player, connection, level, target, "block", 11, 8), "Wait for movement");
      phase(WallHitV3.Phase.READY, v3.phase(player, connection, level, target, new String("block"), 11, 9),
            "Attack may run immediately after normal movement in the same tick");
      v3.clear();
      phase(WallHitV3.Phase.WAIT, v3.phase(player, connection, level, target, "block", 11, 9), "Only one preparation per tick");

      v3.attempted(12);
      v3.arm(player, connection, level, target, "block", 12, 10);
      phase(WallHitV3.Phase.READY, v3.phase(player, connection, level, target, "block", 13, 11),
            "Tick-end boundary permits an attack on the next tick");
      v3.clear();
      v3.attempted(13);
      v3.arm(player, connection, level, target, "block", 13, 11);
      phase(WallHitV3.Phase.WAIT, v3.phase(player, connection, level, target, "block", 14, 11), "No boundary, no attack");
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, connection, level, target, "block", 15, 12), "Stale preparation expires");
      v3.attempted(15);
      v3.arm(player, connection, level, target, "block", 15, 12);
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, new Object(), level, target, "block", 16, 13), "Connection changed");
      v3.attempted(16);
      v3.arm(player, connection, level, target, "block", 16, 13);
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, connection, level, new Object(), "block", 17, 14), "Target changed");
      v3.attempted(17);
      v3.arm(player, connection, level, target, "block", 17, 14);
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, connection, level, target, "changed", 18, 15), "Block changed");
      v3.reset();
      check(!v3.hasPending(), "Reset clears pending state");
      phase(WallHitV3.Phase.PREPARE, v3.phase(player, connection, level, target, "block", 17, 14), "Reset allows a fresh context");

      WallHitFeedback feedback = new WallHitFeedback();
      feedback.attempted(42, 7, 100L);
      feedback.attempted(42, 7, 2_000_000_000L);
      feedback.damage(41, 7, 7);
      feedback.damage(42, 8, 8);
      feedback.damage(42, 7, 8);
      check(!feedback.shouldReport(42, 3_000_000_099L), "Wait for the observation window");
      check(feedback.shouldReport(42, 3_000_000_100L),
            "Unrelated damage must not confirm an attack or extend the observation window");
      feedback.reset();
      feedback.attempted(42, 7, 100L);
      feedback.damage(42, 7, 7);
      check(!feedback.shouldReport(42, 4_000_000_000L), "Matching direct damage confirms the attempt");
      feedback.reset();
      feedback.attempted(42, 7, 100L);
      check(!feedback.shouldReport(43, 4_000_000_000L), "Changing targets clears stale feedback");
      System.out.println("WallHitV3 timing, context and feedback checks passed.");
   }
}
