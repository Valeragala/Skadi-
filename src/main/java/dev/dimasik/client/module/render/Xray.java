package dev.dimasik.client.module.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.system.combat.AimAssistComponent;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.render.BoxHighlightRenderer;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Highlights ancient debris from block updates, resent chunks and the loaded world around the player. */
public final class Xray extends Module {
   private static final Direction[] SIDES = Direction.values();
   private static final int CHUNK_RADIUS = 8;
   private static final int SWEEP_TICKS = 40;
   private static final int CHUNKS_PER_TICK = 64;
   private static final int SECTIONS_PER_TICK = 12;
   /** Updates reach the client thread later than the packet listener. */
   private static final int UPDATE_GRACE = 40;
   /** No generator puts this much debris into one chunk, such a server fills it with fake ore. */
   private static final int FAKE_LIMIT = 48;
   /** Chunks without fakes to read before chunk data is believed. */
   private static final int CLEAN_CHUNKS = 64;
   private static final int FROM_CHUNK = -1;

   private final ColorSetting color = new ColorSetting("Цвет", false, 0xFFA67554);
   private final CheckboxSetting lines = new CheckboxSetting("Линии", false);
   /** Known debris with the tick of the update that revealed it, or FROM_CHUNK. */
   private final Map<BlockPos, Integer> debris = new HashMap<>();
   private final Set<BlockPos> debrisView = Collections.unmodifiableSet(debris.keySet());

   /** Live, read-only view for client tick listeners in the current dimension. */
   public Set<BlockPos> debrisPositions() {
      return currentLevel == f_11537.level ? debrisView : Set.of();
   }

   private final ConcurrentLinkedQueue<BlockUpdate> pending = new ConcurrentLinkedQueue<>();
   private final ArrayDeque<ChunkPos> chunks = new ArrayDeque<>();
   private final AhEvent2<AntiServerSwapEvent> packetListener = event -> onPacket(event.m_5619());
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AimAssistEvent3> renderListener = this::onRender;
   private ClientLevel currentLevel;
   private int ticks, nextSweep, scanned;
   private boolean fakes, trusted;
   private int pendingNotifications;
   private long lastNotificationTime;

   public Xray() {
      super("Xray", "Подсвечивает древние обломки из обновлений блоков и загруженных чанков", Category.RENDER);
      this.m_795(color, lines);
      // Also fires when the server resends a loaded chunk, e.g. after a large explosion.
      ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
         if (m_776() && level == currentLevel && !fakes) chunks.addFirst(chunk.getPos());
      });
   }

   @Override
   public void m_778() {
      reset();
      super.m_778();
   }

   @Override
   public void m_732() {
      reset();
      super.m_732();
   }

   private void reset() {
      debris.clear();
      pending.clear();
      chunks.clear();
      ticks = nextSweep = scanned = 0;
      fakes = trusted = false;
      pendingNotifications = 0;
      lastNotificationTime = 0L;
      currentLevel = f_11537.level;
   }

   private static boolean isDebris(BlockState state) {
      return state.is(Blocks.ANCIENT_DEBRIS);
   }

   private void onPacket(Packet<?> packet) {
      if (packet instanceof ClientboundBundlePacket bundle) {
         bundle.subPackets().forEach(this::onPacket);
      } else if (packet instanceof ClientboundSectionBlocksUpdatePacket section) {
         section.runUpdates((pos, state) -> pending.add(new BlockUpdate(pos.immutable(), isDebris(state))));
      } else if (packet instanceof ClientboundBlockUpdatePacket block) {
         pending.add(new BlockUpdate(block.getPos().immutable(), isDebris(block.getBlockState())));
      }
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.level == null || f_11537.player == null) {
         reset();
         return;
      }
      if (currentLevel != f_11537.level) {
         reset();
         return;
      }
      ticks++;
      BlockUpdate update;
      while ((update = pending.poll()) != null) {
         if (!update.isDebris()) {
            debris.remove(update.pos());
         } else if (debris.put(update.pos(), ticks) == null) {
            pendingNotifications++;
         }
      }
      scanChunks();
      if (ticks % 20 == 0) debris.entrySet().removeIf(entry -> isGone(entry.getKey(), entry.getValue()));
      long now = System.currentTimeMillis();
      if (pendingNotifications > 0 && now - lastNotificationTime > 1000L) {
         ArrowSwapComponent.m_1784("Xray",
            Component.literal("Найдено древних обломков: " + pendingNotifications + " (всего: " + debris.size() + ")"),
            color.m_8768(), HudMode.OTHER);
         pendingNotifications = 0;
         lastNotificationTime = now;
      }
   }

   /** Resent chunks go first, then a sweep over everything loaded nearby. With fakes around only updates are reliable. */
   private void scanChunks() {
      if (fakes) return;
      ChunkPos here = f_11537.player.chunkPosition();
      boolean clean = scanned >= CLEAN_CHUNKS;
      if (clean && !trusted || chunks.isEmpty() && ticks >= nextSweep) {
         trusted = clean;
         nextSweep = ticks + SWEEP_TICKS;
         chunks.clear();
         ChunkPos.rangeClosed(here, CHUNK_RADIUS).sorted(Comparator.comparingInt(here::distanceSquared)).forEach(chunks::add);
      }
      int sections = 0;
      for (int n = 0; n < CHUNKS_PER_TICK && sections < SECTIONS_PER_TICK && !chunks.isEmpty(); n++) {
         ChunkPos pos = chunks.remove();
         LevelChunk chunk = currentLevel.getChunkSource().getChunk(pos.x(), pos.z(), ChunkStatus.FULL, false);
         if (chunk == null || pos.getChessboardDistance(here) > CHUNK_RADIUS) continue;
         scanned++;
         sections += scan(chunk);
      }
   }

   /** Reads the sections that mention debris in their palette and returns their number. */
   private int scan(LevelChunk chunk) {
      LevelChunkSection[] sections = chunk.getSections();
      int read = 0, found = 0;
      for (int index = 0; index < sections.length; index++) {
         LevelChunkSection section = sections[index];
         if (section.hasOnlyAir() || !section.maybeHas(Xray::isDebris)) continue;
         read++;
         int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
         for (int cell = 0; cell < SectionPos.SECTION_BLOCK_COUNT; cell++) {
            int x = cell & 15, z = cell >> 4 & 15, y = cell >> 8;
            if (!isDebris(section.getBlockState(x, y, z))) continue;
            BlockPos pos = chunk.getPos().getBlockAt(x, bottom + y, z);
            if (debris.containsKey(pos)) continue;
            found++;
            if (trusted) {
               debris.put(pos, FROM_CHUNK);
               pendingNotifications++;
            }
         }
      }
      if (found > FAKE_LIMIT) {
         fakes = true;
         trusted = false;
         chunks.clear();
         debris.values().removeIf(tick -> tick == FROM_CHUNK);
         pendingNotifications = Math.min(pendingNotifications, debris.size());
      }
      return read;
   }

   private boolean isGone(BlockPos pos, int tick) {
      if (isDebris(currentLevel.getBlockState(pos))) return false;
      if (tick == FROM_CHUNK) return true;
      // A resent chunk masks closed debris again, so only an open cell disproves an update. A fresh one may not be applied yet.
      if (fakes || ticks - tick <= UPDATE_GRACE) return false;
      for (Direction side : SIDES) if (isOpen(pos.relative(side))) return true;
      return isOpen(pos);
   }

   /** Unloaded chunks read as void air. */
   private boolean isOpen(BlockPos pos) {
      BlockState state = currentLevel.getBlockState(pos);
      return !state.is(Blocks.VOID_AIR) && !state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
   }

   private void onRender(AimAssistEvent3 event) {
      if (f_11537.level == null || f_11537.player == null || currentLevel != f_11537.level || debris.isEmpty()) return;
      Vec3 cameraPos = event.m_5010();
      int highlightColor = 0xFF000000 | color.m_8768() & 0xFFFFFF;
      VertexConsumer boxes = event.m_5008().m_881(AimAssistComponent.f_3818);
      for (BlockPos pos : debrisView) {
         BoxHighlightRenderer.draw(event.m_5006(), boxes, cameraPos, new AABB(pos), highlightColor);
      }
      if (!lines.m_8768()) return;

      Camera camera = f_11537.gameRenderer.mainCamera();
      Vec3 start = new Vec3(0.0, 0.0, 0.15)
         .xRot((float)-Math.toRadians(camera.xRot()))
         .yRot((float)-Math.toRadians(camera.yRot()));
      VertexConsumer tracers = event.m_5008().m_881(AimAssistComponent.f_3816);
      for (BlockPos pos : debrisView) {
         Vec3 target = Vec3.atCenterOf(pos).subtract(cameraPos);
         AimAssistUtils.m_6086(event.m_5006().last(), tracers,
            (float)start.x, (float)start.y, (float)start.z,
            (float)target.x, (float)target.y, (float)target.z, highlightColor);
      }
   }

   private record BlockUpdate(BlockPos pos, boolean isDebris) {}
}
