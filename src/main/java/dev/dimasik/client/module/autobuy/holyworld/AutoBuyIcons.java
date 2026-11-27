package dev.dimasik.client.module.autobuy.holyworld;

import com.google.common.collect.ArrayListMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ResolvableProfile;

/**
 * Auction icons for HolyWorld entries. Sphere skull textures are ported from Brokke's
 * {@code AutoBuyIcons} so the custom HolyWorld spheres render as real sphere heads instead of
 * plain player heads.
 */
public final class AutoBuyIcons {
   private static final String SPEED = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZGM5MzY1NjQyYzZlZGRjZmVkZjViNWUxNGUyYmM3MTI1N2Q5ZTRhMzM2M2QxMjNjNmYzM2M1NWNhZmJmNmQifX19";
   private static final String CERBERUS = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYjA5NWE3ZmQ5MGRhYTFiYmU3MDY5MDg5NzQwZTA1ZDBiZmM2NjI5NmVlM2M0MGVlNzFhNGUwYTY2MTZiMmJiYyJ9fX0=";
   private static final String MYTHICAL = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZmFmZjJlYjQ5OGU1YzZhMDQ0ODRmMGM5Zjc4NWI0NDg0NzlhYjIxM2RmOTVlYzkxMTc2YTMwOGExMmFkZDcwIn19fQ==";
   private static final String FLASH = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNzc0MDBlYTE5ZGJkODRmNzVjMzlhZDY4MjNhYzRlZjc4NmYzOWY0OGZjNmY4NDYwMjM2NmFjMjliODM3NDIyIn19fQ==";
   private static final String ARMORTALITY = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZWE2MmI5ZGU2YTI2Yjg2ODY5Y2EyMmVhNDBmMWJkZTgwYTA0MzBhNTQ1NDdiZWNjZThmZGE4NzA3Nzc3MjU4ZiJ9fX0=";
   private static final String IMMORTALITY = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvODNlZDRjZTIzOTMzZTY2ZTA0ZGYxNjA3MDY0NGY3NTk5ZWViNTUzMDdmN2VhZmU4ZDkyZjQwZmIzNTIwODYzYyJ9fX0=";

   private static final Map<String, ItemStack> CACHE = new HashMap<>();

   private AutoBuyIcons() {
   }

   public static ItemStack stack(ItemEntry entry) {
      if (entry == null) {
         return ItemStack.EMPTY;
      }
      String label = entry.displayName != null && !entry.displayName.isBlank() ? entry.displayName : entry.searchQuery;
      return stack(entry.itemId, label);
   }

   /** Resolves an icon for a chat-receipt name by looking the name up in the HolyWorld database. */
   public static ItemStack byName(String displayName) {
      if (displayName == null || displayName.isBlank()) {
         return ItemStack.EMPTY;
      }
      for (ItemEntry entry : ItemDatabase.getDatabase("HolyWorld")) {
         boolean byDisplayName = entry.displayName != null && !entry.displayName.isBlank()
            && TextNormalizer.nameMatches(entry.displayName, displayName);
         boolean bySearchQuery = entry.searchQuery != null && !entry.searchQuery.isBlank()
            && TextNormalizer.nameMatches(entry.searchQuery, displayName);
         if (byDisplayName || bySearchQuery) {
            ItemStack icon = stack(entry);
            if (!icon.isEmpty()) {
               return icon;
            }
         }
      }
      return stack(null, displayName);
   }

   public static ItemStack stack(String itemId, String displayName) {
      String key = itemId + "\u0000" + displayName;
      ItemStack cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }
      ItemStack stack;
      try {
         stack = create(itemId, displayName);
      } catch (RuntimeException exception) {
         stack = ItemStack.EMPTY;
      }
      CACHE.put(key, stack);
      return stack;
   }

   /** Sphere skull with the Brokke texture applied. */
   public static ItemStack sphere(String texture) {
      ItemStack stack = new ItemStack(Items.PLAYER_HEAD);
      ArrayListMultimap<String, Property> properties = ArrayListMultimap.create();
      properties.put("textures", new Property("textures", texture));
      GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(texture.getBytes(java.nio.charset.StandardCharsets.UTF_8)), "Sphere", new PropertyMap(properties));
      stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(profile));
      return stack;
   }

   private static ItemStack create(String itemId, String displayName) {
      String lower = displayName == null ? "" : displayName.toLowerCase(Locale.ROOT);
      if (lower.contains("сфера") || lower.contains("сферы") || lower.contains("sphere") || "minecraft:player_head".equals(itemId)) {
         if (lower.contains("скорост") || lower.contains("speed")) {
            return sphere(SPEED);
         }
         if (lower.contains("флеш") || lower.contains("флэш") || lower.contains("flash")) {
            return sphere(FLASH);
         }
         if (lower.contains("арморталити") || lower.contains("armortality")) {
            return sphere(ARMORTALITY);
         }
         if (lower.contains("имморталити") || lower.contains("immortality")) {
            return sphere(IMMORTALITY);
         }
         if (lower.contains("цербер") || lower.contains("cerber")) {
            return sphere(CERBERUS);
         }
         if (lower.contains("мифическ") || lower.contains("mythic")) {
            return sphere(MYTHICAL);
         }
      }

      if (lower.contains("черепашь")) {
         ItemStack stack = new ItemStack(Items.POTION);
         stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.TURTLE_MASTER));
         return stack;
      }
      if (lower.contains("осколоч") && (lower.contains("энд") || lower.contains("эндер"))) {
         return new ItemStack(Items.ENDERMAN_SPAWN_EGG);
      }

      Item item;
      if ((!lower.contains("трапка") || lower.contains("взрывная")) && (itemId == null || !itemId.contains("popped_winlend_fruit"))) {
         if (itemId == null || itemId.isBlank()) {
            return ItemStack.EMPTY;
         }
         Identifier id = Identifier.tryParse(itemId);
         if (id == null) {
            return ItemStack.EMPTY;
         }
         item = BuiltInRegistries.ITEM.getValue(id);
         if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
         }
      } else {
         item = Items.POPPED_CHORUS_FRUIT;
      }

      ItemStack stack = new ItemStack(item);
      if (item == Items.NETHERITE_SWORD
         || item == Items.NETHERITE_PICKAXE
         || item == Items.NETHERITE_HELMET
         || item == Items.NETHERITE_CHESTPLATE
         || item == Items.NETHERITE_LEGGINGS
         || item == Items.NETHERITE_BOOTS
         || item == Items.TRIDENT
         || item == Items.SNOWBALL
         || item == Items.ENCHANTED_BOOK
         || lower.contains("талисман")
         || lower.contains("универсальный ключ")
         || item == Items.GOLDEN_PICKAXE && lower.contains("джейк")
         || item == Items.COMPASS && lower.contains("особый")) {
         stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
      }
      return stack;
   }
}
