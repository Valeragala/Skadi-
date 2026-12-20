package dev.dimasik.client.system.movement;

/**
 * Faster SP2-style experiment: two full-input ticks per three eligible ticks,
 * following one normal-input tick. This deliberately permits consecutive pulses;
 * upstream Grim can flag them. Scheduling is not proof of an anticheat bypass.
 */
public final class NoSlowTestCycle {
   private Object session;
   private Object item;
   private int lastTick = Integer.MIN_VALUE;
   private int lastUseTicks;
   private int phase;
   private boolean pulse;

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
      pulse = phase != 0;
      phase = (phase + 1) % 3;
      return pulse;
   }

   public void reset() {
      session = null;
      item = null;
      lastTick = Integer.MIN_VALUE;
      lastUseTicks = 0;
      phase = 0;
      pulse = false;
   }
}
