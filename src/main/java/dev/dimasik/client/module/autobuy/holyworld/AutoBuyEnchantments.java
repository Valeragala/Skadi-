package dev.dimasik.client.module.autobuy.holyworld;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AutoBuyEnchantments {
   public static final AutoBuyEnchantments.Enchantment[] SWORD = new AutoBuyEnchantments.Enchantment[]{
      new AutoBuyEnchantments.Enchantment("minecraft:sharpness", "Острота", 8, "sharpness"),
      new AutoBuyEnchantments.Enchantment("minecraft:mending", "Починка", 1, "mending"),
      new AutoBuyEnchantments.Enchantment("minecraft:looting", "Добыча", 5, "looting"),
      new AutoBuyEnchantments.Enchantment("minecraft:sweeping_edge", "Разящий клинок", 3, "sweeping edge"),
      new AutoBuyEnchantments.Enchantment("minecraft:smite", "Небесная кара", 7, "smite"),
      new AutoBuyEnchantments.Enchantment("minecraft:knockback", "Отдача", 1, "knockback"),
      new AutoBuyEnchantments.Enchantment("minecraft:bane_of_arthropods", "Бич членистоногих", 7, "bane of arthropods"),
      new AutoBuyEnchantments.Enchantment("minecraft:fire_aspect", "Заговор огня", 2, "fire aspect"),
      new AutoBuyEnchantments.Enchantment("minecraft:unbreaking", "Прочность", 5, "unbreaking"),
      new AutoBuyEnchantments.Enchantment("rich", "Богач", 6, "rich"),
      new AutoBuyEnchantments.Enchantment("destroyer", "Разрушитель", 2, "destroyer"),
      new AutoBuyEnchantments.Enchantment("critical", "Критический", 2, "critical")
   };
   private static final AutoBuyEnchantments.Enchantment FARMER = new AutoBuyEnchantments.Enchantment("farmer", "Фермер", 2, "farmer");
   private static final Pattern LINES = Pattern.compile("\\R");
   private static final Pattern FORMATTING = Pattern.compile("(?i)§[0-9A-FK-ORX]");
   private static final AutoBuyEnchantments.Lookup[] LOOKUPS = createLookups();

   private static AutoBuyEnchantments.Lookup[] createLookups() {
      AutoBuyEnchantments.Lookup[] lookups = new AutoBuyEnchantments.Lookup[SWORD.length + 1];

      for (int i = 0; i < lookups.length; i++) {
         AutoBuyEnchantments.Enchantment enchantment = i < SWORD.length ? SWORD[i] : FARMER;
         String label = TextNormalizer.normalize(enchantment.label());
         Pattern pattern = Pattern.compile("(?:^| )(?:" + Pattern.quote(label) + "|" + Pattern.quote(enchantment.alias()) + ")(?: ([0-9]+|[ivxlcdm]+))?(?:$| )");
         lookups[i] = new AutoBuyEnchantments.Lookup(enchantment, label, pattern);
      }

      return lookups;
   }

   private AutoBuyEnchantments() {
   }

   public static Map<String, Integer> fromText(String text) {
      Map<String, Integer> levels = new HashMap<>();
      if (text != null && !text.isEmpty()) {
         for (String line : LINES.split(text)) {
            if (line.indexOf(37) < 0) {
               String clean = line.indexOf(167) < 0 ? line : FORMATTING.matcher(line).replaceAll("");
               String normalized = TextNormalizer.normalize(clean);

               for (AutoBuyEnchantments.Lookup lookup : LOOKUPS) {
                  if (normalized.contains(lookup.label()) || normalized.contains(lookup.enchantment().alias())) {
                     readLine(levels, lookup, normalized);
                  }
               }
            }
         }

         return levels;
      } else {
         return levels;
      }
   }

   private static void readLine(Map<String, Integer> levels, AutoBuyEnchantments.Lookup lookup, String line) {
      Matcher matcher = lookup.pattern().matcher(line);
      if (matcher.find()) {
         String token = matcher.group(1);
         int level = token == null ? 1 : level(token);
         if (level > 0) {
            levels.merge(lookup.enchantment().id(), level, Math::max);
         }
      }
   }

   private static int level(String token) {
      if (token.charAt(0) >= '0' && token.charAt(0) <= '9') {
         try {
            return Integer.parseInt(token);
         } catch (NumberFormatException var5) {
            return 0;
         }
      } else {
         int result = 0;
         int previous = 0;

         for (int i = token.length() - 1; i >= 0; i--) {
            int current = switch (token.charAt(i)) {
               case 'c' -> 100;
               case 'd' -> 500;
               default -> 0;
               case 'i' -> 1;
               case 'l' -> 50;
               case 'm' -> 1000;
               case 'v' -> 5;
               case 'x' -> 10;
            };
            result += current < previous ? -current : current;
            previous = current;
         }

         return result;
      }
   }

   public static boolean matches(Map<String, Integer> required, Map<String, Integer> actual) {
      if (required != null && !required.isEmpty()) {
         for (Entry<String, Integer> enchantment : required.entrySet()) {
            if (enchantment.getValue() != null
               && enchantment.getValue() > 0
               && (actual == null || actual.getOrDefault(enchantment.getKey(), 0) < enchantment.getValue())) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   public record Enchantment(String id, String label, int maxLevel, String alias) {
   }

   private record Lookup(AutoBuyEnchantments.Enchantment enchantment, String label, Pattern pattern) {
   }
}

