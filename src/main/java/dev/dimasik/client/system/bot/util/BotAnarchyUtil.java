package dev.dimasik.client.system.bot.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Номер анархии из сайдбара и табов: перенесено из Brokke
 * ({@code brokke.cc.utils.player.AnarchyUtil} плюс три помощника из {@code RCTCommand}).
 *
 * <p>Бот-система читает скорборд своего собственного соединения, поэтому
 * {@link #getAnarchy(Scoreboard)} принимает скорборд, а не берёт его у клиента.
 */
public final class BotAnarchyUtil {
   private static final Pattern HOLYWORLD_LINE = Pattern.compile("#\\s*(\\d{1,3})\\s*-?\\s*\u25c6");
   private static final Pattern NAMED_ANARCHY = Pattern.compile(
      "(?iu)(?:\u0430\u043d\u0430\u0440\u0445(?:\u0438\u044f|\u0438\u0438)?|lite|\u043b\u0430\u0439\u0442)[^0-9]{0,16}(\\d{1,3})"
   );
   private static final Pattern FALLBACK_PATTERN = Pattern.compile(
      "(?iu)(?:#|an|\u0430\u043d\u0430\u0440\u0445\u0438\u044f|\u043b\u0430\u0439\u0442|lite)\\s*0*(\\d{1,2})(?!\\d)"
   );

   private BotAnarchyUtil() {
   }

   public static int getCurrentAnarchy() {
      Minecraft mc = Minecraft.getInstance();
      return mc == null || mc.level == null ? -1 : getAnarchy(mc.level.getScoreboard());
   }

   public static int getAnarchy(Scoreboard scoreboard) {
      if (scoreboard == null) {
         return -1;
      }
      Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
      if (objective == null) {
         return -1;
      }
      int fromTitle = parseNumber(objective.getDisplayName().getString());
      if (fromTitle != -1) {
         return fromTitle;
      }
      for (PlayerScoreEntry entry : scoreboard.listPlayerScores(objective)) {
         PlayerTeam team = scoreboard.getPlayersTeam(entry.owner());
         Component formatted = PlayerTeam.formatNameForTeam(team, entry.ownerName());
         int number = parseNumber(formatted.getString());
         if (number != -1) {
            return number;
         }
      }
      return -1;
   }

   public static int parseNumber(String text) {
      if (text == null || text.isBlank()) {
         return -1;
      }
      Matcher holyWorld = HOLYWORLD_LINE.matcher(text);
      if (holyWorld.find()) {
         return boundedNumber(holyWorld.group(1));
      }
      Matcher named = NAMED_ANARCHY.matcher(text);
      if (named.find()) {
         return boundedNumber(named.group(1));
      }
      Matcher fallback = FALLBACK_PATTERN.matcher(text);
      return fallback.find() ? boundedNumber(fallback.group(1)) : -1;
   }

   private static int boundedNumber(String raw) {
      try {
         int number = Integer.parseInt(raw);
         return number >= 1 && number <= 100 ? number : -1;
      } catch (NumberFormatException broken) {
         return -1;
      }
   }

   public static boolean isOnAnarchy() {
      return getCurrentAnarchy() != -1;
   }

   public static void joinAnarchy(int number) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null && mc.player.connection != null) {
         mc.player.connection.sendCommand("an" + number);
      }
   }

   /** Вкладка меню выбора анархии: 1-9, 10-19, 20-29, дальше. */
   public static int getGroupIndex(int anarchy) {
      if (anarchy <= 9) {
         return 0;
      } else if (anarchy <= 19) {
         return 1;
      } else {
         return anarchy <= 29 ? 2 : 3;
      }
   }

   public static int getGroupStart(int anarchy) {
      return switch (getGroupIndex(anarchy)) {
         case 1 -> 10;
         case 2 -> 20;
         case 3 -> 30;
         default -> 1;
      };
   }

   public static boolean isTargetAnarchyStack(ItemStack stack, int target) {
      if (stack == null || stack.isEmpty()) {
         return false;
      }
      if (stack.getCount() == target) {
         return true;
      }
      return parseNumber(stack.getHoverName().getString()) == target;
   }
}
