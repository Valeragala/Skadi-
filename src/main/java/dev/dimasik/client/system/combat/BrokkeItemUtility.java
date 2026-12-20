package dev.dimasik.client.system.combat;

import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Item scoring helpers used by the HolyWorld implementations of AutoSwap and AutoTotem,
 * ported from Brokke's ItemUtility.
 */
public final class BrokkeItemUtility {
   private BrokkeItemUtility() {
   }

   public static CompoundTag getNBT(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return null;
      }

      CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
      return customData != null ? customData.copyTag() : null;
   }

   public static String donNBT(ItemStack stack) {
      CompoundTag customData = getNBT(stack);
      if (customData == null) {
         return "";
      } else if (customData.contains("don-item")) {
         return customData.getString("don-item").orElse("");
      } else {
         return customData.contains("spooky-item") ? customData.getString("spooky-item").orElse("") : "";
      }
   }

   public static boolean isDonItem(ItemStack stack) {
      CompoundTag customData = getNBT(stack);
      return customData != null && customData.contains("don-item");
   }

   /** Folds mathematical alphanumeric code points back onto plain ASCII letters. */
   public static String normalizeStylizedText(String input) {
      if (input == null) {
         return "";
      }

      StringBuilder sb = new StringBuilder(input.length());

      for (int i = 0; i < input.length(); i++) {
         int cp = input.codePointAt(i);
         if (Character.isSupplementaryCodePoint(cp)) {
            i++;
            if (cp >= 119808 && cp <= 120145) {
               int offset = (cp - 119808) % 52;
               sb.append(offset < 26 ? (char)('A' + offset) : (char)('a' + offset - 26));
               continue;
            }

            if (cp >= 120146 && cp <= 120483) {
               int offset = (cp - 120146) % 52;
               sb.append(offset < 26 ? (char)('A' + offset) : (char)('a' + offset - 26));
               continue;
            }

            sb.appendCodePoint(cp);
         } else {
            sb.append((char)cp);
         }
      }

      return sb.toString();
   }

   private static final String SMALL_CAPS = "\u1D00\u0299\u1D04\u1D05\u1D07\uA730\u0262\u029C\u026A\u1D0A\u1D0B\u029F\u1D0D\u0274\u1D0F\u1D18\uA7AF\u0280\uA731\u1D1B\u1D1C\u1D20\u1D21\u0078\u028F\u1D22";
   private static final String CYRILLIC_LOOKALIKES = "аеорсухкмтнвіј";
   private static final String LATIN_LOOKALIKES = "aeopcyxkmthbij";

   /**
    * Lowercase skeleton for name matching: stylized and small-caps letters fold to ASCII and
    * Cyrillic letters that look Latin fold to their Latin twin, so "Сфера", "Cфepa" and
    * "ᴄфᴇʀᴀ" all compare equal. Fold both sides with this before {@code contains}.
    */
   public static String fold(String input) {
      String text = normalizeStylizedText(input).toLowerCase(Locale.ROOT);
      StringBuilder sb = new StringBuilder(text.length());

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         int small = SMALL_CAPS.indexOf(c);
         if (small != -1) {
            c = (char)('a' + small);
         } else {
            int cyr = CYRILLIC_LOOKALIKES.indexOf(c);
            if (cyr != -1) {
               c = LATIN_LOOKALIKES.charAt(cyr);
            }
         }

         sb.append(c);
      }

      return sb.toString();
   }

   private static boolean foldedContains(String foldedText, String... needles) {
      for (String needle : needles) {
         if (foldedText.contains(fold(needle))) {
            return true;
         }
      }

      return false;
   }

   /** Hover name, custom-data key and lore lines of the stack, each folded. */
   private static boolean textContains(ItemStack stack, String... needles) {
      if (foldedContains(fold(stack.getHoverName().getString()), needles) || foldedContains(fold(donNBT(stack)), needles)) {
         return true;
      }

      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore != null) {
         for (Component line : lore.lines()) {
            if (foldedContains(fold(line.getString()), needles)) {
               return true;
            }
         }
      }

      return false;
   }

   public static boolean isTotemEnchanted(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.isEnchanted()) {
         return true;
      }

      ItemEnchantments enchantments = stack.get(DataComponents.ENCHANTMENTS);
      if (enchantments != null && !enchantments.isEmpty()) {
         return true;
      }

      ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
      if (stored != null && !stored.isEmpty()) {
         return true;
      }

      if (Boolean.TRUE.equals(stack.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE))) {
         return true;
      }

      if (stack.hasFoil()) {
         return true;
      }

      CompoundTag nbt = getNBT(stack);
      return nbt != null
         && (nbt.contains("Enchantments") || nbt.contains("ench") || nbt.contains("StoredEnchantments") || nbt.contains("enchantments"));
   }

   public static boolean isCerber(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }

      return textContains(stack, "cerber", "цербер");
   }

   public static boolean isImmortality(ItemStack stack) {
      if (stack == null || stack.isEmpty() || !stack.is(Items.PLAYER_HEAD)) {
         return false;
      }

      return foldedContains(fold(stack.getHoverName().getString()), "имморталити", "immortality");
   }

   public static boolean isVortex(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }

      String name = normalizeStylizedText(stack.getHoverName().getString()).toLowerCase(Locale.ROOT);
      return name.contains("талисман вихря") || name.contains("вихр") || name.contains("vortex");
   }

   public static boolean isSphere(ItemStack stack) {
      if (stack == null || stack.isEmpty() || !stack.is(Items.PLAYER_HEAD)) {
         return false;
      }

      CompoundTag tag = getNBT(stack);
      if (tag != null) {
         if (tag.contains("sphereEffect")) {
            return true;
         }

         String don = donNBT(stack).toLowerCase(Locale.ROOT);
         if (don.startsWith("sph-") || don.startsWith("sphere-") || don.startsWith("attribute-item-s")) {
            return true;
         }
      }

      if (textContains(stack, "сфер", "sphere", "шар")) {
         return true;
      }

      // A head that grants attributes is a sphere whatever the server calls it.
      ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
      return modifiers != null && !modifiers.modifiers().isEmpty();
   }

   /** A regular combat/speed sphere: neither a Cerberus nor an Immortality sphere. */
   public static boolean isRegularSphere(ItemStack stack) {
      return isSphere(stack) && !isCerber(stack) && !isImmortality(stack);
   }

   public static int getSphereSpeed(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return 0;
      }

      CompoundTag tag = getNBT(stack);
      if (tag != null && tag.contains("sphereEffect")) {
         CompoundTag effect = tag.getCompound("sphereEffect").orElse(null);
         if (effect != null) {
            String effects = effect.getString("effects").orElse("");
            int idx = effects.indexOf("hms-speed");
            if (idx != -1) {
               int lvlIdx = effects.indexOf("\"lvl\":", idx);
               if (lvlIdx != -1) {
                  int start = lvlIdx + 6;
                  int end = start;

                  while (end < effects.length() && Character.isDigit(effects.charAt(end))) {
                     end++;
                  }

                  if (end > start) {
                     try {
                        return Integer.parseInt(effects.substring(start, end));
                     } catch (NumberFormatException ignored) {
                        // Malformed sphere level, fall through to the lore scan.
                     }
                  }
               }
            }
         }
      }

      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore != null) {
         for (Component line : lore.lines()) {
            String str = line.getString();
            if (foldedContains(fold(str), "скорост")) {
               for (char c : str.toCharArray()) {
                  if (Character.isDigit(c)) {
                     return Character.getNumericValue(c);
                  }
               }
            }
         }
      }

      return 0;
   }

   /** Lower is better. Speed spheres rank by speed level, everything else by {@link #bestFactor}. */
   public static int getSphereScore(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return 999;
      } else if (isCerber(stack)) {
         return 200;
      }

      int speed = getSphereSpeed(stack);
      return speed >= 3 ? 10 - speed : bestFactor(stack);
   }

   /** Lower is better: ranks donate items and talismans by their tier. */
   public static int bestFactor(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return 999;
      } else if (isCerber(stack)) {
         return 1;
      }

      String name = normalizeStylizedText(stack.getHoverName().getString()).toLowerCase(Locale.ROOT);
      int byName = tierOf(name);
      if (byName != -1) {
         return byName;
      }

      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore != null) {
         for (Component line : lore.lines()) {
            int byLore = tierOf(normalizeStylizedText(line.getString()).toLowerCase(Locale.ROOT));
            if (byLore != -1) {
               return byLore;
            }
         }
      }

      if (!isTotemEnchanted(stack) && !isDonItem(stack)) {
         return 99;
      }

      String don = donNBT(stack);
      for (BrokkeDonateItem item : BrokkeDonateItem.values()) {
         for (String key : item.getNbt()) {
            if (don.equalsIgnoreCase(key)) {
               return 35 - item.getFactor();
            }
         }
      }

      return 98;
   }

   private static int tierOf(String name) {
      if (name.isEmpty()) {
         return -1;
      } else if (name.contains("infinity") || name.contains("инфинити")) {
         return 1;
      } else if (name.contains("eternity") || name.contains("этернити") || name.contains("этернети") || name.contains("вечност")) {
         return 2;
      } else if (name.contains("stinger") || name.contains("стингер")) {
         return 3;
      } else if (name.contains("карател") || name.contains("karatel")) {
         return 4;
      } else if (name.contains("ярост") || name.contains("yarost")) {
         return 5;
      } else if (name.contains("крушител") || name.contains("krush")) {
         return 6;
      } else if (name.contains("тиран") || name.contains("tiran")) {
         return 7;
      } else if (name.contains("демон") || name.contains("demon")) {
         return 8;
      } else if (name.contains("вихр") || name.contains("vihr")) {
         return 9;
      } else if (name.contains("мрак") || name.contains("mrak")) {
         return 10;
      } else if (name.contains("гринч") || name.contains("grinch")) {
         return 11;
      } else if (name.contains("арес") || name.contains("ares")) {
         return 12;
      } else if (name.contains("хаос") || name.contains("haos") || name.contains("chaos")) {
         return 13;
      } else if (name.contains("титан") || name.contains("titan")) {
         return 14;
      } else if (name.contains("гидр") || name.contains("gidr") || name.contains("hydra")) {
         return 15;
      } else if (name.contains("бести") || name.contains("besti")) {
         return 16;
      } else if (name.contains("икар") || name.contains("ikar")) {
         return 17;
      } else if (name.contains("сатир") || name.contains("satir")) {
         return 18;
      } else if (name.contains("эрид") || name.contains("erid")) {
         return 19;
      } else if (name.contains("мороз") || name.contains("moroz")) {
         return 20;
      } else if (name.contains("гармон") || name.contains("garmon")) {
         return 21;
      } else if (name.contains("дедал") || name.contains("dedal")) {
         return 22;
      } else if (name.contains("ехидн") || name.contains("ehidn")) {
         return 23;
      } else if (name.contains("грани") || name.contains("grani")) {
         return 24;
      } else if (name.contains("тритон") || name.contains("triton")) {
         return 25;
      } else if (name.contains("феникс") || name.contains("fenix") || name.contains("phoenix")) {
         return 26;
      } else if (name.contains("мифическ") || name.contains("mythical")) {
         return 27;
      } else if (name.contains("легендарн") || name.contains("legendary")) {
         return 28;
      } else {
         return name.contains("эпическ") || name.contains("epic") ? 29 : -1;
      }
   }

   public static BrokkeDonateItem getDonateItem(ItemStack stack) {
      if (stack == null || stack.isEmpty() || stack.is(Items.PLAYER_HEAD)) {
         return null;
      }

      String val = donNBT(stack);
      if (!val.isEmpty()) {
         for (BrokkeDonateItem item : BrokkeDonateItem.values()) {
            for (String key : item.getNbt()) {
               if (val.equalsIgnoreCase(key)) {
                  return item;
               }
            }
         }
      }

      String name = stack.getHoverName().getString().replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim().toLowerCase(Locale.ROOT);
      if (!name.isEmpty()) {
         for (BrokkeDonateItem item : BrokkeDonateItem.values()) {
            for (String key : item.getNbt()) {
               if (name.contains(key.toLowerCase(Locale.ROOT))) {
                  return item;
               }
            }
         }
      }

      return null;
   }

   /** Lower is better; used to pick the least valuable totem to burn. */
   public static int totemFactor(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return -1;
      }

      BrokkeDonateItem don = getDonateItem(stack);
      if (don != null) {
         return 12 - don.getTotem();
      }

      String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
      if (name.contains("infinity") || name.contains("инфинити")) {
         return 11;
      } else if (name.contains("eternity") || name.contains("этернити")) {
         return 10;
      } else if (name.contains("stinger") || name.contains("стингер")) {
         return 9;
      } else if (name.contains("satir") || name.contains("сатир")) {
         return 8;
      } else if (name.contains("mythical") || name.contains("мифическ")) {
         return 7;
      } else if (name.contains("legendary") || name.contains("легендарн")) {
         return 6;
      } else if (name.contains("epic") || name.contains("эпическ")) {
         return 5;
      } else if (name.contains("крушител") || name.contains("krush")) {
         return 11;
      } else if (name.contains("карател") || name.contains("karatel")) {
         return 10;
      } else if (name.contains("гармони") || name.contains("garmon")) {
         return 9;
      } else if (name.contains("дедал") || name.contains("dedal")) {
         return 8;
      } else if (name.contains("ехидн") || name.contains("ehidna")) {
         return 7;
      } else if (name.contains("гран") || name.contains("gran")) {
         return 6;
      } else if (name.contains("тритон") || name.contains("triton")) {
         return 5;
      } else if (name.contains("феникс") || name.contains("fenix")) {
         return 4;
      } else {
         return stack.isEnchanted() ? 1 : 0;
      }
   }
}
