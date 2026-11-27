package dev.dimasik.client.system.aura;

/**
 * Sprint reset ported from the Skadi DLC "Умный" (smart) sprint.
 *
 * Releases sprint only after the aura has reached the final attack commit.
 * The caller clears the local sprint flag after applying the input so vanilla
 * sends STOP_SPRINTING with the next movement packet, even while W is held.
 */
public final class RvSprintReset implements SprintReset {
   private int resetTick = -1;
   private int inputTick = -1;

   @Override
   public void reset() {
      this.resetTick = -1;
      this.inputTick = -1;
   }

   @Override
   public boolean prepareAttack(int tick, boolean sprinting, boolean wasSprinting) {
      expire(tick);
      if (sprinting || wasSprinting) {
         // Several readiness checks can run before the same movement packet.
         // They must not keep moving the release window forward.
         if (this.resetTick < 0) this.resetTick = tick;
         return false;
      }
      // Wait until the released input has been consumed by vanilla this tick.
      return this.resetTick < 0 || (tick > this.resetTick && this.inputTick >= this.resetTick);
   }

   @Override
   public boolean isActive(int tick) {
      return this.resetTick >= 0 && tick >= this.resetTick && tick <= this.resetTick + 1;
   }

   @Override
   public boolean applyInput(int tick, AuraEvent2 input) {
      expire(tick);
      if (!isActive(tick)) {
         reset();
         return false;
      }
      // Keep forward and strafe movement intact while sprint is stopped.
      input.m_7593(false);
      this.inputTick = tick;
      return true;
   }

   private void expire(int tick) {
      if (this.resetTick < 0 || isActive(tick)) return;
      // Missing/duplicate callbacks must not leave the release armed forever.
      reset();
   }
}
