package dev.dimasik.client.system.core;

import java.util.Locale;
import java.util.regex.Pattern;

/** Matches the seven RW staff badges, without treating parts of nicknames as ranks. */
public final class ReallyWorldStaff {
   private static final Pattern FORMATTING = Pattern.compile("§[0-9A-FK-ORX]", Pattern.CASE_INSENSITIVE);
   private static final Pattern RANK = Pattern.compile(
      "(?<![\\p{L}\\p{N}_.])(?:ML[.\\s]*MODER|ST[.\\s]*MODER|GL[.\\s]*MODER|ML[.\\s]*ADMIN|MODER\\+?|ADMIN)(?![\\p{L}\\p{N}_.+])"
   );
   private static final Pattern PLAYER_NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");

   private ReallyWorldStaff() {}

   public static boolean hasRank(String text) {
      return text != null && RANK.matcher(FORMATTING.matcher(text).replaceAll("").toUpperCase(Locale.ROOT)).find();
   }

   public static String badgeFromDisplay(String text, String name) {
      if (text == null || name == null) return "";
      String display = FORMATTING.matcher(text).replaceAll("").toUpperCase(Locale.ROOT);
      // A player named Admin/Moder is not a staff badge; do not duplicate the nickname in the HUD.
      display = display.replaceAll("(?<![\\p{L}\\p{N}_])" + Pattern.quote(name.toUpperCase(Locale.ROOT)) + "(?![\\p{L}\\p{N}_])", "");
      var matcher = RANK.matcher(display);
      return matcher.find() ? matcher.group() : "";
   }

   public static boolean isHiddenCandidate(String name, String prefix, boolean listed, boolean enabled) {
      return enabled && !listed && name != null && PLAYER_NAME.matcher(name).matches() && hasRank(prefix);
   }
}
