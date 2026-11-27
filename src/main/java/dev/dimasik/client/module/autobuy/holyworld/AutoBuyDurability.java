package dev.dimasik.client.module.autobuy.holyworld;

import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AutoBuyDurability {
   private static final Pattern VALUE = Pattern.compile(
      "(?imu)^[\\p{Zs}\\t•▪»|\\-]*(?:прочность|прочка|durability)[\\p{Zs}\\t:»\\-]*(\\d+)[\\p{Zs}\\t]*(?:/\\s*(\\d+)|(%))"
   );

   private AutoBuyDurability() {
   }

   public static int remaining(int maxDamage, int damage, String lore) {
      int remaining = maxDamage > 0 ? percent(Math.max(0L, (long)maxDamage - damage), maxDamage) : 100;
      String clean = lore == null ? "" : lore.replaceAll("(?i)§[0-9A-FK-ORX]", "").replaceAll("\\p{Cf}", "");
      Matcher matcher = VALUE.matcher(clean);

      while (matcher.find()) {
         try {
            long value = Long.parseLong(matcher.group(1));
            int parsed = matcher.group(2) == null ? (int)Math.min(100L, value) : percent(value, Long.parseLong(matcher.group(2)));
            remaining = Math.min(remaining, parsed);
         } catch (NumberFormatException var9) {
            return 0;
         }
      }

      return remaining;
   }

   private static int percent(long left, long total) {
      if (total <= 0L) {
         return 0;
      } else if (left >= total) {
         return 100;
      } else {
         return left <= 92233720368547758L
            ? (int)(left * 100L / total)
            : BigInteger.valueOf(left).multiply(BigInteger.valueOf(100L)).divide(BigInteger.valueOf(total)).intValue();
      }
   }
}

