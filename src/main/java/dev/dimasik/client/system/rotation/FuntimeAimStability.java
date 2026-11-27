package dev.dimasik.client.system.rotation;

import java.util.Random;

/** Chooses one delay per uninterrupted alignment attempt. */
final class FuntimeAimStability {
   private int lastAlignedTick = Integer.MIN_VALUE;
   private int readyTick = Integer.MIN_VALUE;
   private int delayTicks;

   boolean observe(int tick) {
      if (tick != this.lastAlignedTick) {
         if (tick != this.lastAlignedTick + 1) this.readyTick = Integer.MIN_VALUE;
         this.lastAlignedTick = tick;
      }
      return true;
   }

   boolean delayElapsed(int tick, Random random) {
      if (this.readyTick == Integer.MIN_VALUE || tick < this.readyTick) {
         this.readyTick = tick;
         int roll = random.nextInt(10);
         this.delayTicks = roll < 5 ? 0 : roll < 9 ? 1 : 2;
      }
      return tick - this.readyTick >= this.delayTicks;
   }

   void reset() {
      this.lastAlignedTick = Integer.MIN_VALUE;
      this.readyTick = Integer.MIN_VALUE;
   }
}
