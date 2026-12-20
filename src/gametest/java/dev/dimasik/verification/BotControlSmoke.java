package dev.dimasik.verification;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.io.IOException;

public final class BotControlSmoke implements FabricClientGameTest {
   @Override public void runTest(ClientGameTestContext ctx) {
      try (var session = ctx.worldBuilder().create()) {
         var server = session.getServer();
         int port = server.computeOnServer(s -> {
            s.setUsesAuthentication(false);
            InetAddress loopback = InetAddress.getByName("127.0.0.1");
            int selected;
            try (ServerSocket socket = new ServerSocket(0, 1, loopback)) {
               selected = socket.getLocalPort();
            }
            s.getConnection().startTcpServerListener(loopback, selected);
            return selected;
         });
         var bot = ctx.computeOnClient(mc -> HeadlessBots.connect("HudSmokeBot", "127.0.0.1", port));
         try {
            ctx.waitFor(mc -> bot.isJoined() && bot.getPlayer() != null && mc.player != null, 280);
            server.runCommand("tp HudSmokeBot 8 -60 8 0 0");
            server.runCommand("scoreboard objectives add smoke dummy");
            server.runCommand("scoreboard players set HudSmokeBot smoke 5");
            server.runCommand("scoreboard objectives setdisplay sidebar smoke");
            ctx.runOnClient(mc -> {
               var hud = DimasikClient.m_9057().m_9049().m_2801().m_3433();
               if (!hud.m_776()) hud.m_792();
               mc.setScreenAndShow(new BotControlScreen(bot.getName()));
            });
            ctx.waitFor(mc -> mc.gui.screen() instanceof BotControlScreen screen && screen.view != null
                  && screen.view.boundWorld == bot.getWorld() && screen.view.getColorTexture() != null, 150);
            ctx.waitTicks(12);
            ctx.runOnClient(mc -> {
               var screen = (BotControlScreen)mc.gui.screen();
               if (screen.view.loggedRenderError) throw new AssertionError(screen.view.lastError);
               mc.options.keyUp.setDown(true);
               mc.player.input.keyPresses = new Input(true, false, false, false, false, false, false);
               mc.player.input.moveVector = new Vec2(0.0F, 1.0F);
               mc.player.input.tick();
               if (!mc.player.input.keyPresses.equals(Input.EMPTY) || mc.player.input.moveVector.lengthSquared() != 0.0F) {
                  throw new AssertionError("Main player received movement while bot screen was open");
               }
               mc.options.keyUp.setDown(false);
            });
            var mainStart = ctx.computeOnClient(mc -> mc.player.position());
            var botStart = bot.getPlayer().position();
            ctx.getInput().holdKeyFor(mc -> mc.keyUp, 16);
            ctx.waitTicks(4);
            var mainEnd = ctx.computeOnClient(mc -> mc.player.position());
            var botEnd = bot.getPlayer().position();
            if (mainEnd.subtract(mainStart).horizontalDistance() > 0.05) throw new AssertionError("Main player moved when W was held");
            if (botEnd.subtract(botStart).horizontalDistance() < 0.15) throw new AssertionError("Bot did not move when W was held");
            ctx.takeScreenshot("bot-hud-control-smoke");
            ctx.runOnClient(mc -> mc.setScreenAndShow(null));
            ctx.runOnClient(mc -> {
               mc.options.keyUp.setDown(true);
               mc.player.input.tick();
               if (!mc.player.input.keyPresses.forward()) throw new AssertionError("Main player movement did not resume");
               mc.options.keyUp.setDown(false);
            });
         } finally {
            ctx.runOnClient(mc -> HeadlessBots.disconnect(bot.getName()));
         }
      } catch (IOException error) {
         throw new AssertionError(error);
      }
      ctx.runOnClient(mc -> {
         var title = new net.minecraft.client.gui.screens.TitleScreen();
         mc.gui.screen = title;
         title.added();
         title.init(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      });
   }
}
