package dev.dimasik.client.system.bot.net;

import com.mojang.authlib.GameProfile;
import java.util.Map;
import net.minecraft.core.RegistryAccess.Frozen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.flag.FeatureFlagSet;

public record BotConnectionState(
   GameProfile profile,
   Frozen receivedRegistries,
   FeatureFlagSet enabledFeatures,
   String brand,
   Map<Identifier, byte[]> serverCookies,
   Map<String, String> customReportDetails,
   ServerLinks serverLinks
) {
}
