package dev.dimasik.client.system.bot.world;

import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.BotLog;
import com.google.common.collect.Lists;
import com.google.common.collect.Queues;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.client.ClientClockManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel.ClientLevelData;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.BlockDestructionProgress;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.level.block.entity.FuelValues;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTickList;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.entity.TransientEntitySectionManager;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData.RespawnData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;

public final class BotWorld extends Level implements BlockAndTintGetter {
   final EntityTickList entityList = new EntityTickList();
   private FuelValues botFuelValues;
   private PotionBrewing botPotionBrewing;
   public final TransientEntitySectionManager<Entity> entityManager = new TransientEntitySectionManager<>(Entity.class, new BotWorld_BotEntityHandler(this));
   public final BotPlayHandler networkHandler;
   public final BotPlayHandler connection;
   public final ClientLevelData clientWorldProperties;
   public final TickRateManager tickManager;
   public final ClientClockManager clientClockManager = new ClientClockManager();
   final List<Player> players = Lists.newArrayList();
   final List<EnderDragonPart> enderDragonParts = Lists.newArrayList();
   public final Map<MapId, MapItemSavedData> mapStates = new ConcurrentHashMap<>();
   public final BotChunkManager chunkManager;
   public final Deque<Runnable> chunkUpdaters = Queues.newArrayDeque();
   public int simulationDistance;
   public final BotPendingUpdateManager pendingUpdateManager = new BotPendingUpdateManager();
   public final int seaLevel;
   private final EnvironmentAttributeSystem environmentAttributes;
   private final WorldBorder worldBorder = new WorldBorder();
   public boolean shouldTickTimeOfDay;
   public BotPlayer botPlayer;
   public volatile BotWorld_RenderListener renderListener;
   private RespawnData respawnData = RespawnData.DEFAULT;
   private final Map<Integer, BlockDestructionProgress> blockBreakingInfos = new ConcurrentHashMap<>();

   public BotWorld(
      BotPlayHandler var1, ClientLevelData var2, ResourceKey<Level> var3, Holder<DimensionType> var4, int var5, int var6, boolean var7, long var8, int var10
   ) {
      super(var2, var3, var1.registryAccess(), var4, true, var7, var8, 1000000);
      this.connection = var1;
      this.networkHandler = var1;
      this.chunkManager = new BotChunkManager(this, var5);
      this.tickManager = new TickRateManager();
      this.clientWorldProperties = var2;
      this.seaLevel = var10;
      this.environmentAttributes = EnvironmentAttributeSystem.builder().addDefaultLayers(this).build();
      this.setRespawnData(RespawnData.of(var3, new BlockPos(8, 64, 8), 0.0F, 0.0F));
      this.simulationDistance = var6;
      this.updateSkyBrightness();
   }

   public void setRenderListener(BotWorld_RenderListener var1) {
      this.renderListener = var1;
   }

   @Override
   public WorldBorder getWorldBorder() {
      return this.worldBorder;
   }

   public BotWorld_RenderListener getRenderListener() {
      return this.renderListener;
   }

   public void setBotPlayer(BotPlayer var1) {
      this.botPlayer = var1;
   }

   public BotPlayer getBotPlayer() {
      return this.botPlayer;
   }

   public void handlePlayerActionResponse(int var1) {
      this.pendingUpdateManager.processPendingUpdates(var1, this);
   }

   public void handleBlockUpdate(BlockPos var1, BlockState var2, int var3) {
      super.setBlock(var1, var2, var3, 512);
   }

   public void setServerVerifiedBlockState(BlockPos var1, BlockState var2, int var3) {
      this.setBlock(var1, var2, var3);
   }

   public void processPendingUpdate(BlockPos var1, BlockState var2, Vec3 var3) {
      BlockState blockstate = this.getBlockState(var1);
      if (blockstate != var2) {
         this.setBlock(var1, var2, 19);
         BotPlayer botplayer = this.botPlayer;
         if (botplayer != null && this == botplayer.level() && botplayer.getBoundingBox().intersects(new AABB(var1))) {
            botplayer.setPos(var3.x, var3.y, var3.z);
         }
      }
   }

   public BotPendingUpdateManager getPendingUpdateManager() {
      return this.pendingUpdateManager;
   }

   @Override
   public boolean setBlock(BlockPos pos, BlockState state, int flags, int maxUpdateDepth) {
      if (this.pendingUpdateManager.hasPendingSequence() && this.botPlayer != null) {
         BlockState blockstate = this.getBlockState(pos);
         boolean flag = super.setBlock(pos, state, flags, maxUpdateDepth);
         if (flag) {
            this.pendingUpdateManager.addPendingUpdate(pos, blockstate, this.botPlayer);
         }

         return flag;
      } else {
         return super.setBlock(pos, state, flags, maxUpdateDepth);
      }
   }

   public boolean setBlockState(BlockPos pos, BlockState state, int flags, int maxUpdateDepth) {
      return this.setBlock(pos, state, flags, maxUpdateDepth);
   }

   public boolean setBlockState(BlockPos pos, BlockState state, int flags) {
      return this.setBlock(pos, state, flags);
   }

   public void enqueueChunkUpdate(Runnable var1) {
      this.chunkUpdaters.add(var1);
   }

   public void runQueuedChunkUpdates() {
      int i = this.chunkUpdaters.size();
      int j = i < 1000 ? Math.max(10, i / 10) : i;

      for (int k = 0; k < j; k++) {
         Runnable runnable = this.chunkUpdaters.poll();
         if (runnable == null) {
            break;
         }

         runnable.run();
      }
   }

   public void tick() {
      this.tick(() -> true);
   }

   public void tick(BooleanSupplier var1) {
      this.getWorldBorder().tick();
      this.updateSkyBrightness();
      if (this.tickRateManager().runsNormally()) {
         this.tickTime();
      }

      this.runQueuedChunkUpdates();
      this.chunkManager.tick(var1, true);
   }

   public void tickTime() {
      this.clientWorldProperties.setGameTime(this.clientWorldProperties.getGameTime() + 1L);
   }

   public void handleClockUpdates(long gameTime, Map<Holder<WorldClock>, ClockNetworkState> clockUpdates) {
      this.clientWorldProperties.setGameTime(gameTime);
      this.clientClockManager.handleUpdates(gameTime, clockUpdates);
   }

   public void setTime(long var1, long var3, boolean var5) {
      this.clientWorldProperties.setGameTime(var1);
      this.shouldTickTimeOfDay = var5;
   }

   public Iterable<Entity> entitiesForRendering() {
      return this.getEntityLookup().getAll();
   }

   public void tickEntities() {
      this.entityList.forEach(var1 -> {
         if (!var1.isRemoved() && !var1.isPassenger() && !this.tickManager.isEntityFrozen(var1) && var1 != this.botPlayer) {
            this.tickEntity(var1);
         }
      });
      this.tickBlockEntities();
   }

   public boolean hasEntity(Entity var1) {
      return this.entityList.contains(var1);
   }

   public boolean shouldUpdatePostDeath(Entity entity) {
      BotPlayer botplayer = this.botPlayer;
      return botplayer != null && entity.chunkPosition().getChessboardDistance(botplayer.chunkPosition()) <= this.simulationDistance;
   }

   public void tickEntity(Entity var1) {
      var1.setOldPosAndRot();
      var1.tickCount++;
      var1.tick();

      for (Entity entity : var1.getPassengers()) {
         this.tickPassenger(var1, entity);
      }
   }

   public void tickPassenger(Entity var1, Entity var2) {
      if (!var2.isRemoved() && var2.getVehicle() == var1) {
         if (var2 instanceof Player || this.entityList.contains(var2)) {
            var2.setOldPosAndRot();
            var2.tickCount++;
            var2.rideTick();

            for (Entity entity : var2.getPassengers()) {
               this.tickPassenger(var2, entity);
            }
         }
      } else {
         var2.stopRiding();
      }
   }

   public void unloadBlockEntities(LevelChunk var1) {
      var1.clearAllBlockEntities();
      this.chunkManager.getLightingProvider().setLightEnabled(var1.getPos(), false);
      this.entityManager.stopTicking(var1.getPos());
   }

   public void resetChunkColor(ChunkPos var1) {
      this.entityManager.startTicking(var1);
      BotWorld_RenderListener botworld_renderlistener = this.renderListener;
      if (botworld_renderlistener != null) {
         botworld_renderlistener.onChunkChanged(var1.x(), var1.z());
      }
   }

   public void onChunkUnload(long var1) {
      BotWorld_RenderListener botworld_renderlistener = this.renderListener;
      if (botworld_renderlistener != null) {
         botworld_renderlistener.onSectionChanged(SectionPos.x(var1), SectionPos.y(var1), SectionPos.z(var1));
      }
   }

   public boolean isChunkLoaded(int chunkX, int chunkZ) {
      return this.chunkManager.hasChunk(chunkX, chunkZ);
   }

   public int getRegularEntityCount() {
      return this.entityManager.count();
   }

   public void addEntity(Entity var1) {
      this.removeEntity(var1.getId(), RemovalReason.DISCARDED);
      this.entityManager.addEntity(var1);
   }

   public void removeEntity(int var1, RemovalReason var2) {
      Entity entity = this.getEntityLookup().get(var1);
      if (entity != null) {
         entity.setRemoved(var2);
         entity.onClientRemoval();
      }
   }

   public Entity getEntityById(int id) {
      return this.getEntityLookup().get(id);
   }

   public void takeItemEntity(Entity item, Entity player, int amount) {
   }

   public void disconnect() {
      this.connection.getConnection().disconnect(Component.translatable("multiplayer.status.quitting"));
   }

   @Override
   public void playSeededSound(
      Entity source, double x, double y, double z, Holder<SoundEvent> sound, SoundSource category, float volume, float pitch, long seed
   ) {
   }

   @Override
   public void playSeededSound(Entity source, Entity entity, Holder<SoundEvent> sound, SoundSource category, float volume, float pitch, long seed) {
   }

   public void playSoundFromEntity(Entity entity, SoundEvent sound, SoundSource category, float volume, float pitch) {
   }

   public void playSound(double x, double y, double z, SoundEvent sound, SoundSource category, float volume, float pitch, boolean useDistance) {
   }

   @Override
   public void addParticle(ParticleOptions parameters, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
   }

   @Override
   public void addParticle(
      ParticleOptions parameters, boolean force, boolean canSpawnOnMinimal, double x, double y, double z, double velocityX, double velocityY, double velocityZ
   ) {
   }

   public void addImportantParticle(ParticleOptions parameters, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
   }

   public void addImportantParticle(
      ParticleOptions parameters, boolean force, double x, double y, double z, double velocityX, double velocityY, double velocityZ
   ) {
   }

   public void updateListeners(BlockPos pos, BlockState oldState, BlockState newState, int flags) {
      this.sendBlockUpdated(pos, oldState, newState, flags);
   }

   @Override
   public void sendBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int flags) {
      BotWorld_RenderListener botworld_renderlistener = this.renderListener;
      if (botworld_renderlistener != null) {
         botworld_renderlistener.onBlockChanged(pos);
      }
   }

   public void setBlockBreakingInfo(int entityId, BlockPos pos, int progress) {
      if (progress >= 0 && progress < 10) {
         BlockDestructionProgress info = this.blockBreakingInfos.get(entityId);
         if (info == null || !info.getPos().equals(pos)) {
            info = new BlockDestructionProgress(entityId, pos);
            this.blockBreakingInfos.put(entityId, info);
         }

         info.setProgress(progress);
      } else {
         this.blockBreakingInfos.remove(entityId);
      }
   }

   public Map<Integer, BlockDestructionProgress> getBlockBreakingInfos() {
      return this.blockBreakingInfos;
   }

   public void syncGlobalEvent(int eventId, BlockPos pos, int data) {
   }

   public void syncWorldEvent(Entity source, int eventId, BlockPos pos, int data) {
   }

   @Override
   public void levelEvent(Entity source, int eventId, BlockPos pos, int data) {
   }

   public void addBlockBreakParticles(BlockPos pos, BlockState state) {
   }

   public void emitGameEvent(Holder<GameEvent> event, Vec3 emitterPos, Context context) {
   }

   @Override
   public void explode(
      Entity entity,
      DamageSource damageSource,
      ExplosionDamageCalculator behavior,
      double x,
      double y,
      double z,
      float power,
      boolean createFire,
      ExplosionInteraction explosionInteraction,
      ParticleOptions smallParticle,
      ParticleOptions largeParticle,
      WeightedList<ExplosionParticleInfo> blockParticles,
      Holder<SoundEvent> soundEvent
   ) {
   }

   public void sendPacket(Packet<?> packet) {
      this.connection.send(packet);
   }

   @Override
   public RecipeAccess recipeAccess() {
      return this.connection.getRecipeManager();
   }

   @Override
   public TickRateManager tickRateManager() {
      return this.tickManager;
   }

   @Override
   public LevelTickAccess<Block> getBlockTicks() {
      return BlackholeTickAccess.emptyLevelList();
   }

   @Override
   public LevelTickAccess<Fluid> getFluidTicks() {
      return BlackholeTickAccess.emptyLevelList();
   }

   public BotChunkManager getChunkSource() {
      return this.chunkManager;
   }

   public BotChunkManager getChunkManager() {
      return this.chunkManager;
   }

   @Override
   public MapItemSavedData getMapData(MapId id) {
      MapItemSavedData data = this.mapStates.get(id);
      if (data == null && id != null) {
         data = MapItemSavedData.createForClient((byte)0, false, this.dimension());
         this.mapStates.put(id, data);
      }

      return data;
   }

   public void putClientsideMapState(MapId var1, MapItemSavedData var2) {
      this.mapStates.put(var1, var2);
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         mc.level.overrideMapData(var1, var2);
      }

      try {
         mc.getMapTextureManager().update(var1, var2);
      } catch (Throwable var5) {
         BotLog.swallow(var5);
      }
   }

   public void putMapState(MapId id, MapItemSavedData state) {
      this.mapStates.put(id, state);
   }

   public MapId increaseAndGetMapId() {
      return new MapId(0);
   }

   @Override
   public Scoreboard getScoreboard() {
      return this.connection.getScoreboard();
   }

   public List<Player> getPlayers() {
      return this.players;
   }

   @Override
   public List<Player> players() {
      return this.players;
   }

   @Override
   public Collection<EnderDragonPart> dragonParts() {
      return this.enderDragonParts;
   }

   public List<EnderDragonPart> getEnderDragonParts() {
      return this.enderDragonParts;
   }

   @Override
   public Holder<Biome> getUncachedNoiseBiome(int biomeX, int biomeY, int biomeZ) {
      return this.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
   }

   public Holder<Biome> getGeneratorStoredBiome(int biomeX, int biomeY, int biomeZ) {
      return this.getUncachedNoiseBiome(biomeX, biomeY, biomeZ);
   }

   @Override
   public CardinalLighting cardinalLighting() {
      return CardinalLighting.DEFAULT;
   }

   public float getBrightness(Direction direction, boolean shaded) {
      return !shaded ? 1.0F : CardinalLighting.DEFAULT.byFace(direction);
   }

   @Override
   public int getBlockTint(BlockPos pos, ColorResolver colorResolver) {
      try {
         Holder<Biome> biome = this.getBiome(pos);
         if (biome != null && biome.value() != null) {
            return colorResolver.getColor(biome.value(), pos.getX(), pos.getZ());
         }
      } catch (Throwable var4) {
         BotLog.swallow(var4);
      }

      return -1;
   }

   public int getColor(BlockPos pos, ColorResolver colorResolver) {
      return this.getBlockTint(pos, colorResolver);
   }

   @Override
   public void setRespawnData(RespawnData respawnData) {
      this.respawnData = respawnData;
      this.clientWorldProperties.setSpawn(respawnData);
   }

   @Override
   public RespawnData getRespawnData() {
      return this.clientWorldProperties.getRespawnData();
   }

   public BlockPos getSpawnPos() {
      return this.getRespawnData().pos();
   }

   public float getSpawnAngle() {
      return this.getRespawnData().yaw();
   }

   @Override
   public String toString() {
      return "BotLevel";
   }

   public ClientLevelData getLevelProperties() {
      return this.clientWorldProperties;
   }

   public ClientLevelData getLevelData() {
      return this.clientWorldProperties;
   }

   public Map<MapId, MapItemSavedData> getMapStates() {
      return new HashMap<>(this.mapStates);
   }

   public void putMapStates(Map<MapId, MapItemSavedData> var1) {
      this.mapStates.putAll(var1);
   }

   @Override
   protected LevelEntityGetter<Entity> getEntities() {
      return this.entityManager.getEntityGetter();
   }

   protected LevelEntityGetter<Entity> getEntityLookup() {
      return this.entityManager.getEntityGetter();
   }

   @Override
   public Entity getEntity(int id) {
      return this.getEntityLookup().get(id);
   }

   @Override
   public void destroyBlockProgress(int id, BlockPos pos, int progress) {
      this.setBlockBreakingInfo(id, pos, progress);
   }

   @Override
   public String gatherChunkSourceStats() {
      return "Chunks[Bot] W: " + this.chunkManager.getDebugString() + " E: " + this.entityManager.gatherStats();
   }

   public String asString() {
      return this.gatherChunkSourceStats();
   }

   public void setSimulationDistance(int var1) {
      this.simulationDistance = var1;
   }

   public int getSimulationDistance() {
      return this.simulationDistance;
   }

   public FeatureFlagSet getEnabledFeatures() {
      return this.connection.getEnabledFeatures();
   }

   /**
    * Таблицы топлива и зельеварения. В 26.3 они живут в сетевом слушателе, в 26.2 их
    * спрашивает сам мир, поэтому считаем их по реестрам соединения один раз.
    */
   @Override
   public FuelValues fuelValues() {
      if (this.botFuelValues == null) {
         this.botFuelValues = FuelValues.vanillaBurnTimes(this.registryAccess(), this.enabledFeatures());
      }

      return this.botFuelValues;
   }

   @Override
   public PotionBrewing potionBrewing() {
      if (this.botPotionBrewing == null) {
         this.botPotionBrewing = PotionBrewing.bootstrap(this.enabledFeatures());
      }

      return this.botPotionBrewing;
   }

   @Override
   public FeatureFlagSet enabledFeatures() {
      return this.connection.getEnabledFeatures();
   }

   @Override
   public int getSeaLevel() {
      return this.seaLevel;
   }

   @Override
   public EnvironmentAttributeSystem environmentAttributes() {
      return this.environmentAttributes;
   }

   public ClientClockManager clockManager() {
      return this.clientClockManager;
   }

   @Override
   public void gameEvent(Holder<GameEvent> gameEvent, Vec3 pos, Context context) {
   }
}
