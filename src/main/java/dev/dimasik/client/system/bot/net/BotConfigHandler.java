package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.BotLog;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.minecraft.client.multiplayer.KnownPacksManager;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.core.RegistrySynchronization.PackedRegistryEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import net.minecraft.network.protocol.configuration.ClientConfigurationPacketListener;
import net.minecraft.network.protocol.configuration.ClientboundCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ClientboundRegistryDataPacket;
import net.minecraft.network.protocol.configuration.ClientboundResetChatPacket;
import net.minecraft.network.protocol.configuration.ClientboundSelectKnownPacks;
import net.minecraft.network.protocol.configuration.ClientboundUpdateEnabledFeaturesPacket;
import net.minecraft.network.protocol.configuration.ServerboundAcceptCodeOfConductPacket;
import net.minecraft.network.protocol.configuration.ServerboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ServerboundSelectKnownPacks;
import net.minecraft.network.protocol.game.GameProtocols;
import net.minecraft.network.protocol.game.GameProtocols.Context;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.CloseableResourceManager;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.entity.animal.wolf.WolfVariants;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import org.slf4j.Logger;

public final class BotConfigHandler extends BotCommonHandler implements ClientConfigurationPacketListener {
   public static final Logger LOGGER = LogUtils.getLogger();
   public final GameProfile profile;
   public final Frozen receivedRegistries;
   public final BotClientRegistries clientRegistries = new BotClientRegistries();
   public final Map<ResourceKey<? extends Registry<?>>, Integer> receivedRegistryEntries = new HashMap<>();
   public FeatureFlagSet enabledFeatures;
   public KnownPacksManager knownPacks;

   public BotConfigHandler(BotClient var1, BotConnection var2, BotConnectionState var3) {
      super(var1, var2, var3);
      this.profile = var3.profile();
      this.receivedRegistries = var3.receivedRegistries();
      this.enabledFeatures = var3.enabledFeatures();
   }

   @Override
   public void handleRegistryData(ClientboundRegistryDataPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.clientRegistries.putDynamicRegistry(packet.registry(), packet.entries());
      this.receivedRegistryEntries.merge(packet.registry(), packet.entries().size(), Integer::sum);
   }

   @Override
   public void handleUpdateTags(ClientboundUpdateTagsPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.clientRegistries.putTags(packet.getTags());
   }

   @Override
   public void handleEnabledFeatures(ClientboundUpdateEnabledFeaturesPacket packet) {
      this.enabledFeatures = FeatureFlags.REGISTRY.fromNames(packet.features());
   }

   @Override
   public void handleSelectKnownPacks(ClientboundSelectKnownPacks packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      if (this.knownPacks == null) {
         this.knownPacks = new KnownPacksManager();
      }

      this.send(new ServerboundSelectKnownPacks(this.knownPacks.trySelectingPacks(packet.knownPacks())));
   }

   @Override
   public void handleResetChat(ClientboundResetChatPacket packet) {
   }

   @Override
   public void handleConfigurationFinished(ClientboundFinishConfigurationPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      if (this.connection.isOpen() && this.connection.getPacketListener() == this) {
         this.installMissingWolfVariantFallback();

         Frozen immutable;
         try {
            immutable = this.openClientDataPack(var1x -> this.clientRegistries.createRegistryManager(var1x, this.receivedRegistries));
         } catch (RuntimeException var5) {
            LOGGER.error("Bot {} registry loading failed", this.client.getName(), var5);
            this.connection.disconnect(Component.literal("registry loading failed"));
            return;
         }

         BotConnectionState botconnectionstate = new BotConnectionState(
            this.profile, immutable, this.enabledFeatures, this.brand, this.serverCookies, this.customReportDetails, this.serverLinks
         );
         BotPlayHandler botplayhandler = new BotPlayHandler(this.client, this.connection, botconnectionstate);
         this.client.setPlayHandler(botplayhandler);
         this.connection.setupInboundProtocol(GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(immutable)), botplayhandler);
         this.connection.send(ServerboundFinishConfigurationPacket.INSTANCE);
         this.connection.setupOutboundProtocol(GameProtocols.SERVERBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(immutable), new Context() {
            {
               Objects.requireNonNull(BotConfigHandler.this);
            }

            @Override
            public boolean hasInfiniteMaterials() {
               return false;
            }
         }));
      }
   }

   @Override
   public void handleCodeOfConduct(ClientboundCodeOfConductPacket packet) {
      PacketUtils.ensureRunningOnSameThread(packet, this, this.client.getPacketApplyBatcher());
      this.send(ServerboundAcceptCodeOfConductPacket.INSTANCE);
   }

   public <T> T openClientDataPack(Function<ResourceProvider, T> var1) {
      if (this.knownPacks == null) {
         return var1.apply(ResourceProvider.EMPTY);
      } else {
         CloseableResourceManager lifecycledresourcemanager = this.knownPacks.createResourceManager();

         Object var3;
         try {
            var3 = var1.apply(lifecycledresourcemanager);
         } finally {
            if (lifecycledresourcemanager != null) {
               try {
                  lifecycledresourcemanager.close();
               } catch (Throwable var10) {
                  BotLog.swallow(var10);
               }
            }
         }

         return (T)var3;
      }
   }

   public void installMissingWolfVariantFallback() {
      if (this.receivedRegistryEntries.getOrDefault(Registries.WOLF_VARIANT, 0) <= 0) {
         List<ResourceKey<WolfVariant>> list = List.of(
            WolfVariants.PALE,
            WolfVariants.SPOTTED,
            WolfVariants.SNOWY,
            WolfVariants.BLACK,
            WolfVariants.ASHEN,
            WolfVariants.RUSTY,
            WolfVariants.WOODS,
            WolfVariants.CHESTNUT,
            WolfVariants.STRIPED
         );
         List<PackedRegistryEntry> list1 = list.stream().map(var0 -> new PackedRegistryEntry(var0.identifier(), Optional.empty())).toList();
         this.clientRegistries.putDynamicRegistry(Registries.WOLF_VARIANT, list1);
         if (this.knownPacks == null) {
            this.knownPacks = new KnownPacksManager();
         }

         LOGGER.debug("Bot {} installed wolf_variant registry fallback ({} entries)", this.client.getName(), list1.size());
      }
   }

   public void tick() {
   }

   @Override
   public ConnectionProtocol protocol() {
      return ConnectionProtocol.CONFIGURATION;
   }
}
