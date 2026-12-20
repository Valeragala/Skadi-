package dev.dimasik.client.module.autobuy;

import java.math.BigInteger;
import java.util.Locale;
import java.util.regex.Pattern;

public final class AutoSellRules {
    private static final Pattern COOLDOWN_TIME = Pattern.compile(
            "(?:подождите|подожди|зачекайте|доступна\\s+(?:(?:только|лишь)\\s+)?через)\\s+(\\d+)\\s*(?:сек|с\\b)");
    private static final Pattern SPOOKY_COMMAND_WAIT = Pattern.compile(
            "слишком много людей пишут эту команду[!.]?\\s*попробуйте через\\s+(\\d{1,9})\\s*сек");
    private static final Pattern WITHDRAWAL_WAIT_TIME = Pattern.compile("(\\d{1,5})\\s*(?:сек|с(?:\\s|[.!]|$))");
    private static final Pattern WITHDRAWN_LOT = Pattern.compile(
            "^(?:[▶»]\\s*)?(.+?)\\s+[xх×]\\s*([0-9]{1,5})\\s+(?:был[аоы]?\\s+)?снят[аоы]?\\s+с\\s+(?:продажи|аукциона)");
    private static final Pattern AUTO_QUOTED_PRICE = Pattern.compile(
            "полная цена:\\s*([0-9][0-9\\s\\p{Zs},.]*)");
    private AutoSellRules() {}

    public static String clean(String text) {
        return text.replaceAll("§.", "").toLowerCase(Locale.ROOT).replace('ё', 'е').replace('\u00a0', ' ').trim();
    }

    public static long salePrice(long purchasePrice, int markup) {
        if (purchasePrice <= 0) throw new IllegalArgumentException("Missing purchase price");
        return BigInteger.valueOf(purchasePrice).multiply(BigInteger.valueOf(100L + Math.clamp(markup, 0, 1000)))
                .add(BigInteger.valueOf(99)).divide(BigInteger.valueOf(100))
                .min(BigInteger.valueOf(Long.MAX_VALUE)).longValueExact();
    }

    public static boolean purchaseConfirmed(String text) {
        String s = clean(text);
        return s.contains("вы успешно купили") || s.contains("вы купили")
                || s.contains("вы приобрели") || s.contains("вы успешно приобрели")
                || s.contains("успешная покупка") || s.contains("покупка совершена");
    }

    public static boolean purchaseConfirmationScreen(String title) {
        String s = clean(title);
        return s.contains("подтверждение покупки") || s.contains("подозрительная цена");
    }

    public static boolean saleConfirmed(String text) {
        String s = clean(text);
        return s.contains("купил у вас") || s.contains("у вас купили") || s.contains("ваш предмет купили")
                || s.contains("ваш товар купили") || s.contains("ваш предмет был куплен")
                || s.contains("ваш товар был куплен");
    }

    private static final Pattern SALE_LINE = Pattern.compile(
            "(\\S+)\\s+купил\\s+у\\s+вас\\s+(.+?)\\s+[xх×]\\s*(\\d+)\\s+за\\s*([0-9][0-9\\s\\p{Zs},._]*[0-9])\\s*([^\\s\\d.,!;:]*)",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    /** A sale line such as "▶️ ImNotYouCry купил у вас Легендарная сфера x1 за 1 527 272¤". */
    public record Sale(String buyer, String item, int count, String price, String currency) {}

    /** Parses what the server says when someone buys our lot; null when the line has another shape. */
    public static Sale parseSale(String text) {
        String s = text.replaceAll("§.", "").replace(' ', ' ').strip();
        java.util.regex.Matcher m = SALE_LINE.matcher(s);
        if (!m.find()) return null;
        int count;
        try {
            count = Integer.parseInt(m.group(3));
        } catch (NumberFormatException e) {
            return null;
        }
        String item = m.group(2).strip();
        String price = m.group(4).replaceAll("[\\s\\p{Zs}]+", " ").strip();
        if (item.isEmpty() || count <= 0) return null;
        return new Sale(m.group(1), item, count, price, m.group(5));
    }

    public static boolean listingConfirmed(String text) {
        String s = clean(text);
        if (s.contains("не выставлен") || s.contains("не виставлен") || s.contains("не виставлено")) return false;
        return s.contains("успешно выставили") || s.contains("предмет") && (s.contains("выставлен на продажу") || s.contains("виставлен на продажу")
                || s.contains("виставлено на продаж") || s.contains("выставили на продажу"));
    }

    /**
     * Extracts {@code {displayName, count, totalCost}} from a purchase confirmation such as
     * "Вы купили Осколочное яйцо x12 у polik1488 за 249 996⛃". Returns null when unparseable.
     */
    public record Purchase(String name, int count, long cost) {}

    public static Purchase parsePurchase(String text) {
        String s = clean(text);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                "(?:вы|ви)\\s+(?:успешно\\s+)?(?:купили|приобрели)\\s+(.+?)\\s+[xх×]\\s*(\\d+)\\s+" +
                "(?:у|в|от)\\s+\\S+\\s+за\\s+([\\d\\s]+)").matcher(s);
        if (!m.find()) return null;
        String name = m.group(1).replaceAll("^[\\s\\-–—]+|[\\s\\-–—]+$", "").trim();
        int count;
        long cost;
        try {
            count = Integer.parseInt(m.group(2));
            cost = Long.parseLong(m.group(3).replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return null;
        }
        if (name.isEmpty() || count <= 0 || cost <= 0) return null;
        return new Purchase(name, count, cost);
    }

    /** Compares an inventory hover name with the name parsed from the purchase message. */
    public static boolean sameDisplayName(String a, String b) {
        String left = clean(a).replaceAll("^[\\s\\-–—]+|[\\s\\-–—]+$", "").trim();
        String right = clean(b).replaceAll("^[\\s\\-–—]+|[\\s\\-–—]+$", "").trim();
        return !left.isEmpty() && (left.equals(right) || left.contains(right) || right.contains(left));
    }

    /**
     * Returns the cooldown in milliseconds when the server says the command is on cooldown
     * ("Пожалуйста, подождите 2 секунды для использования этой команды"), otherwise -1.
     */
    public static long commandCooldownMillis(String text) {
        String s = clean(text);
        boolean waitMessage = (s.contains("подождите") || s.contains("зачекайте") || s.contains("подожди"))
                && (s.contains("для использования этой команды") || s.contains("для использования команды")
                    || s.contains("для використання цієї команди") || s.contains("для використання команди"));
        boolean availabilityMessage = s.contains("команда будет доступна");
        if (!waitMessage && !availabilityMessage) return -1L;
        var m = COOLDOWN_TIME.matcher(s);
        long seconds = 2L;
        if (m.find()) {
            try {
                seconds = Math.max(1L, Long.parseLong(m.group(1)));
            } catch (NumberFormatException ignored) { }
        }
        return Math.min(seconds, 86_400L) * 1000L;
    }

    static long spookyCommandCooldownMillis(String cleanedMessage) {
        var match = SPOOKY_COMMAND_WAIT.matcher(cleanedMessage);
        return match.find() ? Long.parseLong(match.group(1)) * 1000L : -1L;
    }

    static long withdrawalCooldownMillis(String text) {
        String message = clean(text);
        boolean asksToWait = message.contains("подожд") || message.contains("зачека") || message.contains("через");
        boolean withdrawal = message.contains("снять") || message.contains("снимать") || message.contains("забрать");
        var time = WITHDRAWAL_WAIT_TIME.matcher(message);
        if (asksToWait && time.find()) return Math.max(1L, Long.parseLong(time.group(1))) * 1000L;
        if (withdrawal && (asksToWait || message.contains("слишком часто") || message.contains("слишком быстро"))) return 3000L;
        return -1L;
    }

    record WithdrawalNotice(String name, int count) {}

    static WithdrawalNotice withdrawnLot(String text) {
        var match = WITHDRAWN_LOT.matcher(clean(text));
        return match.find() ? new WithdrawalNotice(match.group(1).strip(), Integer.parseInt(match.group(2))) : null;
    }

    static String listingName(String name) {
        return clean(name).replaceAll("^[\\s\\[\\-–—]+|[\\s\\]\\-–—]+$", "").strip();
    }

    static boolean bulkWithdrawalButton(String label) {
        String name = clean(label).replaceAll("^[^\\p{L}]+|[^\\p{L}]+$", "");
        return name.matches("(?:забрать|снять) все(?: (?:товары|предметы|лоты))?(?: с (?:продажи|аукциона))?");
    }

    /** Server asks to confirm the automatic auction price (`/ah sell auto confirm`). */
    public static boolean autoPriceConfirmation(String text) {
        String s = clean(text);
        return s.contains("введите /ah sell auto confirm") || s.contains("введите ah sell auto confirm")
                || s.contains("/ah sell auto confirm");
    }

    /** Total price quoted by `/ah sell auto` ("Полная цена: 840 000¤"), or -1 when the text has none. */
    static long autoQuotedPrice(String text) {
        var match = AUTO_QUOTED_PRICE.matcher(clean(text));
        if (!match.find()) return -1L;
        String digits = match.group(1).replaceAll("[.,]\\d{1,2}(?!\\d)", "").replaceAll("\\D", "");
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /** HolyWorld's answer when `/ah sell auto` knows no price for the held item. */
    static boolean noAutoPriceFilter(String text) {
        return clean(text).contains("не было найдено ни одного фильтра");
    }

    public static boolean storageFull(String text) {
        String s = clean(text);
        return s.contains("не можете больше выставлять") || s.contains("не удалось выставить") && (s.contains("хранилищ") || s.contains("слотов"))
                || s.contains("достигнут лимит") && (s.contains("лот") || s.contains("предмет"))
                || s.contains("хранилище заполнено");
    }

    public static boolean purchaseFailed(String text) {
        String s = clean(text);
        return lotUnavailable(s) || s.contains("недостаточно") || s.contains("не хватает") || s.contains("инвентарь заполнен");
    }

    static boolean lotUnavailable(String normalizedMessage) {
        return normalizedMessage.contains("уже куплен") || normalizedMessage.contains("товар уже купили")
                || normalizedMessage.contains("предмет уже купили") || normalizedMessage.contains("уже продан")
                || normalizedMessage.contains("товар не актуален")
                || (normalizedMessage.contains("невозможно забрать предмет") && normalizedMessage.contains("уже купили"));
    }

    /** Pauses listing attempts after a server rejection or an uncertain sale result. */
    public static final class Capacity {
        private static final long BLOCK_RETRY_MS = 15000L;
        private long blockedUntil;
        private boolean serverFull;
        public boolean canList() {
            return System.currentTimeMillis() >= blockedUntil;
        }

        public void listed() { reset(); }

        public void full() {
            serverFull = true;
            block();
        }
        void block() {
            blockedUntil = System.currentTimeMillis() + BLOCK_RETRY_MS;
        }
        boolean isServerFull() { return serverFull; }
        public void sold() { reset(); }
        public void reset() {
            blockedUntil = 0L;
            serverFull = false;
        }
    }
}
