package dev.dimasik.client.system.basefinder;

import dev.dimasik.client.system.basefinder.BaseReports.Finding;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

/** A sweep only touches loaded chunks on the game thread. Skip irrelevant palettes before visiting any cells. */
public final class BaseScanner {
   private final BaseCatalog catalog;
   private final ArrayDeque<ChunkPos> queue = new ArrayDeque<>();
   private final Long2ObjectOpenHashMap<BitSet> logged = new Long2ObjectOpenHashMap<>();
   private final Map<UUID, Long> entities = new HashMap<>();
   private int sectionIndex, cell;
   private long nextSweep, nextEntities;
   private ChunkPos center;
   private int lastRadius;

   public BaseScanner(BaseCatalog catalog) {
      this.catalog = catalog;
   }

   public void reset() {
      logged.clear();
      entities.clear();
      nextEntities = 0;
      restartSweep();
   }

   public void restartSweep() {
      queue.clear();
      sectionIndex = cell = 0;
      nextSweep = 0;
   }

   /** Allow a changed position to be detected again, including a different matching block. */
   public void invalidate(BlockPos pos) {
      long key = SectionPos.asLong(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
      BitSet seen = logged.get(key);
      if (seen != null) {
         int cell = (pos.getY() & 15) << 8 | (pos.getZ() & 15) << 4 | (pos.getX() & 15);
         seen.clear(cell);
         if (seen.isEmpty()) logged.remove(key);
      }
   }

   public void prioritize(Collection<ChunkPos> changed) {
      if (changed.isEmpty()) return;
      sectionIndex = cell = 0;
      for (ChunkPos chunk : changed) queue.addFirst(chunk);
      nextSweep = 0;
   }

   /** Unloaded chunks are unknown and must not erase stored findings. */
   public boolean validFinding(ClientLevel world, LocalPlayer player, BlockPos pos, String name,
                               boolean underground, boolean skipSpawn) {
      if (!world.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) return true;
      if (underground && world.dimension().equals(Level.OVERWORLD) && pos.getY() >= 55) return false;
      if (skipSpawn && spawn(world, player, pos)) return false;
      BlockState state = world.getBlockState(pos);
      BaseCatalog.Target target = catalog.selected(state.getBlock());
      return target != null && target.name().equals(name) && !upperDoor(state);
   }

   public record SeenEntity(Entity entity, String name, int tier) {}

   public List<Finding> tick(ClientLevel world, LocalPlayer player, int radius, boolean underground, boolean skipSpawn,
                             int anarchy, long now, Consumer<Finding> notify) {
      return tick(world, player, radius, underground, skipSpawn, anarchy, now, notify, ignored -> {});
   }

   public List<Finding> tick(ClientLevel world, LocalPlayer player, int radius, boolean underground, boolean skipSpawn,
                             int anarchy, long now, Consumer<Finding> notify, Consumer<List<SeenEntity>> markers) {
      var batch = new ArrayList<Finding>();
      String time = BaseReports.time();
      int ceiling = underground && world.dimension().equals(Level.OVERWORLD) ? 54 : world.getMaxY();
      if (now >= nextEntities) {
         nextEntities = now + 500;
         var visibleEntities = new ArrayList<SeenEntity>();
         for (Entity entity : world.entitiesForRendering()) {
            if (entity == player || player.distanceToSqr(entity) > radius * radius) continue;
            BlockPos pos = entity.blockPosition();
            if (pos.getY() > ceiling || skipSpawn && spawn(world, player, pos)) continue;
            String name;
            int tier;
            switch (entity) {
               case Player other -> { name = "Игрок: " + other.getName().getString(); tier = 99; }
               case Villager ignored -> { name = "Житель"; tier = 80; }
               case ZombieVillager ignored -> { name = "Зомби-житель"; tier = 80; }
               case Ghast ignored -> { name = "Гаст"; tier = 60; }
               case EnderMan ignored -> { name = "Эндермен"; tier = 55; }
               default -> { continue; }
            }
            visibleEntities.add(new SeenEntity(entity, name, tier));
            Long last = entities.get(entity.getUUID());
            if (last != null && now - last < 30_000) continue;
            entities.put(entity.getUUID(), now);
            Finding hit = new Finding(time, anarchy, "Сущность", name, pos, tier);
            notify.accept(hit);
            if (last == null) batch.add(hit);
         }
         markers.accept(visibleEntities);
      }

      ChunkPos here = player.chunkPosition();
      int range = (radius + 15) >> 4;
      if (lastRadius != radius || center == null || here.getChessboardDistance(center) > range) restartSweep();
      if (now < nextSweep) return batch;
      if (queue.isEmpty()) {
         center = here;
         lastRadius = radius;
         ChunkPos.rangeClosed(here, range).sorted(Comparator.comparingInt(here::distanceSquared)).forEach(queue::add);
      }

      int low = Math.max(world.getMinY() + 1, (int)Math.floor(player.getY() - radius));
      int high = Math.min(ceiling, (int)Math.ceil(player.getY() + radius));
      long deadline = System.nanoTime() + 2_000_000L;
      int chunks = 0, inspected = 0;
      while (!queue.isEmpty() && chunks++ < 64) {
         ChunkPos pos = queue.getFirst();
         LevelChunk chunk = world.getChunkSource().getChunk(pos.x(), pos.z(), ChunkStatus.FULL, false);
         if (chunk != null && pos.getChessboardDistance(here) <= range && low <= high) {
            var sections = chunk.getSections();
            for (; sectionIndex < sections.length; sectionIndex++, cell = 0) {
               int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(sectionIndex));
               LevelChunkSection section = sections[sectionIndex];
               if (bottom > high || bottom + 15 < low || section.hasOnlyAir() || !section.maybeHas(this::matches)) continue;
               if (inspected++ >= 16 || inspected > 1 && System.nanoTime() >= deadline) return batch;
               long key = SectionPos.asLong(pos.x(), bottom >> 4, pos.z());
               BitSet seen = logged.get(key);
               for (; cell < SectionPos.SECTION_BLOCK_COUNT; cell++) {
                  if (seen != null && seen.get(cell)) continue;
                  int x = cell & 15, z = cell >> 4 & 15, y = cell >> 8;
                  if (bottom + y < low || bottom + y > high) continue;
                  BlockState state = section.getBlockState(x, y, z);
                  BaseCatalog.Target target = catalog.selected(state.getBlock());
                  if (target == null || upperDoor(state)) continue;
                  BlockPos block = pos.getBlockAt(x, bottom + y, z);
                  double dx = block.getX() + 0.5 - player.getX(), dz = block.getZ() + 0.5 - player.getZ();
                  if (dx * dx + dz * dz > radius * radius || skipSpawn && spawn(world, player, block)) continue;
                  if (seen == null) logged.put(key, seen = new BitSet());
                  seen.set(cell);
                  batch.add(new Finding(time, anarchy, "Блок", target.name(), block, target.tier()));
                  if (batch.size() >= 500) {
                     nextSweep = now + 150;
                     return batch;
                  }
               }
            }
         }
         sectionIndex = cell = 0;
         queue.removeFirst();
         if (System.nanoTime() >= deadline) break;
      }
      if (queue.isEmpty()) nextSweep = now + 150;
      return batch;
   }

   private boolean matches(BlockState state) {
      return catalog.selected(state.getBlock()) != null && !upperDoor(state);
   }

   private static boolean upperDoor(BlockState state) {
      return state.hasProperty(DoorBlock.HALF) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
   }

   private static boolean spawn(ClientLevel world, LocalPlayer player, BlockPos pos) {
      if (Math.abs(pos.getX()) <= 400 && Math.abs(pos.getZ()) <= 400) return true;
      int nearby = 0;
      for (Player other : world.players()) {
         if (other != player && other.distanceToSqr(pos.getX() + .5, pos.getY(), pos.getZ() + .5) <= 120 * 120 && ++nearby >= 3) return true;
      }
      return false;
   }
}
