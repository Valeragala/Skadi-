package dev.dimasik.client.system.bot.world;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.EmptyLevelChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.slf4j.Logger;

public final class BotChunkManager extends ChunkSource {
   public static final Logger LOGGER = LogUtils.getLogger();
   public final LevelChunk emptyChunk;
   public final LevelLightEngine lightingProvider;
   public volatile BotChunkManager_BotChunkMap chunks;
   public final BotWorld world;
   private final Map<Long, LevelChunk> loadedChunks = new ConcurrentHashMap<>();

   public BotChunkManager(BotWorld var1, int var2) {
      this.world = var1;
      this.emptyChunk = new EmptyLevelChunk(var1, new ChunkPos(0, 0), var1.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
      this.lightingProvider = new LevelLightEngine(this, true, var1.dimensionType().hasSkyLight());
      this.chunks = new BotChunkManager_BotChunkMap(this, getChunkMapRadius(var2));
   }

   public List<LevelChunk> getLoadedChunks() {
      BotChunkManager_BotChunkMap map = this.chunks;
      List<LevelChunk> out = new ArrayList<>();

      for (LevelChunk chunk : this.loadedChunks.values()) {
         if (map.isInRadius(chunk.getPos().x(), chunk.getPos().z())) {
            out.add(chunk);
         }
      }

      return out;
   }

   @Override
   public LevelLightEngine getLightEngine() {
      return this.lightingProvider;
   }

   public LevelLightEngine getLightingProvider() {
      return this.lightingProvider;
   }

   public static boolean positionEquals(LevelChunk var0, int var1, int var2) {
      if (var0 == null) {
         return false;
      } else {
         ChunkPos chunkpos = var0.getPos();
         return chunkpos.x() == var1 && chunkpos.z() == var2;
      }
   }

   public void unload(ChunkPos var1) {
      long key = var1.pack();
      LevelChunk removed = this.loadedChunks.remove(key);
      if (this.chunks.isInRadius(var1.x(), var1.z())) {
         int i = this.chunks.getIndex(var1.x(), var1.z());
         LevelChunk worldchunk = this.chunks.getChunk(i);
         if (positionEquals(worldchunk, var1.x(), var1.z())) {
            this.chunks.unloadChunk(i, worldchunk);
            BotWorld_RenderListener botworld_renderlistener = this.world.getRenderListener();
            if (botworld_renderlistener != null) {
               botworld_renderlistener.onChunkChanged(var1.x(), var1.z());
            }
         }
      } else if (removed != null) {
         this.chunks.unloadChunkSections(removed);
         this.world.unloadBlockEntities(removed);
         BotWorld_RenderListener botworld_renderlistener = this.world.getRenderListener();
         if (botworld_renderlistener != null) {
            botworld_renderlistener.onChunkChanged(var1.x(), var1.z());
         }
      }
   }

   public LevelChunk getChunk(int var1, int var2, ChunkStatus var3, boolean var4) {
      long key = ChunkPos.pack(var1, var2);
      LevelChunk worldchunk = this.loadedChunks.get(key);
      if (worldchunk != null) {
         return worldchunk;
      } else {
         if (this.chunks.isInRadius(var1, var2)) {
            LevelChunk chunk = this.chunks.getChunk(this.chunks.getIndex(var1, var2));
            if (positionEquals(chunk, var1, var2)) {
               return chunk;
            }
         }

         return var4 ? this.emptyChunk : null;
      }
   }

   @Override
   public BlockGetter getLevel() {
      return this.world;
   }

   public void onChunkBiomeData(int var1, int var2, FriendlyByteBuf var3) {
      long key = ChunkPos.pack(var1, var2);
      LevelChunk worldchunk = this.loadedChunks.get(key);
      if (worldchunk != null) {
         worldchunk.replaceBiomes(var3);
      } else if (this.chunks.isInRadius(var1, var2)) {
         int i = this.chunks.getIndex(var1, var2);
         LevelChunk chunk = this.chunks.getChunk(i);
         if (positionEquals(chunk, var1, var2)) {
            chunk.replaceBiomes(var3);
         }
      }
   }

   public LevelChunk loadChunkFromPacket(int var1, int var2, ClientboundLevelChunkPacketData var3, ClientboundLightUpdatePacketData var4) {
      long key = ChunkPos.pack(var1, var2);
      LevelChunk worldchunk = this.loadedChunks.get(key);
      ChunkPos chunkpos = new ChunkPos(var1, var2);
      if (worldchunk == null) {
         worldchunk = new LevelChunk(this.world, chunkpos);
         worldchunk.replaceWithPacketData(var3.getReadBuffer(), var3.getHeightmaps(), var3.getBlockEntitiesTagsConsumer(var1, var2));
         this.loadedChunks.put(key, worldchunk);
         if (this.chunks.isInRadius(var1, var2)) {
            this.chunks.set(this.chunks.getIndex(var1, var2), worldchunk);
         }
      } else {
         worldchunk.replaceWithPacketData(var3.getReadBuffer(), var3.getHeightmaps(), var3.getBlockEntitiesTagsConsumer(var1, var2));
         if (this.chunks.isInRadius(var1, var2)) {
            this.chunks.refreshSections(worldchunk);
         }
      }

      this.world.resetChunkColor(chunkpos);
      if (var4 != null) {
         this.lightingProvider.updateSectionStatus(SectionPos.of(var1, 0, var2), true);
      }

      return worldchunk;
   }

   @Override
   public void tick(BooleanSupplier shouldKeepTicking, boolean tickChunks) {
   }

   public void setChunkMapCenter(int var1, int var2) {
      this.chunks.centerChunkX = var1;
      this.chunks.centerChunkZ = var2;
   }

   public void updateLoadDistance(int var1) {
      int i = this.chunks.radius;
      int j = getChunkMapRadius(var1);
      if (i != j) {
         BotChunkManager_BotChunkMap botchunkmanager_botchunkmap = new BotChunkManager_BotChunkMap(this, j);
         botchunkmanager_botchunkmap.centerChunkX = this.chunks.centerChunkX;
         botchunkmanager_botchunkmap.centerChunkZ = this.chunks.centerChunkZ;

         for (LevelChunk worldchunk : this.loadedChunks.values()) {
            if (worldchunk != null) {
               ChunkPos chunkpos = worldchunk.getPos();
               if (botchunkmanager_botchunkmap.isInRadius(chunkpos.x(), chunkpos.z())) {
                  botchunkmanager_botchunkmap.set(botchunkmanager_botchunkmap.getIndex(chunkpos.x(), chunkpos.z()), worldchunk);
               }
            }
         }

         this.chunks = botchunkmanager_botchunkmap;
      }
   }

   public static int getChunkMapRadius(int var0) {
      return Math.max(8, var0) + 3;
   }

   @Override
   public String gatherStats() {
      return this.loadedChunks.size() + ", " + this.getLoadedChunksCount();
   }

   public String getDebugString() {
      return this.gatherStats();
   }

   @Override
   public int getLoadedChunksCount() {
      return this.loadedChunks.size();
   }

   public int getLoadedChunkCount() {
      return this.getLoadedChunksCount();
   }

   public boolean isChunkLoaded(int var1, int var2) {
      return this.loadedChunks.containsKey(ChunkPos.pack(var1, var2));
   }

   @Override
   public void onLightUpdate(LightLayer type, SectionPos pos) {
      BotWorld_RenderListener botworld_renderlistener = this.world.getRenderListener();
      if (botworld_renderlistener != null) {
         botworld_renderlistener.onSectionChanged(pos.x(), pos.y(), pos.z());
      }
   }

   public LongOpenHashSet getActiveSections() {
      return this.chunks.activeSections;
   }

   @Override
   public void onSectionEmptinessChanged(int x, int sectionY, int z, boolean previouslyEmpty) {
      this.chunks.onSectionStatusChanged(x, sectionY, z, previouslyEmpty);
   }

   public void onSectionStatusChanged(int x, int sectionY, int z, boolean previouslyEmpty) {
      this.onSectionEmptinessChanged(x, sectionY, z, previouslyEmpty);
   }
}
