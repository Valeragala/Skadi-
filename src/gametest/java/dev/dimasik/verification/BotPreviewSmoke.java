package dev.dimasik.verification;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.HeadlessBots;
import dev.dimasik.client.system.bot.net.BotAttach;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

/**
 * The live bot screen in the Bots tab of both ClickGUI styles: a click on the nickname slides it out, it shows the bot's
 * world, HUD and open container, it goes away with the menu, and nothing of the bot lands in the main chat.
 */
public final class BotPreviewSmoke implements FabricClientGameTest {
   private static final String BOT = "PreviewBot";

   @Override
   public void runTest(ClientGameTestContext ctx) {
      ctx.getInput().resizeWindow(1920, 1080);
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
         if (BotAttach.isMirrorChat()) throw new AssertionError("Bot chat is mirrored by default");
         BotClient bot = ctx.computeOnClient(mc -> {
            HeadlessBots.add(BOT);
            HeadlessBots.add("OfflineBot");
            return HeadlessBots.connect(BOT, "127.0.0.1", port);
         });
         try {
            ctx.waitFor(mc -> bot.isJoined() && bot.getPlayer() != null && mc.player != null, 400);
            server.runCommand("gamerule show_death_messages false");
            server.runCommand("time set day");
            server.runCommand("tp " + BOT + " 8 -60 8 -45 12");
            server.runCommand("fill 12 -60 12 16 -57 16 minecraft:gold_block outline");
            server.runCommand("summon minecraft:cow 11 -60 14");
            server.runCommand("give " + BOT + " minecraft:diamond_sword");
            server.runCommand("give " + BOT + " minecraft:golden_apple 12");
            server.runCommand("scoreboard objectives add smoke dummy \"Анархия-101\"");
            server.runCommand("scoreboard players set " + BOT + " smoke 5");
            server.runCommand("scoreboard objectives setdisplay sidebar smoke");
            for (int i = 1; i <= 3; i++) {
               server.runCommand("tellraw " + BOT + " [{\"text\":\"► \",\"color\":\"red\"},{\"text\":\"Нужно отыграть \"},{\"text\":\"" + i
                  + " м.\",\"color\":\"aqua\"},{\"text\":\" для того чтобы пользоваться командами на этом сервере\"}]");
            }
            ctx.waitTicks(20);
            if (bot.getChatLog().stream().noneMatch(line -> line.text().getString().contains("Нужно отыграть"))) {
               throw new AssertionError("The bot did not receive the test message");
            }
            List<String> leaked = ctx.computeOnClient(BotPreviewSmoke::mainChat);
            System.out.println("[BotPreviewSmoke] main chat: " + leaked);
            if (leaked.stream().anyMatch(line -> line.contains("Нужно отыграть") || line.contains("[бот ") || line.contains("[" + BOT + "]"))) {
               throw new AssertionError("Bot messages reached the main chat: " + leaked);
            }

            var screens = ctx.computeOnClient(mc -> DimasikClient.m_9057().m_9053());
            this.check(ctx, server, bot, screens.neoClickGui(), "category", "neo");
            this.check(ctx, server, bot, screens.m_2276(), "f_29415", "classic");
         } finally {
            ctx.runOnClient(mc -> HeadlessBots.disconnect(BOT));
         }
         // Closing the world deadlocks the test threads when the server is behind and has no idle time in its tick.
         server.runOnServer(s -> set(s, "nextTickTimeNanos", Util.getNanos()));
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

   private void check(ClientGameTestContext ctx, net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext server,
                      BotClient bot, Screen menu, String categoryField, String label) {
      ctx.runOnClient(mc -> mc.setScreenAndShow(menu));
      ctx.waitTicks(5);
      ctx.runOnClient(mc -> set(menu, categoryField, Category.BOTS));
      ctx.waitTicks(25);
      ctx.takeScreenshot("bot-preview-" + label + "-closed");
      ctx.runOnClient(mc -> clickRow(menu, BOT));
      ctx.waitTicks(3);
      ctx.takeScreenshot("bot-preview-" + label + "-sliding");
      ctx.waitFor(mc -> (boolean)get(preview(menu), "pictureReady"), 100);
      ctx.waitTicks(60);
      ctx.runOnClient(mc -> {
         if ((float)call(preview(menu), "reveal") < 1.0F) throw new AssertionError(label + ": the pane did not open");
         var view = (dev.dimasik.client.system.bot.view.BotWorldView)get(preview(menu), "view");
         if (view.loggedRenderError) throw new AssertionError(label + ": " + view.lastError);
         if (mc.gui.screen() != menu) throw new AssertionError(label + ": the menu was replaced by another screen");
      });
      ctx.takeScreenshot("bot-preview-" + label + "-world");

      server.runCommand("setblock 8 -60 10 minecraft:chest");
      server.runOnServer(s -> {
         var player = s.getPlayerList().getPlayerByName(BOT);
         player.openMenu(new net.minecraft.world.SimpleMenuProvider(
            (id, inventory, owner) -> net.minecraft.world.inventory.ChestMenu.sixRows(id, inventory),
            net.minecraft.network.chat.Component.literal("Аукцион")));
      });
      ctx.waitTicks(20);
      ctx.takeScreenshot("bot-preview-" + label + "-container");
      server.runOnServer(s -> s.getPlayerList().getPlayerByName(BOT).closeContainer());
      ctx.waitTicks(10);

      ctx.runOnClient(mc -> clickRow(menu, "OfflineBot"));
      ctx.waitTicks(10);
      ctx.takeScreenshot("bot-preview-" + label + "-offline");
      ctx.runOnClient(mc -> clickRow(menu, BOT));
      ctx.waitFor(mc -> (boolean)get(preview(menu), "pictureReady"), 100);
      ctx.runOnClient(mc -> menu.onClose());
      ctx.waitFor(mc -> mc.gui.screen() != menu, 100);
      ctx.runOnClient(mc -> {
         if (get(preview(menu), "view") != null) throw new AssertionError(label + ": the bot view survived the menu");
         if (bot.getWorld().getRenderListener() != null) throw new AssertionError(label + ": the bot world still has a listener");
      });
      ctx.waitTicks(10);
   }

   /** Clicks the bot's row through the panel's own hit areas, exactly where its nickname is drawn. */
   private static void clickRow(Screen menu, String bot) {
      Object panel = get(menu, "botsPanel");
      List<String> names = HeadlessBots.savedBots().stream().map(saved -> saved.name()).toList();
      float row = 0;
      float x = 0;
      int index = names.indexOf(bot);
      for (Object hit : (List<?>)get(panel, "hits")) {
         if ((float)get(hit, "h") == 48.0F && index-- == 0) {
            x = (float)get(hit, "x") + 40.0F;
            row = (float)get(hit, "y") + 14.0F;
         }
      }
      if (x == 0) throw new AssertionError("No row for " + bot);
      call(panel, "click", x, row, 0);
   }

   private static Object preview(Screen menu) {
      return call(get(menu, "botsPanel"), "preview");
   }

   private static List<String> mainChat(Minecraft mc) {
      List<?> messages = (List<?>)get(mc.gui.hud.getChat(), "allMessages");
      return messages.stream().map(message -> ((net.minecraft.network.chat.Component)call(message, "content")).getString()).toList();
   }

   private static Object get(Object owner, String name) {
      try {
         Field field = field(owner.getClass(), name);
         return field.get(owner);
      } catch (ReflectiveOperationException error) {
         throw new AssertionError(error);
      }
   }

   private static void set(Object owner, String name, Object value) {
      try {
         field(owner.getClass(), name).set(owner, value);
      } catch (ReflectiveOperationException error) {
         throw new AssertionError(error);
      }
   }

   private static Field field(Class<?> type, String name) throws NoSuchFieldException {
      for (Class<?> owner = type; owner != null; owner = owner.getSuperclass()) {
         try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
         } catch (NoSuchFieldException ignored) {
            // look in the parent
         }
      }
      throw new NoSuchFieldException(type.getName() + "." + name);
   }

   private static Object call(Object owner, String name, Object... args) {
      try {
         for (Method method : owner.getClass().getDeclaredMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == args.length) {
               method.setAccessible(true);
               return method.invoke(owner, args);
            }
         }
         throw new NoSuchMethodException(owner.getClass().getName() + "." + name);
      } catch (ReflectiveOperationException error) {
         throw new AssertionError(error);
      }
   }
}
