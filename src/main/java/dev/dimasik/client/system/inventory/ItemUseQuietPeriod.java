package dev.dimasik.client.system.inventory;

/** Waits for two client ticks after a conflicting action for the same player. */
public final class ItemUseQuietPeriod {
   private Object player;
   private int actionTick;

   public void observe(Object player, int tick) {
      this.player = player;
      this.actionTick = tick;
   }

   public boolean isReady(Object player, int tick) {
      if (player == null || this.player != player) return true;
      long elapsed = (long)tick - this.actionTick;
      return elapsed < 0 || elapsed >= 2;
   }
}
