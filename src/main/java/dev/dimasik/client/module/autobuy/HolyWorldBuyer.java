package dev.dimasik.client.module.autobuy;

import dev.dimasik.client.module.autobuy.holyworld.ItemMatcher;
import dev.dimasik.client.module.autobuy.holyworld.AutoBuyBudget;
import dev.dimasik.client.module.autobuy.holyworld.HolyWorldBalance;
import dev.dimasik.client.module.autobuy.holyworld.Lot;
import dev.dimasik.client.module.autobuy.holyworld.PriceParser;
import java.util.Locale;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** HolyWorld uses a separate confirmation screen; never confirm a changed lot. */
final class HolyWorldBuyer {
    private final AuctionSession session;
    private final AutoBuy owner;
    private AutoBuy.EfEV0McZpW4GEOT8 selected;
    private Lot expected;
    private AbstractContainerMenu offeredMenu;
    private ItemStack offered = ItemStack.EMPTY;
    private long nextAction;
    private long pendingSince;
    private boolean confirmed;
    private final AutoBuyBudget budget = new AutoBuyBudget();
    private long reserved;
    private net.minecraft.world.level.Level budgetLevel;

    HolyWorldBuyer(AutoBuy owner) { this.owner = owner;
        this.session = owner.auctionSession(); }

    void reset() { clearPending(true); budget.reset(); budgetLevel = null; }
    boolean isPurchasing() { return selected != null; }
    private void clearPending(boolean release) {
        if (release && reserved > 0) budget.release(reserved);
        reserved = 0; selected = null; expected = null; offeredMenu = null; offered = ItemStack.EMPTY;
        nextAction = pendingSince = 0; confirmed = false;
    }
    void onMessage(String message) {
        if (selected != null && AutoSellRules.purchaseConfirmed(message)) {
            clearPending(false); nextAction = System.currentTimeMillis() + 1000;
        } else if (selected != null && AutoSellRules.purchaseFailed(message)) {
            long now = System.currentTimeMillis();
            String text = AutoSellRules.clean(message);
            boolean unavailable = AutoSellRules.lotUnavailable(text);
            if (unavailable) owner.rejectUnavailableLot(offeredMenu, expected.slot, offered, now);
            clearPending(true);
            if (text.contains("недостаточно") || text.contains("не хватает")) budget.reject(HolyWorldBalance.read(session.level(), session.player()));
            if (unavailable) {
                var screen = session.container();
                if (session.player() != null && screen != null && confirmation(screen.title().getString())) {
                    session.closeContainer();
                }
            } else {
                nextAction = now + 1000;
            }
        }
    }
    static boolean auction(String title) {
        String t = AutoSellRules.clean(title);
        return t.contains("аукцион") || t.contains("auction") || t.contains("поиск");
    }
    static boolean confirmation(String title) {
        String t = AutoSellRules.clean(title);
        return t.contains("покупка предмета") || t.contains("подтверждение");
    }
    void tick() {
        if (session.player() == null || !session.canInteract()) { reset(); return; }
        if (budgetLevel != session.level()) { reset(); budgetLevel = session.level(); }
        long now = System.currentTimeMillis();
        if (selected != null && now - pendingSince > 6000) { clearPending(!confirmed); nextAction = now + 1000; }
        if (now < nextAction) return;
        var screen = session.container();
        if (screen == null) {
            if (!session.screenOpen() && selected == null && owner.tryOpenAuction(now)) {
                nextAction = now + 1500L;
            }
            return;
        }
        AbstractContainerMenu menu = screen.menu();
        int slots = Math.max(0, menu.slots.size() - 36);
        if (confirmation(screen.title().getString())) {
            if (confirmed) return;
            Lot actual = null;
            for (int i = 0; i < slots; i++) {
                Lot candidate = session.parseLot(i, menu.getSlot(i).getItem());
                if (candidate != null && !candidate.barrier && expected != null && expected.itemId.equals(candidate.itemId)) { actual = candidate; break; }
            }
            Long currentBalance = HolyWorldBalance.read(session.level(), session.player());
            Long available = budget.available(currentBalance);
            boolean affordable = available != null && actual != null && currentBalance != null
                && actual.purchaseCost() <= currentBalance && actual.purchaseCost() <= available + reserved;
            boolean valid = affordable && expected != null && !owner.isHolySellerBanned(expected.seller)
                && (actual == null || !owner.isHolySellerBanned(actual.seller)) && selected != null && selected.enabled() && actual != null && actual.count == expected.count
                && actual.purchaseCost() > 0 && actual.purchaseCost() == expected.purchaseCost()
                && unitPrice(actual) <= selected.price() && ItemMatcher.matches(selected.holyEntry(), actual)
                && (actual.seller.isBlank() || actual.seller.equalsIgnoreCase(expected.seller));
            int button = findButton(menu, slots, valid);
            if (!valid) {
                if (button >= 0) click(menu, button); else session.closeContainer();
                clearPending(true); nextAction = now + 1000; return;
            }
            if (button >= 0) {
                String seller = actual.seller.isBlank() ? expected.seller : actual.seller;
                owner.holyPurchaseAttempt(offered, actual.purchaseCost(), seller, selected);
                confirmed = true; click(menu, button); nextAction = now + 1000;
            }
            return;
        }
        if (!auction(screen.title().getString()) || slots != 54 || selected != null || !owner.canHolyBuy()) return;
        Long available = budget.available(HolyWorldBalance.read(session.level(), session.player()));
        if (available == null) return;
        for (int i = 0; i < 45; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            if (owner.isRejectedLot(menu, i, stack, now)) continue;
            Lot lot = session.parseLot(i, stack);
            if (lot == null || lot.barrier || lot.purchaseCost() <= 0 || lot.purchaseCost() > available || lot.seller.isBlank()
                || lot.seller.equalsIgnoreCase(session.player().getGameProfile().name()) || owner.isHolySellerBanned(lot.seller)) continue;
            for (var entry : owner.m_3908()) {
                if (entry.enabled() && entry.holyEntry() != null && unitPrice(lot) <= entry.price()
                    && lot.durability >= owner.getMinDurabilityPercent()
                    && (entry.holyEntry().matchAnySword || entry.holyEntry().itemId == null
                        || entry.holyEntry().itemId.equals(lot.itemId)
                        || "minecraft:potion".equals(entry.holyEntry().itemId) && lot.itemId.endsWith("potion"))
                    && ItemMatcher.matches(entry.holyEntry(), lot)) {
                    selected = entry; expected = lot; offeredMenu = menu; offered = stack.copy(); pendingSince = now;
                    reserved = lot.purchaseCost(); budget.reserve(reserved);
                    click(menu, i); nextAction = now + 250; return;
                }
            }
        }
        for (int i = 45; i < slots; i++) {
            if (menu.getSlot(i).getItem().is(Items.EMERALD)) {
                click(menu, i); nextAction = now + owner.getRefreshDelayMillis(); return;
            }
        }
        nextAction = now + owner.getRefreshDelayMillis();
    }
    private static long unitPrice(Lot lot) {
        long total = lot.purchaseCost();
        int count = Math.max(1, lot.count);
        return total <= 0 ? Long.MAX_VALUE : total / count + (total % count == 0 ? 0 : 1);
    }
    private int findButton(AbstractContainerMenu menu, int slots, boolean accept) {
        for (int i = 0; i < slots; i++) {
            ItemStack stack = menu.getSlot(i).getItem();
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(Locale.ROOT);
            if (accept ? (id.contains("lime_stained_glass") || id.contains("green_stained_glass") || id.contains("lime_concrete") || id.contains("green_wool") || id.contains("lime_wool"))
                    : (id.contains("red_stained_glass") || id.contains("red_concrete") || id.contains("red_wool"))) return i;
        }
        return -1;
    }
    private void click(AbstractContainerMenu menu, int slot) {
        session.click(menu.containerId, slot, 0, ContainerInput.PICKUP);
    }
}
