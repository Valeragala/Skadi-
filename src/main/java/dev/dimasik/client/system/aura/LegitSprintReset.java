package dev.dimasik.client.system.aura;

/** Releases sprint through normal input/position packets without cancelling movement. */
public final class LegitSprintReset implements SprintReset {
   private final int requiredInputTicks;
   private int resetTick = -1;
   private int inputTick = -1;
   private int firstInputTick = -1;

   public LegitSprintReset() {
      this(1);
   }

   public LegitSprintReset(int requiredInputTicks) {
      if (requiredInputTicks < 1) throw new IllegalArgumentException("At least one input tick is required");
      this.requiredInputTicks = requiredInputTicks;
   }

   @Override
   public void reset() {
      this.resetTick = -1;
      this.inputTick = -1;
      this.firstInputTick = -1;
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
      // Local setSprinting(false) alone is not enough: input must consume the
      // release and vanilla must send STOP_SPRINTING (wasSprinting == false).
      return this.resetTick < 0 || (tick > this.resetTick && this.inputTick >= this.resetTick
            && this.firstInputTick >= 0 && this.inputTick - this.firstInputTick + 1 >= this.requiredInputTicks);
   }

   @Override
   public boolean isActive(int tick) {
      int endTick = this.requiredInputTicks == 1 || this.firstInputTick < 0
            ? this.resetTick + this.requiredInputTicks : this.firstInputTick + this.requiredInputTicks - 1;
      return this.resetTick >= 0 && tick >= this.resetTick && tick <= endTick;
   }

   @Override
   public boolean applyInput(int tick, AuraEvent2 input) {
      expire(tick);
      if (!isActive(tick)) {
         reset();
         return false;
      }
      input.m_7593(false);
      if (this.firstInputTick < 0 || (this.inputTick >= 0 && tick > this.inputTick + 1)) this.firstInputTick = tick;
      this.inputTick = tick;
      return true;
   }

   private void expire(int tick) {
      if (this.resetTick < 0 || isActive(tick)) return;
      boolean incomplete = this.requiredInputTicks > 1 && tick >= this.resetTick
            && (this.firstInputTick < 0 || this.inputTick - this.firstInputTick + 1 < this.requiredInputTicks);
      reset();
      // Missing/duplicate callbacks must never count as two consumed input ticks.
      if (incomplete) this.resetTick = tick;
   }
}
