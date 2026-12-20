package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.BooleanSetting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.basefinder.BaseCatalog;
import dev.dimasik.client.system.basefinder.BaseFlight;
import dev.dimasik.client.system.basefinder.BaseReports;
import dev.dimasik.client.system.basefinder.BaseReports.Finding;
import dev.dimasik.client.system.basefinder.BaseScanner;
import dev.dimasik.client.system.basefinder.FlightRoute;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.bot.util.BotAnarchyUtil;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.movement.AirStuckEvent2;
import dev.dimasik.client.system.world.WaypointManager;
import dev.dimasik.client.ui.screen.ClickGuiHost;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.level.ChunkPos;

public final class BaseFinder extends Module {
   private final BaseCatalog catalog = new BaseCatalog();
   private final BaseScanner scanner = new BaseScanner(catalog);
   private final BaseReports reports = new BaseReports();
   private final BooleanSetting menu = new BooleanSetting("Открыть меню").m_1472().m_1474(this::openMenu);
   private final SliderSetting distance = new SliderSetting("Дистанция скана", 256, 10, 256).m_828(1);
   private final SliderSetting markerLimit = new SliderSetting("Макс. меток", 12, 1, 40).m_828(1);
   private final CheckboxSetting underground = new CheckboxSetting("Только под землей", true);
   private final CheckboxSetting ignoreSpawn = new CheckboxSetting("Игнорировать спавн", false);
   private final CheckboxSetting save = new CheckboxSetting("Запись в файл", true);
   private final CheckboxSetting autoFly = new CheckboxSetting("Авто-облёт", false);
   private final MultiChoiceSetting pattern = new MultiChoiceSetting("Паттерн",
      new ModuleEntry(FlightRoute.CROSS), new ModuleEntry(FlightRoute.SNAKE), new ModuleEntry(FlightRoute.BOTH)).m_822(autoFly::m_8768);
   private final CheckboxSetting changeServers = new CheckboxSetting("Смена анархий", true).m_822(autoFly::m_8768);
   private final CheckboxSetting rtp = new CheckboxSetting("Авто /rtp", true).m_822(autoFly::m_8768);
   private final CheckboxSetting buy = new CheckboxSetting("Автопокупка ракет", false).m_822(autoFly::m_8768);
   private final SliderSetting maxPrice = new SliderSetting("Макс. цена за ракету", 1000, 1, 50000).m_828(1)
      .m_822(() -> autoFly.m_8768() && buy.m_8768());
   private final SliderSetting maxAnarchy = new SliderSetting("Макс анархия", 36, 1, 100).m_828(1)
      .m_822(() -> autoFly.m_8768() && changeServers.m_8768());
   private final SliderSetting minX = coordinate("Мин X", -2000), maxX = coordinate("Макс X", 2000);
   private final SliderSetting minZ = coordinate("Мин Z", -2000), maxZ = coordinate("Макс Z", 2000);
   private final AhEvent2<AhEvent3> tick = event -> update();
   private final AhEvent2<AirStuckEvent2> session = event -> {
      if (f_11537.level == null) disconnect();
   };
   private final AhEvent2<AntiServerSwapEvent> packets = event -> onPacket(event.m_5619());
   private record ChangedBlock(ClientLevel level, BlockPos pos) {}
   private record ChangedChunk(ClientLevel level, ChunkPos pos) {}
   private final ConcurrentLinkedQueue<ChangedBlock> changedBlocks = new ConcurrentLinkedQueue<>();
   private final ConcurrentLinkedQueue<ChangedChunk> changedChunks = new ConcurrentLinkedQueue<>();
   private volatile ClientLevel level;
   private BaseFlight flight;
   private int anarchy = -1;
   private Finding best;
   private int pending;
   private long lastNotice;

   public BaseFinder() {
      super("BaseFinder", "Поиск баз по блокам и сущностям, журнал координат и облёт на элитрах", Category.MISC);
      m_795(menu, distance, markerLimit, underground, ignoreSpawn, save, autoFly, maxAnarchy, pattern, rtp, changeServers,
         minX, maxX, minZ, maxZ, buy, maxPrice, catalog.setting());
      ClientChunkEvents.CHUNK_LOAD.register((loadedLevel, chunk) -> {
         if (m_776() && loadedLevel == level) changedChunks.add(new ChangedChunk(loadedLevel, chunk.getPos()));
      });
   }

   private SliderSetting coordinate(String label, int value) {
      return new SliderSetting(label, value, -30000, 30000).m_828(100).m_822(autoFly::m_8768);
   }

   private void openMenu() {
      if (f_11537.gui.screen() instanceof ClickGuiHost gui) gui.openBaseFinder();
   }

   public BaseCatalog catalog() {
      return catalog;
   }

   public BaseReports reports() {
      return reports;
   }

   public void refreshFilter() {
      scanner.restartSweep();
   }

   @Override
   public void m_732() {
      disconnect();
   }

   private void disconnect() {
      if (level != null || flight != null) {
         resetScan();
         level = null;
         anarchy = -1;
         flight = null;
         reports.clearCycle();
      }
   }

   private void resetScan() {
      scanner.reset();
      changedBlocks.clear();
      changedChunks.clear();
      best = null;
      lastNotice = pending = 0;
      WaypointManager.m_1271().clearBaseFinderMarkers();
   }

   private void message(String text) {
      if (f_11537.player != null) f_11537.player.sendSystemMessage(Component.literal("§6[BaseFinder] §f" + text));
   }

   private void onChat(ClientboundSystemChatPacket chat) {
      if (flight != null && BotAttach.shouldDispatch(this)) flight.onChat(chat.content().getString());
   }

   private void onPacket(Packet<?> packet) {
      if (!BotAttach.shouldDispatch(this)) return;
      if (packet instanceof ClientboundBundlePacket bundle) {
         bundle.subPackets().forEach(this::onPacket);
      } else if (packet instanceof ClientboundBlockUpdatePacket update) {
         ClientLevel source = level;
         if (source != null) changedBlocks.add(new ChangedBlock(source, update.getPos().immutable()));
      } else if (packet instanceof ClientboundSectionBlocksUpdatePacket update) {
         ClientLevel source = level;
         if (source != null) update.runUpdates((pos, state) -> changedBlocks.add(new ChangedBlock(source, pos.immutable())));
      } else if (packet instanceof ClientboundSystemChatPacket chat) {
         f_11537.execute(() -> onChat(chat));
      }
   }

   private void update() {
      if (!BotAttach.shouldDispatch(this) || f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) return;
      long now = System.currentTimeMillis();
      int current = BotAnarchyUtil.getCurrentAnarchy();
      if (level != f_11537.level || current != anarchy && current > 0) {
         if (flight != null && !flight.expectsTransition()) stopFlight("Мир изменился. Облёт остановлен.");
         level = f_11537.level;
         anarchy = current;
         resetScan();
      }
      if (reports.takeError()) message("§cНе удалось сохранить отчёт. Проверьте журнал клиента.");
      int radius = Math.clamp(distance.m_8768().intValue(), 10, 256);
      WaypointManager.m_1271().setBaseFinderMarkerLimit(markerLimit.m_8768().intValue());
      WaypointManager.m_1271().setBaseFinderMarkerRange(radius);
      var dirty = new ArrayList<BlockPos>();
      var chunks = new HashSet<ChunkPos>();
      for (int i = 0; i < 2048; i++) {
         ChangedBlock change = changedBlocks.poll();
         if (change == null) break;
         if (change.level() == level) {
            dirty.add(change.pos());
            chunks.add(new ChunkPos(change.pos().getX() >> 4, change.pos().getZ() >> 4));
         }
      }
      for (int i = 0; i < 128; i++) {
         ChangedChunk change = changedChunks.poll();
         if (change == null) break;
         if (change.level() == level) chunks.add(change.pos());
      }
      WaypointManager.m_1271().refreshBaseFinderMarkers(level, dirty, 256,
         (pos, name) -> scanner.validFinding(level, f_11537.player, pos, name, underground.m_8768(), ignoreSpawn.m_8768()),
         pos -> { scanner.invalidate(pos); chunks.add(new ChunkPos(pos.getX() >> 4, pos.getZ() >> 4)); });
      scanner.prioritize(chunks);
      if (autoFly.m_8768()) {
         if (flight == null) {
            reports.clearCycle();
            flight = new BaseFlight(this::message, this::resetScan);
         }
         var options = new BaseFlight.Options(pattern.m_7564().m_1181(), minX.m_8768().intValue(), maxX.m_8768().intValue(),
            minZ.m_8768().intValue(), maxZ.m_8768().intValue(), radius, rtp.m_8768(), changeServers.m_8768(),
            maxAnarchy.m_8768().intValue(), buy.m_8768() ? maxPrice.m_8768().intValue() : 0);
         flight.tick(options, current, now);
         if (flight.finished()) {
            if (save.m_8768()) reports.finishCycle();
            m_777();
            return;
         }
         if (flight.error() != null) stopFlight(flight.error());
         else if (!flight.scanning()) return;
      } else if (flight != null) {
         stopFlight("Облёт остановлен.");
      }

      var batch = scanner.tick(level, f_11537.player, radius, underground.m_8768(), ignoreSpawn.m_8768(), anarchy, now,
         hit -> ArrowSwapComponent.m_1784("BaseFinder", Component.literal(hit.name() + " §7" + hit.coords()), -1, HudMode.OTHER),
         entities -> WaypointManager.m_1271().setBaseFinderEntities(level, entities));
      if (save.m_8768()) reports.save(batch, flight != null);
      for (Finding hit : batch) {
         if (!hit.type().equals("Блок")) continue;
         WaypointManager.m_1271().addBaseFinderMarker(level, hit.pos(), hit.name(), hit.tier());
         pending++;
         if (best == null || hit.tier() > best.tier()) best = hit;
      }
      if (best != null && now - lastNotice >= 1000) {
         message("§e" + best.name() + " §7" + best.coords() + (pending > 1 ? " §f(ещё " + (pending - 1) + ")" : ""));
         lastNotice = now;
         best = null;
         pending = 0;
      }
   }

   private void stopFlight(String reason) {
      message(reason);
      flight = null;
      autoFly.m_823(false);
      reports.clearCycle();
   }
}
