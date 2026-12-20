package dev.dimasik.client.module.autobuy.history;

import dev.dimasik.client.module.autobuy.AutoSellRules;
import dev.dimasik.client.module.autobuy.holyworld.TextNormalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.world.item.ItemStack;

/** Session history. Only a server purchase receipt commits an attempted purchase. */
public final class PurchaseHistory {
    private static final Pattern RECEIPT = Pattern.compile(
            "(?:вы|ви)\\s+(?:успешно\\s+)?(?:купили|приобрели)\\s+(.+?)\\s+за\\s*[$¤]?\\s*([0-9][0-9 ,._]*)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern SELLER_SUFFIX = Pattern.compile(
            "\\s+(?:у|в|от)\\s+([a-z0-9_]{2,32})$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern QUANTITY_SUFFIX = Pattern.compile(
            "\\s+[xх×]\\s*([0-9]+)$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private final List<Entry> entries = new ArrayList<>();
    private final List<Attempt> pending = new ArrayList<>();

    private java.util.function.Consumer<Entry> listener = entry -> {};

    /** Called once for every purchase the server has confirmed. */
    public void onPurchase(java.util.function.Consumer<Entry> listener) { this.listener = listener; }

    private record Attempt(Entry entry, String hoverName, String itemName, String catalogName) {
        boolean matches(String name, long price, int quantity, String seller) {
            return entry.price() == price && (quantity == 0 || entry.quantity() == quantity)
                    && (seller.isEmpty() || entry.seller().isEmpty() || seller.equalsIgnoreCase(entry.seller()))
                    && (name.equals(hoverName) || name.equals(itemName) || name.equals(catalogName)
                        || catalogName.equals("зелье ассасина") && name.equals("зелье моментального урона"));
        }
    }

    public record Entry(ItemStack icon, String name, int quantity, long price, String seller, long time) {
        public Entry { icon = icon.copy(); }
        @Override public ItemStack icon() { return icon.copy(); }
        public String displayName() { return name + (quantity > 1 ? " ×" + quantity : ""); }
        public String formattedPrice() { return money(price); }
        public String age(long now) {
            long seconds = Math.max(0, now - time) / 1000;
            if (seconds < 60) return seconds + " с назад";
            if (seconds < 3600) return seconds / 60 + " мин назад";
            return seconds / 3600 + " ч " + seconds / 60 % 60 + " мин назад";
        }
    }

    public void attempt(ItemStack item, String catalogName, long price, String seller, long now) {
        if (item.isEmpty() || price <= 0) return;
        expire(now);
        String name = plain(catalogName);
        // FunTime sometimes puts the underlying item name in the receipt.
        pending.add(new Attempt(new Entry(item, name, item.getCount(), price, seller == null ? "" : plain(seller), now),
                TextNormalizer.normalize(item.getHoverName().getString()),
                TextNormalizer.normalize(item.getItemName().getString()), TextNormalizer.normalize(name)));
        if (pending.size() > 32) pending.removeFirst();
    }

    public void onMessage(String message, long now) {
        expire(now);
        var match = RECEIPT.matcher(plain(message));
        if (!match.find()) {
            if (!pending.isEmpty() && AutoSellRules.purchaseFailed(message)) pending.removeFirst();
            return;
        }
        long price;
        try { price = Long.parseLong(match.group(2).replaceAll("[^0-9]", "")); }
        catch (NumberFormatException ignored) { return; }
        if (price <= 0) return;
        String name = match.group(1).trim();
        String seller = "";
        var sellerMatch = SELLER_SUFFIX.matcher(name);
        if (sellerMatch.find()) {
            seller = sellerMatch.group(1);
            name = name.substring(0, sellerMatch.start()).trim();
        }
        int quantity = 0;
        var quantityMatch = QUANTITY_SUFFIX.matcher(name);
        if (quantityMatch.find()) {
            try { quantity = Integer.parseInt(quantityMatch.group(1)); }
            catch (NumberFormatException ignored) { return; }
            if (quantity <= 0) return;
            name = name.substring(0, quantityMatch.start()).trim();
        }
        String normalizedName = TextNormalizer.normalize(name);
        if (normalizedName.isEmpty()) return;

        for (int i = 0; i < pending.size(); i++) {
            Attempt candidate = pending.get(i);
            if (candidate.matches(normalizedName, price, quantity, seller)) {
                Entry snapshot = pending.remove(i).entry();
                String actualSeller = seller.isEmpty() ? snapshot.seller() : seller;
                add(new Entry(snapshot.icon, snapshot.name(), snapshot.quantity(), price, sellerLabel(actualSeller), now));
                return;
            }
        }
        add(new Entry(ItemStack.EMPTY, name, Math.max(1, quantity), price, sellerLabel(seller), now));
    }

    private void add(Entry entry) {
        entries.addFirst(entry);
        if (entries.size() > 100) entries.removeLast();
        listener.accept(entry);
    }

    public List<Entry> entries() { return List.copyOf(entries); }
    public int size() { return entries.size(); }
    public void clear() { entries.clear(); }
    public void rejectAttempt(long time) { pending.removeIf(attempt -> attempt.entry().time() == time); }
    public void cancelPending() { pending.clear(); }
    public static String money(long value) { return "$" + String.format(Locale.ROOT, "%,d", value).replace(',', ' '); }
    private static String sellerLabel(String seller) { return seller.isEmpty() ? "Неизвестен" : seller; }
    private static String plain(String s) {
        return s.replaceAll("§.", "").replace('\u00a0', ' ').replace('\u202f', ' ').trim();
    }
    private void expire(long now) { pending.removeIf(attempt -> now - attempt.entry().time() > 15000L); }
}
