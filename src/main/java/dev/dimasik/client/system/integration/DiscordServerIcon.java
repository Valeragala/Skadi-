package dev.dimasik.client.system.integration;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Discord fetches public image URLs; Minecraft's local icon bytes cannot be used as an RPC asset. */
public final class DiscordServerIcon {
   private static final String BADGE_BACKGROUND = "101a16";
   private DiscordServerIcon() {
   }

   public static ServerAsset current(Minecraft client) {
      if (client == null || client.level == null || client.isLocalServer() || client.getConnection() == null) return null;
      ServerData server = client.getConnection().getServerData();
      if (server == null || server.ip == null || server.ip.isBlank()) return null;
      String address = server.ip.trim();
      String source = "https://api.mcsrvstat.us/icon/" + URLEncoder.encode(address, StandardCharsets.UTF_8);
      // Minecraft favicons are 64px. Keep that size inside a 96px opaque canvas:
      // the padding protects the logo from Discord's circular small-image crop.
      // Both bg and cbg are required: fill transparent logo pixels AND the added margin.
      String image = "https://wsrv.nl/?url=" + URLEncoder.encode(source, StandardCharsets.UTF_8)
            + "&w=96&h=96&fit=contain&we&bg=" + BADGE_BACKGROUND
            + "&cbg=" + BADGE_BACKGROUND + "&output=png";
      String name = server.name == null ? "" : server.name.replaceAll("\u00a7.", "").trim();
      String text = name.isEmpty() || name.equalsIgnoreCase(address) ? address : name + " | " + address;
      // Discord limits asset hover text to 128 characters.
      int end = text.offsetByCodePoints(0, Math.min(128, text.codePointCount(0, text.length())));
      return new ServerAsset(image, text.substring(0, end));
   }

   public record ServerAsset(String image, String text) {
   }
}
