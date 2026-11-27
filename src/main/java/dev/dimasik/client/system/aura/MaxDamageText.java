package dev.dimasik.client.system.aura;

import java.util.Locale;
import java.util.regex.Pattern;

/** Server display names may contain legacy formatting and non-breaking spaces. */
public final class MaxDamageText {
    private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9a-fk-orx]");
    private static final Pattern SPACE = Pattern.compile("[\\s\\p{Z}]+");
    private static final String NUMBER = "([+-]?\\d+(?:[.,]\\d+)?)\\s*(%)?";
    private static final String DAMAGE = "(?:урон(?:а|у)?|шкод(?:а|и|у)|damage)";
    private static final Pattern AFTER = Pattern.compile(DAMAGE + "\\s*[:=]?\\s*" + NUMBER);
    private static final Pattern BEFORE = Pattern.compile(NUMBER + "\\s*(?:к\\s+|до\\s+|attack\\s+)?" + DAMAGE);

    private MaxDamageText() {}

    public static String clean(String text) {
        return text == null ? "" : SPACE.matcher(FORMATTING.matcher(text).replaceAll("")).replaceAll(" ").trim();
    }

    public static String normalize(String text) {
        return clean(text).toLowerCase(Locale.ROOT);
    }

    public static String filter(String text) {
        String result = clean(text);
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            result = clean(result.substring(1, result.length() - 1));
        }
        return result;
    }

    public static int nameRank(String name, String filter) {
        String needle = normalize(filter);
        String haystack = normalize(name);
        if (needle.isEmpty()) return 0;
        return haystack.equals(needle) ? 3 : haystack.contains(needle) ? 2 : 0;
    }

    /** Lore is only an estimate; explicit name selection also accepts hidden bonuses. */
    public static double damageBonus(String text, double baseDamage) {
        String normalized = normalize(text);
        // Defensive bonuses must never be mistaken for outgoing damage.
        if (normalized.contains("сниж") || normalized.contains("уменьш")
                || normalized.contains("зменш") || normalized.contains("reduc")
                || normalized.contains("сопротив") || normalized.contains("resist")) return 0;
        double best = 0;
        for (Pattern pattern : new Pattern[]{AFTER, BEFORE}) {
            var matcher = pattern.matcher(normalized);
            while (matcher.find()) {
                double value = Double.parseDouble(matcher.group(1).replace(',', '.'));
                if (matcher.group(2) != null) value = baseDamage * value / 100.0;
                if (Double.isFinite(value)) best = Math.max(best, value);
            }
        }
        return best;
    }
}
