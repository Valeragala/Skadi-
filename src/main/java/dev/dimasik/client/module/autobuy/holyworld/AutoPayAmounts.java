package dev.dimasik.client.module.autobuy.holyworld;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class AutoPayAmounts {
   private static final Pattern BALANCE = Pattern.compile(
      "(?iu)(?:баланс|монет(?:ы)?|деньги|money|coins|на\\s+счету|на\\s+сч[её]те|ваш\\s+сч[её]т)[^\\d+\\-]*([+\\-]?\\d[\\d\\s\\p{Zs}.,]*)"
   );
   private static final Pattern CURRENCY = Pattern.compile("^\\s*[$⛀⛁⛂⛃\ud83e\ude99]\\s*([+\\-]?\\d[\\d\\s\\p{Zs}.,]*)");

   private AutoPayAmounts() {
   }

   public static Long balance(String text) {
      if (text == null) {
         return null;
      } else {
         String clean = text.replaceAll("(?i)§[0-9A-FK-ORX]", "").replaceAll("\\p{Cf}", "");
         Matcher matcher = BALANCE.matcher(clean);
         if (!matcher.find()) {
            matcher = CURRENCY.matcher(clean);
            if (!matcher.find()) {
               return null;
            }
         }

         String suffix = clean.substring(matcher.end()).stripLeading();
         return suffix.matches("(?iu)^(?:k|m|b|к|кк|м|млн|млрд|тыс)(?!\\p{L}).*") ? null : parse(matcher.group(1));
      }
   }

   public static Long parse(String text) {
      if (text == null) {
         return null;
      } else {
         String value = text.replaceAll("[\\s\\p{Zs}]", "");
         if (value.startsWith("+")) {
            value = value.substring(1);
         }

         if (value.matches("\\d{1,3}([.,])\\d{3}(?:\\1\\d{3})*")) {
            value = value.replace(",", "").replace(".", "");
         } else if (value.matches("\\d{1,3}(?:,\\d{3})+\\.\\d{1,2}")) {
            value = value.replace(",", "");
         } else if (value.matches("\\d{1,3}(?:\\.\\d{3})+,\\d{1,2}")) {
            value = value.replace(".", "").replace(',', '.');
         } else if (value.matches("\\d+[.,]\\d{1,2}")) {
            value = value.replace(',', '.');
         } else if (!value.matches("\\d+")) {
            return null;
         }

         try {
            return new BigDecimal(value).setScale(0, RoundingMode.DOWN).longValueExact();
         } catch (NumberFormatException | ArithmeticException var3) {
            return null;
         }
      }
   }

   public static String format(long amount) {
      return String.format(Locale.ROOT, "%,d", amount).replace(',', ' ');
   }

   public static long percentage(long amount, int percent) {
      if (amount <= 0L) {
         return 0L;
      } else {
         int value = Math.clamp((long)percent, 0, 100);
         return amount / 100L * value + amount % 100L * value / 100L;
      }
   }

   public static long excess(long balance, long keep) {
      return balance >= 0L && keep >= 0L && balance > keep ? balance - keep : 0L;
   }
}

