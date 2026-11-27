package dev.dimasik.client.module.autobuy.holyworld;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.*;

/** Reads only unambiguous, unabbreviated balance values from the sidebar. */
public final class HolyWorldBalance {
    private HolyWorldBalance() {}
    public static Long read(Minecraft mc) {
        if (mc.player == null || mc.level == null) return null;
        Scoreboard board = mc.level.getScoreboard();
        Objective objective = null;
        PlayerTeam team = board.getPlayersTeam(mc.player.getScoreboardName());
        if (team != null) {
            TeamColor color = team.getColor().orElse(null);
            if (color != null && color.displaySlot() != null) objective = board.getDisplayObjective(color.displaySlot());
        }
        if (objective == null) objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return null;
        Long result = null;
        for (PlayerScoreEntry score : board.listPlayerScores(objective)) {
            if (score.isHidden()) continue;
            String line = PlayerTeam.formatNameForTeam(board.getPlayersTeam(score.owner()), score.ownerName()).getString();
            Long value = AutoPayAmounts.balance(line);
            if (value != null) {
                if (result != null && !result.equals(value)) return null;
                result = value;
            }
        }
        return result;
    }
}
