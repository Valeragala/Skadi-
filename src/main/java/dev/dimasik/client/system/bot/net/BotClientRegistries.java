package dev.dimasik.client.system.bot.net;

import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.RegistryDataCollector;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.core.RegistrySynchronization.PackedRegistryEntry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.minecraft.tags.TagNetworkSerialization.NetworkPayload;

final class BotClientRegistries {
   private final RegistryDataCollector collector = new RegistryDataCollector();

   void putDynamicRegistry(ResourceKey<? extends Registry<?>> key, List<PackedRegistryEntry> entries) {
      this.collector.appendContents(key, entries);
   }

   void putTags(Map<ResourceKey<? extends Registry<?>>, NetworkPayload> tags) {
      this.collector.appendTags(tags);
   }

   Frozen createRegistryManager(ResourceProvider resourceProvider, Frozen frozen) {
      return this.collector.collectGameRegistries(resourceProvider, frozen, false);
   }
}
