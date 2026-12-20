package dev.dimasik.client.system.basefinder;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.BaseFinder;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.world.WaypointManager;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;

public final class BaseFinderMarkerSmoke implements FabricClientGameTest {
   private static BaseFinder module() {
      return DimasikClient.m_9057().m_9049().m_2801().getBaseFinder();
   }

   private static Object setting(String name) {
      return module().m_780().stream().filter(s -> s.m_8764().equals(name)).findFirst().orElseThrow();
   }

   private static void check(boolean value, String message) {
      if (!value) throw new AssertionError(message);
   }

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
         ctx.waitTicks(20);
         var first = new BlockPos(3, 54, 0);
         var second = new BlockPos(-2, 54, 0);
         var third = new BlockPos(0, 51, 2);
         ctx.runOnClient(mc -> {
            var choices = (ItemListSetting)setting("Блоки");
            choices.m_7146();
            ((SliderSetting)setting("Дистанция скана")).m_823(12f);
            ((CheckboxSetting)setting("Авто-облёт")).m_823(false);
            ((CheckboxSetting)setting("Игнорировать спавн")).m_823(false);
            ((CheckboxSetting)setting("Только под землей")).m_823(true);
            ((CheckboxSetting)setting("Запись в файл")).m_823(false);
            WaypointManager.m_1271().m_1262("base", new BlockPos(10, 50, 10));
            module().m_792();
         });
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).size() >= 2, 120);
         ctx.runOnClient(mc -> {
            var positions = WaypointManager.m_1271().baseFinderMarkers(mc.level).stream().map(w -> w.pos()).collect(Collectors.toSet());
            check(positions.containsAll(Set.of(first, second)), "first findings: " + positions);
         });
         server.runCommand("setblock 0 51 2 chest");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream().anyMatch(w -> w.pos().equals(third)), 120);
         ctx.waitTicks(40);
         ctx.runOnClient(mc -> {
            var markers = WaypointManager.m_1271().baseFinderMarkers(mc.level);
            check(markers.size() == 3, "expected three stable markers: " + markers);
            check(markers.stream().map(w -> w.pos()).collect(Collectors.toSet()).equals(Set.of(first, second, third)), "marker positions changed");
            check(WaypointManager.m_1271().m_1269("base").orElseThrow().pos().equals(new BlockPos(10, 50, 10)), "existing waypoint changed");
         });
         // Two findings are separated by five blocks. Two new blocks join them;
         // removing one splits the marker and replacing one updates the group name.
         server.runCommand("setblock 0 54 0 diamond_block");
         server.runCommand("setblock 1 54 0 diamond_block");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.name().contains("Алмазный блок ×2") && marker.name().contains("Маяк") && marker.name().contains("Незеритовый блок")), 160);
         server.runCommand("setblock 0 54 0 air");
         ctx.waitFor(mc -> {
            var markers = WaypointManager.m_1271().baseFinderMarkers(mc.level);
            return markers.size() == 3 && markers.stream().anyMatch(marker -> marker.name().contains("Алмазный блок") && marker.name().contains("Незеритовый блок"));
         }, 160);
         server.runCommand("setblock 0 54 0 diamond_block");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.name().contains("Алмазный блок ×2") && marker.name().contains("Маяк") && marker.name().contains("Незеритовый блок")), 160);
         server.runCommand("setblock 0 54 0 stone");
         server.runCommand("setblock 1 54 0 stone");
         ctx.waitFor(mc -> {
            var markers = WaypointManager.m_1271().baseFinderMarkers(mc.level);
            return markers.size() == 3 && markers.stream().anyMatch(marker -> marker.pos().equals(first))
               && markers.stream().anyMatch(marker -> marker.pos().equals(second));
         }, 160);
         ctx.waitFor(mc -> mc.level.getBlockState(new BlockPos(0,54,0)).is(net.minecraft.world.level.block.Blocks.STONE)
            && mc.level.getBlockState(new BlockPos(1,54,0)).is(net.minecraft.world.level.block.Blocks.STONE), 100);
         ctx.waitTicks(30);
         ctx.runOnClient(mc -> {
            var markers = WaypointManager.m_1271().baseFinderMarkers(mc.level);
            check(markers.size() == 3 && markers.stream().noneMatch(marker -> marker.name().contains("Алмазный")),
               "removed blocks must not reappear: " + markers);
         });
         server.runCommand("setblock 3 54 0 diamond_block");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.pos().equals(first) && marker.name().equals("Алмазный блок")), 160);
         server.runCommand("setblock 3 54 0 netherite_block");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.pos().equals(first) && marker.name().equals("Незеритовый блок")), 160);
         ctx.runOnClient(mc -> {
            var choices = (ItemListSetting)setting("Блоки");
            choices.m_8768().stream().filter(entry -> entry.m_1181().equals("netherite_block"))
               .findFirst().orElseThrow().m_1183(false);
            module().refreshFilter();
         });
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .noneMatch(marker -> marker.pos().equals(first)), 160);
         ctx.runOnClient(mc -> {
            var choices = (ItemListSetting)setting("Блоки");
            choices.m_8768().stream().filter(entry -> entry.m_1181().equals("netherite_block"))
               .findFirst().orElseThrow().m_1183(true);
            module().refreshFilter();
         });
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.pos().equals(first) && marker.name().equals("Незеритовый блок")), 160);
         server.runCommand("fill 5 50 3 10 50 20 stone");
         server.runCommand("fill 5 51 3 10 51 20 sand");
         server.runCommand("tp @a 0.5 50 0.5 0 0");
         ctx.runOnClient(mc -> {
            ((SliderSetting)setting("Дистанция скана")).m_823(32f);
            ((SliderSetting)setting("Макс. меток")).m_823(3f);
         });
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.name().equals("Песок ×108")), 200);
         ctx.waitTicks(30);
         ctx.takeScreenshot("basefinder-marker-limit");
         ctx.runOnClient(mc -> {
            int rendered;
            try {
               var field = WaypointManager.class.getDeclaredField("baseFinderRendered");
               field.setAccessible(true);
               rendered = field.getInt(WaypointManager.m_1271());
            } catch (ReflectiveOperationException e) {
               throw new AssertionError(e);
            }
            check(rendered > 0 && rendered <= 3, "visible markers limit: " + rendered);
            var groups = WaypointManager.m_1271().baseFinderMarkers(mc.level);
            check(groups.size() == 4, "adjacent sand should have one marker: " + groups);
            var sand = groups.stream().filter(marker -> marker.name().equals("Песок ×108")).findFirst().orElseThrow();
            check(sand.pos().getY() == 51 && sand.pos().getX() >= 5 && sand.pos().getX() <= 10
               && sand.pos().getZ() >= 3 && sand.pos().getZ() <= 20, "sand anchor " + sand);
            module().m_777();
            check(WaypointManager.m_1271().baseFinderMarkers(mc.level).isEmpty(), "automatic markers remain after disable");
            check(WaypointManager.m_1271().m_1269("base").isPresent(), "saved waypoint removed");
            var waypoints = WaypointManager.m_1271();
            waypoints.addBaseFinderMarker(mc.level, new BlockPos(15, 50, 0), "Обсидиан", 35);
            waypoints.addBaseFinderMarker(mc.level, new BlockPos(19, 50, 0), "Обсидиан", 35);
            check(waypoints.baseFinderMarkers(mc.level).size() == 2, "separate groups");
            waypoints.addBaseFinderMarker(mc.level, new BlockPos(17, 50, 0), "Обсидиан", 35);
            var merged = waypoints.baseFinderMarkers(mc.level);
            check(merged.size() == 1 && merged.getFirst().pos().equals(new BlockPos(15, 50, 0))
               && merged.getFirst().name().equals("Обсидиан ×3"), "bridge across chunk boundary: " + merged);
            waypoints.addBaseFinderMarker(mc.level, new BlockPos(21, 51, 1), "Сундук", 75);
            waypoints.addBaseFinderMarker(mc.level, new BlockPos(21, 51, 1), "Сундук", 75);
            merged = waypoints.baseFinderMarkers(mc.level);
            check(merged.size() == 1 && merged.getFirst().name().equals("Обсидиан ×3, Сундук")
               && merged.getFirst().pos().equals(new BlockPos(15, 50, 0)), "diagonal, mixed and duplicate: " + merged);
            waypoints.clearBaseFinderMarkers();
            module().m_792();
         });
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.name().equals("Песок ×108")), 200);
         server.runCommand("summon minecraft:villager 1 50 1 {NoAI:1b,Tags:[\"basefinder_test\"]}");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.name().equals("Житель") && marker.pos().equals(new BlockPos(1, 50, 1))), 160);
         server.runCommand("tp @e[tag=basefinder_test] 4 50 1");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .anyMatch(marker -> marker.name().equals("Житель") && marker.pos().equals(new BlockPos(4, 50, 1))), 160);
         server.runCommand("kill @e[tag=basefinder_test]");
         ctx.waitFor(mc -> WaypointManager.m_1271().baseFinderMarkers(mc.level).stream()
            .noneMatch(marker -> marker.name().equals("Житель")), 160);
         ctx.runOnClient(mc -> {
            module().m_777();
            check(WaypointManager.m_1271().m_1269("base").isPresent(), "saved waypoint lost");
            System.out.println("BASEFINDER MARKERS PASS");
         });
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
