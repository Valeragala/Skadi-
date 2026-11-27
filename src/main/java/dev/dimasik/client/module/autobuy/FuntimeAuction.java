package dev.dimasik.client.module.autobuy;

import java.util.Locale;
import java.util.random.RandomGenerator;
import net.minecraft.util.StringUtil;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Items;

public final class FuntimeAuction {
   private static final int SLOW_RESPONSE_TICKS = 7;
   private static final int REOPEN_DELAY_TICKS = 220;
   private static final int REOPEN_INTERVAL_TICKS = 20;
   private static final String NEXT_PAGE = "следующая страница";
   private static final String PREVIOUS_PAGE = "предыдущая страница";

   private long tick;
   private long clickedAt = -1;
   private long reopenAt = -1;
   private boolean preferPrevious;
   private AbstractContainerMenu slowMenu;

   void tick() {
      this.tick++;
   }

   void pageClicked(boolean next) {
      this.clickedAt = this.tick;
      this.preferPrevious = next;
   }

   boolean awaitingPage() {
      return this.clickedAt >= 0;
   }

   void receivedPage(AbstractContainerMenu menu) {
      if (this.awaitingPage() && this.tick - this.clickedAt >= SLOW_RESPONSE_TICKS) {
         this.slowMenu = menu;
      }
      this.clickedAt = -1;
   }

   boolean isSlow(AbstractContainerMenu menu) {
      return this.slowMenu == menu;
   }

   boolean preferPrevious() {
      return this.preferPrevious;
   }

   void resetPages() {
      this.clickedAt = -1;
      this.preferPrevious = false;
      this.slowMenu = null;
   }

   void startSwitch() {
      this.resetPages();
      this.reopenAt = this.tick + REOPEN_DELAY_TICKS;
   }

   boolean switching() {
      return this.reopenAt >= 0;
   }

   boolean canReopen(int playerTicks) {
      return this.switching() && this.tick >= this.reopenAt
         && playerTicks >= REOPEN_DELAY_TICKS && playerTicks % REOPEN_INTERVAL_TICKS == 0;
   }

   void reset() {
      this.resetPages();
      this.reopenAt = -1;
   }

   static int nextAnarchy(RandomGenerator random, int current, int last) {
      int destination;
      do {
         destination = random.nextBoolean() ? random.nextInt(205, 231) : random.nextInt(305, 325);
      } while (destination == current || destination == last);
      return destination;
   }

   public static int pageSlot(AbstractContainerMenu menu, boolean next) {
      String label = next ? NEXT_PAGE : PREVIOUS_PAGE;
      int end = menu.slots.size() - 36;
      for (int slot = 0; slot < end; slot++) {
         var stack = menu.getSlot(slot).getItem();
         if (stack.is(Items.PAPER)
            && StringUtil.stripColor(stack.getHoverName().getString()).toLowerCase(Locale.ROOT).contains(label)) {
            return slot;
         }
      }
      return -1;
   }
}
