package dev.dimasik.client.system.movement;

import java.util.Random;

/**
 * Alternating pulse schedule behind the NoSlow "ReallyWorld2" mode: it is what the mode runs
 * when the drop of {@link NoSlowReallyWorld2Drop} is not in effect - the stack would not allow a
 * drop, the slot write never came back, or Grim alerted on NoSlow.
 *
 * <p>What the modes it improves on actually do:
 * <ul>
 *   <li>{@code SP3} skips the slowdown unless {@code useTicks % 3 == 1} and the old
 *       {@code Reallyworld} pattern fires from a {2, 3, 3} counter, so both repeat one shape
 *       forever;</li>
 *   <li>{@link NoSlowTestCycle} pulses two ticks out of three as well - the same {@code F F .}
 *       loop SP3 uses - and, as its own comment says, deliberately permits consecutive pulses
 *       that upstream Grim can flag;</li>
 *   <li>the old {@code Reallyworld} pattern only ever lands isolated single ticks - three pulses
 *       per eight ticks, never two in a row - which is why it reads as "does not work" next to
 *       the modes that actually push the player through;</li>
 * </ul>
 *
 * <p>ReallyWorld2 keeps the eligibility gates of the test cycle - they are what stop the mode from
 * spending pulses where the speed cannot be used anyway, which the old pattern had no check for -
 * and replaces the fixed period with randomised runs:
 * <ul>
 *   <li>the first two eligible ticks of every use stay vanilla, so the ramp in is clean;</li>
 *   <li>a full speed run is two ticks (one tick in four), so it moves in the bursts that make the
 *       difference instead of isolated ticks;</li>
 *   <li>every burst is followed by at least two vanilla ticks - the {@code F F . F F .} loop of
 *       test and SP3 leaves only one - and the run lengths jitter, so there is no constant period
 *       to match against;</li>
 * </ul>
 *
 * <p>That lands around 44% full speed ticks: below the two ticks out of three of test and SP3,
 * above the 37% of the old pattern, with twice the vanilla gap between bursts. Scheduling only
 * changes how often the anomaly happens - it is not proof of an anticheat bypass.
 */
public final class NoSlowReallyWorld2Cycle {
   private static final int MIN_FAST_RUN = 1;
   private static final int MAX_FAST_RUN = 2;
   private static final int MIN_SLOW_RUN = 2;
   private static final int MAX_SLOW_RUN = 3;
   private static final int RARE_EVERY = 4;
   private static final int WARMUP_TICKS = 2;

   private final Random random;
   private Object session;
   private Object item;
   private int lastTick = Integer.MIN_VALUE;
   private int lastUseTicks;
   private int age;
   private int remaining;
   private boolean fast;
   private boolean pulse;

   public NoSlowReallyWorld2Cycle() {
      this(new Random());
   }

   /** Seeded so the schedule can be asserted on without a client. */
   NoSlowReallyWorld2Cycle(long seed) {
      this(new Random(seed));
   }

   private NoSlowReallyWorld2Cycle(Random random) {
      this.random = random;
   }

   /**
    * @param session  the player the schedule belongs to, a different player restarts it
    * @param item     the stack being used, a new stack restarts it as well
    * @param tick     the current client tick
    * @param useTicks how far the item use has progressed
    * @param eligible whether the mode may pulse at all right now
    * @return true when this tick has to run at full speed
    */
   public boolean shouldPulse(Object session, Object item, int tick, int useTicks, boolean eligible) {
      if (!eligible || session == null || item == null || useTicks < 2) {
         reset();
         return false;
      }
      if (this.session != session || this.item != item
            || (tick != lastTick && (tick != lastTick + 1 || useTicks <= lastUseTicks))) {
         reset();
      } else if (tick == lastTick && useTicks == lastUseTicks) {
         // Multiple input queries in one tick must not advance the cycle.
         return pulse;
      } else if (tick == lastTick) {
         reset();
      }

      this.session = session;
      this.item = item;
      lastTick = tick;
      lastUseTicks = useTicks;
      age++;
      pulse = advance();
      return pulse;
   }

   /**
    * Walks one tick further: warm-up ticks stay vanilla, then full speed and vanilla runs take
    * turns until the next call.
    */
   private boolean advance() {
      if (age <= WARMUP_TICKS) {
         return false;
      }
      if (remaining > 0) {
         remaining--;
         return fast;
      }
      // The run just ended, so flip it and pick the next length: mostly the usual one, the rare
      // one in RARE_EVERY draws, which is what keeps the period from repeating exactly.
      fast = !fast;
      remaining = (this.random.nextInt(RARE_EVERY) == 0
            ? (fast ? MIN_FAST_RUN : MAX_SLOW_RUN)
            : (fast ? MAX_FAST_RUN : MIN_SLOW_RUN)) - 1;
      return fast;
   }

   public void reset() {
      session = null;
      item = null;
      lastTick = Integer.MIN_VALUE;
      lastUseTicks = 0;
      age = 0;
      remaining = 0;
      fast = false;
      pulse = false;
   }
}
