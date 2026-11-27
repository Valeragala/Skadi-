package dev.dimasik.client.module.autobuy.holyworld;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map.Entry;

public final class ItemDatabase {
   public static volatile List<ItemEntry> HOLYWORLD_LIST = List.of();
   public static volatile List<ItemEntry> LIST = List.of();

   private ItemDatabase() {
   }

   public static synchronized void reload() {
      List<ItemEntry> entries = List.copyOf(loadBuiltin("/assets/dimasik/autobuy-holyworld-items.json"));
      HOLYWORLD_LIST = entries;
      LIST = entries;
   }

   public static List<ItemEntry> getDatabase(String mode) {
      if (HOLYWORLD_LIST.isEmpty()) {
         reload();
      }

      return HOLYWORLD_LIST;
   }

   private static List<ItemEntry> loadBuiltin(String resourcePath) {
      List<ItemEntry> out = new ArrayList<>();

      try {
         Object items;
         try (InputStream in = ItemDatabase.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
               return out;
            }

            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            if (root.has("items") && root.get("items").isJsonArray()) {
               for (JsonElement el : root.getAsJsonArray("items")) {
                  JsonObject o = el.getAsJsonObject();
                  ItemEntry entry = new ItemEntry();
                  entry.itemId = str(o, "itemId", "");
                  entry.displayName = str(o, "displayName", null);
                  entry.searchQuery = str(o, "searchQuery", null);
                  entry.loreKeyword = str(o, "loreKeyword", null);
                  entry.requireCustom = bool(o, "custom");
                  entry.matchAnySword = bool(o, "matchAnySword");
                  entry.configurableEnchantments = bool(o, "configurableEnchantments");
                  if (o.has("requiredEnchantments") && o.get("requiredEnchantments").isJsonObject()) {
                     for (Entry<String, JsonElement> enchantment : o.getAsJsonObject("requiredEnchantments").entrySet()) {
                        entry.requiredEnchantments.put(enchantment.getKey(), enchantment.getValue().getAsInt());
                     }
                  }

                  entry.potionEffect = str(o, "potionEffect", null);
                  if (o.has("markers") && o.get("markers").isJsonArray()) {
                     for (JsonElement me : o.getAsJsonArray("markers")) {
                        JsonObject mo = me.getAsJsonObject();
                        String type = str(mo, "type", "");
                        String key = str(mo, "key", "");
                        String value = str(mo, "value", "");
                        switch (type) {
                           case "PBV":
                              entry.markers.add(Marker.pbv(key, value));
                              break;
                           case "CUSTOM_DATA":
                              entry.markers.add(Marker.customData(key, value));
                              break;
                           case "CUSTOM_ENCH":
                              entry.markers.add(Marker.customEnch(key));
                        }
                     }
                  }

                  entry.minDurabilityPercent = 0;
                  out.add(entry);
               }

               return out;
            }

            items = out;
         }

         return (List<ItemEntry>)items;
      } catch (Throwable var20) {
         return new ArrayList<>();
      }
   }

   private static String str(JsonObject o, String key, String def) {
      return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : def;
   }

   private static boolean bool(JsonObject o, String key) {
      return o.has(key) && !o.get(key).isJsonNull() && o.get(key).getAsBoolean();
   }
}


