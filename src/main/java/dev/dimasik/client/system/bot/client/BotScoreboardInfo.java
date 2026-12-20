package dev.dimasik.client.system.bot.client;

import dev.dimasik.client.module.autobuy.holyworld.AutoPayAmounts;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class BotScoreboardInfo {
   private static final Pattern COINS = Pattern.compile(
      "(?iu)(?:монет(?:ы|ок)?|баланс|деньги|coins?|money|[$⛀⛁⛂⛃\ud83e\ude99])[^\\d+\\-]*([+]?\\d[\\d\\s\\p{Zs}.,]*(?:млрд|млн|тыс|кк|[kmbкм])?)(?!\\p{L})"
   );

   private BotScoreboardInfo() {
   }

   public static String coins(String line) {
      if (line == null) {
         return null;
      } else {
         String clean = line.replaceAll("§.", "").replaceAll("\\p{Cf}", "").trim();
         Matcher match = COINS.matcher(clean);
         if (!match.find()) {
            return null;
         } else {
            String value = match.group(1).strip();
            Long amount = AutoPayAmounts.parse(value);
            if (amount != null) {
               value = String.format(Locale.ROOT, "%,d", amount).replace(',', ' ');
            }

            return "Монеты: " + value;
         }
      }
   }
}
