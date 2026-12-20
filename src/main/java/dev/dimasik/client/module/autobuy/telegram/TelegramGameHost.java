package dev.dimasik.client.module.autobuy.telegram;

import dev.dimasik.client.system.bot.client.BotScoreboardInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.TeamColor;

/** Runs Telegram requests on the client thread. */
public final class TelegramGameHost implements TelegramBot.Host {
    @Override
    public CompletableFuture<String> sendToChat(String text) {
        return onClient(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return "Клиент не на сервере";
            if (text.startsWith("/")) mc.player.connection.sendCommand(text.substring(1));
            else mc.player.connection.sendChat(text);
            return "✅ Отправлено в чат: " + text;
        });
    }

    @Override
    public CompletableFuture<String> balance() {
        return onClient(() -> {
            List<String> lines = sidebar(Minecraft.getInstance());
            if (lines.isEmpty()) return "Скорборд недоступен";
            for (String line : lines) {
                if (BotScoreboardInfo.coins(line) != null) return "💰 " + line.strip();
            }
            return "Не нашёл баланс в скорборде:\n" + String.join("\n", lines);
        });
    }

    private static List<String> sidebar(Minecraft mc) {
        List<String> lines = new ArrayList<>();
        if (mc.player == null || mc.level == null) return lines;
        Scoreboard board = mc.level.getScoreboard();
        Objective objective = null;
        PlayerTeam team = board.getPlayersTeam(mc.player.getScoreboardName());
        if (team != null) {
            TeamColor color = team.getColor().orElse(null);
            if (color != null && color.displaySlot() != null) objective = board.getDisplayObjective(color.displaySlot());
        }
        if (objective == null) objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return lines;
        for (PlayerScoreEntry score : board.listPlayerScores(objective)) {
            if (score.isHidden()) continue;
            String line = PlayerTeam.formatNameForTeam(board.getPlayersTeam(score.owner()), score.ownerName()).getString()
                    .replaceAll("§.", "").strip();
            if (!line.isEmpty()) lines.add(line);
        }
        return lines;
    }

    private static CompletableFuture<String> onClient(Supplier<String> action) {
        return CompletableFuture.supplyAsync(action, Minecraft.getInstance()::execute);
    }
}
