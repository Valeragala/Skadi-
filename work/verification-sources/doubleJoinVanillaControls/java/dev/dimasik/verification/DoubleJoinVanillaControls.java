package dev.dimasik.verification;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.DoubleJoin;
import dev.dimasik.client.system.doublejoin.LanSession;
import dev.dimasik.client.system.doublejoin.MirrorState;
import dev.dimasik.client.system.doublejoin.MirrorWorld;
import dev.dimasik.mixin.ChatComponentMixin_2;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Starts vanilla 26.2 as PC 2 and drives its real key mappings and chat screen. */
public final class DoubleJoinVanillaControls implements FabricClientGameTest {
    private static void set(String name, Object value) throws Exception {
        var field = DoubleJoin.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }
    private static boolean hostSaw(net.minecraft.client.Minecraft mc, String text) {
        return ((ChatComponentMixin_2)mc.gui.hud.getChat()).getMessages().stream()
                .anyMatch(line -> line.content().getString().contains(text));
    }
    private static void waitFor(ClientGameTestContext ctx, LanSession lan, Process process, Path dir, String file) throws Exception {
        for (int i = 0; i < 250 && !Files.exists(dir.resolve(file)); i++) {
            if (Files.exists(dir.resolve("error"))) throw new AssertionError("guest driver: " + Files.readString(dir.resolve("error")));
            if (!process.isAlive() || lan.closed()) throw new AssertionError("guest exited: " + lan.error());
            ctx.waitTicks(2);
            Thread.sleep(40);
        }
        if (!Files.exists(dir.resolve(file))) throw new AssertionError("guest timed out: " + file + ", " + lan.status());
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().create()) {
            ctx.runOnClient(mc -> mc.options.pauseOnLostFocus = false);
            ctx.waitTicks(16);
            var mod = ctx.computeOnClient(mc -> (DoubleJoin)DimasikClient.m_9057().m_9049().m_2801().stream()
                    .filter(x -> x instanceof DoubleJoin).findFirst().orElseThrow());
            var lan = ctx.computeOnClient(mc -> {
                var state = ((MirrorState.Source)mc.getConnection().getConnection()).doubleJoinState();
                var session = new LanSession(InetAddress.getByName("127.0.0.1"), state,
                        mc.player.getGameProfile(), mc.level.registryAccess());
                set("connection", mc.getConnection());
                set("session", session);
                set("world", new MirrorWorld());
                mod.m_790(true);
                return session;
            });
            var root = Path.of("").toAbsolutePath();
            while (root != null && !Files.exists(root.resolve("build/dj/vanilla.args"))) root = root.getParent();
            if (root == null) throw new AssertionError("vanilla client args not found");
            var driver = root.resolve("build/dj/guest-driver.jar");
            if (!Files.exists(driver)) throw new AssertionError("guest driver not built");
            var markers = Files.createTempDirectory(root.resolve("build/dj"), "vanilla-controls-");
            var vanillaDir = root.resolve("build/dj/vanilla");
            var process = new ProcessBuilder(System.getProperty("java.home") + "/bin/java.exe",
                    "-javaagent:" + driver + "=" + markers, "@../vanilla.args", lan.invite())
                    .directory(vanillaDir.toFile()).redirectErrorStream(true)
                    .redirectOutput(markers.resolve("vanilla.log").toFile()).start();
            try {
                waitFor(ctx, lan, process, markers, "ready");
                ctx.waitFor(mc -> lan.loaded(), 120);
                world.getServer().runCommand("say DJ_VANILLA_SERVER_MESSAGE");
                ctx.runOnClient(mc -> mc.player.connection.sendChat("DJ_VANILLA_PLAYER_MESSAGE"));
                waitFor(ctx, lan, process, markers, "saw-server");
                waitFor(ctx, lan, process, markers, "saw-player");

                Files.writeString(markers.resolve("hold"), "go");
                waitFor(ctx, lan, process, markers, "holding");
                ctx.waitTicks(15); // let vanilla send its changed key state while still a viewer
                var start = ctx.computeOnClient(mc -> mc.player.position());
                ctx.runOnClient(mc -> {
                    var method = DoubleJoin.class.getDeclaredMethod("swap");
                    method.setAccessible(true);
                    method.invoke(null);
                    mc.options.pauseOnLostFocus = true;
                });
                ctx.waitFor(mc -> mc.options.keyUp.isDown(), 100);
                ctx.waitTicks(20);
                ctx.runOnClient(mc -> {
                    if (mc.player.position().subtract(start).horizontalDistance() < 0.1)
                        throw new AssertionError("vanilla key input did not move host");
                    if (mc.gui.screen() != null || mc.isPaused()) throw new AssertionError("unfocused host paused");
                });
                Files.writeString(markers.resolve("release"), "go");
                waitFor(ctx, lan, process, markers, "released");
                ctx.waitFor(mc -> !mc.options.keyUp.isDown(), 80);
                Files.writeString(markers.resolve("send-chat"), "go");
                waitFor(ctx, lan, process, markers, "sent");
                waitFor(ctx, lan, process, markers, "saw-echo");
                waitFor(ctx, lan, process, markers, "saw-command");
                ctx.runOnClient(mc -> {
                    if (!hostSaw(mc, "DJ_VANILLA_REMOTE_CHAT") || !hostSaw(mc, "* Player0 DJ_VANILLA_REMOTE_COMMAND"))
                        throw new AssertionError("vanilla chat or command not received by host");
                });
                System.out.println("DJ VANILLA CONTROLS PASS: key handoff, unfocused host, chat and executed command");
            } finally {
                ctx.runOnClient(mc -> { mod.m_777(); mc.options.pauseOnLostFocus = false; });
                process.destroy();
                if (!process.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) process.destroyForcibly();
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        } finally {
            ((java.util.concurrent.ExecutorService)baritone.Baritone.getExecutor()).shutdownNow();
        }
        ctx.runOnClient(mc -> {
            var title = new net.minecraft.client.gui.screens.TitleScreen();
            mc.gui.screen = title;
            title.added();
            title.init(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        });
    }
}
