package dev.dimasik.client.module.autobuy.holyworld;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ItemSearchQueries {
   private ItemSearchQueries() {
   }

   public static List<String> forEntry(ItemEntry entry) {
      LinkedHashSet<String> queries = new LinkedHashSet<>();
      String name = TextNormalizer.normalize(entry.displayName);
      if (name.contains("черепаш")) {
         return List.of("зелье черепашьей мощи");
      } else {
         if (name.startsWith("рюкзак")) {
            Matcher level = Pattern.compile("рюкзак (\\d+|[ivx]+) уровень").matcher(name);
            if (level.find()) {
               String value = level.group(1);
               int roman = List.of("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x").indexOf(value);
               return List.of("рюкзак " + (roman >= 0 ? Integer.toString(roman + 1) : value) + " уровень");
            }
         }

         if (name.contains("сфера флеша") || name.contains("сфера флэша")) {
            queries.addAll(List.of("сфера флеша", "флеша", "флэша"));
         } else if (name.contains("осколок сферы")) {
            queries.addAll(List.of("осколок сферы", "осколок"));
         } else if ("minecraft:enchanted_golden_apple".equals(entry.itemId)) {
            queries.addAll(List.of("зачарованное золотое яблоко", "зачарованное яблоко", "enchanted golden apple"));
         } else if (entry.itemId != null && entry.itemId.endsWith("_spawn_egg") && name.startsWith("яйцо призыва ")) {
            queries.add(name.substring("яйцо призыва ".length()));
            queries.add(name);
            queries.add(entry.itemId.substring("minecraft:".length(), entry.itemId.length() - "_spawn_egg".length()).replace('_', ' '));
            if (entry.itemId.equals("minecraft:slime_spawn_egg")) {
               queries.add("слизень");
            }

            if (entry.itemId.equals("minecraft:blaze_spawn_egg")) {
               queries.add("ифрита");
            }

            if (entry.itemId.equals("minecraft:piglin_brute_spawn_egg")) {
               queries.add("жестокого пиглина");
            }
         }

         String configured = entry.query();
         if (configured != null && !configured.isBlank()) {
            queries.add(configured);
         }

         return queries.stream()
            .map(query -> query.replaceAll("[«»\"']", "").replaceAll("[\\r\\n]+", " ").trim())
            .filter(query -> !query.isEmpty())
            .distinct()
            .toList();
      }
   }
}

