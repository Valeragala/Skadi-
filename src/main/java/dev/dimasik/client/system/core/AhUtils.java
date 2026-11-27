package dev.dimasik.client.system.core;


import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

public final class AhUtils {
   private static final Pattern f_11344 = Pattern.compile(AhUtils.f_11348, 66);
   private static final String f_11345 = "[^0-9]";
   private static final long f_11346 = 2147483647L;
   private static final int f_11347 = Integer.MAX_VALUE;
   private static final String f_11348 = "(?:\\$|цена)[^0-9]*([0-9][0-9 ,.]*)(?:$|[^0-9])";

   private static final Pattern AUCTION_PRICE = Pattern.compile(
      "(?:цен[аa]|стоимость|вартість|price|\\$)[^0-9]*([0-9][0-9 ,.\\u00a0]*)",
      Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

   public static long readAuctionPrice(ItemStack stack) {
      if (stack == null || stack.isEmpty()) return 0L;
      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore == null) return 0L;
      for (Component line : lore.lines()) {
         long price = parseAuctionPriceLine(line.getString());
         if (price > 0L) return price;
      }
      return 0L;
   }

   public static long parseAuctionPriceLine(String line) {
      if (line == null) return 0L;
      String lower = line.toLowerCase(Locale.ROOT).replace('\u00a0', ' ');
      if (lower.contains("цена за 1") || lower.contains("ценa за 1") || lower.contains("price per")) return 0L;
      Matcher matcher = AUCTION_PRICE.matcher(lower);
      if (!matcher.find()) return 0L;
      String digits = matcher.group(1).replaceAll("[^0-9]", "");
      if (digits.isEmpty()) return 0L;
      try {
         return Long.parseLong(digits);
      } catch (NumberFormatException ignored) {
         return 0L;
      }
   }

   private AhUtils() {
   }

   public static int m_3969(ItemStack var0) {
      ItemLore var1 = (ItemLore)var0.get(DataComponents.LORE);
      if (var1 == null) {
         return 0;
      }

      for (Component var3 : var1.lines()) {
         Matcher var4 = f_11344.matcher(var3.getString());
         if (var4.find()) {
            try {
               long var5 = Long.parseLong(var4.group(1).replaceAll(f_11345, ""));
               return var5 > f_11346 ? f_11347 : (int)var5;
            } catch (NumberFormatException var7) {
               return 0;
            }
         }
      }

      return 0;
   }
}
