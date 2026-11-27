package dev.dimasik.client.module.autobuy.autoparser;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.autobuy.AutoBuy;
import dev.dimasik.client.module.autobuy.FuntimeAuction;
import dev.dimasik.client.module.autobuy.AutoBuy.EfEV0McZpW4GEOT8;
import dev.dimasik.client.system.graphics.TextureComponent2;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/** VoidCore's auction parser, adapted to dimasik's catalog and per-item prices. */
public final class AutoParser {
    private static final int MAX_PAGES = 2;
    private static final int MAX_ATTEMPTS = 3;
    private static final long RESPONSE_TIMEOUT = 3500L;
    private final Minecraft mc = Minecraft.getInstance();
    private final AutoBuy owner;
    private final List<Search> searches = new ArrayList<>();
    private final Map<EfEV0McZpW4GEOT8, Long> lowestPrices = new LinkedHashMap<>();
    private State state = State.IDLE;
    private int index;
    private int attempt;
    private int currentPage;
    private int totalPages;
    private int updated;
    private int skipped;
    private int discount;
    private int antiAfkAction;
    private long stateSince;
    private long notBefore;
    private long lastAntiAfk;
    private long pageReadyAt;
    private boolean dirty;

    private enum State { IDLE, CLOSING, WAITING, SCANNING, NEXT_PAGE, WAITING_PAGE, FINISHING }
    private record Search(String query, List<EfEV0McZpW4GEOT8> items) {}

    public AutoParser(AutoBuy owner) {
        this.owner = owner;
    }

    public boolean startParsing() {
        if (isRunning()) return true;
        if (mc.player == null || mc.level == null) return false;
        Map<String, List<EfEV0McZpW4GEOT8>> grouped = new LinkedHashMap<>();
        for (EfEV0McZpW4GEOT8 item : owner.m_3908()) {
            if (item.enabled()) {
                String query = item.holyEntry() == null ? AutoParserRules.searchQuery(item.name())
                    : dev.dimasik.client.module.autobuy.holyworld.ItemSearchQueries.forEntry(item.holyEntry()).stream().findFirst().orElse(item.name());
                grouped.computeIfAbsent(query, key -> new ArrayList<>()).add(item);
            }
        }
        if (grouped.isEmpty()) {
            message("Нет включённых предметов. Укажите цену больше 0 у нужных предметов AutoBuy.");
            return false;
        }
        searches.clear();
        grouped.forEach((query, items) -> searches.add(new Search(query, List.copyOf(items))));
        index = updated = skipped = antiAfkAction = 0;
        dirty = false;
        discount = owner.m_3935();
        notBefore = 0;
        lastAntiAfk = System.currentTimeMillis();
        message("Запущен: " + searches.size() + " запросов | Скидка: " + discount + "%");
        prepareSearch(lastAntiAfk);
        return true;
    }

    public void stopParsing() {
        if (!isRunning()) return;
        message("Остановлен. Обновлено: " + updated);
        reset();
    }

    public boolean isRunning() {
        return state != State.IDLE;
    }

    public String getProgress() {
        return isRunning() ? (index + 1) + "/" + searches.size() : "";
    }

    public void delayFor(long millis) {
        if (!isRunning()) return;
        long now = System.currentTimeMillis();
        notBefore = Math.max(notBefore, now + Math.clamp(millis, 0L, 60000L));
        stateSince = notBefore;
    }

    public void retrySpookySearch(long now) {
        if (state == State.WAITING) {
            attempt--;
            transition(State.CLOSING, now);
        }
    }

    public void tick() {
        if (!isRunning()) return;
        if (mc.player == null || mc.level == null || mc.player.connection == null) {
            reset();
            return;
        }
        long now = System.currentTimeMillis();
        if (now < notBefore) return;
        if (now - lastAntiAfk >= 20000L) {
            // The shared anti-AFK controller handles rotation; keep the parser hand swing.
            mc.player.swing((antiAfkAction++ & 1) == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
            lastAntiAfk = now;
        }
        switch (state) {
            case CLOSING -> {
                if (mc.gui.screen() != null) {
                    mc.player.closeContainer();
                    stateSince = now;
                } else if (now - stateSince >= Math.max(200L, owner.getRefreshDelayMillis())) {
                    if (owner.sendAuctionCommand("ah search " + searches.get(index).query(), now)) {
                        attempt++;
                        transition(State.WAITING, now);
                    }
                }
            }
            case WAITING -> waitForAuction(now);
            case SCANNING -> scanPage(now);
            case NEXT_PAGE -> {
                if (now - stateSince < Math.max(200L, owner.getRefreshDelayMillis())) return;
                ContainerScreen screen = auctionScreen();
                if (screen == null || mc.gameMode == null) {
                    transition(State.FINISHING, now);
                    return;
                }
                var menu = screen.getMenu();
                int next = owner.isFuntime() ? FuntimeAuction.pageSlot(menu, true) : 50;
                if (next < 0 || next >= menu.slots.size() - 36) {
                    transition(State.FINISHING, now);
                    return;
                }
                mc.gameMode.handleContainerInput(menu.containerId, next, 0, ContainerInput.PICKUP, mc.player);
                pageReadyAt = 0;
                transition(State.WAITING_PAGE, now);
            }
            case WAITING_PAGE -> {
                ContainerScreen screen = auctionScreen();
                int[] page = screen == null ? null : AutoParserRules.pageNumbers(screen.getTitle().getString());
                if (page != null && page[0] == currentPage + 1 && page[0] <= MAX_PAGES) {
                    if (pageReadyAt == 0) pageReadyAt = now;
                    // Let the contents packet arrive after the new screen title.
                    if (now - pageReadyAt >= 350L) {
                        currentPage = page[0];
                        transition(State.SCANNING, now);
                    }
                } else {
                    pageReadyAt = 0;
                }
                if (state == State.WAITING_PAGE && now - stateSince >= RESPONSE_TIMEOUT) {
                    transition(State.FINISHING, now);
                }
            }
            case FINISHING -> finishSearch(now);
            default -> { }
        }
    }

    private void waitForAuction(long now) {
        if (now - stateSince < 500L) return;
        ContainerScreen screen = auctionScreen();
        if (screen != null) {
            String title = screen.getTitle().getString();
            if (AutoParserRules.noResults(title)) {
                transition(State.FINISHING, now);
                return;
            }
            int slots = Math.min(45, Math.max(0, screen.getMenu().slots.size() - 36));
            boolean hasPrices = false;
            for (int slot = 0; slot < slots; slot++) {
                if (price(screen.getMenu().getSlot(slot).getItem()) > 0) {
                    hasPrices = true;
                    break;
                }
            }
            if (hasPrices) {
                int[] pages = AutoParserRules.pageNumbers(title);
                currentPage = pages == null ? 1 : pages[0];
                totalPages = pages == null ? 1 : Math.min(MAX_PAGES, pages[1]);
                transition(currentPage <= MAX_PAGES ? State.SCANNING : State.FINISHING, now);
                return;
            }
        }
        if (now - stateSince >= RESPONSE_TIMEOUT) {
            transition(attempt < MAX_ATTEMPTS ? State.CLOSING : State.FINISHING, now);
        }
    }

    private void scanPage(long now) {
        ContainerScreen screen = auctionScreen();
        if (screen == null) {
            transition(State.FINISHING, now);
            return;
        }
        int slots = Math.min(45, Math.max(0, screen.getMenu().slots.size() - 36));
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = screen.getMenu().getSlot(slot).getItem();
            long price = unitPrice(stack);
            if (price <= 0) continue;
            for (EfEV0McZpW4GEOT8 item : searches.get(index).items()) {
                if (owner.matchesParserItem(item, stack)) lowestPrices.merge(item, price, Math::min);
            }
        }
        transition(currentPage < totalPages ? State.NEXT_PAGE : State.FINISHING, now);
    }

    private void finishSearch(long now) {
        for (EfEV0McZpW4GEOT8 item : searches.get(index).items()) {
            Long price = lowestPrices.get(item);
            if (price == null || !item.enabled()) {
                skipped++;
                continue;
            }
            long discounted = AutoParserRules.discountedPrice(price, discount);
            // Bypass the UI's 100-coin rounding: it can round small prices to zero.
            float value = (float)Math.min(discounted, (long)item.setting().m_813());
            if ((long)value > discounted) value = Math.nextDown(value);
            item.setting().m_818(value);
            updated++;
            dirty = true;
            message(item.name() + ": " + price + " → " + item.price() + " за шт.");
        }
        index++;
        if (index >= searches.size()) {
            if (auctionScreen() != null) mc.player.closeContainer();
            message("Завершён! Обновлено: " + updated + " | Пропущено: " + skipped);
            reset();
        } else {
            prepareSearch(now);
        }
    }

    private ContainerScreen auctionScreen() {
        if (!(mc.gui.screen() instanceof ContainerScreen screen)) return null;
        String title = screen.getTitle().getString();
        return owner.isHolyWorld() && (title.toLowerCase(java.util.Locale.ROOT).contains("аукцион") || title.toLowerCase(java.util.Locale.ROOT).contains("поиск")) || TextureComponent2.m_6468(title) || AutoParserRules.noResults(title)
                || AutoParserRules.pageNumbers(title) != null ? screen : null;
    }

    private long price(ItemStack stack) {
        if (!owner.isHolyWorld()) return owner.auctionLotPrice(stack);
        var lot = dev.dimasik.client.module.autobuy.holyworld.PriceParser.parse(-1, stack);
        return lot == null ? 0 : lot.purchaseCost();
    }
    private long unitPrice(ItemStack stack) {
        if (!owner.isHolyWorld()) return AutoParserRules.unitPrice(price(stack), stack.getCount());
        var lot = dev.dimasik.client.module.autobuy.holyworld.PriceParser.parse(-1, stack);
        if (lot == null || lot.purchaseCost() <= 0) return 0;
        long total = lot.purchaseCost();
        int count = Math.max(1, lot.count);
        return total / count + (total % count == 0 ? 0 : 1);
    }

    private void prepareSearch(long now) {
        lowestPrices.clear();
        attempt = 0;
        currentPage = totalPages = 1;
        transition(State.CLOSING, now);
    }

    private void transition(State next, long now) {
        state = next;
        stateSince = now;
    }

    private void reset() {
        state = State.IDLE;
        searches.clear();
        lowestPrices.clear();
        notBefore = 0;
        if (dirty) {
            dirty = false;
            if (!DimasikClient.m_9057().m_9049().m_2802().saveModuleSettings()) {
                message("Не удалось сохранить цены в конфиг. Цены остаются в текущих настройках.");
            }
        }
    }

    private void message(String text) {
        if (mc.player != null) mc.gui.hud.getChat().addClientSystemMessage(Component.literal("§b[AutoParser] §r" + text));
    }
}
