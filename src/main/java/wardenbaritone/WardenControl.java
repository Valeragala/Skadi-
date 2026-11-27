package wardenbaritone;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.event.events.WorldEvent;
import baritone.api.event.events.type.EventState;
import baritone.api.pathing.goals.GoalBlock;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Arbitrates the one local player's input between the original and the Warden fork. */
public final class WardenControl {
    private static volatile IBaritone warden;
    private static volatile boolean selected;

    private WardenControl() { }

    private static IBaritone fork() {
        if (warden == null) {
            synchronized (WardenControl.class) {
                if (warden == null) {
                    IBaritone created = new BaritoneProvider().getPrimaryBaritone();
                    warden = created;
                    var level = Minecraft.getInstance().level;
                    if (level != null) created.getGameEventHandler().onWorldEvent(new WorldEvent(level, EventState.POST));
                }
            }
        }
        return warden;
    }

    public static IBaritone active() {
        return selected && warden != null ? warden : BaritoneAPI.getProvider().getPrimaryBaritone();
    }

    public static List<IBaritone> activeInstances() {
        return List.of(active());
    }

    private static void releaseInput() {
        var mc = Minecraft.getInstance();
        if (mc.player != null && (mc.player.input instanceof baritone.utils.PlayerMovementInput
                || mc.player.input instanceof wardenbaritone.utils.PlayerMovementInput)) {
            mc.player.input = new KeyboardInput(mc.options);
        }
    }

    public static void useWarden() {
        IBaritone bot = fork();
        if (selected) return;
        var original = BaritoneAPI.getProvider().getPrimaryBaritone();
        original.getPathingBehavior().forceCancel();
        original.getInputOverrideHandler().clearAllKeys();
        releaseInput();
        selected = true;
    }

    public static void useOriginal() {
        if (!selected) return;
        if (warden != null) {
            warden.getPathingBehavior().forceCancel();
            warden.getInputOverrideHandler().clearAllKeys();
            warden.getCustomGoalProcess().onLostControl();
        }
        releaseInput();
        selected = false;
    }

    public static void goTo(int x, int y, int z) {
        useWarden();
        var process = fork().getCustomGoalProcess();
        var goal = new GoalBlock(x, y, z);
        if (!process.isActive() || !goal.equals(process.getGoal())) process.setGoalAndPath(goal);
    }

    public static void stop() {
        if (warden != null) {
            warden.getPathingBehavior().forceCancel();
            warden.getInputOverrideHandler().clearAllKeys();
            warden.getCustomGoalProcess().onLostControl();
        }
        if (selected) releaseInput();
    }

    public static void worldEvent(WorldEvent event) {
        BaritoneAPI.getProvider().getPrimaryBaritone().getGameEventHandler().onWorldEvent(event);
        IBaritone bot = warden;
        if (bot != null) bot.getGameEventHandler().onWorldEvent(event);
        if (event.getState() == EventState.PRE) {
            if (selected) stop();
            selected = false;
        }
    }

    public static void command(String text) {
        String command = text.trim();
        if (command.isEmpty() || command.equalsIgnoreCase("help")) {
            say("@goto x y z | @stop | @resume (повернути керування старому Baritone)");
            return;
        }
        if (command.equalsIgnoreCase("stop") || command.equalsIgnoreCase("cancel")) {
            stop();
            useOriginal();
            say("Зупинено.");
            return;
        }
        if (command.equalsIgnoreCase("resume")) {
            useOriginal();
            say("Керування повернуто старому Baritone.");
            return;
        }
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().level == null) {
            say("Спочатку увійдіть у світ.");
            return;
        }
        useWarden();
        if (!fork().getCommandManager().execute(command)) say("Невідома команда: " + command);
    }

    private static void say(String message) {
        var player = Minecraft.getInstance().player;
        if (player != null) dev.dimasik.client.system.feature.AiTesterUtils.m_6731("[WardenBaritone] " + message);
    }
}
