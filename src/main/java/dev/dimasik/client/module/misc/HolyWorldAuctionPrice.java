package dev.dimasik.client.module.misc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** HolyWorld auction lore uses both per-item and total prices. */
final class HolyWorldAuctionPrice {
   private static final Pattern UNIT = Pattern.compile("(?iu)цена\\s+за\\s+1\\s+ед\\.?\\s*:\\s*\\$?\\s*([0-9][0-9 ,.\\u00a0]*)");
   private static final Pattern TOTAL = Pattern.compile("(?iu)(?:^|[^\\p{L}])цена\\s*:\\s*\\$?\\s*([0-9][0-9 ,.\\u00a0]*)");
   private static final Pattern COUNT = Pattern.compile("(?iu)(?:количество|кол-во)\\s*:\\s*([0-9]{1,4})");
   private static final Pattern COUNT_X = Pattern.compile("(?iu)(?:^|\\s)[xх]([0-9]{1,4})(?:$|\\s)");
   private static final Pattern COUNT_PCS = Pattern.compile("(?iu)(?:^|\\s)([0-9]{1,4})\\s*(?:шт|pcs|ед)(?:\\.|\\s|$)");

   private HolyWorldAuctionPrice() {}

   static int count(ItemStack stack) {
      if (stack == null || stack.isEmpty()) return 1;
      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore != null) for (Component line : lore.lines()) {
         String text = line.getString();
         if (UNIT.matcher(text).find()) continue;
         int value = parseCount(text);
         if (value > 0) return value;
      }
      int value = parseCount(stack.getHoverName().getString());
      return value > 0 ? value : Math.max(1, stack.getCount());
   }

   private static int parseCount(String text) {
      for (Pattern pattern : new Pattern[]{COUNT, COUNT_X, COUNT_PCS}) {
         Matcher matcher = pattern.matcher(text);
         if (matcher.find()) {
            int count = Integer.parseInt(matcher.group(1));
            if (count > 0) return count;
         }
      }
      return 0;
   }

   static long total(ItemStack stack) {
      if (stack == null || stack.isEmpty()) return 0;
      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore == null) return 0;
      long unit = 0;
      for (Component line : lore.lines()) {
         String text = line.getString().replace('\u00a0', ' ');
         Matcher total = TOTAL.matcher(text);
         if (total.find()) {
            long value = number(total.group(1));
            if (value > 0) return value;
         }
         Matcher perItem = UNIT.matcher(text);
         if (perItem.find()) unit = number(perItem.group(1));
      }
      if (unit <= 0) return 0;
      try { return Math.multiplyExact(unit, (long)count(stack)); }
      catch (ArithmeticException ignored) { return 0; }
   }

   private static long number(String text) {
      String digits = text.replaceAll("[^0-9]", "");
      if (digits.isEmpty()) return 0;
      try { return Long.parseLong(digits); }
      catch (NumberFormatException ignored) { return 0; }
   }
}
