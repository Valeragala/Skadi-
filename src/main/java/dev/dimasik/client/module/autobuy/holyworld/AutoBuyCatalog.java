package dev.dimasik.client.module.autobuy.holyworld;

import java.util.Comparator;
import java.util.Locale;

public final class AutoBuyCatalog {
   public static final String TRIAL_KEY_NAME = "Ключ испытаний";
   public static final String OMINOUS_TRIAL_KEY_NAME = "Зловещий ключ испытаний";
   private static final String[] GROUPS = new String[]{
      "Незеритовая броня",
      "Мечи",
      "Кирки и инструменты",
      "Трезубцы и элитры",
      "Талисманы и тотемы",
      "Сферы",
      "Ключи",
      "Зелья, книги и опыт",
      "Еда и восстановление",
      "Взрывчатка и ловушки",
      "Яйца призыва",
      "Рюкзаки",
      "Особые предметы",
      "Ресурсы"
   };
   public static final Comparator<ItemEntry> ORDER = Comparator.comparingInt((ItemEntry entry) -> group(entry))
      .thenComparingInt(AutoBuyCatalog::position)
      .thenComparingInt(AutoBuyCatalog::variant)
      .thenComparing(AutoBuyCatalog::name);

   private AutoBuyCatalog() {
   }

   public static String groupName(int group) {
      return GROUPS[group];
   }

   public static boolean isTrialKeyName(String name) {
      return TRIAL_KEY_NAME.equals(name) || OMINOUS_TRIAL_KEY_NAME.equals(name);
   }

   public static boolean matchesTrialKeyName(String catalogName, String lotName) {
      String normalized = TextNormalizer.normalize(lotName);
      return switch (catalogName) {
         case TRIAL_KEY_NAME -> normalized.equals("ключ испытаний") || normalized.equals("ключ к испытаниям")
            || normalized.equals("trial key");
         case OMINOUS_TRIAL_KEY_NAME -> normalized.equals("зловещий ключ испытаний") || normalized.equals("зловещий ключ")
            || normalized.equals("зловещий ключ к испытаниям") || normalized.equals("ominous trial key");
         default -> false;
      };
   }

   public static int group(ItemEntry entry) {
      return group(id(entry), name(entry));
   }

   /** Same grouping as {@link #group(ItemEntry)}, usable for entries without a database record. */
   public static int group(String rawId, String rawName) {
      String id = rawId == null ? "" : rawId.toLowerCase(Locale.ROOT);
      String name = rawName == null ? "" : rawName.toLowerCase(Locale.ROOT);
      if (id.startsWith("minecraft:netherite_") && armorPosition(id) >= 0) {
         return 0;
      } else if (id.endsWith("_sword")) {
         return 1;
      } else if (id.endsWith("_pickaxe") || id.endsWith("_axe") || id.endsWith("_shovel") || id.endsWith("_hoe")) {
         return 2;
      } else if (id.equals("minecraft:trident") || id.equals("minecraft:elytra")) {
         return 3;
      } else if (id.equals("minecraft:totem_of_undying") || name.contains("талисман")) {
         return 4;
      } else if (name.contains("сфер") || name.contains("sphere")) {
         return 5;
      } else if (id.equals("minecraft:trial_key") || id.equals("minecraft:ominous_trial_key") || name.contains("ключ")) {
         return 6;
      } else if (id.contains("potion") || id.equals("minecraft:experience_bottle") || id.equals("minecraft:enchanted_book")) {
         return 7;
      } else if (id.contains("golden_apple") || id.endsWith("_dye")) {
         return 8;
      } else if (id.equals("minecraft:tnt")
         || id.equals("minecraft:dispenser")
         || name.contains("трапк")
         || name.contains("взрыв")
         || name.contains("волна")
         || name.contains("стиллер")
         || name.equals("стан")) {
         return 9;
      } else if (id.endsWith("_spawn_egg") || name.contains("яйцо")) {
         return 10;
      } else if (id.endsWith("shulker_box") || name.contains("рюкзак")) {
         return 11;
      } else {
         return !id.equals("minecraft:compass") && !id.equals("minecraft:spawner") && !name.contains("приват") && !id.equals("minecraft:snowball") ? 13 : 12;
      }
   }

   private static int position(ItemEntry entry) {
      String id = id(entry);
      String name = name(entry);

      return switch (group(entry)) {
         case 0 -> armorPosition(id);
         default -> 0;
         case 2 -> id.equals("minecraft:netherite_pickaxe") ? 0 : (id.equals("minecraft:golden_pickaxe") ? 1 : 2);
         case 3 -> id.equals("minecraft:trident") ? 0 : 1;
         case 4 -> name.contains("талисман") ? 0 : 1;
         case 5 -> name.contains("скорост")
            ? 0
            : (
               name.contains("флеш")
                  ? 1
                  : (
                     !name.contains("armortality") && !name.contains("арморталити")
                        ? (
                           !name.contains("immortality") && !name.contains("имморталити")
                              ? (name.contains("мифическ") ? (name.contains("броня") ? 4 : 5) : 6)
                              : 3
                        )
                        : 2
                  )
            );
         case 6 -> switch (id) {
            case "minecraft:trial_key" -> 1;
            case "minecraft:ominous_trial_key" -> 2;
            default -> 0;
         };
         case 7 -> id.contains("potion") ? 0 : (name.contains("100") ? 2 : 1);
         case 8 -> id.equals("minecraft:golden_apple") ? 0 : (id.equals("minecraft:enchanted_golden_apple") ? 1 : 2);
         case 9 -> id.equals("minecraft:tnt") ? 0 : (name.contains("трапк") ? 1 : 2);
         case 10 -> id.equals("minecraft:slime_spawn_egg")
            ? 0
            : (
               id.equals("minecraft:blaze_spawn_egg")
                  ? 1
                  : (
                     id.equals("minecraft:magma_cube_spawn_egg")
                        ? 2
                        : (
                           id.equals("minecraft:evoker_spawn_egg")
                              ? 3
                              : (
                                 id.equals("minecraft:piglin_brute_spawn_egg")
                                    ? 4
                                    : (id.equals("minecraft:witch_spawn_egg") ? 5 : (id.equals("minecraft:creeper_spawn_egg") ? 6 : 7))
                              )
                        )
                  )
            );
         case 11 -> name.contains("(i ") ? 0 : (name.contains("(ii ") ? 1 : (name.contains("(iii ") ? 2 : (name.contains("(iv ") ? 3 : 4)));
      };
   }

   private static int armorPosition(String id) {
      if (id.endsWith("_helmet")) {
         return 0;
      } else if (id.endsWith("_chestplate")) {
         return 1;
      } else if (id.endsWith("_leggings")) {
         return 2;
      } else {
         return id.endsWith("_boots") ? 3 : -1;
      }
   }

   private static int variant(ItemEntry entry) {
      String name = name(entry);
      if (name.contains("eternity")) {
         return 0;
      } else if (name.contains("infinity")) {
         return 1;
      } else {
         return name.contains("stinger") ? 2 : 3;
      }
   }

   private static String id(ItemEntry entry) {
      return entry.itemId == null ? "" : entry.itemId.toLowerCase(Locale.ROOT);
   }

   private static String name(ItemEntry entry) {
      return entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
   }
}

