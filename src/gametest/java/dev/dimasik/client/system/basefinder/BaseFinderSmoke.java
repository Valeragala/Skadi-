package dev.dimasik.client.system.basefinder;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.BaseFinder;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.world.WaypointManager;
import dev.dimasik.client.ui.screen.Screen_8;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.ui.screen.NeoClickGuiScreen;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class BaseFinderSmoke implements FabricClientGameTest {
   private static BaseFinder module() {
      return DimasikClient.m_9057().m_9049().m_2801().getBaseFinder();
   }

   private static Setting<?> setting(String name) {
      return module().m_780().stream().filter(s -> s.m_8764().equals(name)).findFirst().orElseThrow();
   }

   private static void check(boolean value, String assertion) {
      if (!value) throw new AssertionError(assertion);
   }

   private static void click(NeoClickGuiScreen ui, int x, int y) {
      float scale = (float)field(ui, "scale");
      float cx = (float)field(ui, "originX") + 510;
      float cy = (float)field(ui, "originY") + 325;
      double factor = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
      ui.mouseClicked(new MouseButtonEvent((cx + (x - 300) * scale) / factor, (cy + (y - 275) * scale) / factor,
         new MouseButtonInfo(0, 0)), false);
   }

   private static Object field(Object ui, String name, Object... set) {
      try {
         var f = ui.getClass().getDeclaredField(name);
         f.setAccessible(true);
         if (set.length > 0) f.set(ui, set[0]);
         return f.get(ui);
      } catch (ReflectiveOperationException ex) {
         throw new AssertionError(ex);
      }
   }

   @Override
   public void runTest(ClientGameTestContext ctx) {
      try (var session = ctx.worldBuilder().create()) {
         var server = session.getServer();
         ctx.waitFor(mc -> mc.player != null, 200);
         server.runCommand("gamemode creative @a");
         server.runCommand("tp @a 0.5 50 0.5");
         ctx.waitTicks(25);
         server.runCommand("fill -6 48 -6 6 58 6 air");
         server.runCommand("fill -6 49 -6 6 49 6 stone");
         server.runCommand("tp @a 0.5 50 0.5");
         server.runCommand("setblock 3 54 0 netherite_block");
         server.runCommand("setblock -2 54 0 beacon");
         server.runCommand("setblock 2 55 0 diamond_block");
         server.runCommand("setblock 0 51 2 chest");
         server.runCommand("setblock 16 51 0 netherite_block");
         server.runCommand("setblock 1 50 1 iron_door[half=lower]");
         server.runCommand("setblock 1 51 1 iron_door[half=upper]");
         server.runCommand("summon villager 1 50 -1 {NoAI:1b}");
         ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(3,54,0)).is(Blocks.NETHERITE_BLOCK), 100);
         ctx.waitTicks(15);
         ctx.runOnClient(mc -> {
            var catalog = new BaseCatalog();
            System.out.println("BF catalog " + catalog.targets().size());
            check(catalog.targets().size() > 120, "catalog");
            var scan = new BaseScanner(catalog);
            check(scan.tick(mc.level, mc.player, 12, true, true, 1, 1000, hit -> {}).isEmpty(), "spawn filter");
            scan.reset();
            catalog.selected(Blocks.BEACON).enable(false);
            var found = new java.util.ArrayList<BaseReports.Finding>();
            for (int i=0; i<40; i++) found.addAll(scan.tick(mc.level, mc.player, 12, true, false, 1, 1000+i*200, hit -> {}));
            System.out.println("BF underground " + found);
            check(found.stream().filter(f -> f.name().equals("Незеритовый блок")).count() == 1, "range and deduplication");
            check(found.stream().noneMatch(f -> f.name().equals("Маяк") || f.pos().getY() >= 55), "filter and ceiling");
            check(found.stream().filter(f -> f.name().equals("Житель")).count() == 1, "entities");
            check(found.stream().filter(f -> f.name().equals("Железная дверь")).count() == 1, "door halves");
            var extra = new java.util.ArrayList<BaseReports.Finding>();
            for (int i=0; i<30; i++) extra.addAll(scan.tick(mc.level, mc.player, 12, false, false, 1, 11000+i*200, hit -> {}));
            check(extra.stream().anyMatch(f -> f.name().equals("Алмазный блок")), "surface toggle");
            check(BaseReports.parse(found.getFirst().line()).pos().equals(found.getFirst().pos()), "read own report");
            check(BaseReports.parse("broken") == null, "invalid record");
            check(BaseFlight.nextAnarchy(36, 36, Set.of(36,1)) == 2 && BaseFlight.nextAnarchy(2, 2, Set.of(1,2)) == -1, "cycle");
            var both = FlightRoute.plan(FlightRoute.BOTH, 2000,-2000,-2000,2000,256,mc.level.getWorldBorder(),1700,-1500);
            check(both.size() == 28 && both.getFirst().equals(new BlockPos(2000,64,-2000)), "grid " + both);
            check(both.get(12).equals(new BlockPos(1744,64,-2000)) && both.get(15).getZ() == -2000, "snake");
            var choices = (ItemListSetting)setting("Блоки");
            choices.m_7146();
            ((SliderSetting)setting("Дистанция скана")).m_823(12f);
            ((CheckboxSetting)setting("Авто-облёт")).m_823(false);
            ((CheckboxSetting)setting("Игнорировать спавн")).m_823(false);
            ((CheckboxSetting)setting("Только под землей")).m_823(true);
            ((CheckboxSetting)setting("Запись в файл")).m_823(true);
            module().m_792();
         });
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).size() >= 3, 100);
         ctx.waitTicks(15);
         ctx.runOnClient(mc -> {
            var markers = WaypointManager.m_1271().baseFinderMarkers(mc.level);
            for (BlockPos pos : new BlockPos[]{new BlockPos(3,54,0), new BlockPos(-2,54,0)}) {
               check(markers.stream().filter(marker -> marker.pos().equals(pos)).count() == 1, "distinct stable marker " + pos);
            }
            check(markers.size() == 3 && markers.stream().anyMatch(marker -> marker.name().contains("Сундук") && marker.name().contains("Дверь")),
               "touching chest and door should form one group " + markers);
         });
         var reports = new BaseReports();
         var file = reports.files().join().stream().filter(f -> f.file().getFileName().toString().equals("basefinder_lite.txt")).findFirst().orElseThrow();
         var records = reports.read(file, "маяк", 0).join();
         check(records.stream().anyMatch(r -> r.pos().equals(new BlockPos(-2,54,0))), "saved coordinates " + records);
         var gui = ctx.computeOnClient(mc -> {
            module().m_777();
            check(WaypointManager.m_1271().baseFinderMarkers(mc.level).isEmpty(), "clear automatic points");
            var neo = new NeoClickGuiScreen();
            mc.setScreenAndShow(neo);
            field(neo, "category", module().m_785());
            field(neo, "selected", module());
            return neo;
         });
         ctx.waitTicks(22);
         ctx.takeScreenshot("basefinder-neo");
         var ui = ctx.computeOnClient(mc -> {
            click(gui,650,165);
            check(mc.gui.screen() == gui && field(gui,"category") == Category.BASE_FINDER, "opening panel from ClickGUI");
            return gui;
         });
         ctx.waitTicks(10);
         ctx.takeScreenshot("basefinder-blocks");
         ctx.runOnClient(mc -> {
            click(ui,794,355);
            check(ui.getGuiScroll() < -100, "scroll track");
            ui.resetGuiScroll();
            click(ui,193,105);
         });
         ctx.waitTicks(4);
         ctx.runOnClient(mc -> {
            check(((java.util.List<?>)field(field(ui,"baseFinderPanel"),"entries")).size() == 13, "top filter");
            click(ui,45,105);
         });
         ctx.waitTicks(4);
         ctx.runOnClient(mc -> {
            click(ui,60,148);
            var choices = (ItemListSetting)setting("Блоки");
            check(!choices.m_7145("netherite_block"), "toggle card");
            var config = module().m_782();
            choices.m_7146();
            module().m_791(config);
            check(!choices.m_7145("netherite_block") && choices.m_7145("beacon"), "config round trip");
            choices.m_7146();
            ui.keyPressed(new KeyEvent(GLFW.GLFW_KEY_F, 0, GLFW.GLFW_MOD_CONTROL));
            for (char c : "маяк".toCharArray()) ui.charTyped(new CharacterEvent(c));
         });
         ctx.waitTicks(4);
         ctx.takeScreenshot("basefinder-search");
         ctx.runOnClient(mc -> {
            click(ui,60,148);
            var choices = (ItemListSetting)setting("Блоки");
            check(!choices.m_7145("beacon") && choices.m_7145("netherite_block"), "keyboard search");
            choices.m_7146();
            click(ui,320,29);
         });
         ctx.waitTicks(12);
         ctx.takeScreenshot("basefinder-files");
         ctx.runOnClient(mc -> click(ui,60,148));
         ctx.waitTicks(12);
         ctx.takeScreenshot("basefinder-records");
         ctx.runOnClient(mc -> {
            check(field(field(ui, "baseFinderPanel"),"view").toString().equals("RECORDS"), "records");
            click(ui,747,147);
            check(WaypointManager.m_1271().m_1269("Житель").isPresent(), "mark report coordinates");
            click(ui,540,29);
         });
         ctx.waitTicks(5);
         ctx.runOnClient(mc -> {
            check(field(field(ui, "baseFinderPanel"),"view").toString().equals("SETTINGS"), "settings");
            click(ui,110,167);
            check(((CheckboxSetting)setting("Авто-облёт")).m_8768(), "auto flight toggle");
            click(ui,321,74);
            for (char c : "125".toCharArray()) ui.charTyped(new CharacterEvent(c));
            ui.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ENTER, 0, 0));
            check(((SliderSetting)setting("Дистанция скана")).m_8768() == 125f, "distance");
         });
         ctx.waitTicks(6);
         ctx.takeScreenshot("basefinder-settings");
         ctx.runOnClient(mc -> {
            var classic = new Screen_8();
            mc.setScreenAndShow(classic);
            classic.openBaseFinder();
         });
         ctx.waitTicks(26);
         ctx.takeScreenshot("basefinder-classic");
         ctx.runOnClient(mc -> {
            var classic = (Screen_8)mc.gui.screen();
            classic.keyPressed(new KeyEvent(GLFW.GLFW_KEY_F, 0, GLFW.GLFW_MOD_CONTROL));
            for (char c : "beacon".toCharArray()) classic.charTyped(new CharacterEvent(c));
            check(classic.capturesKeyboardInput(), "Classic focus");
            check(((java.util.List<?>)field(field(classic,"baseFinderPanel"),"entries")).size() == 1, "Classic search");
            classic.keyPressed(new KeyEvent(GLFW.GLFW_KEY_ESCAPE,0,0));
         });
         ctx.runOnClient(mc -> mc.setScreenAndShow(null));
         System.out.println("BF MENU SCAN REPORT PASS");
         server.runCommand("setblock 0 109 0 stone");
         server.runCommand("tp @a 0.5 110 0.5");
         server.runCommand("gamemode survival @a");
         server.runCommand("item replace entity @a inventory.0 with elytra");
         server.runCommand("item replace entity @a inventory.1 with firework_rocket 64");
         ctx.waitTicks(15);
         ctx.runOnClient(mc -> {
            ((CheckboxSetting)setting("Авто-облёт")).m_823(true);
            ((CheckboxSetting)setting("Запись в файл")).m_823(false);
            ((MultiChoiceSetting)setting("Паттерн")).m_1766(FlightRoute.SNAKE);
            ((SliderSetting)setting("Мин X")).m_823(100f);
            ((SliderSetting)setting("Макс X")).m_823(100f);
            ((SliderSetting)setting("Мин Z")).m_823(0f);
            ((SliderSetting)setting("Макс Z")).m_823(100f);
            module().m_792();
         });
         ctx.waitFor(mc -> mc.player.isFallFlying() && mc.player.getX() > 12 && mc.player.getY() > 112, 240);
         ctx.runOnClient(mc -> {
            System.out.println("BF FLIGHT " + mc.player.position());
            check(mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.ELYTRA), "equip elytra");
            check(mc.player.getInventory().getItem(10).getCount() < 64, "rocket");
         });
         ctx.waitFor(mc -> mc.player.getZ() > 80, 400);
         ctx.waitFor(mc -> !module().m_776(), 1900);
         ctx.runOnClient(mc -> {
            System.out.println("BF LAND " + mc.player.position() + " hp=" + mc.player.getHealth());
            check(mc.player.onGround() && mc.player.isAlive(), "landing");
            check(!mc.options.keyJump.isDown() && !mc.options.keyShift.isDown(), "stuck input");
            System.out.println("BASEFINDER PASS");
         });
      } finally {
         ((java.util.concurrent.ExecutorService)baritone.Baritone.getExecutor()).shutdownNow();
      }
      ctx.runOnClient(mc -> {
         var title = new net.minecraft.client.gui.screens.TitleScreen();
         mc.gui.screen = title;
         title.added();
         title.init(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
      });
   }
}
