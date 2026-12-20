package dev.dimasik.client.module.autobuy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import dev.dimasik.client.module.autobuy.holyworld.AutoPayAmounts;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Serializes purchase receipts, inventory preparation and server listing acknowledgements. */
public final class AutoSell {
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("Dimasik/AutoSell");
    private static final long AUCTION_OPEN_INTERVAL = 5000L;
    private static final long AUCTION_OPEN_AFTER_SALE_INTERVAL = 1200L;
    private static final long AUTO_PRICE_CONFIRM_INTERVAL = 2000L;
    private static final int MAX_AUTO_PRICE_CONFIRM_ATTEMPTS = 2;
    private static final long COMMAND_RETRY_DELAY = 3000L;
    private static final long COMMAND_COOLDOWN_MARGIN = 250L;
    private static final long LATE_PURCHASE_CHAT_MS = 15000L;
    private static final long RESELL_REPEAT_INTERVAL = 60000L;
    private static final long WITHDRAW_INTERVAL = 2000L;
    private static final long WITHDRAW_TIMEOUT = 8000L;
    private static final long WITHDRAW_SETTLE_MS = 500L;
    private static final int MAX_WITHDRAW_ATTEMPTS = 3;
    private static final int MAX_RESELL_OPEN_ATTEMPTS = 3;
    private final AuctionSession session;
    private final AutoBuy owner;
    private final Deque<Lot> queue = new ArrayDeque<>();
    private final List<Lot> reclaimedLots = new ArrayList<>();
    private final Deque<CollectedPurchase> awaitingPurchaseChat = new ArrayDeque<>();
    private final AutoSellRules.Capacity capacity = new AutoSellRules.Capacity();
    private Receipt receipt;
    private State state = State.IDLE;
    private long since;
    private long nextAction;
    private long retryAt;
    private int source = -1;
    private int target = -1;
    private int hand = -1;
    private int previousHand = -1;
    private int placed;
    private boolean swapped;
    private ItemStack displaced = ItemStack.EMPTY;
    private ItemStack prepared = ItemStack.EMPTY;
    private boolean listingAcknowledged;
    // Asking price of the lot being listed, for the Telegram notice; -1 while unknown.
    private long listedPrice = -1L;
    private boolean autoPriceQuoted;
    private int autoPriceConfirmAttempts;
    // Lot whose automatic quote gave no profit; it is listed with our own marked-up price instead.
    private Lot manualPriceLot;
    // Unit purchase price by item name, so returned listings keep their floor when relisted.
    private final Map<String, Long> paidUnitPrices = new HashMap<>();
    private boolean ownsBuyPause;
    private boolean resumeAutoBuy;
    private long lastAuctionOpenAt;
    private long previousAuctionOpenAt;
    private long lastSaleCommandAt;
    private long previousSaleCommandAt;
    private long commandCooldownUntil;
    private ChatPurchase chatPurchase;
    private long nextResellAt;
    private boolean reselling;
    private AbstractContainerMenu resellSourceMenu;
    private final List<Listing> requestedWithdrawals = new ArrayList<>();
    private final List<Listing> confirmedWithdrawals = new ArrayList<>();
    private ItemStack[] inventoryBeforeResell;
    private AbstractContainerMenu listingsMenu;
    private boolean bulkWithdrawal;
    private long nextWithdrawalAt;
    private long lastWithdrawalConfirmedAt;
    private long withdrawalInterval = WITHDRAW_INTERVAL;
    private boolean withdrawalOnCooldown;
    private int withdrawalAttempts;
    private int withdrawnListings;
    private int resellOpenAttempts;
    private Object world;
    private enum State { IDLE, CLOSE, PREPARE, SPLIT_TAKE, SPLIT_PLACE, SPLIT_RETURN, EQUIP, SELL, WAIT_SALE,
        OPEN_AUCTION, STORAGE, RELIST, WITHDRAW, WAIT_WITHDRAWAL, COLLECT_RETURNS, RETURN, WAIT_AUCTION }
    private record Lot(ItemStack item, int count, long cost, boolean quotedPrice) {
        Lot(ItemStack item, int count, long cost) { this(item, count, cost, false); }
        long price(int markup) { return quotedPrice ? cost : AutoSellRules.salePrice(cost, markup); }
    }
    private record Listing(int slot, int button, ItemStack item, int count, long price) {
        boolean matches(AutoSellRules.WithdrawalNotice notice) {
            return count == notice.count() && AutoSellRules.listingName(item.getHoverName().getString())
                    .equals(AutoSellRules.listingName(notice.name()));
        }
    }
    private record CollectedPurchase(String hoverName, String itemName, String catalogName,
                                     int count, long cost, long collectedAt) {
        boolean matches(AutoSellRules.Purchase purchase) {
            return count == purchase.count() && cost == purchase.cost()
                    && (AutoSellRules.sameDisplayName(hoverName, purchase.name())
                        || AutoSellRules.sameDisplayName(itemName, purchase.name())
                        || AutoSellRules.sameDisplayName(catalogName, purchase.name()));
        }
    }
    /** Inventory fallback for purchases not initiated by us (or whose receipt could not be matched). */
    private static final class ChatPurchase {
        final String name;
        final int count;
        final long cost;
        final ItemStack[] before;
        final int beforeCount;
        final long started;
        ChatPurchase(String name, int count, long cost, ItemStack[] before, int beforeCount, long started) {
            this.name = name; this.count = count; this.cost = cost;
            this.before = before; this.beforeCount = beforeCount; this.started = started;
        }
    }
    private static final class Receipt {
        final AutoBuy.EfEV0McZpW4GEOT8 item;
        final int count;
        final long cost;
        final ItemStack[] before;
        final int beforeCount;
        final PurchaseHandoff handoff;
        final ItemStack offered;
        final int menuId;
        Receipt(AutoBuy.EfEV0McZpW4GEOT8 item, int count, long cost, ItemStack[] before, int beforeCount,
                long started, ItemStack offered, int menuId) {
            this.item = item; this.count = count; this.cost = cost; this.before = before;
            this.beforeCount = beforeCount; this.handoff = new PurchaseHandoff(started);
            this.offered = offered; this.menuId = menuId;
        }
    }

    public AutoSell(AutoBuy owner) { this.owner = owner;
        this.session = owner.auctionSession(); }

    public boolean canBuy() { return receipt == null && chatPurchase == null && state == State.IDLE; }
    public boolean isBusy() { return state != State.IDLE || receipt != null; }
    public String status() {
        if (!owner.isAutoSellEnabled()) return "Автопродажа выключена";
        if (reselling) return "Снято с продажи: " + withdrawnListings;
        if (hasReturnedLot()) return "Перевыставление · очередь: " + queue.size();
        if (!capacity.canList()) return "Ждём покупателя · очередь: " + queue.size();
        String label = owner.isAutoSellV2Enabled() ? "Авто продажа в2" : "Автопродажа";
        return state == State.IDLE ? "К продаже: " + queue.size() : label + " · очередь: " + queue.size();
    }

    public void beforePurchase(ItemStack stack, long cost, AutoBuy.EfEV0McZpW4GEOT8 item) {
        if (!owner.isAutoSellEnabled() || receipt != null || item == null || cost <= 0) return;
        ItemStack[] before = new ItemStack[41];
        int count = 0;
        for (int i = 0; i < before.length; i++) {
            if (!SaleInventory.tradableSlot(i)) continue;
            before[i] = inventory(i).copy();
            if (matchesPurchase(item, stack, before[i])) count += before[i].getCount();
        }
        receipt = new Receipt(item, stack.getCount(), cost, before, count, System.currentTimeMillis(),
                stack.copy(), session.player().containerMenu.containerId);
        LOGGER.info("Awaiting purchase: {} x{}, cost {}", stack.getHoverName().getString(), stack.getCount(), cost);
    }

    // Called on the client thread, after receiving server system chat.
    public void onMessage(String text) {
        if (!owner.isAutoSellEnabled()) return;
        long cooldown = AutoSellRules.commandCooldownMillis(text);
        if (state == State.WAIT_WITHDRAWAL && !requestedWithdrawals.isEmpty()) {
            long withdrawalCooldown = cooldown > 0L ? cooldown : AutoSellRules.withdrawalCooldownMillis(text);
            if (withdrawalCooldown > 0L) {
                long now = System.currentTimeMillis();
                long delay = Math.max(WITHDRAW_INTERVAL, withdrawalCooldown + 250L);
                nextWithdrawalAt = Math.max(nextWithdrawalAt, now + delay);
                if (lastWithdrawalConfirmedAt != 0L && !withdrawalOnCooldown) {
                    long minimumInterval = now - lastWithdrawalConfirmedAt + withdrawalCooldown + 250L;
                    withdrawalInterval = Math.max(withdrawalInterval, minimumInterval);
                }
                withdrawalOnCooldown = true;
                LOGGER.info("Withdrawal is on cooldown; waiting {} ms", delay);
                return;
            }
        }
        if (cooldown > 0L) {
            long delay = Math.max(COMMAND_RETRY_DELAY, cooldown + COMMAND_COOLDOWN_MARGIN);
            commandCooldownUntil = Math.max(commandCooldownUntil, System.currentTimeMillis() + delay);
            LOGGER.info("Auction command is on cooldown ({} ms); waiting {} ms", cooldown, delay);
            if (state == State.WAIT_AUCTION && !session.screenOpen()) {
                transition(State.RETURN);
                nextAction = auctionOpenReadyAt();
                return;
            }
            if (reselling && state == State.STORAGE && !session.screenOpen()
                    && resellOpenAttempts < MAX_RESELL_OPEN_ATTEMPTS) {
                transition(State.OPEN_AUCTION);
                nextAction = auctionOpenReadyAt();
                return;
            }
            // Once there is a quote, retry its confirmation without requesting another price.
            if (state == State.WAIT_SALE && !autoPriceQuoted && !listingAcknowledged
                    && hand >= 0 && !inventory(hand).isEmpty()) {
                transition(State.SELL);
                nextAction = commandCooldownUntil;
            }
            return;
        }
        if (AutoSellRules.purchaseConfirmed(text)) {
            long now = System.currentTimeMillis();
            AutoSellRules.Purchase purchase = AutoSellRules.parsePurchase(text);
            if (purchase != null && consumeCollectedPurchase(purchase, now)) return;
            if (receipt != null) {
                receipt.handoff.confirm();
                pauseBuying();
                LOGGER.info("Purchase confirmed; closing auction and waiting for inventory");
            }
            if (purchase != null) rememberChatPurchase(purchase, now);
        } else if (receipt != null && AutoSellRules.purchaseFailed(text)) {
            rejectPurchase();
        }
        if (AutoSellRules.saleConfirmed(text)) {
            capacity.sold();
            retryAt = 0;
        }
        var withdrawn = AutoSellRules.withdrawnLot(text);
        if (withdrawn != null) {
            capacity.sold();
            for (var it = requestedWithdrawals.iterator(); it.hasNext();) {
                Listing listing = it.next();
                if (listing.matches(withdrawn)) {
                    confirmedWithdrawals.add(listing);
                    it.remove();
                    withdrawnListings++;
                    if (requestedWithdrawals.isEmpty()) {
                        lastWithdrawalConfirmedAt = System.currentTimeMillis();
                        nextWithdrawalAt = Math.max(nextWithdrawalAt, lastWithdrawalConfirmedAt + withdrawalInterval);
                    }
                    break;
                }
            }
        }
        if (state == State.WAIT_SALE && AutoSellRules.listingConfirmed(text)) listingAcknowledged = true;
        if (state == State.WAIT_SALE) {
            long quoted = AutoSellRules.autoQuotedPrice(text);
            if (quoted > 0L) listedPrice = quoted;
        }
        if (state == State.WAIT_SALE && owner.isAutoSellV2Enabled() && !autoPriceQuoted
                && AutoSellRules.autoPriceConfirmation(text)) {
            autoPriceQuoted = true;
            long confirmAt = saleCommandReadyAt(AUTO_PRICE_CONFIRM_INTERVAL);
            LOGGER.info("Will confirm automatic auction price in {} ms", Math.max(0L, confirmAt - System.currentTimeMillis()));
        }
        if (state == State.WAIT_SALE && owner.isAutoSellV2Enabled() && !listingAcknowledged
                && autoPriceConfirmAttempts == 0) {
            rejectUnprofitableQuote(AutoSellRules.autoQuotedPrice(text));
            if (owner.isHolyWorld() && AutoSellRules.noAutoPriceFilter(text)) {
                LOGGER.info("No automatic price filter for this item; listing with markup");
                listManually();
            }
        }
        if (AutoSellRules.storageFull(text)) {
            capacity.full();
            if (state == State.WAIT_SALE) {
                restoreHand();
                if (hasReturnedLot()) continueSales();
                else if (owner.isAutoResellEnabled()) {
                    if (System.currentTimeMillis() >= nextResellAt) startResell();
                    else transition(State.RETURN);
                }
                else transition(State.OPEN_AUCTION);
            }
        }
    }

    private void notifyListed(Lot lot) {
        if (lot == null) return;
        String name = lot.item().getHoverName().getString().replaceAll("§.", "").strip();
        String line = "💵 Продал " + name + (lot.count() > 1 ? " x" + lot.count() : "");
        if (listedPrice > 0L) line += " за " + AutoPayAmounts.format(listedPrice);
        owner.getTelegram().notify(line);
    }

    private void rejectUnprofitableQuote(long quoted) {
        Lot lot = queue.peek();
        if (quoted < 0L || lot == null || lot == manualPriceLot) return;
        long paid = paidFor(lot);
        if (paid <= 0L || quoted > paid) return;
        LOGGER.info("Automatic price {} is not above purchase price {}; listing with markup", quoted, paid);
        listManually();
    }

    private void listManually() {
        if (state != State.WAIT_SALE || queue.isEmpty() || queue.peek() == manualPriceLot) return;
        manualPriceLot = queue.peek();
        transition(State.SELL);
        nextAction = saleCommandReadyAt(0L);
    }

    private long paidFor(Lot lot) {
        if (!lot.quotedPrice()) return lot.cost();
        Long unit = paidUnitPrices.get(paidKey(lot.item()));
        return unit == null ? 0L : unit * lot.count();
    }

    // A returned listing already carries the previous asking price; never mark it below the purchase floor.
    private long manualPrice(Lot lot) {
        int markup = owner.getSellMarkupPercent();
        long paid = paidFor(lot);
        return paid > 0L ? Math.max(lot.price(markup), AutoSellRules.salePrice(paid, markup)) : lot.price(markup);
    }

    private void rememberPaidPrices(Deque<Lot> bought) {
        for (Lot lot : bought) paidUnitPrices.put(paidKey(lot.item()), Math.ceilDiv(lot.cost(), lot.count()));
    }

    private static String paidKey(ItemStack stack) {
        return AutoSellRules.listingName(stack.getHoverName().getString());
    }

    void rejectPurchase() {
        if (receipt == null) return;
        LOGGER.info("Purchase rejected; resuming AutoBuy");
        receipt = null;
    }

    void onSpookyCommandRejected(String command) {
        if (!owner.isAutoSellEnabled()) return;
        long readyAt = owner.spookyCommandReadyAt();
        if (command.equals("ah")) {
            lastAuctionOpenAt = previousAuctionOpenAt;
            if (!session.screenOpen() && state == State.WAIT_AUCTION) {
                transition(State.RETURN);
                nextAction = auctionOpenReadyAt();
            } else if (!session.screenOpen() && state == State.STORAGE) {
                if (reselling && resellOpenAttempts > 0) resellOpenAttempts--;
                transition(State.OPEN_AUCTION);
                nextAction = auctionOpenReadyAt();
            }
        } else if (command.startsWith("ah sell ") && state == State.WAIT_SALE && !listingAcknowledged) {
            lastSaleCommandAt = previousSaleCommandAt;
            if (command.equals("ah sell auto confirm") && autoPriceQuoted && autoPriceConfirmAttempts > 0) {
                autoPriceConfirmAttempts--;
                since = readyAt;
            } else if (!autoPriceQuoted) {
                transition(State.SELL);
            }
            nextAction = readyAt;
        }
    }

    private boolean consumeCollectedPurchase(AutoSellRules.Purchase purchase, long now) {
        awaitingPurchaseChat.removeIf(collected -> now - collected.collectedAt() > LATE_PURCHASE_CHAT_MS);
        for (var iterator = awaitingPurchaseChat.iterator(); iterator.hasNext();) {
            if (iterator.next().matches(purchase)) {
                iterator.remove();
                return true;
            }
        }
        return false;
    }

    private void rememberChatPurchase(AutoSellRules.Purchase parsed, long now) {
        // AutoBuy's own purchases are tracked by the receipt; the chat copy is only a fallback.
        if (chatPurchase != null) return;
        ItemStack[] before = new ItemStack[41];
        int beforeCount = 0;
        for (int i = 0; i < before.length; i++) {
            if (!SaleInventory.tradableSlot(i)) continue;
            before[i] = inventory(i).copy();
            if (matchesName(before[i], parsed.name())) beforeCount += before[i].getCount();
        }
        chatPurchase = new ChatPurchase(parsed.name(), parsed.count(), parsed.cost(), before, beforeCount, now);
        LOGGER.info("Purchase seen in chat: {} x{}, cost {}", parsed.name(), parsed.count(), parsed.cost());
        if (receipt == null) pauseBuying();
    }

    /** Returns true only while selling needs exclusive control; waiting for buyers never blocks AutoBuy. */
    public boolean tick() {
        if (session.player() == null || session.level() == null || !session.canInteract()) {
            reset();
            return false;
        }
        if (!owner.isAutoSellEnabled()) {
            cancel();
            return false;
        }
        long now = System.currentTimeMillis();
        if (world != null && world != session.level()) {
            reset();
            world = session.level();
            return false;
        }
        world = session.level();
        if (receipt != null) {
            collectReceipt(now);
            if (receipt != null) return receipt.handoff.confirmed(); // Still allow an unconfirmed purchase dialog.
        }
        if (chatPurchase != null) {
            collectChatPurchase(now);
            if (chatPurchase != null && state == State.IDLE) return true;
        }
        if (state == State.IDLE) {
            if (canStartResell(now)) {
                startResell();
            } else if (!selectNextLot(now)) {
                if (!ownsBuyPause) return false;
                transition(State.RETURN);
            } else {
                // Do not take control while the user is editing settings or another inventory.
                // After our own purchase we may own the pause and must be able to close any
                // leftover auction/confirmation screen, even when its title is unknown.
                if (session.screenOpen() && !isAuction() && !ownsBuyPause) return false;
                pauseBuying();
                transition(State.CLOSE);
            }
        }
        if (now < nextAction) return true;
        nextAction = now + (reselling ? 100L : Math.max(100L, owner.getRefreshDelayMillis()));
        switch (state) {
            case CLOSE -> {
                if (session.screenOpen() || session.player().containerMenu != session.player().inventoryMenu) {
                    session.closeContainer();
                } else if (cursor().isEmpty()) transition(State.PREPARE);
                else if (now - since > 5000L) defer();
            }
            case PREPARE -> prepare(now);
            case SPLIT_TAKE -> {
                if (!cursor().isEmpty() || !matchesLot(inventory(source)) || !inventory(target).isEmpty()) { defer(); break; }
                click(source, 0, ContainerInput.PICKUP);
                placed = 0;
                transition(State.SPLIT_PLACE);
            }
            case SPLIT_PLACE -> {
                if (!matchesLot(cursor())) { defer(); break; }
                if (placed < queue.peek().count()) {
                    click(target, 1, ContainerInput.PICKUP);
                    placed++;
                    // Right-click splitting is serialized so no unrelated stack is sold.
                    nextAction = now + 50L;
                } else transition(State.SPLIT_RETURN);
            }
            case SPLIT_RETURN -> {
                if (!cursor().isEmpty()) click(source, 0, ContainerInput.PICKUP);
                if (!cursor().isEmpty()) { defer(); break; }
                transition(State.EQUIP);
            }
            case EQUIP -> equip();
            case SELL -> {
                Lot lot = queue.peek();
                if (!holdsPreparedLot(lot)) {
                    // Slot/held-item updates can arrive after the requested swap. Keep AutoBuy
                    // paused until that update arrives; never sell the previously held item.
                    if (now - since > 5000L) defer();
                    break;
                }
                boolean autoPrice = owner.isAutoSellV2Enabled() && lot != manualPriceLot;
                if (!autoPrice && lot.cost() <= 0L && paidFor(lot) <= 0L) {
                    queue.removeFirst();
                    continueSales();
                    break;
                }
                long saleAt = saleCommandReadyAt(owner.getSaleDelaySeconds() * 1000L);
                if (now < saleAt) {
                    nextAction = saleAt;
                    break;
                }
                previousSaleCommandAt = lastSaleCommandAt;
                lastSaleCommandAt = now;
                listingAcknowledged = false;
                autoPriceQuoted = false;
                autoPriceConfirmAttempts = 0;
                listedPrice = -1L;
                if (autoPrice) {
                    // v2 mode lets the server pick the price via its own /ah sell auto flow.
                    owner.sendAuctionCommand("ah sell auto", now);
                    LOGGER.info("Listing prepared purchase with automatic price");
                } else {
                    long quotedPrice = manualPrice(lot);
                    listedPrice = quotedPrice;
                    owner.sendAuctionCommand("ah sell " + quotedPrice, now);
                    LOGGER.info("Listing prepared purchase for {}", quotedPrice);
                }
                transition(State.WAIT_SALE);
            }
            case WAIT_SALE -> {
                // A listing is accepted only after the server removes exactly the prepared hand stack.
                if ((listingAcknowledged || autoPriceConfirmAttempts > 0) && inventory(hand).isEmpty()) {
                    capacity.listed();
                    notifyListed(queue.peek());
                    queue.remove();
                    continueSales();
                } else if (now - Math.max(since, saleCommandReadyAt(0L)) > 8000L) {
                    if (inventory(hand).isEmpty()) {
                        queue.remove();
                        capacity.block();
                    }
                    // Unknown responses must not produce a command spam loop.
                    retryAt = now + 30000L;
                    continueSales();
                } else if (autoPriceQuoted && owner.isAutoSellV2Enabled() && !listingAcknowledged
                        && autoPriceConfirmAttempts < MAX_AUTO_PRICE_CONFIRM_ATTEMPTS
                        && now >= saleCommandReadyAt(AUTO_PRICE_CONFIRM_INTERVAL)) {
                    if (!holdsPreparedLot(queue.peek())) {
                        defer();
                        break;
                    }
                    previousSaleCommandAt = lastSaleCommandAt;
                    lastSaleCommandAt = since = now;
                    autoPriceConfirmAttempts++;
                    owner.sendAuctionCommand("ah sell auto confirm", now);
                    LOGGER.info("Confirming automatic auction price (attempt {}/{})",
                            autoPriceConfirmAttempts, MAX_AUTO_PRICE_CONFIRM_ATTEMPTS);
                }
            }
            case OPEN_AUCTION, RETURN -> {
                if (!tryOpenAuction(now)) {
                    nextAction = auctionOpenReadyAt();
                    break;
                }
                if (state == State.RETURN) {
                    transition(State.WAIT_AUCTION);
                } else {
                    if (reselling) resellOpenAttempts++;
                    transition(State.STORAGE);
                }
            }
            case STORAGE -> {
                int slot = reselling ? menuButton("товары на продаже", "мои лоты", "активные лоты", "мои товары", "хранилище")
                        : menuButton("хранилище");
                if (slot >= 0) {
                    if (reselling) {
                        resellSourceMenu = session.player().containerMenu;
                    }
                    menuClick(slot);
                    transition(reselling ? State.WITHDRAW : State.RELIST);
                } else if (now - since > 5000L) {
                    if (!reselling) transition(State.RETURN);
                    else if (resellOpenAttempts < MAX_RESELL_OPEN_ATTEMPTS) transition(State.OPEN_AUCTION);
                    else finishResell();
                }
            }
            case RELIST -> {
                int slot = menuButton("перевыставить предметы");
                if (slot >= 0) {
                    menuClick(slot);
                    transition(State.RETURN);
                    nextAction = now + Math.max(1000L, owner.getRefreshDelayMillis());
                } else if (now - since > 5000L) transition(State.RETURN);
            }
            case WITHDRAW -> withdrawListing(now);
            case WAIT_WITHDRAWAL -> awaitWithdrawal(now);
            case COLLECT_RETURNS -> collectReturnedInventory(now);
            case WAIT_AUCTION -> {
                if (isAuction()) {
                    if (canStartResell(now)) {
                        startResell();
                        break;
                    }
                    transition(State.IDLE);
                    finishBuyingPause();
                } else if (now - since > 5000L) {
                    transition(State.RETURN);
                    nextAction = now + 1000L;
                }
            }
            default -> { }
        }
        return true;
    }

    boolean tryOpenAuction(long now) {
        if (now < auctionOpenReadyAt()) return false;
        if (session.screenOpen()) session.closeContainer();
        if (!owner.sendAuctionCommand("ah", now)) return false;
        previousAuctionOpenAt = lastAuctionOpenAt;
        lastAuctionOpenAt = now;
        return true;
    }

    private long auctionOpenReadyAt() {
        return Math.max(lastAuctionOpenAt + AUCTION_OPEN_INTERVAL, saleCommandReadyAt(AUCTION_OPEN_AFTER_SALE_INTERVAL));
    }

    private long saleCommandReadyAt(long interval) {
        return Math.max(Math.max(commandCooldownUntil, owner.spookyCommandReadyAt()), lastSaleCommandAt + interval);
    }

    private boolean holdsPreparedLot(Lot lot) {
        ItemStack held = session.player().getMainHandItem();
        return lot != null && cursor().isEmpty() && same(held, prepared) && held.getCount() == lot.count()
                && session.player().getInventory().getSelectedSlot() == hand
                && session.player().containerMenu == session.player().inventoryMenu && !session.screenOpen();
    }

    private boolean canStartResell(long now) {
        if (!owner.isAutoResellEnabled() || now < nextResellAt || !capacity.isServerFull()) return false;
        if (!session.screenOpen()) return session.player().containerMenu == session.player().inventoryMenu && cursor().isEmpty();
        var screen = session.container();
        if (screen == null || !cursor().isEmpty()) return false;
        String title = AutoSellRules.clean(screen.title().getString());
        return personalListings(title) || (isAuction() && !title.contains("хранилище") && !title.contains("поиск")
                && !title.contains("search") && !HolyWorldBuyer.confirmation(title));
    }

    private boolean hasReturnedLot() { return !queue.isEmpty() && queue.peek().quotedPrice(); }

    private void continueSales() {
        restoreSwappedStack();
        long now = System.currentTimeMillis();
        boolean ready = selectNextLot(now);
        if (inventoryBeforeResell != null && (!ready || !hasReturnedLot())) {
            inventoryBeforeResell = null;
            nextResellAt = now + RESELL_REPEAT_INTERVAL;
        }
        if (ready) {
            transition(State.CLOSE);
        } else {
            restoreHand();
            transition(State.RETURN);
        }
    }

    private void startResell() {
        pauseBuying();
        reselling = true;
        retryAt = nextAction = 0L;
        inventoryBeforeResell = new ItemStack[36];
        for (int i = 0; i < inventoryBeforeResell.length; i++) inventoryBeforeResell[i] = inventory(i).copy();
        var screen = session.container();
        if (screen != null && personalListings(AutoSellRules.clean(screen.title().getString()))) {
            transition(State.WITHDRAW);
        } else transition(isAuction() ? State.STORAGE : State.OPEN_AUCTION);
    }

    private void withdrawListing(long now) {
        if (!owner.isAutoResellEnabled() || now - since > 5000L) {
            finishResell();
            return;
        }
        var screen = session.container();
        if (screen == null || screen.menu() != session.player().containerMenu
                || screen.menu() == resellSourceMenu || !cursor().isEmpty()) return;
        String title = AutoSellRules.clean(screen.title().getString());
        boolean activeListings = personalListings(title);
        if (!activeListings && !title.contains("хранилище")) {
            if (withdrawnListings > 0 && isAuction()) transition(State.STORAGE);
            return;
        }
        AbstractContainerMenu menu = screen.menu();
        if (listingsMenu != menu) {
            listingsMenu = menu;
            nextAction = now + WITHDRAW_SETTLE_MS;
            return;
        }
        if (now < nextWithdrawalAt) {
            nextAction = nextWithdrawalAt;
            return;
        }
        boolean holyWorldListings = owner.isHolyWorld() && title.contains("товары на продаже");
        int slots = menu.slots.size() - 36;
        int end = holyWorldListings && slots == 54 ? slots - 9 : slots;
        int occupied = 0;
        List<Listing> listings = new ArrayList<>();
        for (int slot = 0; slot < end; slot++) {
            ItemStack stack = menu.getSlot(slot).getItem();
            if (stack.isEmpty()) continue;
            occupied++;
            int button = withdrawalButton(stack, activeListings);
            if (button < 0 || stack.is(Items.BARRIER)) continue;
            var listing = session.parseLot(slot, stack);
            if (listing != null && !listing.seller.isBlank()
                    && !listing.seller.equalsIgnoreCase(session.player().getGameProfile().name())) continue;
            long price = listing == null ? 0L : Math.max(0L, listing.purchaseCost());
            if (price == 0L && !(holyWorldListings && owner.isAutoSellV2Enabled())) continue;
            int count = listing == null ? stack.getCount() : listing.count;
            if (count > 0 && canReceive(stack, count)) listings.add(new Listing(slot, button, stack.copy(), count, price));
        }
        if (!listings.isEmpty()) {
            int bulk = holyWorldListings && listings.size() == occupied ? bulkWithdrawalButton(menu, end, slots, listings) : -1;
            // Removing from the end also works on servers that compact the grid after each click.
            Listing listing = listings.getLast();
            bulkWithdrawal = bulk >= 0;
            if (bulkWithdrawal) requestedWithdrawals.addAll(listings);
            else requestedWithdrawals.add(listing);
            nextWithdrawalAt = now + withdrawalInterval;
            withdrawalOnCooldown = false;
            withdrawalAttempts++;
            transition(State.WAIT_WITHDRAWAL);
            if (bulkWithdrawal) menuClick(bulk);
            else session.click(menu.containerId, listing.slot(), listing.button(), ContainerInput.PICKUP);
        } else if (!activeListings) {
            int active = menuButton("товары на продаже", "мои лоты", "активные лоты", "мои товары", "выставленные предметы");
            if (active >= 0) {
                resellSourceMenu = menu;
                menuClick(active);
            } else if (withdrawnListings > 0 && now - since >= WITHDRAW_SETTLE_MS) finishResell();
        } else if (now - since >= WITHDRAW_SETTLE_MS) finishResell();
    }

    private void awaitWithdrawal(long now) {
        if (!owner.isAutoResellEnabled() || bulkWithdrawal && !withdrawalOnCooldown && bulkMenuCleared()) {
            finishResell();
            return;
        }
        if (requestedWithdrawals.isEmpty()) {
            if (now < nextWithdrawalAt) return;
            bulkWithdrawal = withdrawalOnCooldown = false;
            withdrawalAttempts = 0;
            resellOpenAttempts = 0;
            transition(session.container() != null ? State.WITHDRAW : State.OPEN_AUCTION);
            return;
        }

        long retryWithdrawalAt = withdrawalOnCooldown ? nextWithdrawalAt : since + WITHDRAW_TIMEOUT;
        if (now < retryWithdrawalAt) return;
        Listing listing = requestedWithdrawals.getFirst();
        boolean stillListed = session.player().containerMenu == listingsMenu && cursor().isEmpty()
                && ItemStack.matches(listingsMenu.getSlot(listing.slot()).getItem(), listing.item());
        if (stillListed || withdrawalOnCooldown) {
            requestedWithdrawals.clear();
            bulkWithdrawal = withdrawalOnCooldown = false;
            if (withdrawalAttempts < MAX_WITHDRAW_ATTEMPTS) {
                transition(session.container() != null ? State.WITHDRAW : State.OPEN_AUCTION);
                return;
            }
        }
        LOGGER.warn("Withdrawal did not complete after {} attempt(s)", withdrawalAttempts);
        finishResell();
    }

    private boolean canReceive(ItemStack item, int count) {
        int space = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = inventory(i);
            if (stack.isEmpty()) space += item.getMaxStackSize();
            else if (stack.is(item.getItem()) && same(withoutLore(stack), withoutLore(item))) {
                space += Math.max(0, stack.getMaxStackSize() - stack.getCount());
            }
            if (space >= count) return true;
        }
        return false;
    }

    private int bulkWithdrawalButton(AbstractContainerMenu menu, int start, int end, List<Listing> listings) {
        int emptySlots = 0;
        for (int i = 0; i < 36; i++) if (inventory(i).isEmpty()) emptySlots++;
        int requiredSlots = 0;
        for (Listing listing : listings) requiredSlots += Math.ceilDiv(listing.count(), listing.item().getMaxStackSize());
        if (emptySlots < requiredSlots) return -1;
        for (int i = start; i < end; i++) {
            ItemStack button = menu.getSlot(i).getItem();
            if (!button.isEmpty() && AutoSellRules.bulkWithdrawalButton(button.getHoverName().getString())) return i;
        }
        return -1;
    }

    private boolean bulkMenuCleared() {
        if (session.player().containerMenu == session.player().inventoryMenu) return true;
        if (session.player().containerMenu != listingsMenu || !cursor().isEmpty()) return false;
        for (int i = 0; i < 45; i++) if (!listingsMenu.getSlot(i).getItem().isEmpty()) return false;
        return true;
    }

    private void finishResell() {
        bulkWithdrawal = bulkWithdrawal && bulkMenuCleared();
        if (session.player().containerMenu != session.player().inventoryMenu) session.closeContainer();
        resellSourceMenu = listingsMenu = null;
        resellOpenAttempts = 0;
        transition(State.COLLECT_RETURNS);
    }

    private void collectReturnedInventory(long now) {
        if (session.player().containerMenu != session.player().inventoryMenu && now - since < WITHDRAW_TIMEOUT) {
            var screen = session.container();
            if (screen != null && (isAuction()
                    || personalListings(AutoSellRules.clean(screen.title().getString())))) session.closeContainer();
            return;
        }
        int[] added = new int[inventoryBeforeResell.length];
        for (int i = 0; i < added.length; i++) added[i] = inventory(i).getCount();
        // Subtract all previous stock, even if the server moved or merged it into another slot.
        for (ItemStack old : inventoryBeforeResell) {
            int left = old.getCount();
            for (int i = 0; i < added.length && left > 0; i++) {
                if (added[i] == 0 || !same(old, inventory(i))) continue;
                int used = Math.min(left, added[i]);
                added[i] -= used;
                left -= used;
            }
        }

        reclaimedLots.clear();
        List<Listing> deliveries = new ArrayList<>(confirmedWithdrawals);
        // Some bulk buttons acknowledge only by clearing the menu. Require actual new inventory for each lot.
        if (bulkWithdrawal) deliveries.addAll(requestedWithdrawals);
        int[] received = new int[deliveries.size()];
        for (int pass = 0; pass < 2; pass++) {
            for (int j = 0; j < received.length; j++) {
                Listing listing = deliveries.get(j);
                for (int i = 0; i < added.length && received[j] < listing.count(); i++) {
                    ItemStack actual = inventory(i);
                    if (added[i] == 0 || !actual.is(listing.item().getItem())) continue;
                    if (pass == 0) {
                        if (!same(withoutLore(actual), withoutLore(listing.item()))) continue;
                    } else if (!owner.isHolyWorld() || !AutoSellRules.listingName(actual.getHoverName().getString())
                            .equals(AutoSellRules.listingName(listing.item().getHoverName().getString()))) continue;
                    int count = Math.min(added[i], listing.count() - received[j]);
                    long extra = Math.clamp(listing.price() % listing.count() - received[j], 0L, (long)count);
                    addReclaimedLot(actual, count, listing.price() / listing.count() * count + extra);
                    received[j] += count;
                    added[i] -= count;
                }
            }
        }
        int missing = 0;
        for (int j = 0; j < received.length; j++) missing += deliveries.get(j).count() - received[j];
        if ((missing > 0 || (!bulkWithdrawal && !requestedWithdrawals.isEmpty())) && now - since < WITHDRAW_TIMEOUT) return;
        for (int j = confirmedWithdrawals.size(); j < deliveries.size(); j++) {
            if (received[j] == deliveries.get(j).count()) {
                withdrawnListings++;
                capacity.sold();
            }
        }
        queueReclaimedLots();
        LOGGER.info("Finished collecting {} listings; {} confirmed units missing from inventory", withdrawnListings, missing);
        confirmedWithdrawals.clear();
        requestedWithdrawals.clear();
        withdrawnListings = 0;
        reselling = bulkWithdrawal = withdrawalOnCooldown = false;
        withdrawalAttempts = 0;
        nextWithdrawalAt = lastWithdrawalConfirmedAt = 0L;
        withdrawalInterval = WITHDRAW_INTERVAL;
        retryAt = 0L;
        continueSales();
    }

    private void addReclaimedLot(ItemStack stack, int count, long price) {
        for (int i = 0; i < reclaimedLots.size(); i++) {
            Lot lot = reclaimedLots.get(i);
            if (!same(lot.item(), stack)) continue;
            long totalPrice = lot.cost() > 0L && price > 0L
                    ? lot.cost() + Math.min(Long.MAX_VALUE - lot.cost(), price) : 0L;
            reclaimedLots.set(i, new Lot(lot.item(), lot.count() + count, totalPrice, true));
            return;
        }
        reclaimedLots.add(new Lot(stack.copy(), count, price, true));
    }

    private void queueReclaimedLots() {
        var bySlot = new TreeMap<Integer, Lot>();
        Deque<Lot> merged = new ArrayDeque<>();
        for (Lot lot : reclaimedLots) {
            int[] stackCounts = new int[36];
            for (int slot = 0; slot < stackCounts.length; slot++) {
                ItemStack stack = inventory(slot);
                if (same(stack, lot.item())) stackCounts[slot] = stack.getCount();
            }
            int remaining = lot.count();
            long remainder = lot.cost() % remaining;
            long unitPrice = lot.cost() / remaining;
            while (remaining > 0) {
                // Reuse complete stacks after equal returned lots merge. Never add pre-existing units.
                int slot = largestWholeStack(stackCounts, remaining);
                if (slot < 0) break;
                int count = stackCounts[slot];
                stackCounts[slot] = 0;
                long extra = Math.min(remainder, count);
                bySlot.put(slot, new Lot(inventory(slot).copy(), count, unitPrice * count + extra, true));
                remainder -= extra;
                remaining -= count;
            }
            if (remaining > 0) {
                if (owner.isHolyWorld()) {
                    merged.addLast(new Lot(lot.item(), remaining, unitPrice * remaining + remainder, true));
                } else {
                    LOGGER.info("Leaving {} returned units of {} in inventory", remaining, lot.item().getHoverName().getString());
                }
            }
        }
        reclaimedLots.clear();
        while (!merged.isEmpty()) queue.addFirst(merged.removeLast());
        for (Lot lot : bySlot.descendingMap().values()) queue.addFirst(lot);
    }

    private static int largestWholeStack(int[] counts, int remaining) {
        int choice = -1;
        int largest = 0;
        for (int slot = 0; slot < counts.length; slot++) {
            if (counts[slot] <= remaining && counts[slot] > largest) {
                largest = counts[slot];
                choice = slot;
            }
        }
        return choice;
    }

    private static boolean personalListings(String title) {
        return title.contains("товары на продаже") || title.contains("мои лоты") || title.contains("активные лоты") || title.contains("мои товары")
                || title.contains("выставленные предметы") || title.contains("ваши лоты");
    }

    private static int withdrawalButton(ItemStack item, boolean activeListings) {
        if (item.isEmpty()) return -1;
        var lore = item.get(DataComponents.LORE);
        if (lore != null) {
            for (var line : lore.lines()) {
                String text = AutoSellRules.clean(line.getString());
                if ((text.contains("снять") && (text.contains("с продажи") || text.contains("с аукциона")))
                        || text.contains("отменить продажу")) {
                    return text.contains("пкм") || text.contains("правой кноп") ? 1 : 0;
                }
            }
        }
        return activeListings ? 0 : -1;
    }

    private static ItemStack withoutLore(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.remove(DataComponents.LORE);
        return copy;
    }

    private void collectReceipt(long now) {
        Receipt r = receipt;
        int total = 0;
        for (int i = 0; i < r.before.length; i++) {
            if (SaleInventory.tradableSlot(i) && matchesPurchase(r.item, r.offered, inventory(i))) total += inventory(i).getCount();
        }
        // Any open container after a confirmed purchase must be closed, not only screens whose
        // title/container id we recognize. Otherwise the client can stay stuck in the auction.
        boolean purchaseScreen = session.player().containerMenu != session.player().inventoryMenu
                || session.container() != null;
        PurchaseHandoff.Action action = r.handoff.next(now, total >= r.beforeCount + r.count, purchaseScreen);
        if (action == PurchaseHandoff.Action.CLOSE_CONTAINER) {
            pauseBuying();
            session.closeContainer();
            return;
        }
        if (action == PurchaseHandoff.Action.EXPIRED) {
            LOGGER.warn("Purchase delivery timed out: confirmed={}, received={}, expected={}",
                    r.handoff.confirmed(), total - r.beforeCount, r.count);
            receipt = null;
            // Clear stale refresh acknowledgments and always leave the auction, even when the
            // delivery could not be matched, instead of freezing at canBuy().
            owner.resetAfterAutoSell();
            if (chatPurchase == null) {
                transition(State.RETURN);
                nextAction = 0L;
            }
            return;
        }
        if (action != PurchaseHandoff.Action.COLLECT) return;
        int remaining = r.count;
        int allocated = 0;
        long allocatedCost = 0;
        Deque<Lot> found = new ArrayDeque<>();
        for (int i = 0; i < r.before.length && remaining > 0; i++) {
            if (!SaleInventory.tradableSlot(i)) continue;
            ItemStack stack = inventory(i);
            if (!matchesPurchase(r.item, r.offered, stack)) continue;
            int added = stack.getCount() - (same(stack, r.before[i]) ? r.before[i].getCount() : 0);
            int count = Math.min(remaining, Math.max(0, added));
            if (count == 0) continue;
            allocated += count;
            long cumulativeCost = java.math.BigInteger.valueOf(r.cost).multiply(java.math.BigInteger.valueOf(allocated))
                    .divide(java.math.BigInteger.valueOf(r.count)).longValueExact();
            found.add(new Lot(stack.copy(), count, Math.max(1L, cumulativeCost - allocatedCost)));
            allocatedCost = cumulativeCost;
            remaining -= count;
        }
        if (remaining == 0) {
            pauseBuying();
            queue.addAll(found);
            rememberPaidPrices(found);
            if (!r.handoff.confirmed()) {
                awaitingPurchaseChat.removeIf(collected -> now - collected.collectedAt() > LATE_PURCHASE_CHAT_MS);
                awaitingPurchaseChat.addLast(new CollectedPurchase(r.offered.getHoverName().getString(),
                        r.offered.getItemName().getString(), r.item.name(), r.count, r.cost, now));
            }
            LOGGER.info("Purchase received; queued {} lot(s) for sale", found.size());
            receipt = null;
            chatPurchase = null;
            nextAction = 0L;
            // Also close a leftover confirmation dialog when all sale slots are occupied.
            if (purchaseScreen) session.closeContainer();
            owner.resetAfterAutoSell();
        }
    }

    private boolean matchesPurchase(AutoBuy.EfEV0McZpW4GEOT8 item, ItemStack offered, ItemStack actual) {
        if (actual.isEmpty()) return false;
        if (owner.matchesParserItem(item, actual)) return true;
        // Auction-only price/seller lore disappears after delivery. Keep every other component
        // (name, enchantments, potion effects, custom data) when comparing the actual purchase.
        ItemStack expected = offered.copy();
        ItemStack received = actual.copy();
        expected.remove(net.minecraft.core.component.DataComponents.LORE);
        received.remove(net.minecraft.core.component.DataComponents.LORE);
        if (same(expected, received)) return true;
        // Some servers rewrite auction metadata (rare custom data/attributes) on delivery.
        // The per-slot delta check still prevents counting unrelated pre-existing stacks.
        return actual.getItem() == offered.getItem()
                && actual.getHoverName().getString().equals(offered.getHoverName().getString());
    }

    private void collectChatPurchase(long now) {
        ChatPurchase p = chatPurchase;
        if (now - p.started > 20000L) {
            LOGGER.warn("Chat purchase not found in inventory: {} x{}", p.name, p.count);
            chatPurchase = null;
            return;
        }
        int total = 0;
        for (int i = 0; i < p.before.length; i++) {
            if (SaleInventory.tradableSlot(i) && matchesName(inventory(i), p.name)) total += inventory(i).getCount();
        }
        boolean appeared = total >= p.beforeCount + p.count;
        if (!appeared && now - p.started < 1200L) return;
        int remaining = p.count;
        int allocated = 0;
        long allocatedCost = 0;
        Deque<Lot> found = new ArrayDeque<>();
        for (int i = 0; i < p.before.length && remaining > 0; i++) {
            if (!SaleInventory.tradableSlot(i)) continue;
            ItemStack stack = inventory(i);
            if (!matchesName(stack, p.name)) continue;
            int added = stack.getCount() - (matchesName(p.before[i], p.name) ? p.before[i].getCount() : 0);
            int count = Math.min(remaining, Math.max(0, added));
            if (count == 0) continue;
            allocated += count;
            long cumulativeCost = java.math.BigInteger.valueOf(p.cost).multiply(java.math.BigInteger.valueOf(allocated))
                    .divide(java.math.BigInteger.valueOf(p.count)).longValueExact();
            found.add(new Lot(stack.copy(), count, Math.max(1L, cumulativeCost - allocatedCost)));
            allocatedCost = cumulativeCost;
            remaining -= count;
        }
        // The server may have merged the purchase into an existing stack before our snapshot.
        if (remaining > 0 && now - p.started >= 2500L) {
            for (int i = 0; i < p.before.length && remaining > 0; i++) {
                if (!SaleInventory.tradableSlot(i)) continue;
                ItemStack stack = inventory(i);
                if (!matchesName(stack, p.name)) continue;
                int count = Math.min(remaining, stack.getCount());
                if (count <= 0) continue;
                allocated += count;
                long cumulativeCost = java.math.BigInteger.valueOf(p.cost).multiply(java.math.BigInteger.valueOf(allocated))
                        .divide(java.math.BigInteger.valueOf(p.count)).longValueExact();
                found.add(new Lot(stack.copy(), count, Math.max(1L, cumulativeCost - allocatedCost)));
                allocatedCost = cumulativeCost;
                remaining -= count;
            }
        }
        if (remaining > 0) return;
        pauseBuying();
        queue.addAll(found);
        rememberPaidPrices(found);
        chatPurchase = null;
        nextAction = 0L;
        retryAt = 0L;
        LOGGER.info("Chat purchase queued for sale: {} lot(s)", found.size());
    }

    private boolean matchesName(ItemStack stack, String name) {
        return stack != null && !stack.isEmpty()
                && AutoSellRules.sameDisplayName(stack.getHoverName().getString(), name);
    }

    private int findSaleSlot(Lot lot) {
        int preferredSlot = lot.quotedPrice() ? -1 : session.player().getInventory().getSelectedSlot();
        return SaleInventory.find(this::inventory, lot.item(), lot.count(), preferredSlot);
    }

    private boolean selectNextLot(long now) {
        if (queue.isEmpty() || !capacity.canList() || now < retryAt) return false;
        if (!owner.isHolyWorld()) return true;

        Lot missing = null;
        for (Lot lot : queue) {
            int slot = findSaleSlot(lot);
            if (slot < 0) {
                if (missing == null) missing = lot;
                continue;
            }
            int stackSize = inventory(slot).getCount();
            if (stackSize == lot.count()) {
                moveToFront(lot);
                return true;
            }
            if (combineQueuedLots(lot, stackSize)) return true;
        }
        if (missing == null) return false;
        moveToFront(missing);
        return true;
    }

    private void moveToFront(Lot lot) {
        if (queue.peek() == lot) return;
        queue.removeFirstOccurrence(lot);
        queue.addFirst(lot);
    }

    // HolyWorld can disconnect the client during cursor splitting. List the merged stack only
    // when its entire quantity is accounted for by queued purchases or returned listings.
    private boolean combineQueuedLots(Lot first, int stackSize) {
        List<Lot> parts = new ArrayList<>();
        parts.add(first);
        int remaining = stackSize - first.count();
        for (Lot lot : queue) {
            if (lot == first || lot.count() > remaining || !same(first.item(), lot.item())) continue;
            parts.add(lot);
            remaining -= lot.count();
            if (remaining == 0) break;
        }
        if (remaining != 0) return false;

        boolean quoted = parts.stream().anyMatch(Lot::quotedPrice);
        long total = 0L;
        for (Lot lot : parts) {
            if (lot.cost() <= 0L) {
                total = 0L;
                break;
            }
            long cost = quoted ? lot.price(owner.getSellMarkupPercent()) : lot.cost();
            total += Math.min(Long.MAX_VALUE - total, cost);
        }
        if (total == 0L && !owner.isAutoSellV2Enabled()) return false;
        for (Lot lot : parts) queue.removeFirstOccurrence(lot);
        queue.addFirst(new Lot(first.item(), stackSize, total, quoted));
        return true;
    }

    private void prepare(long now) {
        if (session.player().containerMenu != session.player().inventoryMenu || session.screenOpen() || !cursor().isEmpty()) {
            if (isAuction()) session.closeContainer();
            if (now - since > 5000L) defer();
            return;
        }
        Lot lot = queue.peek();
        source = findSaleSlot(lot);
        if (source < 0) {
            // Give the inventory time to sync before removing an unavailable lot from the queue.
            if (now - since > 5000L) {
                queue.removeFirst();
                LOGGER.info("Skipping unavailable queued lot: {} x{}", lot.item().getHoverName().getString(), lot.count());
                continueSales();
            }
            return;
        }
        target = source;
        if (inventory(source).getCount() > lot.count()) {
            if (owner.isHolyWorld()) {
                continueSales();
                return;
            }
            target = -1;
            for (int i = 0; i < 36; i++) if (inventory(i).isEmpty()) { target = i; break; }
            if (target < 0) { defer(); return; }
            transition(State.SPLIT_TAKE);
        } else transition(State.EQUIP);
    }

    private void equip() {
        Lot lot = queue.peek();
        if (lot == null || !cursor().isEmpty() || !same(inventory(target), lot.item()) || inventory(target).getCount() != lot.count()) {
            if (System.currentTimeMillis() - since > 5000L) defer();
            return;
        }
        int selected = session.player().getInventory().getSelectedSlot();
        if (previousHand < 0 || selected != hand) previousHand = selected;
        hand = target < 9 ? target : selected;
        prepared = inventory(target).copy();
        swapped = target >= 9;
        if (swapped) {
            displaced = inventory(hand).copy();
            click(target, hand, ContainerInput.SWAP);
        }
        if (selected != hand) selectHotbarSlot(hand);
        transition(State.SELL);
    }

    private void restoreSwappedStack() {
        if (session.player() == null) return;
        if (swapped && session.player().containerMenu == session.player().inventoryMenu && cursor().isEmpty()
                && same(inventory(target), displaced) && inventory(target).getCount() == displaced.getCount()
                && (inventory(hand).isEmpty() || same(inventory(hand), prepared))) {
            click(target, hand, ContainerInput.SWAP);
        }
        swapped = false;
    }

    private void restoreHand() {
        restoreSwappedStack();
        if (session.player() != null && previousHand >= 0 && previousHand != hand
                && session.player().getInventory().getSelectedSlot() == hand) selectHotbarSlot(previousHand);
        previousHand = hand = -1;
    }

    private void selectHotbarSlot(int slot) {
        session.player().getInventory().setSelectedSlot(slot);
        session.send(new ServerboundSetCarriedItemPacket(slot));
    }

    private void defer() {
        LOGGER.warn("Sale preparation deferred at {}: source={}, target={}, hand={}, inventoryMenu={}",
                state, source, target, hand, session.player().containerMenu == session.player().inventoryMenu);
        returnCursor();
        restoreHand();
        retryAt = System.currentTimeMillis() + 30000L;
        continueSales();
    }

    private void returnCursor() {
        if ((state == State.SPLIT_PLACE || state == State.SPLIT_RETURN)
                && session.player() != null && session.canInteract() && session.player().containerMenu == session.player().inventoryMenu
                && source >= 0 && !cursor().isEmpty() && (inventory(source).isEmpty() || same(inventory(source), cursor()))) {
            click(source, 0, ContainerInput.PICKUP);
        }
    }

    public void cancel() {
        returnCursor();
        restoreHand();
        reset();
    }

    private void reset() {
        queue.clear(); receipt = null; chatPurchase = null; state = State.IDLE; capacity.reset();
        awaitingPurchaseChat.clear();
        reclaimedLots.clear();
        reselling = bulkWithdrawal = withdrawalOnCooldown = false;
        resellSourceMenu = listingsMenu = null;
        requestedWithdrawals.clear();
        confirmedWithdrawals.clear();
        withdrawalAttempts = 0;
        nextWithdrawalAt = lastWithdrawalConfirmedAt = 0L;
        withdrawalInterval = WITHDRAW_INTERVAL;
        inventoryBeforeResell = null;
        withdrawnListings = 0;
        resellOpenAttempts = 0;
        nextResellAt = 0L;
        source = target = hand = previousHand = -1;
        swapped = listingAcknowledged = autoPriceQuoted = false;
        autoPriceConfirmAttempts = 0;
        manualPriceLot = null;
        paidUnitPrices.clear();
        world = null;
        nextAction = retryAt = 0;
        lastAuctionOpenAt = lastSaleCommandAt = commandCooldownUntil = 0;
        previousAuctionOpenAt = previousSaleCommandAt = 0;
        ownsBuyPause = resumeAutoBuy = false;
    }

    private void pauseBuying() {
        if (ownsBuyPause) return;
        resumeAutoBuy = owner.pauseForAutoSell();
        ownsBuyPause = true;
    }

    private void finishBuyingPause() {
        boolean resume = ownsBuyPause && resumeAutoBuy;
        ownsBuyPause = resumeAutoBuy = false;
        owner.resumeAfterAutoSell(resume);
    }

    private void transition(State next) {
        LOGGER.info("Sale stage: {} -> {}", state, next);
        state = next;
        since = System.currentTimeMillis();
    }
    private ItemStack inventory(int slot) { return session.player().getInventory().getItem(slot); }
    private ItemStack cursor() { return session.player().containerMenu.getCarried(); }
    private boolean matchesLot(ItemStack stack) { return queue.peek() != null && same(stack, queue.peek().item()); }
    private static boolean same(ItemStack a, ItemStack b) {
        return SaleInventory.same(a, b);
    }
    private void click(int inventorySlot, int button, ContainerInput action) {
        session.click(session.player().inventoryMenu.containerId, SaleInventory.menuSlot(inventorySlot),
                button, action);
    }
    private boolean isAuction() {
        var screen = session.container();
        return screen != null
                && (owner.isHolyWorld() ? HolyWorldBuyer.auction(screen.title().getString()) : dev.dimasik.client.system.graphics.TextureComponent2.m_6468(screen.title().getString()));
    }
    private int menuButton(String... names) {
        var screen = session.container();
        if (screen == null || System.currentTimeMillis() - since < 500L) return -1;
        int count = Math.max(0, screen.menu().slots.size() - 36);
        for (String name : names) {
            for (int i = 0; i < count; i++) {
                ItemStack stack = screen.menu().getSlot(i).getItem();
                if (!stack.isEmpty() && dev.dimasik.client.system.graphics.TextureComponent2.m_6475(stack) <= 0
                        && AutoSellRules.clean(stack.getHoverName().getString()).contains(name)) return i;
            }
        }
        return -1;
    }
    private void menuClick(int slot) {
        session.click(session.player().containerMenu.containerId, slot, 0, ContainerInput.PICKUP);
    }
}
