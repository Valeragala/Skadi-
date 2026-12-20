package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotPhase;
import dev.dimasik.client.system.bot.modules.BotChatHelper;
import dev.dimasik.client.system.bot.world.BotInteractionManager;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotRemotePlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.world.BotWorld_RenderListener;
import com.google.common.hash.HashCode;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.tree.RootCommandNode;
import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.time.Instant;
import java.util.BitSet;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.multiplayer.ChunkBatchSizeCalculator;
import net.minecraft.client.multiplayer.ClientRecipeContainer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ClientLevel.ClientLevelData;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.Commands.CommandSelection;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.TickablePacketListener;
import net.minecraft.network.HashedPatchMap.HashGenerator;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.LastSeenMessagesTracker;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.MessageSignatureCache;
import net.minecraft.network.chat.SignedMessageBody;
import net.minecraft.network.chat.LastSeenMessagesTracker.Update;
import net.minecraft.network.chat.SignedMessageChain.Encoder;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomReportDetailsPacket;
import net.minecraft.network.protocol.common.ClientboundServerLinksPacket;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundChangeDifficultyPacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ClientboundChunkBatchStartPacket;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundCustomChatCompletionsPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundDebugBlockValuePacket;
import net.minecraft.network.protocol.game.ClientboundDebugChunkValuePacket;
import net.minecraft.network.protocol.game.ClientboundDebugEntityValuePacket;
import net.minecraft.network.protocol.game.ClientboundDebugEventPacket;
import net.minecraft.network.protocol.game.ClientboundDebugSamplePacket;
import net.minecraft.network.protocol.game.ClientboundDeleteChatPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundGameRuleValuesPacket;
import net.minecraft.network.protocol.game.ClientboundGameTestHighlightPosPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundLowDiskSpaceWarningPacket;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundMoveMinecartPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatEndPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatEnterPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import net.minecraft.network.protocol.game.ClientboundProjectilePowerPacket;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket;
import net.minecraft.network.protocol.game.ClientboundRecipeBookRemovePacket;
import net.minecraft.network.protocol.game.ClientboundRecipeBookSettingsPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundResetScorePacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSelectAdvancementsTabPacket;
import net.minecraft.network.protocol.game.ClientboundServerDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderLerpSizePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderSizePacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderWarningDelayPacket;
import net.minecraft.network.protocol.game.ClientboundSetBorderWarningDistancePacket;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetSimulationDistancePacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundTagQueryPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTestInstanceBlockStatus;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.network.protocol.game.ClientboundTickingStepPacket;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.network.protocol.game.CommonPlayerSpawnInfo;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.network.protocol.game.ServerboundConfigurationAcknowledgedPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket.ChunkBiomeData;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket.NodeBuilder;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket.Type;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket.AttributeSnapshot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagNetworkSerialization.NetworkPayload;
import net.minecraft.util.HashOps;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter.ScopedCollector;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.HorseInventoryMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.crafting.SelectableRecipe.SingleInputSet;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BotPlayHandler extends BotCommonHandler implements ClientGamePacketListener, TickablePacketListener {
   private static final Logger LOGGER = LoggerFactory.getLogger(BotPlayHandler.class);
   private static final NodeBuilder<CommandSourceStack> COMMAND_NODE_BUILDER = new NodeBuilder<CommandSourceStack>() {
      @Override
      public ArgumentBuilder<CommandSourceStack, ?> createLiteral(String name) {
         return LiteralArgumentBuilder.literal(name);
      }

      @Override
      public ArgumentBuilder<CommandSourceStack, ?> createArgument(String name, ArgumentType<?> type, Identifier id) {
         RequiredArgumentBuilder<CommandSourceStack, ?> argument = RequiredArgumentBuilder.argument(name, type);
         if (id != null) {
            argument.suggests(SuggestionProviders.getProvider(id));
         }

         return argument;
      }

      @Override
      public ArgumentBuilder<CommandSourceStack, ?> configure(ArgumentBuilder<CommandSourceStack, ?> argument, boolean disableExec, boolean reqTrusted) {
         return disableExec ? argument.executes(context -> 0) : argument;
      }
   };
   private final Frozen registries;
   private final FeatureFlagSet enabledFeatures;
   private final Map<UUID, PlayerInfo> playerListEntries = new HashMap<>();
   private final Map<MapId, MapItemSavedData> mapData = new HashMap<>();
   private final Int2ObjectMap<Scoreboard> scoreboards = new Int2ObjectOpenHashMap<>();
   private final Scoreboard scoreboard = new Scoreboard();
   private final ChunkBatchSizeCalculator chunkBatchSizeCalculator = new ChunkBatchSizeCalculator();
   private final LastSeenMessagesTracker lastSeenMessages = new LastSeenMessagesTracker(20);
   private final MessageSignatureCache messageSignatureCache = MessageSignatureCache.createDefault();
   private BotWorld world;
   private BotPlayer player;
   private ClientRecipeContainer recipeManager;
   private final HashGenerator decoratedHashOpsGenerator;
   private Commands commands;
   private Encoder signedMessageEncoder = Encoder.UNSIGNED;
   private Set<ResourceKey<Level>> levels = Collections.emptySet();
   private boolean secureChatEnforced;
   private boolean serverChunkBatchReceived;
   private int chunkBatchIndex;
   public Component title;
   public Component subtitle;
   public long titleReceivedTime;
   public int titleFadeInTicks = 10;
   public int titleStayTicks = 70;
   public int titleFadeOutTicks = 20;
   public int titleTotalTicks = 100;
   public Component playerListHeader;
   public Component playerListFooter;
   public final GameProfile profile;
   public final BotConnectionState connectionState;
   public volatile ClientboundLoginPacket lastLogin;
   public volatile CommonPlayerSpawnInfo lastSpawnInfo;
   public final BotReplayLog replayLog = new BotReplayLog();
   public int lastContainerContentId = -1;
   public long containerContentRevision;
   public int currentScreenSyncId = -1;
   public Component currentScreenTitle = Component.empty();
   public BotInteractionManager gameMode;
   public volatile int teleportCount;

   public BotPlayHandler(BotClient client, BotConnection connection, BotConnectionState state) {
      super(client, connection, state);
      this.connectionState = state;
      this.profile = state.profile();
      this.registries = state.receivedRegistries();
      this.enabledFeatures = state.enabledFeatures();
      this.recipeManager = new ClientRecipeContainer(Map.of(), SingleInputSet.empty());
      RegistryOps<HashCode> registryOps = this.registries.createSerializationContext(HashOps.CRC32C_INSTANCE);
      this.decoratedHashOpsGenerator = component -> component.encodeValue(registryOps)
         .getOrThrow(error -> new IllegalArgumentException("Failed to hash " + component + ": " + error))
         .asInt();
      this.commands = new Commands(CommandSelection.ALL, CommandBuildContext.simple(this.registries, this.enabledFeatures));
      this.gameMode = new BotInteractionManager(this);
   }

   @Override
   public ConnectionProtocol protocol() {
      return ConnectionProtocol.PLAY;
   }

   @Override
   public void tick() {
      if (this.world != null) {
         this.world.tick();
      }
   }

   public BotWorld getWorld() {
      return this.world;
   }

   public BotPlayer getPlayer() {
      return this.player;
   }

   public Frozen getRegistries() {
      return this.registries;
   }

   public GameProfile getProfile() {
      return this.profile;
   }

   public Frozen registryAccess() {
      return this.registries;
   }

   public Frozen getRegistryAccess() {
      return this.registries;
   }

   public Set<ResourceKey<Level>> levels() {
      return this.levels;
   }

   public Set<ResourceKey<Level>> getWorldKeys() {
      return this.levels;
   }

   public FeatureFlagSet getEnabledFeatures() {
      return this.enabledFeatures;
   }

   public ClientRecipeContainer getRecipeManager() {
      return this.recipeManager;
   }

   public HashGenerator decoratedHashOpsGenenerator() {
      return this.decoratedHashOpsGenerator;
   }

   public Scoreboard getScoreboard() {
      return this.scoreboard;
   }

   public Collection<PlayerInfo> getPlayerListEntries() {
      return Collections.unmodifiableCollection(this.playerListEntries.values());
   }

   public Collection<PlayerInfo> getOnlinePlayers() {
      return this.getPlayerListEntries();
   }

   public Collection<PlayerInfo> getPlayerList() {
      return this.getPlayerListEntries();
   }

   @Nullable
   public PlayerInfo getPlayerInfo(UUID uuid) {
      return this.playerListEntries.get(uuid);
   }

   @Nullable
   public PlayerInfo getPlayerListEntry(UUID uuid) {
      return this.playerListEntries.get(uuid);
   }

   public boolean hasOpenScreen() {
      return this.currentScreenSyncId != -1;
   }

   public int getCurrentScreenSyncId() {
      return this.currentScreenSyncId;
   }

   public Component getCurrentScreenTitle() {
      return this.currentScreenTitle;
   }

   public void sendChat(String message) {
      Instant instant = Instant.now();
      long salt = 0L;
      Update update = this.lastSeenMessages.generateAndApplyUpdate();
      SignedMessageBody body = new SignedMessageBody(message, instant, salt, update.lastSeen());
      MessageSignature signature = this.signedMessageEncoder.pack(body);
      this.send(new ServerboundChatPacket(message, instant, salt, signature, update.update()));
   }

   public void sendCommand(String command) {
      BotChatHelper helper = this.client.getModules().getModule(BotChatHelper.class);
      if (helper != null) {
         command = helper.command(command);
      }

      this.send(new ServerboundChatCommandPacket(command));
   }

   @Override
   public void handleLogin(ClientboundLoginPacket packet) {
      this.lastLogin = packet;
      this.lastSpawnInfo = packet.commonPlayerSpawnInfo();
      this.replayLog.clear();
      this.levels = packet.levels();
      CommonPlayerSpawnInfo spawnInfo = packet.commonPlayerSpawnInfo();
      ClientLevelData properties = new ClientLevelData(Difficulty.NORMAL, packet.hardcore(), spawnInfo.isFlat());
      this.secureChatEnforced = packet.enforcesSecureChat();
      this.world = new BotWorld(
         this,
         properties,
         spawnInfo.dimension(),
         spawnInfo.dimensionType(),
         packet.chunkRadius(),
         packet.simulationDistance(),
         false,
         spawnInfo.seed(),
         spawnInfo.seaLevel()
      );
      this.player = new BotPlayer(this.world, this.profile);
      this.player.setId(packet.playerId());
      this.world.setBotPlayer(this.player);
      this.world.addEntity(this.player);
      this.gameMode.setGameModes(spawnInfo.gameType(), spawnInfo.previousGameType());
      this.client.onGameJoin(this.world, this.player);
      BotAttach.onBotLogin(this.client);
   }

   @Override
   public void handleRespawn(ClientboundRespawnPacket packet) {
      int playerId = this.player.getId();
      CommonPlayerSpawnInfo spawnInfo = packet.commonPlayerSpawnInfo();
      this.lastSpawnInfo = spawnInfo;
      ClientLevelData properties = new ClientLevelData(Difficulty.NORMAL, false, spawnInfo.isFlat());
      this.world = new BotWorld(this, properties, spawnInfo.dimension(), spawnInfo.dimensionType(), 10, 10, false, spawnInfo.seed(), spawnInfo.seaLevel());
      this.player = new BotPlayer(this.world, this.profile);
      this.player.setId(playerId);
      this.world.setBotPlayer(this.player);
      this.world.addEntity(this.player);
      this.gameMode.setGameModes(spawnInfo.gameType(), spawnInfo.previousGameType());
      this.client.onRespawn(this.world, this.player);
   }

   public boolean isMuted() {
      BotBridgeConnection activeBridge = this.connection.bridge;
      return activeBridge != null && !activeBridge.closed;
   }

   @Override
   public void handleMovePlayer(ClientboundPlayerPositionPacket packet) {
      if (this.player != null) {
         this.teleportCount++;
         PositionMoveRotation pRot = PositionMoveRotation.of(this.player);
         PositionMoveRotation target = PositionMoveRotation.calculateAbsolute(pRot, packet.change(), packet.relatives());
         this.player.syncPosition(target.position().x, target.position().y, target.position().z, target.yRot(), target.xRot());
         this.player.setDeltaMovement(target.deltaMovement());
         if (this.world != null) {
            this.world.getChunkSource().setChunkMapCenter(Mth.floor(this.player.getX()) >> 4, Mth.floor(this.player.getZ()) >> 4);
         }

         this.send(new ServerboundAcceptTeleportationPacket(packet.id()));
      }
   }

   @Override
   public void handleRotatePlayer(ClientboundPlayerRotationPacket packet) {
      if (this.player != null) {
         Set<Relative> flags = Relative.rotation(packet.relativeY(), packet.relativeX());
         PositionMoveRotation pRot = PositionMoveRotation.of(this.player);
         PositionMoveRotation target = PositionMoveRotation.calculateAbsolute(pRot, pRot.withRotation(packet.yRot(), packet.xRot()), flags);
         this.player.setYRot(target.yRot());
         this.player.setXRot(target.xRot());
         this.player.xRotO = this.player.getXRot();
         this.player.yRotO = this.player.getYRot();
         this.send(new Rot(this.player.getYRot(), this.player.getXRot(), false, false));
      }
   }

   @Override
   public void handleMoveVehicle(ClientboundMoveVehiclePacket packet) {
      if (this.player != null) {
         Entity vehicle = this.player.getVehicle();
         if (vehicle != null) {
            vehicle.setPos(packet.position());
            vehicle.setYRot(packet.yRot());
            vehicle.setXRot(packet.xRot());
            this.send(ServerboundMoveVehiclePacket.fromEntity(vehicle));
         }
      }
   }

   public void handlePlayerPosition(ClientboundPlayerPositionPacket packet) {
      this.handleMovePlayer(packet);
   }

   public void handlePlayerRotation(ClientboundPlayerRotationPacket packet) {
      this.handleRotatePlayer(packet);
   }

   @Override
   public void handleChunkBatchFinished(ClientboundChunkBatchFinishedPacket packet) {
      this.chunkBatchSizeCalculator.onBatchFinished(packet.batchSize());
      this.send(new ServerboundChunkBatchReceivedPacket(this.chunkBatchSizeCalculator.getDesiredChunksPerTick()));
   }

   @Override
   public void handleChunkBatchStart(ClientboundChunkBatchStartPacket packet) {
      this.serverChunkBatchReceived = true;
   }

   @Override
   public void handleSetChunkCacheRadius(ClientboundSetChunkCacheRadiusPacket packet) {
      if (this.world != null) {
         this.world.getChunkSource().updateLoadDistance(packet.getRadius());
      }
   }

   @Override
   public void handleGameRuleValues(ClientboundGameRuleValuesPacket packet) {
   }

   @Override
   public void handleLevelChunkWithLight(ClientboundLevelChunkWithLightPacket packet) {
      BotWorld botWorld = this.world;
      if (botWorld != null) {
         int chunkX = packet.getX();
         int chunkZ = packet.getZ();
         botWorld.getChunkSource().loadChunkFromPacket(chunkX, chunkZ, packet.getChunkData(), packet.getLightData());
         ClientboundLightUpdatePacketData lightData = packet.getLightData();
         this.readLightData(chunkX, chunkZ, lightData);
         LevelChunk chunk = botWorld.getChunkSource().getChunk(chunkX, chunkZ, false);
         if (chunk != null) {
            markChunkSectionsReady(botWorld, chunk);
         }

         BotWorld_RenderListener listener = botWorld.getRenderListener();
         if (listener != null) {
            listener.onChunkChanged(chunkX, chunkZ);
         }
      }
   }

   private static void markChunkSectionsReady(BotWorld botWorld, LevelChunk chunk) {
      LevelLightEngine lightEngine = botWorld.getChunkSource().getLightEngine();
      LevelChunkSection[] sections = chunk.getSections();
      ChunkPos chunkPos = chunk.getPos();

      for (int i = 0; i < sections.length; i++) {
         int sectionY = botWorld.getSectionYFromSectionIndex(i);
         lightEngine.updateSectionStatus(SectionPos.of(chunkPos, sectionY), sections[i].hasOnlyAir());
      }
   }

   private void readLightData(int chunkX, int chunkZ, ClientboundLightUpdatePacketData data) {
      BotWorld botWorld = this.world;
      if (botWorld != null && data != null) {
         LevelLightEngine lightEngine = botWorld.getChunkSource().getLightEngine();
         updateLighting(chunkX, chunkZ, lightEngine, LightLayer.SKY, data.getSkyYMask(), data.getEmptySkyYMask(), data.getSkyUpdates().iterator());
         updateLighting(chunkX, chunkZ, lightEngine, LightLayer.BLOCK, data.getBlockYMask(), data.getEmptyBlockYMask(), data.getBlockUpdates().iterator());
         lightEngine.setLightEnabled(new ChunkPos(chunkX, chunkZ), true);
         lightEngine.runLightUpdates();
      }
   }

   private static void updateLighting(
      int chunkX, int chunkZ, LevelLightEngine lightEngine, LightLayer layer, BitSet filled, BitSet empty, Iterator<byte[]> payload
   ) {
      for (int i = 0; i < lightEngine.getLightSectionCount(); i++) {
         int sectionY = lightEngine.getMinLightSection() + i;
         boolean hasData = filled.get(i);
         boolean isEmpty = empty.get(i);
         if (hasData || isEmpty) {
            DataLayer nibbles = hasData && payload.hasNext() ? new DataLayer((byte[])payload.next().clone()) : new DataLayer();
            lightEngine.queueSectionData(layer, SectionPos.of(chunkX, sectionY, chunkZ), nibbles);
         }
      }
   }

   @Override
   public void handleChunksBiomes(ClientboundChunksBiomesPacket packet) {
      if (this.world != null) {
         for (ChunkBiomeData data : packet.chunkBiomeData()) {
            LevelChunk chunk = this.world.getChunk(data.pos().x(), data.pos().z());
            if (chunk != null) {
               chunk.replaceBiomes(data.getReadBuffer());
            }
         }
      }
   }

   @Override
   public void handleForgetLevelChunk(ClientboundForgetLevelChunkPacket packet) {
      if (this.world != null) {
         this.world.getChunkSource().unload(packet.pos());
      }
   }

   @Override
   public void handleChunkBlocksUpdate(ClientboundSectionBlocksUpdatePacket packet) {
      if (this.world != null) {
         packet.runUpdates((pos, state) -> this.world.setServerVerifiedBlockState(pos, state, 19));
      }
   }

   @Override
   public void handleBlockUpdate(ClientboundBlockUpdatePacket packet) {
      if (this.world != null) {
         this.world.setServerVerifiedBlockState(packet.getPos(), packet.getBlockState(), 19);
      }
   }

   @Override
   public void handleBlockEntityData(ClientboundBlockEntityDataPacket packet) {
      if (this.world != null) {
         BlockEntity blockEntity = this.world.getBlockEntity(packet.getPos());
         if (blockEntity != null && packet.getTag() != null) {
            try (ScopedCollector collector = new ScopedCollector(blockEntity.problemPath(), LOGGER)) {
               ValueInput input = TagValueInput.create(collector, this.registries, packet.getTag());
               blockEntity.loadWithComponents(input);
            }
         }
      }
   }

   @Override
   public void handleBlockEvent(ClientboundBlockEventPacket packet) {
      if (this.world != null) {
         this.world.blockEvent(packet.getPos(), packet.getBlock(), packet.getB0(), packet.getB1());
      }
   }

   @Override
   public void handleBlockDestruction(ClientboundBlockDestructionPacket packet) {
      if (this.world != null) {
         this.world.destroyBlockProgress(packet.getId(), packet.getPos(), packet.getProgress());
      }
   }

   @Override
   public void handleLevelEvent(ClientboundLevelEventPacket packet) {
      if (this.world != null) {
         this.world.levelEvent(packet.getType(), packet.getPos(), packet.getData());
      }
   }

   @Override
   public void handleAddEntity(ClientboundAddEntityPacket packet) {
      if (this.world != null) {
         EntityType<?> entityType = packet.getType();
         Entity entity;
         if (entityType == EntityTypes.PLAYER) {
            PlayerInfo info = this.playerListEntries.get(packet.getUUID());
            if (info == null) {
               return;
            }

            entity = new BotRemotePlayer(this.world, this, info.getProfile());
         } else {
            entity = entityType.create(this.world, EntitySpawnReason.LOAD);
         }

         if (entity != null) {
            entity.recreateFromPacket(packet);
            this.world.addEntity(entity);
         }
      }
   }

   @Override
   public void handleSetEntityMotion(ClientboundSetEntityMotionPacket packet) {
      if (this.world != null) {
         Entity entity = this.world.getEntity(packet.id());
         if (entity != null) {
            entity.lerpMotion(packet.movement());
         }
      }
   }

   @Override
   public void handleSetEntityData(ClientboundSetEntityDataPacket packet) {
      if (this.world != null) {
         Entity entity = this.world.getEntity(packet.id());
         if (entity != null) {
            entity.getEntityData().assignValues(packet.packedItems());
         }
      }
   }

   @Override
   public void handleEntityPositionSync(ClientboundEntityPositionSyncPacket packet) {
      if (this.world != null) {
         Entity entity = this.world.getEntity(packet.id());
         if (entity != null) {
            Vec3 synced = packet.values().position();
            entity.getPositionCodec().setBase(synced);
            entity.moveOrInterpolateTo(synced, packet.values().yRot(), packet.values().xRot());
         }
      }
   }

   @Override
   public void handleTeleportEntity(ClientboundTeleportEntityPacket packet) {
      if (this.world != null) {
         Entity entity = this.world.getEntity(packet.id());
         if (entity != null) {
            PositionMoveRotation pRot = PositionMoveRotation.of(entity);
            PositionMoveRotation target = PositionMoveRotation.calculateAbsolute(pRot, packet.change(), packet.relatives());
            entity.setPos(target.position());
            entity.setDeltaMovement(target.deltaMovement());
            entity.setYRot(target.yRot());
            entity.setXRot(target.xRot());
         }
      }
   }

   @Override
   public void handleMoveEntity(ClientboundMoveEntityPacket packet) {
      if (this.world != null) {
         Entity entity = packet.getEntity(this.world);
         if (entity != null) {
            if (packet.hasPosition()) {
               VecDeltaCodec codec = entity.getPositionCodec();
               Vec3 moved = codec.decode(packet.getXa(), packet.getYa(), packet.getZa());
               codec.setBase(moved);
               if (packet.hasRotation()) {
                  entity.moveOrInterpolateTo(moved, packet.getYRot(), packet.getXRot());
               } else {
                  entity.moveOrInterpolateTo(moved);
               }
            } else if (packet.hasRotation()) {
               entity.moveOrInterpolateTo(packet.getYRot(), packet.getXRot());
            }

            entity.setOnGround(packet.isOnGround());
         }
      }
   }

   @Override
   public void handleRotateMob(ClientboundRotateHeadPacket packet) {
      if (this.world != null) {
         Entity entity = packet.getEntity(this.world);
         if (entity != null) {
            entity.setYHeadRot(packet.getYHeadRot());
         }
      }
   }

   @Override
   public void handleRemoveEntities(ClientboundRemoveEntitiesPacket packet) {
      if (this.world != null) {
         for (int i = 0; i < packet.getEntityIds().size(); i++) {
            this.world.removeEntity(packet.getEntityIds().getInt(i), RemovalReason.DISCARDED);
         }
      }
   }

   @Override
   public void handleAnimate(ClientboundAnimatePacket packet) {
      if (this.world != null) {
         if (this.world.getEntity(packet.getId()) instanceof LivingEntity living) {
            if (packet.getAction() == 0) {
               living.swing(InteractionHand.MAIN_HAND, false);
            } else if (packet.getAction() == 3) {
               living.swing(InteractionHand.OFF_HAND, false);
            } else if (packet.getAction() == 2) {
               living.stopSleeping();
            }
         }
      }
   }

   @Override
   public void handleEntityEvent(ClientboundEntityEventPacket packet) {
      if (this.world != null) {
         Entity entity = packet.getEntity(this.world);
         if (entity != null) {
            entity.handleEntityEvent(packet.getEventId());
         }
      }
   }

   @Override
   public void handleEntityLinkPacket(ClientboundSetEntityLinkPacket packet) {
      if (this.world != null) {
         Entity source = this.world.getEntity(packet.getSourceId());
         Entity dest = this.world.getEntity(packet.getDestId());
         if (source instanceof Leashable leashable) {
            if (dest != null) {
               leashable.setLeashedTo(dest, true);
            } else {
               leashable.dropLeash();
            }
         }
      }
   }

   @Override
   public void handleSetEntityPassengersPacket(ClientboundSetPassengersPacket packet) {
      if (this.world != null) {
         Entity vehicle = this.world.getEntity(packet.getVehicle());
         if (vehicle != null) {
            vehicle.ejectPassengers();

            for (int id : packet.getPassengers()) {
               Entity passenger = this.world.getEntity(id);
               if (passenger != null) {
                  passenger.startRiding(vehicle, true, false);
               }
            }
         }
      }
   }

   @Override
   public void handleUpdateAttributes(ClientboundUpdateAttributesPacket packet) {
      if (this.world != null) {
         if (this.world.getEntity(packet.getEntityId()) instanceof LivingEntity living) {
            for (AttributeSnapshot snapshot : packet.getValues()) {
               AttributeInstance instance = living.getAttributes().getInstance(snapshot.attribute());
               if (instance != null) {
                  instance.setBaseValue(snapshot.base());
                  instance.removeModifiers();

                  for (AttributeModifier modifier : snapshot.modifiers()) {
                     instance.addTransientModifier(modifier);
                  }
               }
            }
         }
      }
   }

   @Override
   public void handleUpdateMobEffect(ClientboundUpdateMobEffectPacket packet) {
      if (this.world != null) {
         if (this.world.getEntity(packet.getEntityId()) instanceof LivingEntity living) {
            MobEffectInstance instance = new MobEffectInstance(
               packet.getEffect(),
               packet.getEffectDurationTicks(),
               packet.getEffectAmplifier(),
               packet.isEffectAmbient(),
               packet.isEffectVisible(),
               packet.effectShowsIcon()
            );
            if (!packet.shouldBlend()) {
               instance.skipBlending();
            }

            living.forceAddEffect(instance, null);
         }
      }
   }

   @Override
   public void handleRemoveMobEffect(ClientboundRemoveMobEffectPacket packet) {
      if (this.world != null) {
         if (packet.getEntity(this.world) instanceof LivingEntity living) {
            living.removeEffect(packet.effect());
         }
      }
   }

   @Override
   public void handleSetEquipment(ClientboundSetEquipmentPacket packet) {
      if (this.world != null) {
         if (this.world.getEntity(packet.getEntity()) instanceof LivingEntity living) {
            for (Pair<EquipmentSlot, ItemStack> pair : packet.getSlots()) {
               living.setItemSlot(pair.getFirst(), pair.getSecond().copy());
            }
         }
      }
   }

   @Override
   public void handleDamageEvent(ClientboundDamageEventPacket packet) {
      if (this.world != null) {
         Entity entity = this.world.getEntity(packet.entityId());
         if (entity != null) {
            entity.hurtClient(packet.getSource(this.world));
         }
      }
   }

   @Override
   public void handleHurtAnimation(ClientboundHurtAnimationPacket packet) {
      if (this.world != null) {
         Entity entity = this.world.getEntity(packet.id());
         if (entity != null) {
            entity.animateHurt(packet.yaw());
         }
      }
   }

   @Override
   public void handleMinecartAlongTrack(ClientboundMoveMinecartPacket packet) {
      if (this.world != null) {
         if (packet.getEntity(this.world) instanceof AbstractMinecart cart && cart.getBehavior() instanceof NewMinecartBehavior behavior) {
            behavior.lerpSteps.addAll(packet.lerpSteps());
         }
      }
   }

   @Override
   public void handleProjectilePowerPacket(ClientboundProjectilePowerPacket packet) {
      if (this.world != null) {
         if (this.world.getEntity(packet.getId()) instanceof AbstractHurtingProjectile proj) {
            proj.accelerationPower = packet.getAccelerationPower();
         }
      }
   }

   @Override
   public void handleTakeItemEntity(ClientboundTakeItemEntityPacket packet) {
      if (this.world != null) {
         Entity item = this.world.getEntity(packet.getItemId());
         Entity player = this.world.getEntity(packet.getPlayerId());
         if (item != null && player != null) {
            this.world.takeItemEntity(item, player, packet.getAmount());
         }
      }
   }

   @Override
   public void handleExplosion(ClientboundExplodePacket packet) {
      if (this.player != null) {
         packet.playerKnockback().ifPresent(this.player::setDeltaMovement);
      }
   }

   @Override
   public void handleLookAt(ClientboundPlayerLookAtPacket packet) {
      if (this.player != null && this.world != null) {
         this.player.lookAt(packet.getFromAnchor(), packet.getPosition(this.world));
      }
   }

   @Override
   public void handleSetHealth(ClientboundSetHealthPacket packet) {
      if (this.player != null) {
         this.player.setHealth(packet.getHealth());
         this.player.getFoodData().setFoodLevel(packet.getFood());
         this.player.getFoodData().setSaturation(packet.getSaturation());
      }
   }

   @Override
   public void handleSetExperience(ClientboundSetExperiencePacket packet) {
      if (this.player != null) {
         this.player.setExperienceValues(packet.getExperienceProgress(), packet.getTotalExperience(), packet.getExperienceLevel());
      }
   }

   @Override
   public void handleSetHeldSlot(ClientboundSetHeldSlotPacket packet) {
      if (this.player != null) {
         this.player.getInventory().setSelectedSlot(packet.slot());
      }
   }

   @Override
   public void handleOpenScreen(ClientboundOpenScreenPacket packet) {
      if (this.player != null) {
         AbstractContainerMenu menu = packet.getType().create(packet.getContainerId(), this.player.getInventory());
         if (menu != null) {
            this.player.containerMenu = menu;
            this.lastContainerContentId = -1;
            this.currentScreenTitle = packet.getTitle();
            this.currentScreenSyncId = packet.getContainerId();
         }
      }
   }

   @Override
   public void handleMountScreenOpen(ClientboundMountScreenOpenPacket packet) {
      if (this.player != null && this.world != null) {
         if (this.world.getEntity(packet.getEntityId()) instanceof AbstractHorse horse) {
            int size = AbstractMountInventoryMenu.getInventorySize(packet.getInventoryColumns());
            HorseInventoryMenu menu = new HorseInventoryMenu(
               packet.getContainerId(), this.player.getInventory(), new SimpleContainer(size), horse, packet.getInventoryColumns()
            );
            this.player.containerMenu = menu;
            this.currentScreenTitle = horse.getDisplayName();
            this.currentScreenSyncId = packet.getContainerId();
         }
      }
   }

   @Override
   public void handleContainerClose(ClientboundContainerClosePacket packet) {
      if (this.player != null) {
         this.player.closeScreen();
      }

      this.currentScreenSyncId = -1;
      this.currentScreenTitle = Component.empty();
   }

   @Override
   public void handleContainerSetSlot(ClientboundContainerSetSlotPacket packet) {
      if (this.player != null) {
         if (packet.getContainerId() == -1) {
            this.player.containerMenu.setCarried(packet.getItem().copy());
         } else if (packet.getContainerId() == -2) {
            if (packet.getSlot() >= 0 && packet.getSlot() < this.player.getInventory().getContainerSize()) {
               this.player.getInventory().setItem(packet.getSlot(), packet.getItem().copy());
            }
         } else {
            AbstractContainerMenu menu = (AbstractContainerMenu)(packet.getContainerId() == 0 ? this.player.inventoryMenu : this.player.containerMenu);
            if (menu.containerId == packet.getContainerId() && packet.getSlot() >= 0 && packet.getSlot() < menu.slots.size()) {
               menu.setItem(packet.getSlot(), packet.getStateId(), packet.getItem().copy());
               if (menu == this.player.containerMenu) {
                  this.lastContainerContentId = menu.containerId;
               }

               this.containerContentRevision++;
            }
         }
      }
   }

   @Override
   public void handleSetCursorItem(ClientboundSetCursorItemPacket packet) {
      if (this.player != null) {
         this.player.containerMenu.setCarried(packet.contents().copy());
      }
   }

   @Override
   public void handleSetPlayerInventory(ClientboundSetPlayerInventoryPacket packet) {
      if (this.player != null) {
         this.player.getInventory().setItem(packet.slot(), packet.contents().copy());
      }
   }

   @Override
   public void handleContainerContent(ClientboundContainerSetContentPacket packet) {
      if (this.player != null) {
         AbstractContainerMenu menu = (AbstractContainerMenu)(packet.containerId() == 0 ? this.player.inventoryMenu : this.player.containerMenu);
         if (menu.containerId == packet.containerId() && packet.items().size() <= menu.slots.size()) {
            menu.initializeContents(packet.stateId(), packet.items().stream().map(ItemStack::copy).toList(), packet.carriedItem().copy());
            if (menu == this.player.containerMenu) {
               this.lastContainerContentId = packet.containerId();
            }

            this.containerContentRevision++;
         }
      }
      if (this.client.auction != null && this.connection.bridge == null) this.client.auction.onFuntimeAuctionContent(packet);
   }

   @Override
   public void handleContainerSetData(ClientboundContainerSetDataPacket packet) {
      if (this.player != null) {
         if (this.player.containerMenu.containerId == packet.getContainerId()) {
            this.player.containerMenu.setData(packet.getId(), packet.getValue());
         }
      }
   }

   @Override
   public void handleMerchantOffers(ClientboundMerchantOffersPacket packet) {
      if (this.player != null) {
         if (this.player.containerMenu instanceof MerchantMenu menu && this.player.containerMenu.containerId == packet.getContainerId()) {
            menu.setOffers(packet.getOffers());
            menu.setMerchantLevel(packet.getVillagerLevel());
            menu.setXp(packet.getVillagerXp());
            menu.setShowProgressBar(packet.showProgress());
            menu.setCanRestock(packet.canRestock());
         }
      }
   }

   @Override
   public void handleItemCooldown(ClientboundCooldownPacket packet) {
      if (this.player != null) {
         if (packet.duration() == 0) {
            this.player.getCooldowns().removeCooldown(packet.cooldownGroup());
         } else {
            this.player.getCooldowns().addCooldown(packet.cooldownGroup(), packet.duration());
         }
      }
   }

   @Override
   public void handlePlayerAbilities(ClientboundPlayerAbilitiesPacket packet) {
      if (this.player != null) {
         this.player.getAbilities().invulnerable = packet.isInvulnerable();
         this.player.getAbilities().flying = packet.isFlying();
         this.player.getAbilities().mayfly = packet.canFly();
         this.player.getAbilities().instabuild = packet.canInstabuild();
         this.player.getAbilities().setFlyingSpeed(packet.getFlyingSpeed());
         this.player.getAbilities().setWalkingSpeed(packet.getWalkingSpeed());
      }
   }

   @Override
   public void handlePlayerCombatKill(ClientboundPlayerCombatKillPacket packet) {
      if (this.player != null && packet.playerId() == this.player.getId()) {
         this.player.respawn();
      }
   }

   @Override
   public void handleGameEvent(ClientboundGameEventPacket packet) {
      if (this.world != null) {
         Type type = packet.getEvent();
         float param = packet.getParam();
         if (type == ClientboundGameEventPacket.START_RAINING) {
            this.world.setRainLevel(1.0F);
         } else if (type == ClientboundGameEventPacket.STOP_RAINING) {
            this.world.setRainLevel(0.0F);
         } else if (type == ClientboundGameEventPacket.CHANGE_GAME_MODE && this.player != null) {
            this.player.setGameMode(GameType.byId((int)param));
         } else if (type == ClientboundGameEventPacket.RAIN_LEVEL_CHANGE) {
            this.world.setRainLevel(param);
         } else if (type == ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE) {
            this.world.setThunderLevel(param);
         }
      }
   }

   @Override
   public void handleSetTime(ClientboundSetTimePacket packet) {
      if (this.world != null) {
         this.world.handleClockUpdates(packet.gameTime(), packet.clockUpdates());
      }
   }

   @Override
   public void handleSetSpawn(ClientboundSetDefaultSpawnPositionPacket packet) {
      if (this.world != null) {
         this.world.setRespawnData(packet.respawnData());
      }
   }

   @Override
   public void handleChangeDifficulty(ClientboundChangeDifficultyPacket packet) {
      if (this.world != null) {
         this.world.clientWorldProperties.setDifficulty(packet.difficulty());
         this.world.clientWorldProperties.setDifficultyLocked(packet.locked());
      }
   }

   @Override
   public void handleInitializeBorder(ClientboundInitializeBorderPacket packet) {
      if (this.world != null) {
         WorldBorder border = this.world.getWorldBorder();
         border.setCenter(packet.getNewCenterX(), packet.getNewCenterZ());
         long lerpTime = packet.getLerpTime();
         if (lerpTime > 0L) {
            border.lerpSizeBetween(packet.getOldSize(), packet.getNewSize(), lerpTime, this.world.getLevelData().getGameTime());
         } else {
            border.setSize(packet.getNewSize());
         }

         border.setAbsoluteMaxSize(packet.getNewAbsoluteMaxSize());
         border.setWarningBlocks(packet.getWarningBlocks());
         border.setWarningTime(packet.getWarningTime());
      }
   }

   @Override
   public void handleSetBorderSize(ClientboundSetBorderSizePacket packet) {
      if (this.world != null) {
         this.world.getWorldBorder().setSize(packet.getSize());
      }
   }

   @Override
   public void handleSetBorderLerpSize(ClientboundSetBorderLerpSizePacket packet) {
      if (this.world != null) {
         this.world.getWorldBorder().lerpSizeBetween(packet.getOldSize(), packet.getNewSize(), packet.getLerpTime(), this.world.getLevelData().getGameTime());
      }
   }

   @Override
   public void handleSetBorderCenter(ClientboundSetBorderCenterPacket packet) {
      if (this.world != null) {
         this.world.getWorldBorder().setCenter(packet.getNewCenterX(), packet.getNewCenterZ());
      }
   }

   @Override
   public void handleSetBorderWarningDelay(ClientboundSetBorderWarningDelayPacket packet) {
      if (this.world != null) {
         this.world.getWorldBorder().setWarningTime(packet.getWarningDelay());
      }
   }

   @Override
   public void handleSetBorderWarningDistance(ClientboundSetBorderWarningDistancePacket packet) {
      if (this.world != null) {
         this.world.getWorldBorder().setWarningBlocks(packet.getWarningBlocks());
      }
   }

   @Override
   public void handlePlayerInfoUpdate(ClientboundPlayerInfoUpdatePacket packet) {
      for (Entry entry : packet.newEntries()) {
         PlayerInfo playerInfo = new PlayerInfo(entry.profile(), this.secureChatEnforced);
         this.playerListEntries.put(entry.profileId(), playerInfo);
      }

      for (Entry entry : packet.entries()) {
         PlayerInfo playerInfo = this.playerListEntries.get(entry.profileId());
         if (playerInfo != null) {
            for (Action action : packet.actions()) {
               switch (action) {
                  case UPDATE_DISPLAY_NAME:
                     playerInfo.setTabListDisplayName(entry.displayName());
                     break;
                  case UPDATE_LIST_ORDER:
                     playerInfo.setTabListOrder(entry.listOrder());
                     break;
                  case UPDATE_HAT:
                     playerInfo.setShowHat(entry.showHat());
               }
            }
         }
      }
   }

   @Override
   public void handlePlayerInfoRemove(ClientboundPlayerInfoRemovePacket packet) {
      for (UUID uuid : packet.profileIds()) {
         this.playerListEntries.remove(uuid);
      }
   }

   @Override
   public void handleSetPlayerTeamPacket(ClientboundSetPlayerTeamPacket packet) {
      net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action teamAction = packet.getTeamAction();
      PlayerTeam team;
      if (teamAction == net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action.ADD) {
         team = this.scoreboard.addPlayerTeam(packet.getName());
      } else {
         team = this.scoreboard.getPlayerTeam(packet.getName());
      }

      if (team != null) {
         packet.getParameters().ifPresent(param -> {
            team.setDisplayName(param.displayName());
            team.setColor(param.color());
            team.unpackOptions(param.options());
            team.setNameTagVisibility(param.nameTagVisibility());
            team.setCollisionRule(param.collisionRule());
            team.setPlayerPrefix(param.playerPrefix());
            team.setPlayerSuffix(param.playerSuffix());
         });
         if (teamAction != net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action.ADD
            && packet.getPlayerAction() != net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action.ADD) {
            if (packet.getPlayerAction() == net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action.REMOVE) {
               for (String player : packet.getPlayers()) {
                  this.scoreboard.removePlayerFromTeam(player, team);
               }
            }
         } else {
            for (String player : packet.getPlayers()) {
               this.scoreboard.addPlayerToTeam(player, team);
            }
         }

         if (teamAction == net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.Action.REMOVE) {
            this.scoreboard.removePlayerTeam(team);
         }
      }
   }

   @Override
   public void handleUpdateRecipes(ClientboundUpdateRecipesPacket packet) {
      this.recipeManager = new ClientRecipeContainer(packet.itemSets(), packet.stonecutterRecipes());
   }

   @Override
   public void handleUpdateTags(ClientboundUpdateTagsPacket packet) {
      packet.getTags().forEach((registryKey, tagPayload) -> {
         Registry<?> registry = this.registries.lookup((ResourceKey<? extends Registry<?>>)registryKey).orElse(null);
         if (registry != null) {
            this.applyTags(registry, tagPayload);
         }
      });
   }

   private <T> void applyTags(Registry<T> registry, NetworkPayload tagPayload) {
      registry.prepareTagReload(tagPayload.resolve(registry)).apply();
   }

   @Override
   public void setActionBarText(ClientboundSetActionBarTextPacket packet) {
      if (packet.text() != null) {
         this.client.onChat(packet.text());
      }
   }

   @Override
   public void setTitleText(ClientboundSetTitleTextPacket packet) {
      this.title = packet.text();
      this.titleReceivedTime = System.currentTimeMillis();
   }

   @Override
   public void setSubtitleText(ClientboundSetSubtitleTextPacket packet) {
      this.subtitle = packet.text();
   }

   @Override
   public void setTitlesAnimation(ClientboundSetTitlesAnimationPacket packet) {
      this.titleFadeInTicks = packet.getFadeIn();
      this.titleStayTicks = packet.getStay();
      this.titleFadeOutTicks = packet.getFadeOut();
      this.titleTotalTicks = this.titleFadeInTicks + this.titleStayTicks + this.titleFadeOutTicks;
   }

   @Override
   public void handleTitlesClear(ClientboundClearTitlesPacket packet) {
      this.title = null;
      if (packet.shouldResetTimes()) {
         this.subtitle = null;
         this.titleFadeInTicks = 10;
         this.titleStayTicks = 70;
         this.titleFadeOutTicks = 20;
         this.titleTotalTicks = 100;
      }
   }

   @Override
   public void handleTabListCustomisation(ClientboundTabListPacket packet) {
      this.playerListHeader = packet.header();
      this.playerListFooter = packet.footer();
   }

   @Override
   public void handleConfigurationStart(ClientboundStartConfigurationPacket packet) {
      this.client.setPhase(BotPhase.CONFIGURATION);
      BotConnectionState botconnectionstate = new BotConnectionState(
         this.profile, this.registries, this.enabledFeatures, this.brand, this.serverCookies, this.customReportDetails, this.serverLinks
      );
      this.connection.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, new BotConfigHandler(this.client, this.connection, botconnectionstate));
      this.connection.sendFromBridge(ServerboundConfigurationAcknowledgedPacket.INSTANCE);
      this.connection.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
   }

   @Override
   public void handleBundlePacket(ClientboundBundlePacket packet) {
      for (Packet<? super ClientGamePacketListener> subPacket : packet.subPackets()) {
         subPacket.handle(this);
      }
   }

   @Override
   public void handleCommands(ClientboundCommandsPacket packet) {
      RootCommandNode<CommandSourceStack> root = packet.getRoot(CommandBuildContext.simple(this.registries, this.enabledFeatures), COMMAND_NODE_BUILDER);
      this.commands = new Commands(CommandSelection.ALL, CommandBuildContext.simple(this.registries, this.enabledFeatures));
   }

   @Override
   public void handleServerLinks(ClientboundServerLinksPacket packet) {
   }

   @Override
   public void handleCustomReportDetails(ClientboundCustomReportDetailsPacket packet) {
   }

   @Override
   public void handlePongResponse(ClientboundPongResponsePacket packet) {
   }

   @Override
   public void handleSoundEntityEvent(ClientboundSoundEntityPacket packet) {
   }

   @Override
   public void handleSoundEvent(ClientboundSoundPacket packet) {
   }

   @Override
   public void handleAwardStats(ClientboundAwardStatsPacket packet) {
   }

   @Override
   public void handleAddObjective(ClientboundSetObjectivePacket packet) {
      String name = packet.getObjectiveName();
      if (packet.getMethod() == 0) {
         this.scoreboard
            .addObjective(name, ObjectiveCriteria.DUMMY, packet.getDisplayName(), packet.getRenderType(), false, packet.getNumberFormat().orElse(null));
      } else {
         Objective objective = this.scoreboard.getObjective(name);
         if (objective != null) {
            if (packet.getMethod() == 1) {
               this.scoreboard.removeObjective(objective);
            } else if (packet.getMethod() == 2) {
               objective.setRenderType(packet.getRenderType());
               objective.setDisplayName(packet.getDisplayName());
               objective.setNumberFormat(packet.getNumberFormat().orElse(null));
            }
         }
      }
   }

   @Override
   public void handleSetScore(ClientboundSetScorePacket packet) {
      Objective objective = this.scoreboard.getObjective(packet.objectiveName());
      if (objective == null) {
         LOGGER.warn("Bot {}: score for unknown objective {}", this.client.getName(), packet.objectiveName());
      } else {
         ScoreAccess score = this.scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly(packet.owner()), objective, true);
         score.set(packet.score());
         score.display(packet.display().orElse(null));
         score.numberFormatOverride(packet.numberFormat().orElse(null));
      }
   }

   @Override
   public void handleSetDisplayObjective(ClientboundSetDisplayObjectivePacket packet) {
      String name = packet.getObjectiveName();
      Objective objective = name == null ? null : this.scoreboard.getObjective(name);
      this.scoreboard.setDisplayObjective(packet.getSlot(), objective);
   }

   @Override
   public void handleSelectAdvancementsTab(ClientboundSelectAdvancementsTabPacket packet) {
   }

   @Override
   public void handleUpdateAdvancementsPacket(ClientboundUpdateAdvancementsPacket packet) {
   }

   @Override
   public void handleBossUpdate(ClientboundBossEventPacket packet) {
   }

   @Override
   public void handleCommandSuggestions(ClientboundCommandSuggestionsPacket packet) {
   }

   @Override
   public void handleMapItemData(ClientboundMapItemDataPacket packet) {
      BotWorld botWorld = this.world;
      if (botWorld != null) {
         MapId mapId = packet.mapId();
         MapItemSavedData mapData = botWorld.getMapData(mapId);
         if (mapData == null) {
            mapData = MapItemSavedData.createForClient(packet.scale(), packet.locked(), botWorld.dimension());
            botWorld.putClientsideMapState(mapId, mapData);
         }

         packet.applyToMap(mapData);
      }
   }

   @Override
   public void handleOpenBook(ClientboundOpenBookPacket packet) {
   }

   @Override
   public void handleOpenSignEditor(ClientboundOpenSignEditorPacket packet) {
   }

   @Override
   public void handleParticleEvent(ClientboundLevelParticlesPacket packet) {
   }

   @Override
   public void handlePlayerCombatEnd(ClientboundPlayerCombatEndPacket packet) {
   }

   @Override
   public void handlePlayerCombatEnter(ClientboundPlayerCombatEnterPacket packet) {
   }

   @Override
   public void handleSetCamera(ClientboundSetCameraPacket packet) {
   }

   @Override
   public void handleSetChunkCacheCenter(ClientboundSetChunkCacheCenterPacket packet) {
      if (this.world != null) {
         this.world.getChunkSource().setChunkMapCenter(packet.getX(), packet.getZ());
      }
   }

   @Override
   public void handleSetSimulationDistance(ClientboundSetSimulationDistancePacket packet) {
      if (this.world != null) {
         this.world.setSimulationDistance(packet.simulationDistance());
      }
   }

   @Override
   public void handleStopSoundEvent(ClientboundStopSoundPacket packet) {
   }

   @Override
   public void handleTagQueryPacket(ClientboundTagQueryPacket packet) {
   }

   @Override
   public void handleTickingState(ClientboundTickingStatePacket packet) {
   }

   @Override
   public void handleTickingStep(ClientboundTickingStepPacket packet) {
   }

   @Override
   public void handleDisguisedChat(ClientboundDisguisedChatPacket packet) {
      this.client.onPlayerChat(packet.chatType().decorate(packet.message()));
   }

   @Override
   public void handlePlayerChat(ClientboundPlayerChatPacket packet) {
      Component content = packet.unsignedContent() != null ? packet.unsignedContent() : Component.literal(packet.body().content());
      this.client.onPlayerChat(packet.chatType().decorate(content));
   }

   @Override
   public void handleSystemChat(ClientboundSystemChatPacket packet) {
      this.client.onChat(packet.content(), !packet.overlay());
   }

   @Override
   public void handleDeleteChat(ClientboundDeleteChatPacket packet) {
   }

   @Override
   public void handleLightUpdatePacket(ClientboundLightUpdatePacket packet) {
      BotWorld botWorld = this.world;
      if (botWorld != null) {
         int chunkX = packet.getX();
         int chunkZ = packet.getZ();
         ClientboundLightUpdatePacketData lightData = packet.getLightData();
         this.readLightData(chunkX, chunkZ, lightData);
         BotWorld_RenderListener listener = botWorld.getRenderListener();
         if (listener != null) {
            listener.onChunkChanged(chunkX, chunkZ);
         }
      }
   }

   @Override
   public void handlePlaceRecipe(ClientboundPlaceGhostRecipePacket packet) {
   }

   @Override
   public void handleRecipeBookAdd(ClientboundRecipeBookAddPacket packet) {
   }

   @Override
   public void handleRecipeBookRemove(ClientboundRecipeBookRemovePacket packet) {
   }

   @Override
   public void handleRecipeBookSettings(ClientboundRecipeBookSettingsPacket packet) {
   }

   @Override
   public void handleCustomChatCompletions(ClientboundCustomChatCompletionsPacket packet) {
   }

   @Override
   public void handleResetScore(ClientboundResetScorePacket packet) {
      ScoreHolder holder = ScoreHolder.forNameOnly(packet.owner());
      String name = packet.objectiveName();
      if (name == null) {
         this.scoreboard.resetAllPlayerScores(holder);
      } else {
         Objective objective = this.scoreboard.getObjective(name);
         if (objective != null) {
            this.scoreboard.resetSinglePlayerScore(holder, objective);
         }
      }
   }

   @Override
   public void handleWaypoint(ClientboundTrackedWaypointPacket packet) {
   }

   @Override
   public void handleTestInstanceBlockStatus(ClientboundTestInstanceBlockStatus packet) {
   }

   @Override
   public void handleServerData(ClientboundServerDataPacket packet) {
   }

   @Override
   public void handleLowDiskSpaceWarning(ClientboundLowDiskSpaceWarningPacket packet) {
   }

   @Override
   public void handleGameTestHighlightPos(ClientboundGameTestHighlightPosPacket packet) {
   }

   @Override
   public void handleDebugSample(ClientboundDebugSamplePacket packet) {
   }

   @Override
   public void handleDebugChunkValue(ClientboundDebugChunkValuePacket packet) {
   }

   @Override
   public void handleDebugBlockValue(ClientboundDebugBlockValuePacket packet) {
   }

   @Override
   public void handleDebugEntityValue(ClientboundDebugEntityValuePacket packet) {
   }

   @Override
   public void handleDebugEvent(ClientboundDebugEventPacket packet) {
   }

   @Override
   public void handleBlockChangedAck(ClientboundBlockChangedAckPacket packet) {
      if (this.world != null) {
         this.world.handlePlayerActionResponse(packet.sequence());
      }
   }

   public CommandDispatcher<CommandSourceStack> getCommandDispatcher() {
      return this.commands != null ? this.commands.getDispatcher() : null;
   }

   public BotCommandSource getCommandSource() {
      return null;
   }
}
