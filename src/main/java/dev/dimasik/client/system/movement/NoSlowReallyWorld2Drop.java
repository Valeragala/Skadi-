package dev.dimasik.client.system.movement;

/**
 * Drop-triggered phase switch behind the NoSlow "ReallyWorld2" mode.
 *
 * <p>Grim's prediction has exactly two answers that stay clean while an item is in use: it either
 * believes the use - then the movement has to keep the vanilla slowdown - or it does not believe
 * it - then the movement has to be full speed. The belief flips to "not using" when the server
 * writes the held hotbar slot, and a one item drop writes that slot without interrupting the use,
 * because a drop is not a release.
 *
 * <p>One use therefore runs in three phases:
 * <ul>
 *   <li>the drop packet goes out on the first observed tick of the use, and every tick until the
 *       slot write comes back stays vanilla - that is what the believing Grim expects;</li>
 *   <li>the tick the held stack size changes locally is already full speed: the server wrote the
 *       slot a round trip ago and Grim saw the write when it sent it, so from here on the only
 *       matching answer is "not using" movement;</li>
 *   <li>when the slot write never arrives the drop did not take effect, and the use falls back to
 *       the alternating {@link NoSlowReallyWorld2Cycle} schedule of the original mode instead of
 *       staying vanilla forever;</li>
 * </ul>
 *
 * <p>A Grim "failed NoSlow" alert calls {@link #revert()}: every later use stays on the
 * alternating schedule until the module is toggled, which calls {@link #clearRevert()}.
 */
public final class NoSlowReallyWorld2Drop {
   /** What the module has to do on the current tick of a use. */
   public enum Phase {
      /** Leave the vanilla slowdown alone: matches Grim while it still believes the use. */
      SLOW,
      /** Remove the slowdown: matches Grim after it saw the held slot change. */
      FULL,
      /** The drop is not in effect - run the alternating cycle instead. */
      FALLBACK
   }

   private Object session;
   private int lastUseTicks = -1;
   private int dropTick;
   private int expected;
   private int timeout;
   private int phaseTick = Integer.MIN_VALUE;
   private boolean active;
   private boolean awaiting;
   private boolean fast;
   private boolean fallback;
   // Written from the packet listener thread, read from the client thread.
   private volatile boolean reverted;

   /**
    * Opens the use that is running now, or continues the one that is already open. A use is new
    * when the session changed or the use counter went backwards.
    *
    * @param session      the player the use belongs to
    * @param useTicks     how far the item use has progressed
    * @param tick         the current client tick
    * @param count        the current size of the held stack, the drop comes out of it
    * @param timeoutTicks how many ticks the slot write may take to come back
    * @param canDrop      whether a drop is safe here (held stack big enough, connection up)
    * @return true when the caller has to send the single item drop packet right now
    */
   public boolean openUse(Object session, int useTicks, int tick, int count, int timeoutTicks, boolean canDrop) {
      if (!active || session != this.session || useTicks < lastUseTicks) {
         boolean drop = canDrop && !reverted;
         this.session = session;
         this.lastUseTicks = useTicks;
         this.active = true;
         this.awaiting = drop;
         this.fast = false;
         this.fallback = !drop;
         this.dropTick = tick;
         this.expected = count;
         this.timeout = timeoutTicks;
         this.phaseTick = Integer.MIN_VALUE;
         return drop;
      }
      if (useTicks > lastUseTicks) {
         lastUseTicks = useTicks;
      }
      return false;
   }

   /**
    * The verdict for one tick of the open use. Several input queries inside the same tick get the
    * same answer: the state only advances when the tick moves on.
    *
    * @param tick  the current client tick
    * @param count the current size of the held stack
    * @return what the module has to do on this tick
    */
   public Phase phase(int tick, int count) {
      if (reverted) {
         return Phase.FALLBACK;
      }
      if (!active) {
         return Phase.SLOW;
      }
      if (tick != phaseTick) {
         phaseTick = tick;
         if (awaiting && count != expected) {
            // The server rewrote the held slot: from here Grim predicts full speed.
            awaiting = false;
            fast = true;
         } else if (awaiting && tick - dropTick > timeout) {
            // No write came back, so the drop never reached the inventory.
            awaiting = false;
            fallback = true;
         }
      }
      return fast ? Phase.FULL : fallback ? Phase.FALLBACK : Phase.SLOW;
   }

   /** Ends the current use; the next one starts from scratch. */
   public void endUse() {
      active = false;
      awaiting = false;
      fast = false;
      fallback = false;
      session = null;
      lastUseTicks = -1;
      phaseTick = Integer.MIN_VALUE;
   }

   /** Grim alerted on NoSlow: keep every later use on the alternating schedule. */
   public void revert() {
      reverted = true;
   }

   /** Called when the module is toggled: the alert evidence no longer applies. */
   public void clearRevert() {
      reverted = false;
   }

   public boolean isReverted() {
      return reverted;
   }
}
