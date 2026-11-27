package dev.dimasik.client.module.autobuy.autoparser;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Search aliases from VoidCore and price rules shared with the parser checks. */
public final class AutoParserRules {
    private static final Pattern PAGE_PATTERN = Pattern.compile("\\[\\s*(\\d+)\\s*/\\s*(\\d+)\\s*]");
    private static final Map<String, String> QUERIES = new LinkedHashMap<>();

    static {
        for (AutoParserItems.ParserItemEntry entry : AutoParserItems.getItems()) {
            for (String name : entry.getAutoBuyNames()) QUERIES.put(normalize(name), entry.getSearchQuery());
        }
    }

    private AutoParserRules() {}

    public static String normalize(String text) {
        return text.replaceAll("§.", "").replaceAll("\\[[★⚒❄⚡🍹]+]\\s*", "")
                .toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("\\s+", " ").trim();
    }

    public static String searchQuery(String name) {
        String normalized = normalize(name);
        return QUERIES.getOrDefault(normalized, normalized);
    }

    public static int[] pageNumbers(String title) {
        Matcher matcher = PAGE_PATTERN.matcher(title.replaceAll("§.", ""));
        if (!matcher.find()) return null;
        try {
            int current = Integer.parseInt(matcher.group(1));
            int total = Integer.parseInt(matcher.group(2));
            return current > 0 && total >= current ? new int[] {current, total} : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static boolean noResults(String title) {
        String text = normalize(title);
        return text.contains("не найден") || text.contains("не найдены") || text.contains("ничего")
                || text.contains("пусто") || text.contains("нет результатов") || text.contains("not found");
    }

    public static long unitPrice(long totalPrice, int count) {
        if (totalPrice <= 0 || count <= 0) return 0;
        return totalPrice / count + (totalPrice % count == 0 ? 0 : 1);
    }

    public static long discountedPrice(long price, int percent) {
        int remaining = 100 - Math.clamp(percent, 0, 100);
        return Math.max(1L, price / 100 * remaining + price % 100 * remaining / 100);
    }
}
