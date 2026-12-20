package dev.dimasik.verification;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.DoubleJoin;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.doublejoin.LanSession;
import dev.dimasik.client.system.doublejoin.MirrorState;
import dev.dimasik.client.system.doublejoin.MirrorWorld;
import dev.dimasik.mixin.ChatComponentMixin_2;
import java.net.InetAddress;
import java.time.Instant;
import java.util.BitSet;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.commands.arguments.ArgumentSignatures;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.world.entity.player.Input;

/** Loopback game test for handoff, focus loss and both directions of chat. */
public final class DoubleJoinControlsSmoke implements FabricClientGameTest {
    private static void set(String name, Object value) throws Exception {
        var field = DoubleJoin.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }

    private static void swap() throws Exception {
        var method = DoubleJoin.class.getDeclaredMethod("swap");
        method.setAccessible(true);
        method.invoke(null);
    }

    private static boolean guestSaw(BotClient bot, String text) {
        return bot.getChatLog().stream().anyMatch(line -> line.text().getString().contains(text));
    }

    private static boolean hostSaw(net.minecraft.client.Minecraft mc, String text) {
        return ((ChatComponentMixin_2)mc.gui.hud.getChat()).getMessages().stream()
                .anyMatch(line -> line.content().getString().contains(text));
    }

    @Override public void runTest(ClientGameTestContext ctx) {
        try (var world = ctx.worldBuilder().create()) {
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
            int port = Integer.parseInt(lan.invite().substring(lan.invite().lastIndexOf(':') + 1));
            var bot = ctx.computeOnClient(mc -> HeadlessBots.connect("ControlsGuest", "127.0.0.1", port));
            try {
                ctx.waitFor(mc -> lan.closed() || bot.isJoined() && bot.getPlayer() != null && lan.connected(), 280);
                if (lan.closed()) throw new AssertionError(lan.error());
                ctx.runOnClient(mc -> bot.getConnection().send(new ServerboundPlayerLoadedPacket()));
                ctx.waitFor(mc -> lan.loaded(), 80);

                // System and player messages are received even while PC 2 is only watching.
                world.getServer().runCommand("say DJ_SERVER_MESSAGE");
                ctx.waitFor(mc -> guestSaw(bot, "DJ_SERVER_MESSAGE"), 100);
                ctx.runOnClient(mc -> mc.player.connection.sendChat("DJ_PLAYER_MESSAGE"));
                ctx.waitFor(mc -> guestSaw(bot, "DJ_PLAYER_MESSAGE"), 100);
                ctx.runOnClient(mc -> {
                    mc.gui.hud.getChat().addClientSystemMessage(Component.literal("DJ_PRIVATE_CLIENT_MESSAGE"));
                    bot.sendChat("DJ_VIEWER_MESSAGE");
                    bot.sendChat("/me DJ_VIEWER_COMMAND");
                    bot.getConnection().send(new ServerboundPlayerInputPacket(new Input(true, false, false, false, false, false, false)));
                });
                ctx.waitTicks(12);
                ctx.runOnClient(mc -> {
                    if (guestSaw(bot, "DJ_PRIVATE_CLIENT_MESSAGE")) throw new AssertionError("client message leaked");
                    if (hostSaw(mc, "DJ_VIEWER_MESSAGE") || hostSaw(mc, "DJ_VIEWER_COMMAND"))
                        throw new AssertionError("viewer was able to send chat");
                    if (mc.options.keyUp.isDown()) throw new AssertionError("viewer was able to move host");
                });

                // Input sent before handoff must not be lost when the key stays held.
                var start = ctx.computeOnClient(mc -> mc.player.position());
                ctx.runOnClient(mc -> swap());
                ctx.waitFor(mc -> mc.options.keyUp.isDown(), 60);
                ctx.waitTicks(8);
                ctx.runOnClient(mc -> {
                    if (mc.player.position().subtract(start).horizontalDistance() < 0.05)
                        throw new AssertionError("held input did not move host");
                });

                // Simulate an unfocused host for more than vanilla's 500 ms pause timeout.
                var focus = com.mojang.blaze3d.platform.Window.class.getDeclaredField("focused");
                focus.setAccessible(true);
                boolean originalFocus = ctx.computeOnClient(mc -> focus.getBoolean(mc.getWindow()));
                boolean originalPause = ctx.computeOnClient(mc -> mc.options.pauseOnLostFocus);
                try {
                    ctx.runOnClient(mc -> {
                        mc.options.pauseOnLostFocus = true;
                        focus.setBoolean(mc.getWindow(), false);
                    });
                    Thread.sleep(800);
                    ctx.waitTicks(12);
                    ctx.runOnClient(mc -> {
                        if (mc.gui.screen() != null || mc.isPaused() || !mc.options.keyUp.isDown())
                            throw new AssertionError("unfocused host interrupted remote control");
                    });
                } finally {
                    ctx.runOnClient(mc -> {
                        focus.setBoolean(mc.getWindow(), originalFocus);
                        mc.options.pauseOnLostFocus = originalPause;
                    });
                }

                ctx.runOnClient(mc -> {
                    bot.getConnection().send(new ServerboundPlayerInputPacket(Input.EMPTY));
                    bot.sendChat("DJ_REMOTE_CHAT");
                    bot.sendChat("/me DJ_REMOTE_COMMAND");
                    bot.getConnection().send(new ServerboundChatCommandSignedPacket("me DJ_SIGNED_COMMAND", Instant.now(),
                            0L, ArgumentSignatures.EMPTY, new LastSeenMessages.Update(0, new BitSet(), (byte)0)));
                    bot.sendChat("DJ_INVALID\nCHAT");
                });
                ctx.waitFor(mc -> !mc.options.keyUp.isDown() && guestSaw(bot, "DJ_REMOTE_CHAT")
                        && guestSaw(bot, "* " + mc.player.getGameProfile().name() + " DJ_REMOTE_COMMAND")
                        && guestSaw(bot, "* " + mc.player.getGameProfile().name() + " DJ_SIGNED_COMMAND"), 140);
                ctx.runOnClient(mc -> {
                    if (!hostSaw(mc, "DJ_REMOTE_CHAT") || !hostSaw(mc, "DJ_REMOTE_COMMAND") || !hostSaw(mc, "DJ_SIGNED_COMMAND"))
                        throw new AssertionError("remote chat was not sent through host");
                    if (hostSaw(mc, "DJ_INVALID")) throw new AssertionError("invalid chat was forwarded");
                    DoubleJoin.reclaim();
                    if (mc.options.keyUp.isDown()) throw new AssertionError("key stuck after reclaim");
                    bot.sendChat("DJ_AFTER_RECLAIM");
                });
                ctx.waitTicks(12);
                ctx.runOnClient(mc -> {
                    if (hostSaw(mc, "DJ_AFTER_RECLAIM")) throw new AssertionError("reclaimed viewer could send chat");
                    if (!lan.connected()) throw new AssertionError("guest disconnected: " + lan.error());
                });
                System.out.println("DJ CONTROLS PASS: viewer isolation, held movement, focus loss, player/server chat, commands and reclaim");
            } finally {
                ctx.runOnClient(mc -> { mod.m_777(); HeadlessBots.disconnect(bot.getName()); });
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
