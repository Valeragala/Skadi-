package dev.dimasik.client.system.basefinder;

import dev.dimasik.client.module.autobuy.holyworld.Lot;
import dev.dimasik.client.module.autobuy.holyworld.PriceParser;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Optional HolyWorld auction refill. Only a real rocket listing with a readable price is eligible. */
final class FireworkShop {
   private enum Step { SEARCH, LIST, CONFIRM, WAIT }
   private static final Pattern ADJUST = Pattern.compile("([+-])\\s*(10|1)(?!\\d)");
   private final Minecraft mc = Minecraft.getInstance();
   private Step step = Step.SEARCH;
   private long since, lastClick;
   private int before, listings = -1, actions;
   private Lot chosen;
   private ChestMenu owned;
   String failure;

   private void enter(Step next, long now) {
      step = next;
      since = now;
   }

   boolean tick(long now, int stock, int cap) {
      if (stock >= 192 || cap <= 0) return finish();
      if (step != Step.SEARCH && stock > before) {
         finish();
         enter(Step.SEARCH, now);
         actions = 0;
         return false;
      }
      if (step == Step.SEARCH) {
         if (mc.gui.screen() == null && now - since >= 600) {
            before = stock;
            mc.player.connection.sendCommand("ah search Фейерверк");
            enter(Step.LIST, now);
         }
         return false;
      }
      if (now - since > 5500 || actions > 15) {
         failure = "Покупка ракет не подтверждена.";
         return finish();
      }
      if (step == Step.WAIT || now - since < 300 || now - lastClick < 250) return false;
      if (!(mc.gui.screen() instanceof ContainerScreen screen)) return false;
      ChestMenu menu = screen.getMenu();
      if (menu != mc.player.containerMenu || !menu.getCarried().isEmpty()) return false;
      String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
      if (step == Step.LIST) {
         if (!(title.contains("аукцион") || title.contains("поиск") || title.contains("фейерверк") || title.contains("auction"))) return false;
         owned = menu;
         chosen = cheapest(menu, cap);
         if (chosen == null) {
            if (now - since < 3000) return false;
            failure = "Нет ракет по указанной цене.";
            return finish();
         }
         listings = menu.containerId;
         click(menu, chosen.slot, now);
         enter(Step.CONFIRM, now);
      } else if (step == Step.CONFIRM && (menu.containerId != listings || menu.getRowCount() < 5)) {
         if (!affordable(chosen, cap)) return finish();
         int confirm = -1, addTen = -1, addOne = -1, count = -1;
         for (int i = 0; i < menu.getRowCount() * 9; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (stack.isEmpty()) continue;
            if (stack.is(Items.FIREWORK_ROCKET)) {
               if (count != -1) return false;
               Lot displayed = PriceParser.parse(i, stack);
               if (displayed != null && !affordable(displayed, cap)) return finish();
               count = displayed == null ? stack.getCount() : displayed.count;
               continue;
            }
            String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            var adjust = ADJUST.matcher(name);
            if (adjust.find()) {
               if (adjust.group(1).equals("+")) {
                  if (adjust.group(2).equals("10")) addTen = i;
                  else addOne = i;
               }
            } else if (name.contains("подтверд") || name.contains("купить") || name.equals("да")
                  || name.contains("confirm") || name.contains("принять") || stack.is(Items.STAINED_GLASS_PANE.lime())
                  || stack.is(Items.STAINED_GLASS_PANE.green())) {
               confirm = i;
            }
         }
         if (count <= 0 || confirm < 0) return false;
         owned = menu;
         int remaining = Math.min(192 - stock, chosen.count) - count;
         if (remaining >= 10 && addTen != -1) click(menu, addTen, now);
         else if (remaining > 0 && addOne != -1) click(menu, addOne, now);
         else {
            click(menu, confirm, now);
            enter(Step.WAIT, now);
         }
      }
      return false;
   }

   private static boolean affordable(Lot lot, int cap) {
      return lot != null && lot.count > 0 && lot.unitPrice > 0 && lot.unitPrice <= cap
         && lot.purchaseCost() > 0 && lot.purchaseCost() <= (long)cap * lot.count;
   }

   static Lot cheapest(ChestMenu menu, int cap) {
      Lot best = null;
      for (int slot = 0; slot < Math.min(45, (menu.getRowCount() - 1) * 9); slot++) {
         var stack = menu.getSlot(slot).getItem();
         if (!stack.is(Items.FIREWORK_ROCKET)) continue;
         Lot lot = PriceParser.parse(slot, stack);
         if (affordable(lot, cap) && (best == null || lot.unitPrice < best.unitPrice
             || lot.unitPrice == best.unitPrice && lot.purchaseCost() < best.purchaseCost())) best = lot;
      }
      return best;
   }

   private void click(ChestMenu menu, int slot, long now) {
      mc.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.PICKUP, mc.player);
      lastClick = now;
      actions++;
   }

   private boolean finish() {
      if (owned != null && mc.player.containerMenu == owned) mc.player.closeContainer();
      owned = null;
      return true;
   }
}
