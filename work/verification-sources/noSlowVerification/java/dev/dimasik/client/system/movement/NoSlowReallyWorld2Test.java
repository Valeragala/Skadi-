package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.movement.NoSlowReallyWorld2Drop.Phase;

/**
 * Regressions for the NoSlow "ReallyWorld2" scheduler, plus a head-to-head against the modes it is
 * meant to improve on: the "test" cycle, the SP3 pattern and the old "Reallyworld" counter.
 *
 * <p>test and SP3 both run {@code F F .} - two full speed ticks out of three with a single vanilla
 * tick in between. The old Reallyworld counter never goes two in a row at all, which is why it
 * reads as broken. ReallyWorld2 has to sit between the two: bursts of two, at least two vanilla
 * ticks between them, no fixed period, and a share of full speed ticks that stays below the two in
 * three of test and SP3 while staying above the old pattern.
 *
 * <p>That alternating schedule is only the fallback. The main path of the mode drops one item at
 * the use start so Grim stops believing the use, and from the tick the held stack size changes the
 * tick runs at full speed with no vanilla tick left to flag - a share the two-in-three of test and
 * SP3 cannot reach. {@link #dropBypass()} covers that path.
 */
public final class NoSlowReallyWorld2Test {
   private static final Object PLAYER = new Object();
   private static final Object OTHER_PLAYER = new Object();
   private static final Object ITEM = new Object();
   private static final Object OTHER_ITEM = new Object();
   private static final int TICKS = 600;
   private static final int FIRST_TICK = 1000;
   private static final long SEED = 42L;
   /** What the old "Reallyworld" counter managed: three pulses per eight ticks, isolated. */
   private static final double OLD_REALLYWORLD_SHARE = 3.0 / 8.0;

   private static int checks;

   public static void main(String[] args) {
      warmUp();
      runShape();
      shareAgainstOldModes();
      stableInsideOneTick();
      restarts();
      dropBypass();
      System.out.println("NoSlow ReallyWorld2: " + checks + " checks passed.");
   }

   /** The first ticks of a use stay vanilla, and a use that barely started never pulses. */
   private static void warmUp() {
      boolean[] pulses = schedule(TICKS);
      for (int i = 0; i < 4; i++) {
         assertTrue(!pulses[i], "tick " + i + " of the ramp in must stay vanilla");
      }

      NoSlowReallyWorld2Cycle fresh = new NoSlowReallyWorld2Cycle(SEED);
      assertTrue(!fresh.shouldPulse(PLAYER, ITEM, FIRST_TICK, 0, true), "useTicks 0 never pulses");
      assertTrue(!fresh.shouldPulse(PLAYER, ITEM, FIRST_TICK + 1, 1, true), "useTicks 1 never pulses");
   }

   /** No run of full speed ticks is longer than two, and vanilla always gets at least two. */
   private static void runShape() {
      boolean[] pulses = schedule(TICKS);
      int fastRun = 0;
      int slowRun = 0;
      int minSlowRun = Integer.MAX_VALUE;
      boolean insideFastRun = false;
      for (boolean pulse : pulses) {
         if (pulse) {
            if (!insideFastRun) {
               if (slowRun > 0) {
                  minSlowRun = Math.min(minSlowRun, slowRun);
               }
               slowRun = 0;
               insideFastRun = true;
            }
            fastRun++;
            assertTrue(fastRun <= 2, "full speed run of " + fastRun + " ticks");
         } else {
            if (insideFastRun) {
               fastRun = 0;
               insideFastRun = false;
            }
            slowRun++;
         }
      }
      assertTrue(minSlowRun < Integer.MAX_VALUE, "the schedule must actually pulse");
      assertTrue(minSlowRun >= 2, "every vanilla run is at least two ticks, shortest was " + minSlowRun);
   }

   /**
    * The share of full speed ticks: below the two ticks out of three of "test" and SP3, above the
    * three ticks out of eight of the old Reallyworld pattern.
    */
   private static void shareAgainstOldModes() {
      double rw2 = share(schedule(TICKS));
      double test = share(testSchedule(TICKS));
      double sp3 = share(sp3Schedule(TICKS));
      double oldReallyWorld = share(oldReallyWorldSchedule(TICKS));

      assertTrue(oldReallyWorld < 0.40, "the old Reallyworld pattern is the weak baseline: " + pct(oldReallyWorld));
      assertTrue(rw2 > oldReallyWorld,
         "ReallyWorld2 must be more active than the old Reallyworld pattern (" + pct(rw2) + " vs " + pct(oldReallyWorld) + ")");
      assertTrue(rw2 > 0.36, "ReallyWorld2 is too passive to be felt: " + pct(rw2));
      assertTrue(rw2 < 0.52, "ReallyWorld2 is as aggressive as the modes it replaces: " + pct(rw2));
      assertTrue(test > 0.60, "the test mode is expected to pulse two ticks in three: " + pct(test));
      assertTrue(sp3 > 0.60, "SP3 is expected to pulse two ticks in three: " + pct(sp3));
      assertTrue(rw2 < test, "ReallyWorld2 must pulse less often than test (" + pct(rw2) + " vs " + pct(test) + ")");
      assertTrue(rw2 < sp3, "ReallyWorld2 must pulse less often than SP3 (" + pct(rw2) + " vs " + pct(sp3) + ")");
   }

   /** Several input queries inside one tick are answered with the same verdict. */
   private static void stableInsideOneTick() {
      NoSlowReallyWorld2Cycle cycle = new NoSlowReallyWorld2Cycle(SEED);
      for (int i = 0; i < TICKS; i++) {
         boolean first = cycle.shouldPulse(PLAYER, ITEM, FIRST_TICK + i, i, true);
         boolean second = cycle.shouldPulse(PLAYER, ITEM, FIRST_TICK + i, i, true);
         boolean third = cycle.shouldPulse(PLAYER, ITEM, FIRST_TICK + i, i, true);
         assertTrue(first == second && second == third, "tick " + i + " must not advance twice");
      }
   }

   /** Anything that breaks continuity restarts the schedule from the vanilla warm-up. */
   private static void restarts() {
      assertTrue(restartsWhen(true, (cycle, tick, eligible) ->
            cycle.shouldPulse(OTHER_PLAYER, ITEM, tick, tick, eligible)),
         "a different player restarts the schedule");
      assertTrue(restartsWhen(true, (cycle, tick, eligible) ->
            cycle.shouldPulse(PLAYER, OTHER_ITEM, tick, tick, eligible)),
         "a different stack restarts the schedule");
      assertTrue(restartsWhen(true, (cycle, tick, eligible) ->
            cycle.shouldPulse(PLAYER, ITEM, tick + 5, tick, eligible)),
         "a tick gap restarts the schedule");
      assertTrue(restartsWhen(true, (cycle, tick, eligible) ->
            cycle.shouldPulse(PLAYER, ITEM, tick, 2, eligible)),
         "an item use that goes backwards restarts the schedule");
      assertTrue(restartsWhen(false, (cycle, tick, eligible) ->
            cycle.shouldPulse(PLAYER, ITEM, tick, tick, eligible)),
         "an ineligible tick restarts the schedule");
   }

   /** The drop path: vanilla while the held slot write is in flight, full speed from it on. */
   private static void dropBypass() {
      int timeout = 12;
      int confirmAt = 4;

      // A use whose drop lands: every tick before the held stack changes stays vanilla, every
      // tick from the change on runs at full speed - which leaves the mode mostly full speed.
      NoSlowReallyWorld2Drop working = new NoSlowReallyWorld2Drop();
      int slowTicks = 0;
      int fullTicks = 0;
      for (int i = 0; i < 32; i++) {
         int count = i < confirmAt ? 10 : 9;
         int tick = FIRST_TICK + i;
         boolean send = working.openUse(PLAYER, i, tick, count, timeout, true);
         assertTrue(send == (i == 0), "the drop goes out exactly once, tick " + i);
         Phase phase = working.phase(tick, count);
         if (i < confirmAt) {
            assertTrue(phase == Phase.SLOW, "tick " + i + " waits for the slot write in vanilla");
            slowTicks++;
         } else {
            assertTrue(phase == Phase.FULL, "tick " + i + " runs at full speed after the slot write");
            fullTicks++;
         }
         assertTrue(working.phase(tick, count) == phase, "tick " + i + " must not change its verdict");
      }
      assertTrue(slowTicks == confirmAt, "the vanilla part is the wait, not the whole use");
      double share = fullTicks / 32.0;
      assertTrue(share > 0.75,
         "the confirmed drop must beat the two in three of test and SP3: " + pct(share));

      // A use whose drop never lands: vanilla until the timeout runs out, then the alternating
      // schedule takes over instead of staying vanilla for the rest of the use.
      NoSlowReallyWorld2Drop failing = new NoSlowReallyWorld2Drop();
      for (int i = 0; i <= timeout + 3; i++) {
         int tick = FIRST_TICK + i;
         failing.openUse(PLAYER, i, tick, 10, timeout, true);
         Phase phase = failing.phase(tick, 10);
         if (i <= timeout) {
            assertTrue(phase == Phase.SLOW, "tick " + i + " still waits inside the timeout");
         } else {
            assertTrue(phase == Phase.FALLBACK, "tick " + i + " past the timeout falls back");
         }
      }

      // A stack of one cannot drop: the use runs the alternating schedule right away.
      NoSlowReallyWorld2Drop single = new NoSlowReallyWorld2Drop();
      assertTrue(!single.openUse(PLAYER, 1, FIRST_TICK, 1, timeout, false),
         "a held stack of one never sends a drop");
      assertTrue(single.phase(FIRST_TICK, 1) == Phase.FALLBACK,
         "without a drop the alternating schedule runs from the first tick");

      // A Grim alert during the full speed phase pulls everything back to the alternating
      // schedule, and only a module toggle arms the drop again.
      NoSlowReallyWorld2Drop alerted = new NoSlowReallyWorld2Drop();
      alerted.openUse(PLAYER, 1, FIRST_TICK, 10, timeout, true);
      assertTrue(alerted.phase(FIRST_TICK, 10) == Phase.SLOW, "the drop tick stays vanilla");
      alerted.openUse(PLAYER, 2, FIRST_TICK + 1, 9, timeout, true);
      assertTrue(alerted.phase(FIRST_TICK + 1, 9) == Phase.FULL, "the confirmed path reaches full speed");
      alerted.revert();
      assertTrue(alerted.phase(FIRST_TICK + 1, 9) == Phase.FALLBACK,
         "a Grim alert pulls the use back to the alternating schedule");
      assertTrue(alerted.isReverted(), "the alert sticks");
      alerted.endUse();
      assertTrue(!alerted.openUse(PLAYER, 1, FIRST_TICK + 5, 10, timeout, true),
         "after an alert no further drops go out");
      assertTrue(alerted.phase(FIRST_TICK + 5, 10) == Phase.FALLBACK,
         "after an alert every use runs the alternating schedule");
      alerted.clearRevert();
      alerted.endUse();
      assertTrue(alerted.openUse(PLAYER, 1, FIRST_TICK + 40, 10, timeout, true),
         "toggling the module arms the drop again");

      // A second use starts the path over: the full speed phase does not carry over, and a
      // different player starts its own path.
      NoSlowReallyWorld2Drop again = new NoSlowReallyWorld2Drop();
      again.openUse(PLAYER, 1, FIRST_TICK, 10, timeout, true);
      again.phase(FIRST_TICK, 10);
      again.openUse(PLAYER, 2, FIRST_TICK + 1, 9, timeout, true);
      assertTrue(again.phase(FIRST_TICK + 1, 9) == Phase.FULL, "the first use reaches full speed");
      assertTrue(again.openUse(PLAYER, 1, FIRST_TICK + 2, 10, timeout, true),
         "a new use sends its own drop");
      assertTrue(again.phase(FIRST_TICK + 2, 10) == Phase.SLOW,
         "a new use starts vanilla again, the old full speed phase is over");
      assertTrue(again.openUse(OTHER_PLAYER, 5, FIRST_TICK + 3, 10, timeout, true),
         "a different player starts its own path");
      again.endUse();
      assertTrue(again.phase(FIRST_TICK + 4, 10) == Phase.SLOW,
         "without an open use nothing is touched");
   }

   private interface Step {
      boolean run(NoSlowReallyWorld2Cycle cycle, int tick, boolean eligible);
   }

   /**
    * True when the break tick stayed vanilla and so did the tick after it: the schedule started
    * over from its warm-up instead of continuing the run it was in.
    */
   private static boolean restartsWhen(boolean breakEligible, Step step) {
      NoSlowReallyWorld2Cycle cycle = new NoSlowReallyWorld2Cycle(SEED);
      for (int i = 0; i < 40; i++) {
         cycle.shouldPulse(PLAYER, ITEM, FIRST_TICK + i, i, true);
      }
      boolean duringBreak = step.run(cycle, FIRST_TICK + 40, breakEligible);
      boolean afterBreak = step.run(cycle, FIRST_TICK + 41, true);
      return !duringBreak && !afterBreak;
   }

   private static boolean[] schedule(int ticks) {
      NoSlowReallyWorld2Cycle cycle = new NoSlowReallyWorld2Cycle(SEED);
      boolean[] pulses = new boolean[ticks];
      for (int i = 0; i < ticks; i++) {
         pulses[i] = cycle.shouldPulse(PLAYER, ITEM, FIRST_TICK + i, i, true);
      }
      return pulses;
   }

   private static boolean[] testSchedule(int ticks) {
      NoSlowTestCycle cycle = new NoSlowTestCycle();
      boolean[] pulses = new boolean[ticks];
      for (int i = 0; i < ticks; i++) {
         pulses[i] = cycle.shouldPulse(PLAYER, ITEM, FIRST_TICK + i, i, true);
      }
      return pulses;
   }

   /** What SP3 does while eating: a slowdown tick only when useTicks % 3 == 1. */
   private static boolean[] sp3Schedule(int ticks) {
      boolean[] pulses = new boolean[ticks];
      for (int i = 0; i < ticks; i++) {
         pulses[i] = i >= 2 && i % 3 != 1;
      }
      return pulses;
   }

   /** What the old Reallyworld mode did: a {2, 3, 3} counter firing a single tick at a time. */
   private static boolean[] oldReallyWorldSchedule(int ticks) {
      int[] pattern = {2, 3, 3};
      boolean[] pulses = new boolean[ticks];
      int counter = 0;
      int index = 0;
      for (int i = 0; i < ticks; i++) {
         counter++;
         if (counter >= pattern[index]) {
            pulses[i] = i >= 2;
            counter = 0;
            index = (index + 1) % pattern.length;
         }
      }
      return pulses;
   }

   private static double share(boolean[] pulses) {
      int fullSpeed = 0;
      for (boolean pulse : pulses) {
         if (pulse) {
            fullSpeed++;
         }
      }
      return fullSpeed / (double)pulses.length;
   }

   private static String pct(double share) {
      return Math.round(share * 1000.0) / 10.0 + "%";
   }

   private static void assertTrue(boolean condition, String message) {
      if (!condition) {
         throw new AssertionError(message);
      }
      checks++;
   }
}
