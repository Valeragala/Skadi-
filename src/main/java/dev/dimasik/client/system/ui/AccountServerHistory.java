package dev.dimasik.client.system.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.dimasik.client.system.config.ConfigStorage;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.multiplayer.ServerData;

/** Successful multiplayer joins, kept separately from the editable account list. */
public final class AccountServerHistory extends ConfigStorage {
   private static AccountServerHistory instance;
   private final Map<String, List<ServerData>> accounts = new LinkedHashMap<>();

   private AccountServerHistory() {
      super("config/skadi", "account-servers.json");
      this.m_5560();
   }

   public static AccountServerHistory get() {
      if (instance == null) instance = new AccountServerHistory();
      return instance;
   }

   public List<ServerData> servers(String nickname) {
      return List.copyOf(this.accounts.getOrDefault(key(nickname), List.of()));
   }

   public void recordJoin(String nickname, ServerData server) {
      if (nickname == null || nickname.isBlank() || server == null || server.ip == null || server.ip.isBlank()) return;
      List<ServerData> history = this.accounts.computeIfAbsent(key(nickname), unused -> new ArrayList<>());
      String address = addressKey(server.ip);
      ServerData previous = history.stream().filter(entry -> addressKey(entry.ip).equals(address)).findFirst().orElse(null);
      ServerData entry = new ServerData(server.name == null || server.name.isBlank() ? server.ip : server.name,
            server.ip.trim(), ServerData.Type.OTHER);
      byte[] icon = server.getIconBytes();
      if (icon == null && previous != null) icon = previous.getIconBytes();
      if (icon != null) entry.setIconBytes(icon.clone());
      history.removeIf(saved -> addressKey(saved.ip).equals(address));
      history.addFirst(entry);
      this.m_5559();
   }

   private static String key(String name) {
      return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
   }

   private static String addressKey(String address) {
      String value = key(address);
      return value.endsWith(":25565") ? value.substring(0, value.length() - 6) : value;
   }

   @Override
   protected void m_809() {
      JsonObject root = new JsonObject();
      this.accounts.forEach((nickname, history) -> {
         JsonArray entries = new JsonArray();
         for (ServerData server : history) {
            JsonObject entry = new JsonObject();
            entry.addProperty("name", server.name);
            entry.addProperty("address", server.ip);
            if (server.getIconBytes() != null) entry.addProperty("icon", Base64.getEncoder().encodeToString(server.getIconBytes()));
            entries.add(entry);
         }
         root.add(nickname, entries);
      });
      this.m_5558(root);
   }

   @Override
   protected void m_808() {
      this.accounts.clear();
      String contents = this.m_5557();
      if (contents == null || contents.isBlank()) return;
      JsonObject root = JsonParser.parseString(contents).getAsJsonObject();
      for (Map.Entry<String, JsonElement> account : root.entrySet()) {
         if (!account.getValue().isJsonArray()) continue;
         List<ServerData> history = this.accounts.computeIfAbsent(key(account.getKey()), unused -> new ArrayList<>());
         for (JsonElement value : account.getValue().getAsJsonArray()) {
            try {
               JsonObject entry = value.getAsJsonObject();
               String address = entry.get("address").getAsString().trim();
               if (address.isEmpty() || history.stream().anyMatch(saved -> addressKey(saved.ip).equals(addressKey(address)))) continue;
               String name = entry.has("name") ? entry.get("name").getAsString() : address;
               ServerData server = new ServerData(name, address, ServerData.Type.OTHER);
               if (entry.has("icon")) {
                  try {
                     String encoded = entry.get("icon").getAsString();
                     if (encoded.length() <= 150000) server.setIconBytes(ServerData.validateIcon(Base64.getDecoder().decode(encoded)));
                  } catch (RuntimeException ignored) {
                     // A damaged icon must not discard the server or the rest of the account history.
                  }
               }
               history.add(server);
            } catch (RuntimeException ignored) {
               // Skip malformed entries while keeping the remaining history usable.
            }
         }
      }
   }
}
