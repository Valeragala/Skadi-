package dev.dimasik.client.module.autobuy.holyworld;


import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class PriceParser {
   private static final Pattern UNIT_PRICE = Pattern.compile("(?i)Цена за 1 ед\\.?:\\s*\\$?([\\d\\s\\u00A0.,]+)");
   private static final Pattern TOTAL_PRICE = Pattern.compile("(?i)(?:^|\\n|\\r)Цена:\\s*\\$?([\\d\\s\\u00A0.,]+)");
   private static final Pattern FUNTIME_DOLLAR_PRICE = Pattern.compile("\\$([0-9][0-9\\s,._]*)");
   private static final Pattern DOLLAR_SUFFIX_PRICE = Pattern.compile("([0-9][0-9\\s,._]*)\\s*\\$");
   private static final Pattern GENERAL_PRICE = Pattern.compile("(?i)(?:цена|стоимость|price)[:\\s]*\\$?([0-9][0-9\\s,._]*)");
   private static final Pattern DURABILITY = Pattern.compile(
      "(?imu)^[\\p{Zs}\\t•▪»|\\-]*(?:Прочность|Прочка|Durability)[\\p{Zs}\\t:»\\-]*([\\d]+)[\\p{Zs}\\t]*%"
   );
   private static final Pattern SELLER = Pattern.compile("(?i)(?:Продавец|Seller|Игрок|Владелец)[:\\s]+(?:\\[[^\\]]+\\]\\s*)?([A-Za-z0-9_]{2,32})");
   private static final Pattern COUNT_X = Pattern.compile("(?i)(?:^|\\s)[xх]([0-9]{1,4})(?:$|\\s)");
   private static final Pattern COUNT_PCS = Pattern.compile("(?i)(?:^|\\s)([0-9]{1,4})\\s*(?:шт|pcs|ед)");
   private static final Pattern COUNT_LORE = Pattern.compile("(?i)(?:Количество|Кол-во)[:\\s]*([0-9]{1,4})");
   private static final ThreadLocal<Map<AutoBuyContext, Map<Integer, PriceParser.CachedLot>>> LOT_CACHES = ThreadLocal.withInitial(WeakHashMap::new);

   private PriceParser() {
   }

   public static Lot parse(int slot, ItemStack stack) {
      return parse(slot, stack, AutoBuyContext.MAIN);
   }

   public static Lot parse(int slot, ItemStack stack, AutoBuyContext context) {
      Map<Integer, PriceParser.CachedLot> cache = LOT_CACHES.get().computeIfAbsent(context, key -> new HashMap<>());
      if (stack != null && !stack.isEmpty()) {
         PriceParser.CachedLot cached = cache.get(slot);
         if (cached != null && ItemStack.matches(cached.snapshot(), stack)) {
            return cached.lot();
         } else {
            Lot lot = parseUncached(slot, stack, context);
            if (cache.size() >= 128 && !cache.containsKey(slot)) {
               cache.clear();
            }

            cache.put(slot, new PriceParser.CachedLot(stack.copy(), lot));
            return lot;
         }
      } else {
         cache.remove(slot);
         return null;
      }
   }

   private static Lot parseUncached(int slot, ItemStack stack, AutoBuyContext context) {
      if (stack != null && !stack.isEmpty()) {
         if (stack.getItem() == Items.BARRIER) {
            return Lot.barrier(slot);
         } else {
            String name = stack.getHoverName().getString();
            String loreStr = buildLoreString(stack, context);
            int count = parseCount(stack, loreStr);
            long unit = parseNumber(UNIT_PRICE, loreStr);
            long total = parseNumber(TOTAL_PRICE, loreStr);
            if (unit <= 0L && total <= 0L) {
               long compPrice = extractFunTimeComponentPrice(stack);
               if (compPrice > 0L) {
                  total = compPrice;
               }
            }

            if (unit <= 0L && total <= 0L) {
               long p = parseNumber(FUNTIME_DOLLAR_PRICE, loreStr);
               if (p > 0L) {
                  total = p;
               }
            }

            if (unit <= 0L && total <= 0L) {
               long p = parseNumber(DOLLAR_SUFFIX_PRICE, loreStr);
               if (p > 0L) {
                  total = p;
               }
            }

            if (unit <= 0L && total <= 0L) {
               long p = parseNumber(GENERAL_PRICE, loreStr);
               if (p > 0L) {
                  total = p;
               }
            }

            if (unit <= 0L && total > 0L && count > 0) {
               unit = total / count;
            } else if (unit > 0L && total <= 0L && count > 0) {
               try {
                  total = Math.multiplyExact(unit, (long)count);
               } catch (ArithmeticException var19) {
                  return null;
               }
            }

            if (unit <= 0L) {
               return null;
            } else {
               String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
               int durability = parseDurability(stack, loreStr);
               String seller = "";
               Matcher sm = SELLER.matcher(loreStr);
               if (sm.find()) {
                  seller = sm.group(1);
               }

               Map<String, String> pbv = new HashMap<>();
               Set<String> ench = new HashSet<>();
               Map<String, String> custom = new HashMap<>();
               boolean hasMarkers = extractMarkers(stack, pbv, ench, custom);
               Lot lot = new Lot(slot, itemId, name, loreStr, seller, count, unit, total, durability, false, hasMarkers, pbv, ench, custom);
               lot.potionEffects = potionEffects(stack);
               lot.sharpness = parseSharpness(stack, loreStr);
               lot.enchantments = parseEnchantments(stack, name + "\n" + loreStr);
               return lot;
            }
         }
      } else {
         return null;
      }
   }

   public static Lot parseForMatch(ItemStack stack) {
      return parseForMatch(stack, AutoBuyContext.MAIN);
   }

   public static Lot parseForMatch(ItemStack stack, AutoBuyContext context) {
      if (stack != null && !stack.isEmpty() && stack.getItem() != Items.BARRIER) {
         String name = stack.getHoverName().getString();
         String loreStr = buildLoreString(stack, context);
         String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
         int durability = parseDurability(stack, loreStr);
         Map<String, String> pbv = new HashMap<>();
         Set<String> ench = new HashSet<>();
         Map<String, String> custom = new HashMap<>();
         boolean hasMarkers = extractMarkers(stack, pbv, ench, custom);
         Lot lot = new Lot(-1, itemId, name, loreStr, "", stack.getCount(), 0L, 0L, durability, false, hasMarkers, pbv, ench, custom);
         lot.potionEffects = potionEffects(stack);
         lot.sharpness = parseSharpness(stack, loreStr);
         lot.enchantments = parseEnchantments(stack, name + "\n" + loreStr);
         return lot;
      } else {
         return null;
      }
   }

   private static Set<String> potionEffects(ItemStack stack) {
      Set<String> out = new HashSet<>();

      try {
         PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
         if (contents != null) {
            for (MobEffectInstance effect : contents.getAllEffects()) {
               out.add(effect.getEffect().getRegisteredName());
            }
         }
      } catch (Throwable var5) {
         
      }

      return out;
   }

   private static boolean extractMarkers(ItemStack stack, Map<String, String> pbv, Set<String> ench, Map<String, String> custom) {
      boolean hasMarkers = false;

      try {
         if (stack.get(DataComponents.CUSTOM_NAME) != null) {
            hasMarkers = true;
         }
      } catch (Throwable var17) {
         
      }

      try {
         ItemEnchantments enchants = stack.get(DataComponents.ENCHANTMENTS);
         if (enchants != null && !enchants.isEmpty()) {
            hasMarkers = true;
         }
      } catch (Throwable var16) {
         
      }

      try {
         CustomData nbtComp = stack.get(DataComponents.CUSTOM_DATA);
         if (nbtComp == null || nbtComp.isEmpty()) {
            return hasMarkers;
         }

         hasMarkers = true;
         CompoundTag nbt = nbtComp.copyTag();
         if (nbt == null) {
            return hasMarkers;
         }

         if (nbt.get("PublicBukkitValues") instanceof CompoundTag pbvNbt) {
            for (String key : pbvNbt.keySet()) {
               pbv.put(key, nbtToString(pbvNbt.get(key)));
            }
         }

         Tag enchEl = nbt.get("Enchantments");
         if (enchEl instanceof ListTag) {
            for (Tag el : (ListTag)enchEl) {
               if (el instanceof CompoundTag compound) {
                  Tag idEl = compound.get("id");
                  if (idEl != null) {
                     String id = nbtToString(idEl);
                     if (id != null && !id.isEmpty() && !id.startsWith("minecraft:")) {
                        ench.add(id);
                     }
                  }
               }
            }
         }

         for (String key : nbt.keySet()) {
            if (!key.equals("PublicBukkitValues")
               && !key.equals("Enchantments")
               && !key.equals("display")
               && !key.equals("HideFlags")
               && !key.startsWith("VV|")) {
               Tag elx = nbt.get(key);
               if (elx != null) {
                  if (elx instanceof CompoundTag child) {
                     for (String childKey : child.keySet()) {
                        Tag childEl = child.get(childKey);
                        if (childEl != null && !(childEl instanceof CompoundTag) && !(childEl instanceof ListTag)) {
                           custom.put(key + "." + childKey, nbtToString(childEl));
                        }
                     }
                  } else if (!(elx instanceof ListTag)) {
                     custom.put(key, nbtToString(elx));
                  }
               }
            }
         }
      } catch (Throwable var18) {
         
      }

      return hasMarkers;
   }

   private static String nbtToString(Tag el) {
      if (el == null) {
         return "";
      } else {
         String s = el.toString();
         if (!(el instanceof StringTag)) {
            if (!s.isEmpty()) {
               char last = s.charAt(s.length() - 1);
               if ("bBsSlLfFdD".indexOf(last) >= 0 && s.length() > 1) {
                  String trimmed = s.substring(0, s.length() - 1);
                  if (trimmed.matches("-?\\d+(\\.\\d+)?")) {
                     return trimmed;
                  }
               }
            }

            return s;
         } else {
            if (s.length() >= 2 && s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"') {
               s = s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
            } else if (s.length() >= 2 && s.charAt(0) == '\'' && s.charAt(s.length() - 1) == '\'') {
               s = s.substring(1, s.length() - 1).replace("\\'", "'").replace("\\\\", "\\");
            }

            return s;
         }
      }
   }

   private static Map<String, Integer> parseEnchantments(ItemStack stack, String text) {
      Map<String, Integer> levels = AutoBuyEnchantments.fromText(text);

      for (DataComponentType<ItemEnchantments> type : List.of(DataComponents.ENCHANTMENTS, DataComponents.STORED_ENCHANTMENTS)) {
         ItemEnchantments enchantments = stack.get(type);
         if (enchantments != null) {
            for (Entry<Holder<Enchantment>> enchantment : enchantments.entrySet()) {
               levels.put(enchantment.getKey().getRegisteredName(), enchantment.getIntValue());
            }
         }
      }

      CustomData custom = stack.get(DataComponents.CUSTOM_DATA);
      if (custom != null) {
         CompoundTag tag = custom.copyTag();

         for (String listName : List.of("Enchantments", "StoredEnchantments")) {
            Tag var8 = tag.get(listName);
            if (var8 instanceof ListTag) {
               for (Tag element : (ListTag)var8) {
                  if (element instanceof CompoundTag enchantment) {
                     String id = nbtToString(enchantment.get("id"));

                     try {
                        int level = Integer.parseInt(nbtToString(enchantment.get("lvl")));
                        if (id.startsWith("minecraft:")) {
                           levels.put(id, level);
                        }

                        for (AutoBuyEnchantments.Enchantment known : AutoBuyEnchantments.SWORD) {
                           if (!known.id().startsWith("minecraft:") && id.contains(known.id())) {
                              levels.put(known.id(), level);
                           }
                        }

                        if (id.contains("farmer")) {
                           levels.put("farmer", level);
                        }
                     } catch (NumberFormatException var17) {
                     }
                  }
               }
            }
         }
      }

      return levels;
   }

   private static int parseDurability(ItemStack stack, String lore) {
      return AutoBuyDurability.remaining(stack.getMaxDamage(), stack.getDamageValue(), lore);
   }

   private static int parseCount(ItemStack stack, String lore) {
      Matcher mx = COUNT_X.matcher(lore);
      if (mx.find()) {
         try {
            int c = Integer.parseInt(mx.group(1));
            if (c > 0) {
               return Math.max(stack.getCount(), c);
            }
         } catch (NumberFormatException var8) {
         }
      }

      Matcher mp = COUNT_PCS.matcher(lore);
      if (mp.find()) {
         try {
            int c = Integer.parseInt(mp.group(1));
            if (c > 0) {
               return Math.max(stack.getCount(), c);
            }
         } catch (NumberFormatException var7) {
         }
      }

      Matcher ml = COUNT_LORE.matcher(lore);
      if (ml.find()) {
         try {
            int c = Integer.parseInt(ml.group(1));
            if (c > 0) {
               return Math.max(stack.getCount(), c);
            }
         } catch (NumberFormatException var6) {
         }
      }

      return Math.max(1, stack.getCount());
   }

   private static long extractFunTimeComponentPrice(ItemStack stack) {
      try {
         DataComponentMap compMap = stack.getComponents();
         if (compMap != null) {
            String comp = compMap.toString();
            int idx = comp.indexOf("literal{ $");
            if (idx != -1) {
               int end = comp.indexOf("}[style={color=", idx);
               if (end != -1) {
                  String num = comp.substring(idx + 10, end).replaceAll("[^0-9]", "");
                  if (!num.isEmpty()) {
                     long v = Long.parseLong(num);
                     if (v > 0L) {
                        return v;
                     }
                  }
               }
            }
         }
      } catch (Throwable var8) {
         
      }

      return -1L;
   }

   private static long parseNumber(Pattern pattern, String text) {
      Matcher m = pattern.matcher(text);
      if (!m.find()) {
         return -1L;
      } else {
         String digits = m.group(1).replaceAll("[\\s\\u00A0.,_]+", "");
         if (digits.isEmpty()) {
            return -1L;
         } else {
            try {
               return Long.parseLong(digits);
            } catch (NumberFormatException var5) {
               return -1L;
            }
         }
      }
   }

   private static String buildLoreString(ItemStack stack, AutoBuyContext context) {
      StringBuilder sb = new StringBuilder();

      try {
         TooltipContext ctx = context.level() != null ? TooltipContext.of(context.level()) : TooltipContext.EMPTY;
         List<Component> tooltip = stack.getTooltipLines(ctx, context.player(), TooltipFlag.ADVANCED);
         if (tooltip != null) {
            for (Component line : tooltip) {
               if (line != null) {
                  sb.append(line.getString()).append('\n');
               }
            }
         }
      } catch (Throwable var10) {
         
      }

      ItemLore lore = stack.get(DataComponents.LORE);
      if (lore != null) {
         for (Component linex : lore.lines()) {
            if (linex != null) {
               sb.append(linex.getString()).append('\n');
            }
         }
      }

      try {
         ItemEnchantments enchants = stack.get(DataComponents.ENCHANTMENTS);
         if (enchants != null) {
            for (Entry<Holder<Enchantment>> entry : enchants.entrySet()) {
               String k = entry.getKey().getRegisteredName();
               int lvl = entry.getIntValue();
               if (k.contains("sharpness") || k.contains("острота")) {
                  sb.append("Острота ").append(lvl).append('\n');
                  sb.append("Острота ").append(toRoman(lvl)).append('\n');
                  sb.append("Sharpness ").append(lvl).append('\n');
                  sb.append("Sharpness ").append(toRoman(lvl)).append('\n');
               }
            }
         }
      } catch (Throwable var9) {
         
      }

      return sb.toString();
   }

   private static int parseSharpness(ItemStack stack, String lore) {
      try {
         ItemEnchantments enchants = stack.get(DataComponents.ENCHANTMENTS);
         if (enchants != null) {
            for (Entry<Holder<Enchantment>> entry : enchants.entrySet()) {
               String k = entry.getKey().getRegisteredName();
               if (k.contains("sharpness") || k.contains("острота")) {
                  return entry.getIntValue();
               }
            }
         }
      } catch (Throwable var6) {
         
      }

      String lower = lore.toLowerCase(Locale.ROOT);
      String norm = TextNormalizer.normalize(lore);
      if (norm.contains("острота 10")
         || norm.contains("sharpness 10")
         || norm.contains("острота x")
         || norm.contains("sharpness x")
         || lower.contains("острота 10")
         || lower.contains("sharpness 10")
         || lower.contains("острота x")
         || lower.contains("sharpness x")
         || lower.contains("острота ⅹ")
         || lower.contains("sharpness ⅹ")) {
         return 10;
      } else if (norm.contains("острота 9")
         || norm.contains("sharpness 9")
         || norm.contains("острота ix")
         || norm.contains("sharpness ix")
         || lower.contains("острота 9")
         || lower.contains("sharpness 9")
         || lower.contains("острота ix")
         || lower.contains("sharpness ix")
         || lower.contains("острота ⅸ")
         || lower.contains("sharpness ⅸ")) {
         return 9;
      } else if (norm.contains("острота 8")
         || norm.contains("sharpness 8")
         || norm.contains("острота viii")
         || norm.contains("sharpness viii")
         || lower.contains("острота 8")
         || lower.contains("sharpness 8")
         || lower.contains("острота viii")
         || lower.contains("sharpness viii")
         || lower.contains("острота ⅷ")
         || lower.contains("sharpness ⅷ")) {
         return 8;
      } else if (norm.contains("острота 7")
         || norm.contains("sharpness 7")
         || norm.contains("острота vii")
         || norm.contains("sharpness vii")
         || lower.contains("острота 7")
         || lower.contains("sharpness 7")
         || lower.contains("острота vii")
         || lower.contains("sharpness vii")
         || lower.contains("острота Ⅶ")
         || lower.contains("sharpness Ⅶ")
         || lower.contains("острота ⅶ")
         || lower.contains("sharpness ⅶ")) {
         return 7;
      } else if (norm.contains("острота 6")
         || norm.contains("sharpness 6")
         || norm.contains("острота vi")
         || norm.contains("sharpness vi")
         || lower.contains("острота 6")
         || lower.contains("sharpness 6")
         || lower.contains("острота vi")
         || lower.contains("sharpness vi")
         || lower.contains("острота ⅵ")
         || lower.contains("sharpness ⅵ")) {
         return 6;
      } else if (norm.contains("острота 5")
         || norm.contains("sharpness 5")
         || norm.contains("острота v")
         || norm.contains("sharpness v")
         || lower.contains("острота 5")
         || lower.contains("sharpness 5")
         || lower.contains("острота v")
         || lower.contains("sharpness v")
         || lower.contains("острота ⅴ")
         || lower.contains("sharpness ⅴ")) {
         return 5;
      } else if (norm.contains("острота 4")
         || norm.contains("sharpness 4")
         || norm.contains("острота iv")
         || norm.contains("sharpness iv")
         || lower.contains("острота 4")
         || lower.contains("sharpness 4")
         || lower.contains("острота iv")
         || lower.contains("sharpness iv")
         || lower.contains("острота ⅳ")
         || lower.contains("sharpness ⅳ")) {
         return 4;
      } else if (norm.contains("острота 3")
         || norm.contains("sharpness 3")
         || norm.contains("острота iii")
         || norm.contains("sharpness iii")
         || lower.contains("острота 3")
         || lower.contains("sharpness 3")
         || lower.contains("острота iii")
         || lower.contains("sharpness iii")
         || lower.contains("острота ⅲ")
         || lower.contains("sharpness ⅲ")) {
         return 3;
      } else if (norm.contains("острота 2")
         || norm.contains("sharpness 2")
         || norm.contains("острота ii")
         || norm.contains("sharpness ii")
         || lower.contains("острота 2")
         || lower.contains("sharpness 2")
         || lower.contains("острота ii")
         || lower.contains("sharpness ii")
         || lower.contains("острота ⅱ")
         || lower.contains("sharpness ⅱ")) {
         return 2;
      } else {
         return !norm.contains("острота 1")
               && !norm.contains("sharpness 1")
               && !norm.contains("острота i")
               && !norm.contains("sharpness i")
               && !lower.contains("острота 1")
               && !lower.contains("sharpness 1")
               && !lower.contains("острота i")
               && !lower.contains("sharpness i")
               && !lower.contains("острота ⅰ")
               && !lower.contains("sharpness ⅰ")
            ? 0
            : 1;
      }
   }

   private static String toRoman(int n) {
      return switch (n) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         case 7 -> "VII";
         case 8 -> "VIII";
         case 9 -> "IX";
         case 10 -> "X";
         default -> String.valueOf(n);
      };
   }

   private record CachedLot(ItemStack snapshot, Lot lot) {
   }
}

