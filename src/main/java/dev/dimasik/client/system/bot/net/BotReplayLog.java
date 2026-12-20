package dev.dimasik.client.system.bot.net;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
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
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundDeleteChatPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundMountScreenOpenPacket;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerRotationPacket;
import net.minecraft.network.protocol.game.ClientboundRecipeBookSettingsPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundServerDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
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
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.network.protocol.game.ClientboundTickingStepPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateRecipesPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket.Pos;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket.PosRot;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket.Rot;

public final class BotReplayLog {
   private static final int MAX_ENTRIES = 20000;
   private static final Set<Class<?>> SKIP = Set.of(
      ClientboundLoginPacket.class,
      ClientboundRespawnPacket.class,
      ClientboundLevelChunkWithLightPacket.class,
      ClientboundLightUpdatePacket.class,
      ClientboundForgetLevelChunkPacket.class,
      ClientboundChunksBiomesPacket.class,
      ClientboundChunkBatchStartPacket.class,
      ClientboundChunkBatchFinishedPacket.class,
      ClientboundBlockUpdatePacket.class,
      ClientboundSectionBlocksUpdatePacket.class,
      ClientboundBlockEntityDataPacket.class,
      ClientboundBlockEventPacket.class,
      ClientboundBlockDestructionPacket.class,
      ClientboundAddEntityPacket.class,
      ClientboundRemoveEntitiesPacket.class,
      ClientboundSetEntityDataPacket.class,
      ClientboundSetEquipmentPacket.class,
      Pos.class,
      Rot.class,
      PosRot.class,
      ClientboundEntityPositionSyncPacket.class,
      ClientboundTeleportEntityPacket.class,
      ClientboundRotateHeadPacket.class,
      ClientboundSetEntityMotionPacket.class,
      ClientboundAnimatePacket.class,
      ClientboundEntityEventPacket.class,
      ClientboundHurtAnimationPacket.class,
      ClientboundDamageEventPacket.class,
      ClientboundSetPassengersPacket.class,
      ClientboundSetEntityLinkPacket.class,
      ClientboundUpdateAttributesPacket.class,
      ClientboundUpdateMobEffectPacket.class,
      ClientboundRemoveMobEffectPacket.class,
      ClientboundTakeItemEntityPacket.class,
      ClientboundSoundPacket.class,
      ClientboundSoundEntityPacket.class,
      ClientboundStopSoundPacket.class,
      ClientboundLevelParticlesPacket.class,
      ClientboundLevelEventPacket.class,
      ClientboundExplodePacket.class,
      ClientboundPlayerPositionPacket.class,
      ClientboundPlayerRotationPacket.class,
      ClientboundMoveVehiclePacket.class,
      ClientboundPlayerChatPacket.class,
      ClientboundDisguisedChatPacket.class,
      ClientboundDeleteChatPacket.class,
      ClientboundSystemChatPacket.class,
      ClientboundBundlePacket.class,
      ClientboundOpenScreenPacket.class,
      ClientboundContainerClosePacket.class,
      ClientboundContainerSetContentPacket.class,
      ClientboundContainerSetSlotPacket.class,
      ClientboundSetPlayerInventoryPacket.class,
      ClientboundSetCursorItemPacket.class,
      ClientboundContainerSetDataPacket.class,
      ClientboundOpenSignEditorPacket.class,
      ClientboundOpenBookPacket.class,
      ClientboundMountScreenOpenPacket.class,
      ClientboundSetTitleTextPacket.class,
      ClientboundSetSubtitleTextPacket.class,
      ClientboundSetActionBarTextPacket.class,
      ClientboundSetTitlesAnimationPacket.class,
      ClientboundClearTitlesPacket.class,
      ClientboundBlockChangedAckPacket.class,
      ClientboundCommandSuggestionsPacket.class,
      ClientboundStartConfigurationPacket.class,
      ClientboundKeepAlivePacket.class,
      ClientboundPingPacket.class,
      ClientboundDisconnectPacket.class,
      ClientboundCustomPayloadPacket.class,
      ClientboundResourcePackPushPacket.class,
      ClientboundResourcePackPopPacket.class
   );
   private static final Set<Class<?>> LATEST_ONLY = Set.of(
      ClientboundSetTimePacket.class,
      ClientboundSetHealthPacket.class,
      ClientboundSetExperiencePacket.class,
      ClientboundTabListPacket.class,
      ClientboundSetHeldSlotPacket.class,
      ClientboundPlayerAbilitiesPacket.class,
      ClientboundSetDefaultSpawnPositionPacket.class,
      ClientboundSetChunkCacheCenterPacket.class,
      ClientboundSetChunkCacheRadiusPacket.class,
      ClientboundSetSimulationDistancePacket.class,
      ClientboundCommandsPacket.class,
      ClientboundChangeDifficultyPacket.class,
      ClientboundInitializeBorderPacket.class,
      ClientboundServerDataPacket.class,
      ClientboundUpdateRecipesPacket.class,
      ClientboundRecipeBookSettingsPacket.class,
      ClientboundSetCameraPacket.class,
      ClientboundTickingStatePacket.class,
      ClientboundTickingStepPacket.class
   );
   private final Map<Class<?>, Packet<?>> latest = new LinkedHashMap<>();
   private final ArrayDeque<Packet<?>> ordered = new ArrayDeque<>();

   public synchronized void record(Packet<?> packet) {
      if (packet instanceof ClientboundBundlePacket bundle) {
         for (Packet<?> child : bundle.subPackets()) {
            this.record(child);
         }
      } else {
         Class<?> type = packet.getClass();
         if (!SKIP.contains(type)) {
            if (LATEST_ONLY.contains(type)) {
               this.latest.remove(type);
               this.latest.put(type, packet);
            } else {
               this.ordered.addLast(packet);

               while (this.ordered.size() > 20000) {
                  this.ordered.pollFirst();
               }
            }
         }
      }
   }

   public synchronized void clear() {
      this.latest.clear();
      this.ordered.clear();
   }

   public synchronized List<Packet<?>> snapshot() {
      List<Packet<?>> out = new ArrayList<>(this.latest.size() + this.ordered.size());
      out.addAll(this.latest.values());
      out.addAll(this.ordered);
      return out;
   }
}
