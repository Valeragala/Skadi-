package dev.dimasik.client.system.aura;

import java.util.function.IntPredicate;

/** One axe attack with a short retry interval and guaranteed inventory restoration. */
public final class ShieldBreakController {
   private int lastAttemptTick = Integer.MIN_VALUE;

   public interface Access {
      int selectedSlot();
      boolean isAxe(int slot);
      void selectAndSync(int slot);
      void swapWithHotbar(int inventorySlot, int hotbarSlot);
      void attack();
   }

   public void reset() {
      this.lastAttemptTick = Integer.MIN_VALUE;
   }

   public boolean ready(int tick) {
      return tick < this.lastAttemptTick || (long)tick - this.lastAttemptTick >= 3;
   }

   public static int findAxe(int selected, boolean inventoryAllowed, IntPredicate isAxe) {
      if (selected >= 0 && selected < 9 && isAxe.test(selected)) return selected;
      for (int slot = 0; slot < (inventoryAllowed ? 36 : 9); slot++) {
         if (isAxe.test(slot)) return slot;
      }
      return -1;
   }

   public boolean attack(int tick, int axeSlot, Access access) {
      if (!ready(tick) || axeSlot < 0 || axeSlot >= 36 || !access.isAxe(axeSlot)) return false;
      int previous = access.selectedSlot();
      if (previous < 0 || previous >= 9) return false;
      this.lastAttemptTick = tick;
      if (axeSlot >= 9) {
         access.swapWithHotbar(axeSlot, previous);
         try {
            access.selectAndSync(previous);
            if (!access.isAxe(previous)) return false;
            access.attack();
         } finally {
            access.swapWithHotbar(axeSlot, previous);
         }
      } else {
         try {
            // Update both the local selected slot and vanilla's sent-slot cache before attack.
            access.selectAndSync(axeSlot);
            access.attack();
         } finally {
            if (axeSlot != previous) access.selectAndSync(previous);
         }
      }
      return true;
   }
}
