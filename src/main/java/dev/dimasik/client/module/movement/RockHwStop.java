package dev.dimasik.client.module.movement;

/** Coordinates the stop used before replaying Rok HW&RW inventory clicks. */
final class RockHwStop {
   private boolean active;
   private int stoppedInputs;
   private long startedAt;

   void start(long now) { active = true; stoppedInputs = 0; startedAt = now; }
   boolean active() { return active; }
   void stoppedInput() { if (active) stoppedInputs++; }
   boolean ready(long now) { return active && stoppedInputs >= 2 && now - startedAt >= 99_000_000L; }
   void reset() { active = false; stoppedInputs = 0; }
}
