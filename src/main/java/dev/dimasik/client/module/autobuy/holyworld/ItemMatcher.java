package dev.dimasik.client.module.autobuy.holyworld;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ItemMatcher {
   private ItemMatcher() {
   }

   public static boolean matches(ItemEntry entry, Lot lot) {
      if (entry == null || lot == null) {
         return false;
      } else if ("minecraft:player_head".equals(lot.itemId)
         && TextNormalizer.keywordIn(lot.name, "обычная сфера")
         && !TextNormalizer.keywordIn(entry.displayName, "обычная сфера")) {
         return false;
      } else if (entry.isDamageableEquipment() && entry.minDurabilityPercent > 0 && lot.durability < entry.minDurabilityPercent) {
         return false;
      } else if (!AutoBuyEnchantments.matches(entry.requiredEnchantments, lot.enchantments)) {
         return false;
      } else if ("minecraft:name_tag".equals(entry.itemId) && "Титулы".equals(entry.displayName)) {
         return entry.itemId.equals(lot.itemId)
            && (
               TextNormalizer.keywordIn(lot.lore, "можно активировать чтобы получить этот титул")
                  || TextNormalizer.keywordIn(lot.lore, "можно активировать")
                     && TextNormalizer.keywordIn(lot.lore, "титул")
                     && Pattern.compile("(?i)(?<![\\p{L}\\p{N}_])/title(?![\\p{L}\\p{N}_])").matcher(lot.lore).find()
            );
      } else if ("minecraft:shears".equals(entry.itemId) && "Ножницы".equals(entry.displayName)) {
         return entry.itemId.equals(lot.itemId)
            && TextNormalizer.keywordIn(lot.name, "ножницы")
            && TextNormalizer.keywordIn(lot.lore, "на цветочной поляне")
            && TextNormalizer.keywordIn(lot.lore, "для нахождения драгоценных вещей");
      } else if (entry.configurableEnchantments) {
         return entry.itemId != null && entry.itemId.equals(lot.itemId);
      } else if ("minecraft:enchanted_book".equals(entry.itemId) && entry.requiredEnchantments != null && entry.requiredEnchantments.containsKey("farmer")) {
         return entry.itemId.equals(lot.itemId);
      } else if ("minecraft:dragon_egg".equals(entry.itemId)) {
         return entry.itemId.equals(lot.itemId);
      } else if (entry.itemId != null
         && entry.itemId.endsWith("_spawn_egg")
         && !entry.requireCustom
         && entry.displayName != null
         && entry.displayName.startsWith("Яйцо призыва")) {
         return entry.itemId.equals(lot.itemId);
      } else if (isSharpness7SwordEntry(entry)) {
         return matchesSharpness7Sword(lot);
      } else if (isMythicDamage3Entry(entry)) {
         return matchesMythicDamage3(lot);
      } else if (isMythicArmor3Entry(entry)) {
         return matchesMythicArmor3(lot);
      } else if (isSphereShardEntry(entry)) {
         return matchesSphereShard(lot);
      } else if (isFlashSphereEntry(entry)) {
         return matchesFlashSphere(lot);
      } else if (isSpeed3SphereEntry(entry)) {
         return matchesSpeed3Sphere(lot);
      } else if (AutoBuyCatalog.isTrialKeyName(entry.displayName)) {
         return entry.itemId.equals(lot.itemId) && AutoBuyCatalog.matchesTrialKeyName(entry.displayName, lot.name);
      } else if (isEndEggEntry(entry)) {
         return matchesEndEgg(lot);
      } else if (isEnchantedGoldenAppleEntry(entry)) {
         return matchesEnchantedGoldenApple(lot);
      } else if (isSnowballEntry(entry)) {
         return matchesSnowball(lot);
      } else if (isTurtleMasterEntry(entry)) {
         return matchesTurtleMaster(lot);
      } else if (isTntAEntry(entry)) {
         return matchesTntA(lot);
      } else if (isTntBEntry(entry)) {
         return matchesTntB(lot);
      } else if (isRegularTntEntry(entry)) {
         return matchesRegularTnt(lot);
      } else {
         if (entry.matchAnySword) {
            if (lot.itemId == null || !lot.itemId.endsWith("_sword")) {
               return false;
            }
         } else if (entry.itemId == null || !entry.itemId.equals(lot.itemId)) {
            return false;
         }

         if (entry.isDamageableEquipment() && entry.minDurabilityPercent > 0 && lot.durability < entry.minDurabilityPercent) {
            return false;
         } else if (entry.potionEffect != null && !entry.potionEffect.isBlank() && !lot.potionEffects.contains(entry.potionEffect)) {
            return false;
         } else {
            List<Marker> markers = entry.resolveMarkers();
            boolean hasMarkers = markers != null && !markers.isEmpty();
            boolean anyMarkerMatches = false;
            if (hasMarkers) {
               for (Marker m : markers) {
                  if (markerMatches(m, lot)) {
                     anyMarkerMatches = true;
                     break;
                  }
               }
            }

            boolean loreKeywordMatches = true;
            if (entry.loreKeyword != null && !entry.loreKeyword.isBlank()) {
               boolean inLore = TextNormalizer.keywordIn(lot.lore, entry.loreKeyword);
               boolean inName = TextNormalizer.keywordIn(lot.name, entry.loreKeyword);
               loreKeywordMatches = inLore || inName;
            }

            if (entry.requireCustom) {
               if (!anyMarkerMatches && (!loreKeywordMatches || entry.loreKeyword == null || entry.loreKeyword.isBlank())) {
                  return false;
               }
            } else if (hasMarkers && !anyMarkerMatches && (!loreKeywordMatches || entry.loreKeyword == null || entry.loreKeyword.isBlank())) {
               return false;
            }

            if (!loreKeywordMatches) {
               return false;
            } else {
               boolean hasName = entry.displayName != null && !entry.displayName.isBlank();
               if (hasName) {
                  String cleanExpected = entry.displayName.replaceAll("\\s*\\([^)]*\\)", "").replaceAll("\\s*\\[[^]]*\\]", "").trim();
                  if (!entry.matchAnySword && !TextNormalizer.nameMatches(cleanExpected, lot.name)) {
                     return false;
                  }
               }

               return true;
            }
         }
      }
   }

   private static boolean isSharpness7SwordEntry(ItemEntry entry) {
      if (entry != null && entry.itemId != null && entry.itemId.endsWith("_sword")) {
         String lk = entry.loreKeyword == null ? "" : entry.loreKeyword.toLowerCase(Locale.ROOT);
         if (!lk.contains("острота 7") && !lk.contains("острота vii") && !lk.contains("sharpness 7") && !lk.contains("sharpness vii")) {
            String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
            return dn.contains("острота 7") || dn.contains("острота vii") || dn.contains("sharpness 7") || dn.contains("sharpness vii");
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private static boolean matchesSharpness7Sword(Lot lot) {
      if (lot == null || lot.itemId == null || !lot.itemId.endsWith("_sword")) {
         return false;
      } else if (lot.sharpness >= 7) {
         return true;
      } else {
         String text = (lot.name == null ? "" : lot.name) + " " + (lot.lore == null ? "" : lot.lore);
         String norm = TextNormalizer.normalize(text);
         if (!norm.contains("острота 7") && !norm.contains("острота vii") && !norm.contains("sharpness 7") && !norm.contains("sharpness vii")) {
            String lower = text.toLowerCase(Locale.ROOT);
            return lower.contains("острота 7")
               || lower.contains("острота vii")
               || lower.contains("sharpness 7")
               || lower.contains("sharpness vii")
               || lower.contains("острота Ⅶ")
               || lower.contains("sharpness Ⅶ")
               || lower.contains("острота ⅶ")
               || lower.contains("sharpness ⅶ");
         } else {
            return true;
         }
      }
   }

   private static boolean isMythicDamage3Entry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         String sq = entry.searchQuery == null ? "" : entry.searchQuery.toLowerCase(Locale.ROOT);
         if (!sq.contains("урон 3") && !sq.contains("урон iii")) {
            if (!dn.contains("мифическая") || !dn.contains("урон 3") && !dn.contains("урон iii")) {
               if (entry.markers != null) {
                  for (Marker m : entry.markers) {
                     if (m != null && m.value != null && (m.value.contains("мифическая_сфера3") || m.value.contains("mythical3"))) {
                        return true;
                     }
                  }
               }

               return false;
            } else {
               return true;
            }
         } else {
            return true;
         }
      }
   }

   private static boolean matchesMythicDamage3(Lot lot) {
      return lot != null && lot.itemId != null && lot.itemId.equals("minecraft:player_head")
         ? hasSphereStat(lot.lore, "урон|damage", 3) && hasSphereStat(lot.lore, "броня|armor", 2)
         : false;
   }

   private static boolean isMythicArmor3Entry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         String sq = entry.searchQuery == null ? "" : entry.searchQuery.toLowerCase(Locale.ROOT);
         if (!sq.contains("броня 3") && !sq.contains("броня iii")) {
            if (!dn.contains("мифическая") || !dn.contains("броня 3") && !dn.contains("броня iii")) {
               if (entry.markers != null) {
                  for (Marker m : entry.markers) {
                     if (m != null && m.value != null && (m.value.contains("мифическая_сфера2") || m.value.contains("mythical2"))) {
                        return true;
                     }
                  }
               }

               return false;
            } else {
               return true;
            }
         } else {
            return true;
         }
      }
   }

   private static boolean matchesMythicArmor3(Lot lot) {
      return lot != null && lot.itemId != null && lot.itemId.equals("minecraft:player_head")
         ? hasSphereStat(lot.lore, "броня|armor", 3) && hasSphereStat(lot.lore, "урон|damage", 2)
         : false;
   }

   private static boolean isSphereShardEntry(ItemEntry entry) {
      return TextNormalizer.keywordIn(entry.displayName, "осколок сферы");
   }

   private static boolean matchesSphereShard(Lot lot) {
      if ("minecraft:player_head".equals(lot.itemId) && TextNormalizer.keywordIn(lot.name, "осколок сферы")) {
         String lore = TextNormalizer.normalize(lot.lore);
         return TextNormalizer.keywordIn(lore, "обменивайте осколки на сферы")
            && TextNormalizer.keywordIn(lore, "spheres")
            && lore.contains("переплавк")
            && lore.contains("сферы")
            && lore.contains("печк");
      } else {
         return false;
      }
   }

   private static boolean isFlashSphereEntry(ItemEntry entry) {
      String name = TextNormalizer.normalize(entry.displayName);
      return name.contains("сфера флеша") || name.contains("сфера флэша");
   }

   private static boolean matchesFlashSphere(Lot lot) {
      if (!"minecraft:player_head".equals(lot.itemId)) {
         return false;
      } else {
         return !TextNormalizer.keywordIn(lot.name, "сфера флеша") && !TextNormalizer.keywordIn(lot.name, "сфера флэша")
            ? false
            : hasSphereStat(lot.lore, "скорость|speed", 3) && hasSphereStat(lot.lore, "броня|armor", 1);
      }
   }

   private static boolean isSpeed3SphereEntry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         String lk = entry.loreKeyword == null ? "" : entry.loreKeyword.toLowerCase(Locale.ROOT);
         String sq = entry.searchQuery == null ? "" : entry.searchQuery.toLowerCase(Locale.ROOT);
         if (!dn.contains("скорость 3")
            && !dn.contains("скорость iii")
            && !lk.contains("скорость iii")
            && !lk.contains("скорость 3")
            && !sq.contains("скорость 3")) {
            if (entry.markers != null) {
               for (Marker m : entry.markers) {
                  if (m != null && m.value != null && (m.value.contains("легендарная_сфера_скорость") || m.value.contains("speed3"))) {
                     return true;
                  }
               }
            }

            return false;
         } else {
            return true;
         }
      }
   }

   private static boolean matchesSpeed3Sphere(Lot lot) {
      if (lot != null && lot.itemId != null && lot.itemId.equals("minecraft:player_head")) {
         String text = TextNormalizer.normalize(lot.lore);
         return !text.contains("урон") && !text.contains("броня") && !text.contains("damage") && !text.contains("armor")
            ? hasSphereStat(lot.lore, "скорость|speed", 3)
            : false;
      } else {
         return false;
      }
   }

   private static boolean hasSphereStat(String lore, String names, int level) {
      Matcher matcher = Pattern.compile("(?:^|\\s)(?:" + names + ")\\s+([a-z0-9]+)(?=\\s|$)").matcher(TextNormalizer.normalize(lore));

      String roman = switch (level) {
         case 1 -> "i";
         case 2 -> "ii";
         case 3 -> "iii";
         default -> "";
      };

      boolean found;
      for (found = false; matcher.find(); found = true) {
         String actual = matcher.group(1);
         if (!actual.equals(Integer.toString(level)) && !actual.equals(roman)) {
            return false;
         }
      }

      return found;
   }

   private static boolean isEndEggEntry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else if ("minecraft:enderman_spawn_egg".equals(entry.itemId)) {
         return true;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         return dn.contains("осколочное") && (dn.contains("энд") || dn.contains("дракон"));
      }
   }

   private static boolean matchesEndEgg(Lot lot) {
      if (lot == null) {
         return false;
      } else if (!"minecraft:enderman_spawn_egg".equals(lot.itemId)) {
         return false;
      } else {
         String name = (lot.name == null ? "" : lot.name).toLowerCase(Locale.ROOT);
         return name.contains("осколочное");
      }
   }

   private static boolean isEnchantedGoldenAppleEntry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else if ("minecraft:enchanted_golden_apple".equals(entry.itemId)) {
         return true;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         return dn.contains("зачарованное") && (dn.contains("яблок") || dn.contains("золот"));
      }
   }

   private static boolean matchesEnchantedGoldenApple(Lot lot) {
      return lot != null && "minecraft:enchanted_golden_apple".equals(lot.itemId);
   }

   private static boolean isSnowballEntry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else if ("minecraft:snowball".equals(entry.itemId)) {
         return true;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         return dn.contains("снежок") || dn.contains("снеж");
      }
   }

   private static boolean matchesSnowball(Lot lot) {
      if (lot == null) {
         return false;
      } else if ("minecraft:snowball".equals(lot.itemId)) {
         return true;
      } else {
         String name = (lot.name == null ? "" : lot.name).toLowerCase(Locale.ROOT);
         return name.contains("снежок") || name.contains("снеж");
      }
   }

   private static boolean isTurtleMasterEntry(ItemEntry entry) {
      if (entry == null) {
         return false;
      } else {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         String sq = entry.searchQuery == null ? "" : entry.searchQuery.toLowerCase(Locale.ROOT);
         return dn.contains("черепаш") || sq.contains("черепаш");
      }
   }

   private static boolean matchesTurtleMaster(Lot lot) {
      if (lot == null || lot.itemId == null) {
         return false;
      } else if (!lot.itemId.equals("minecraft:potion") && !lot.itemId.equals("minecraft:splash_potion") && !lot.itemId.equals("minecraft:lingering_potion")) {
         return false;
      } else {
         String name = (lot.name == null ? "" : lot.name).toLowerCase(Locale.ROOT);
         String lore = (lot.lore == null ? "" : lot.lore).toLowerCase(Locale.ROOT);
         if (name.contains("черепаш") || lore.contains("черепаш")) {
            return true;
         } else {
            return lore.contains("сопротивлен") && lore.contains("замедлен")
               ? true
               : lot.potionEffects != null && lot.potionEffects.contains("minecraft:slowness") && lot.potionEffects.contains("minecraft:resistance");
         }
      }
   }

   private static boolean isTntAEntry(ItemEntry entry) {
      if (entry != null && "minecraft:tnt".equals(entry.itemId)) {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         String lk = entry.loreKeyword == null ? "" : entry.loreKeyword.toLowerCase(Locale.ROOT);
         return dn.contains("динамит а") || dn.contains("динамит a") || lk.contains("3 раз");
      } else {
         return false;
      }
   }

   private static boolean matchesTntA(Lot lot) {
      if (lot != null && "minecraft:tnt".equals(lot.itemId)) {
         String name = (lot.name == null ? "" : lot.name).toLowerCase(Locale.ROOT);
         String lore = (lot.lore == null ? "" : lot.lore).toLowerCase(Locale.ROOT);
         if (lore.contains("3 раз") || lore.contains("3 раза")) {
            return true;
         } else if (!name.contains("[a]") && !name.contains("[а]") && !name.contains("динамит а") && !name.contains("динамит a")) {
            if (lot.customData != null) {
               String val = lot.customData.get("pyrotechnic-item.name");
               if (val != null && (val.equalsIgnoreCase("A") || val.equalsIgnoreCase("A1"))) {
                  return true;
               }
            }

            return false;
         } else {
            return !name.contains("b") && !name.contains("б") && !name.contains("b2") && !name.contains("б2");
         }
      } else {
         return false;
      }
   }

   private static boolean isTntBEntry(ItemEntry entry) {
      if (entry != null && "minecraft:tnt".equals(entry.itemId)) {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         String lk = entry.loreKeyword == null ? "" : entry.loreKeyword.toLowerCase(Locale.ROOT);
         return (dn.contains("динамит б") || dn.contains("динамит b") || lk.contains("10 раз")) && !dn.contains("б2") && !dn.contains("b2");
      } else {
         return false;
      }
   }

   private static boolean matchesTntB(Lot lot) {
      if (lot != null && "minecraft:tnt".equals(lot.itemId)) {
         String name = (lot.name == null ? "" : lot.name).toLowerCase(Locale.ROOT);
         String lore = (lot.lore == null ? "" : lot.lore).toLowerCase(Locale.ROOT);
         if (name.contains("b2") || name.contains("б2")) {
            return false;
         } else if (lore.contains("10 раз")) {
            return true;
         } else if (!name.contains("[b]") && !name.contains("[б]") && !name.contains("динамит б") && !name.contains("динамит b")) {
            if (lot.customData != null) {
               String val = lot.customData.get("pyrotechnic-item.name");
               if (val != null && (val.equalsIgnoreCase("B") || val.equalsIgnoreCase("B1"))) {
                  return true;
               }
            }

            return false;
         } else {
            return !name.contains("b2") && !name.contains("б2");
         }
      } else {
         return false;
      }
   }

   private static boolean isRegularTntEntry(ItemEntry entry) {
      if (entry != null && "minecraft:tnt".equals(entry.itemId)) {
         String dn = entry.displayName == null ? "" : entry.displayName.toLowerCase(Locale.ROOT);
         return dn.equals("динамит") || dn.equals("tnt");
      } else {
         return false;
      }
   }

   private static boolean matchesRegularTnt(Lot lot) {
      if (lot == null || !"minecraft:tnt".equals(lot.itemId)) {
         return false;
      } else if (!matchesTntA(lot) && !matchesTntB(lot)) {
         String name = (lot.name == null ? "" : lot.name).toLowerCase(Locale.ROOT);
         return name.contains("[")
               || name.contains("]")
               || name.contains("b2")
               || name.contains("б2")
               || name.contains("с4")
               || name.contains("c4")
               || name.contains("волна")
               || name.contains("стиллер")
            ? false
            : lot.customData == null || lot.customData.isEmpty();
      } else {
         return false;
      }
   }

   public static boolean markerMatches(Marker marker, Lot lot) {
      if (marker != null && marker.type != null && marker.key != null && lot != null) {
         switch (marker.type) {
            case PBV:
               String v = lot.pbv.get(marker.key);
               if (v == null) {
                  return false;
               }

               return marker.value == null || marker.value.isEmpty() || v.equals(marker.value);
            case CUSTOM_ENCH:
               return lot.customEnch.contains(marker.key);
            case CUSTOM_DATA:
               String customValue = lot.customData.get(marker.key);
               if (customValue == null) {
                  return false;
               }

               return marker.value == null || marker.value.isEmpty() || customValue.equals(marker.value);
            default:
               return false;
         }
      } else {
         return false;
      }
   }
}


