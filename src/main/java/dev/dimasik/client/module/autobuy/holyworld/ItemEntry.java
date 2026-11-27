package dev.dimasik.client.module.autobuy.holyworld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ItemEntry {
   public String itemId;
   public String displayName;
   public String searchQuery;
   public String loreKeyword;
   public String potionEffect;
   public long maxUnitPrice;
   public long marketPrice;
   public long minUnitPrice;
   public int minDurabilityPercent;
   public boolean isArmor;
   public boolean matchAnySword;
   public boolean configurableEnchantments;
   public Map<String, Integer> requiredEnchantments = new HashMap<>();
   public boolean requireCustom;
   public boolean enabled = true;
   public boolean parseEnabled = true;
   public List<Marker> markers = new ArrayList<>();

   public ItemEntry() {
   }

   public ItemEntry(String itemId, long maxUnitPrice) {
      this.itemId = itemId;
      this.maxUnitPrice = maxUnitPrice;
   }

   public ItemEntry(String itemId, String displayName, long maxUnitPrice) {
      this.itemId = itemId;
      this.displayName = displayName;
      this.maxUnitPrice = maxUnitPrice;
   }

   public boolean matches(String otherItemId) {
      if (otherItemId == null) {
         return false;
      } else {
         return this.matchAnySword ? otherItemId.endsWith("_sword") : otherItemId.equals(this.itemId);
      }
   }

   public String label() {
      String s = this.displayName != null && !this.displayName.isBlank() ? this.displayName : this.itemId;
      if (this.loreKeyword != null && !this.loreKeyword.isBlank()) {
         s = s + " [" + this.loreKeyword + "]";
      }

      if (this.matchAnySword) {
         s = "Меч+" + s;
      }

      return s;
   }

   public String query() {
      if (this.searchQuery != null && !this.searchQuery.isBlank()) {
         return this.searchQuery;
      } else {
         return this.displayName != null && !this.displayName.isBlank() ? this.displayName : this.itemId;
      }
   }

   public List<Marker> resolveMarkers() {
      if (this.markers != null && !this.markers.isEmpty()) {
         return this.markers;
      } else {
         String dn = this.displayName == null ? "" : this.displayName.trim().toLowerCase(Locale.ROOT);
         String sq = this.searchQuery == null ? "" : this.searchQuery.trim().toLowerCase(Locale.ROOT);

         for (ItemEntry db : ItemDatabase.LIST) {
            if (db.markers != null && !db.markers.isEmpty()) {
               String dbName = db.displayName == null ? "" : db.displayName.toLowerCase(Locale.ROOT);
               String dbQuery = db.searchQuery == null ? "" : db.searchQuery.toLowerCase(Locale.ROOT);
               boolean idOk = (db.matchAnySword || db.itemId != null && db.itemId.equals(this.itemId))
                  && (!db.matchAnySword || this.itemId != null && this.itemId.endsWith("_sword"));
               if (idOk) {
                  if (!dn.isEmpty() && dn.equals(dbName)) {
                     return db.markers;
                  }

                  if (!sq.isEmpty() && sq.equals(dbQuery)) {
                     return db.markers;
                  }
               }
            }
         }

         return (List<Marker>)(this.markers != null ? this.markers : new ArrayList<>());
      }
   }

   public boolean isDamageableEquipment() {
      if (this.displayName != null) {
         String dn = this.displayName.toLowerCase(Locale.ROOT);
         if (dn.contains("джейк") || dn.contains("jake")) {
            return false;
         }
      }

      if (this.searchQuery != null) {
         String sq = this.searchQuery.toLowerCase(Locale.ROOT);
         if (sq.contains("джейк") || sq.contains("jake")) {
            return false;
         }
      }

      if (this.markers != null) {
         for (Marker m : this.markers) {
            if ("enchantments:spawner-getter-enchant".equals(m.key)) {
               return false;
            }
         }
      }

      if (this.isArmor || this.matchAnySword) {
         return true;
      } else if (this.itemId == null) {
         return false;
      } else {
         String id = this.itemId.toLowerCase(Locale.ROOT);
         return id.endsWith("_sword")
            || id.endsWith("_pickaxe")
            || id.endsWith("_helmet")
            || id.endsWith("_chestplate")
            || id.endsWith("_leggings")
            || id.endsWith("_boots")
            || id.endsWith("_axe")
            || id.endsWith("_shovel")
            || id.endsWith("_hoe")
            || id.contains("elytra")
            || id.contains("mace")
            || id.equals("minecraft:trident");
      }
   }
}

