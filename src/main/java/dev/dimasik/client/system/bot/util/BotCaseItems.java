package dev.dimasik.client.system.bot.util;

import dev.dimasik.client.system.bot.BotLog;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * Предметы и меню для {@link dev.dimasik.client.system.bot.modules.BotAutoCase}:
 * поиск зелий опыта и эндер-сундука, цены лотов, уровень «Остроты», подсказки предметов.
 *
 * <p>Перенесено из статических методов модуля Brokke
 * {@code brokke.cc.core.module.impl.misc.AutoCase} (плюс {@code EnchantmentUtility}),
 * чтобы модуль бота не тянул за собой весь AutoCase главного клиента.
 */
public final class BotCaseItems {
   private static final Pattern NUM_PATTERN = Pattern.compile("(\\d{1,3}(?:[\\s,._]\\d{3})+|\\d+)");
   private static final Pattern COUNT_X = Pattern.compile("(?i)\\bx\\s*(\\d{1,4})\\b");
   private static final Pattern COUNT_PCS = Pattern.compile("(?i)\\b(\\d{1,4})\\s*(?:шт|штук|pcs)\\b");
   private static final Pattern COUNT_LABEL = Pattern.compile("(?i)(?:Количество|Count)[:\\s]+(\\d+)");
   private static final Pattern FUNTIME_PRICE_PATTERN = Pattern.compile("\\$([0-9][0-9\\s,._]*)");
   private static final Pattern HW_UNIT_PRICE_PATTERN = Pattern.compile("(?i)Цена за 1 ед\\.?:\\s*([\\d\\s\\u00A0]+)");
   private static final Pattern HW_TOTAL_PRICE_PATTERN = Pattern.compile("(?i)(?:^|\\n|\\r|[^а-яa-z])Цена:\\s*([\\d\\s\\u00A0]+)");

   private BotCaseItems() {
   }

   public static int findCheapestExpBottleSlot(AbstractContainerMenu handler) {
      if (handler == null) {
         return -1;
      } else {
         int limit = Math.min(45, handler.slots.size());
         int bestSlot = -1;
         long lowest = Long.MAX_VALUE;

         for (int i = 0; i < limit; i++) {
            Slot slot = handler.getSlot(i);
            ItemStack stack = slot.getItem();
            if (stack != null && !stack.isEmpty() && stack.getItem() != Items.AIR && !isIgnoredAuctionItem(stack) && isExpBottle(stack)) {
               long unit = getUnitPrice(stack);
               if (unit > 0L && unit < lowest) {
                  lowest = unit;
                  bestSlot = i;
               }
            }
         }

         return bestSlot;
      }
   }

   public static int findEnderChestSlot(AbstractContainerMenu handler) {
      if (handler == null) {
         return 45;
      } else {
         int limit = Math.min(54, handler.slots.size());

         for (int i = 0; i < limit; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (stack != null && !stack.isEmpty() && stack.is(Items.ENDER_CHEST)) {
               return i;
            }
         }

         return 45;
      }
   }

   public static int findExpBottleSlotInDialog(AbstractContainerMenu handler) {
      if (handler == null) {
         return 2;
      } else {
         int limit = Math.min(9, handler.slots.size());

         for (int i = 0; i < limit; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (stack != null && !stack.isEmpty() && isExpBottle(stack)) {
               return i;
            }
         }

         return 2;
      }
   }

   public static long findLowestUnitPrice(AbstractContainerMenu handler, ItemStack targetStack, int targetSharpness) {
      if (handler == null) {
         return -1L;
      } else {
         long lowest = Long.MAX_VALUE;
         int limit = Math.min(45, handler.slots.size());
         boolean isTargetNetherite = isNetheriteSword(targetStack);

         for (int i = 0; i < limit; i++) {
            Slot slot = handler.getSlot(i);
            ItemStack stack = slot.getItem();
            if (stack != null
               && !stack.isEmpty()
               && stack.getItem() != Items.AIR
               && !isIgnoredAuctionItem(stack)
               && (isTargetNetherite ? isNetheriteSword(stack) : isDiamondSword(stack))) {
               if (targetSharpness > 0) {
                  int stackSharpness = getSharpnessLevel(stack);
                  if (stackSharpness != targetSharpness) {
                     continue;
                  }
               }

               long unit = getUnitPrice(stack);
               if (unit > 0L && unit < lowest) {
                  lowest = unit;
               }
            }
         }

         return lowest == Long.MAX_VALUE ? -1L : lowest;
      }
   }

   public static int getSharpnessLevel(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         try {
            ItemEnchantments comp = stack.get(DataComponents.ENCHANTMENTS);
            if (comp == null && stack.is(Items.ENCHANTED_BOOK)) {
               comp = stack.get(DataComponents.STORED_ENCHANTMENTS);
            }

            if (comp != null) {
               for (Entry<Holder<Enchantment>> entry : comp.entrySet()) {
                  if (entry.getKey().is(Enchantments.SHARPNESS)) {
                     return entry.getIntValue();
                  }
               }
            }
         } catch (Exception var9) {
            BotLog.swallow(var9);
         }

         try {
            int lvl = enchantmentLevel(stack, Enchantments.SHARPNESS);
            if (lvl > 0) {
               return lvl;
            }
         } catch (Exception var8) {
            BotLog.swallow(var8);
         }

         label172:
         for (String line : collectTooltipLines(stack)) {
            if (line != null && !line.isEmpty()) {
               String clean = BotText.stripFormatting(line).trim().toLowerCase(Locale.ROOT);
               if (clean.contains("острота") || clean.contains("sharpness")) {
                  clean = clean.replace('Ⅹ', 'x')
                     .replace('Ⅸ', '9')
                     .replace('Ⅷ', '8')
                     .replace('Ⅶ', '7')
                     .replace('Ⅵ', '6')
                     .replace('Ⅴ', '5')
                     .replace('Ⅳ', '4')
                     .replace('Ⅲ', '3')
                     .replace('Ⅱ', '2')
                     .replace('Ⅰ', '1');
                  if (!clean.contains("острота 10") && !clean.contains("sharpness 10") && !clean.contains("острота x") && !clean.contains("sharpness x")) {
                     if (!clean.contains("острота 9") && !clean.contains("sharpness 9") && !clean.contains("острота ix") && !clean.contains("sharpness ix")) {
                        if (!clean.contains("острота 8")
                           && !clean.contains("sharpness 8")
                           && !clean.contains("острота viii")
                           && !clean.contains("sharpness viii")) {
                           if (!clean.contains("острота 7")
                              && !clean.contains("sharpness 7")
                              && !clean.contains("острота vii")
                              && !clean.contains("sharpness vii")) {
                              if (!clean.contains("острота 6")
                                 && !clean.contains("sharpness 6")
                                 && !clean.contains("острота vi")
                                 && !clean.contains("sharpness vi")) {
                                 if (!clean.contains("острота 5")
                                    && !clean.contains("sharpness 5")
                                    && !clean.contains("острота v")
                                    && !clean.contains("sharpness v")) {
                                    if (!clean.contains("острота 4")
                                       && !clean.contains("sharpness 4")
                                       && !clean.contains("острота iv")
                                       && !clean.contains("sharpness iv")) {
                                       if (!clean.contains("острота 3")
                                          && !clean.contains("sharpness 3")
                                          && !clean.contains("острота iii")
                                          && !clean.contains("sharpness iii")) {
                                          if (!clean.contains("острота 2")
                                             && !clean.contains("sharpness 2")
                                             && !clean.contains("острота ii")
                                             && !clean.contains("sharpness ii")) {
                                             if (!clean.contains("острота 1")
                                                && !clean.contains("sharpness 1")
                                                && !clean.contains("острота i")
                                                && !clean.contains("sharpness i")) {
                                                Matcher m = NUM_PATTERN.matcher(clean);

                                                long parsed;
                                                do {
                                                   if (!m.find()) {
                                                      continue label172;
                                                   }

                                                   parsed = BotText.parseDigits(m.group(1));
                                                } while (parsed < 1L || parsed > 100L);

                                                return (int)parsed;
                                             }

                                             return 1;
                                          }

                                          return 2;
                                       }

                                       return 3;
                                    }

                                    return 4;
                                 }

                                 return 5;
                              }

                              return 6;
                           }

                           return 7;
                        }

                        return 8;
                     }

                     return 9;
                  }

                  return 10;
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public static boolean hasAuctionItems(AbstractContainerMenu handler) {
      if (handler == null) {
         return false;
      } else {
         int limit = Math.min(45, handler.slots.size());

         for (int i = 0; i < limit; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (stack != null && !stack.isEmpty() && stack.getItem() != Items.AIR && !isIgnoredAuctionItem(stack)) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean isDiamondSword(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.is(Items.DIAMOND_SWORD)) {
         return true;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
         if (path.equals("diamond_sword")) {
            return true;
         } else {
            String name = safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("алмаз") && (name.contains("меч") || name.contains("sword"));
         }
      }
   }

   public static boolean isExpBottle(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.is(Items.EXPERIENCE_BOTTLE)) {
         return true;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
         if (!path.contains("experience_bottle") && !path.contains("exp_bottle")) {
            String name = safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("опыт") || name.contains("бутылочк") || name.contains("пузырек");
         } else {
            return true;
         }
      }
   }

   public static boolean isNetheriteSword(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.is(Items.NETHERITE_SWORD)) {
         return true;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
         if (path.equals("netherite_sword")) {
            return true;
         } else {
            String name = safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("незерит") && (name.contains("меч") || name.contains("sword"));
         }
      }
   }

   public static long parsePrice(String text, long defaultVal) {
      if (text != null && !text.trim().isEmpty()) {
         try {
            String clean = text.replaceAll("[^0-9]", "");
            if (!clean.isEmpty()) {
               return Long.parseLong(clean);
            }
         } catch (Exception var4) {
            BotLog.swallow(var4);
         }

         return defaultVal;
      } else {
         return defaultVal;
      }
   }

   public static boolean isIgnoredAuctionItem(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (stack.getItem() != Items.BARRIER && stack.getItem() != Items.AIR) {
            String name = safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("назад") || name.contains("вперед") || name.contains("следующая") || name.contains("предыдущая");
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static long getUnitPrice(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (isIgnoredAuctionItem(stack)) {
            return -1L;
         } else {
            List<String> lines = collectTooltipLines(stack);
            int count = Math.max(1, parseRealCount(stack, lines));

            for (String line : lines) {
               String clean = BotText.stripFormatting(line).replace(' ', ' ');
               Matcher m1 = HW_UNIT_PRICE_PATTERN.matcher(clean);
               if (m1.find()) {
                  long val = BotText.parseDigits(m1.group(1));
                  if (val > 0L) {
                     return val;
                  }
               }
            }

            for (String linex : lines) {
               String clean = BotText.stripFormatting(linex).replace(' ', ' ');
               Matcher m2 = HW_TOTAL_PRICE_PATTERN.matcher(clean);
               if (m2.find()) {
                  long val = BotText.parseDigits(m2.group(1));
                  if (val > 0L) {
                     return Math.max(1L, val / count);
                  }
               }
            }

            for (String linexx : lines) {
               Matcher mf = FUNTIME_PRICE_PATTERN.matcher(BotText.stripFormatting(linexx));
               if (mf.find()) {
                  long val = BotText.parseDigits(mf.group(1));
                  if (val > 0L) {
                     return Math.max(1L, val / count);
                  }
               }
            }

            DataComponentMap tag = stack.getComponents();
            if (tag != null) {
               String comp = tag.toString();
               int idx = comp.indexOf("literal{ $");
               if (idx != -1) {
                  int end = comp.indexOf("}[style={color=green}]", idx);
                  if (end != -1) {
                     String num = comp.substring(idx + 10, end).replaceAll("[^0-9]", "");

                     try {
                        long v = Long.parseLong(num);
                        if (v > 0L) {
                           return Math.max(1L, v / count);
                        }
                     } catch (Exception var10) {
                        BotLog.swallow(var10);
                     }
                  }
               }
            }

            for (String linexxx : lines) {
               String clean = BotText.stripFormatting(linexxx).toLowerCase(Locale.ROOT);
               if (clean.contains("цена") || clean.contains("price") || clean.contains("стоим") || clean.contains("$")) {
                  Matcher m = NUM_PATTERN.matcher(clean);
                  if (m.find()) {
                     long v = BotText.parseDigits(m.group(1));
                     if (v > 0L) {
                        if (!clean.contains("за шт") && !clean.contains("за 1") && !clean.contains("/шт")) {
                           return Math.max(1L, v / count);
                        }

                        return v;
                     }
                  }
               }
            }

            return -1L;
         }
      } else {
         return -1L;
      }
   }

   public static List<String> collectTooltipLines(ItemStack stack) {
      List<String> list = new ArrayList<>();
      if (stack != null && !stack.isEmpty()) {
         try {
            Minecraft client = Minecraft.getInstance();
            TooltipContext ctx = client.level != null ? TooltipContext.of(client.level) : TooltipContext.EMPTY;
            List<Component> tooltip = stack.getTooltipLines(ctx, client.player, TooltipFlag.ADVANCED);
            if (tooltip != null) {
               for (Component text : tooltip) {
                  if (text != null) {
                     list.add(text.getString());
                  }
               }
            }
         } catch (Exception var7) {
            BotLog.swallow(var7);
         }

         if (list.isEmpty()) {
            list.add(safeName(stack));
         }

         ItemLore lore = stack.get(DataComponents.LORE);
         if (lore != null) {
            for (Component line : lore.lines()) {
               if (line != null) {
                  String str = line.getString();
                  if (!list.contains(str)) {
                     list.add(str);
                  }
               }
            }
         }

         return list;
      } else {
         return list;
      }
   }

   public static String safeName(ItemStack stack) {
      try {
         return stack.getHoverName().getString();
      } catch (Exception var2) {
         return "";
      }
   }

   public static int parseRealCount(ItemStack stack, List<String> lines) {
      if (stack != null && !stack.isEmpty()) {
         for (String line : lines) {
            String clean = BotText.stripFormatting(line);
            Matcher mx = COUNT_X.matcher(clean);
            if (mx.find()) {
               int c = safeInt(mx.group(1));
               if (c > 0) {
                  return c;
               }
            }

            Matcher mp = COUNT_PCS.matcher(clean);
            if (mp.find()) {
               int c = safeInt(mp.group(1));
               if (c > 0) {
                  return c;
               }
            }

            Matcher ml = COUNT_LABEL.matcher(clean);
            if (ml.find()) {
               int c = safeInt(ml.group(1));
               if (c > 0) {
                  return c;
               }
            }
         }

         String name = safeName(stack);
         Matcher mxx = COUNT_X.matcher(name);
         if (mxx.find()) {
            int c = safeInt(mxx.group(1));
            if (c > 0) {
               return c;
            }
         }

         Matcher mpx = COUNT_PCS.matcher(name);
         if (mpx.find()) {
            int c = safeInt(mpx.group(1));
            if (c > 0) {
               return c;
            }
         }

         return Math.max(1, stack.getCount());
      } else {
         return 1;
      }
   }

   public static int safeInt(String s) {
      try {
         return Integer.parseInt(s);
      } catch (Exception var2) {
         return -1;
      }
   }

   /**
    * Уровень зачарования: перенесено из {@code brokke.cc.utils.inventory.EnchantmentUtility}.
    */
   public static int enchantmentLevel(ItemStack stack, ResourceKey<Enchantment> enchantment) {
      if (stack == null || stack.isEmpty()) {
         return 0;
      }

      ItemEnchantments comp = stack.is(Items.ENCHANTED_BOOK)
         ? stack.get(DataComponents.STORED_ENCHANTMENTS)
         : stack.get(DataComponents.ENCHANTMENTS);
      if (comp != null) {
         for (Entry<Holder<Enchantment>> entry : comp.entrySet()) {
            if (entry.getKey().is(enchantment)) {
               return entry.getIntValue();
            }
         }
      }

      return 0;
   }
}
