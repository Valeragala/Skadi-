package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.core.AhUtils;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import org.joml.Matrix4f;

public final class AhHelper extends Module {
   private static final long f_16025 = 60100L;
   private static AhHelper f_16026;
   private final IntegerSetting f_16027;
   private final IntegerSetting f_16079b;
   private final CheckboxSetting f_16028;
   private final CheckboxSetting f_16029;
   private final CheckboxSetting f_16030;
   private final CheckboxSetting f_16031;
   private final CheckboxSetting priceSeparator;
   private final MultiChoiceSetting serverMode;
   private final HolyWorldAhFeatures holyFeatures = new HolyWorldAhFeatures(this);
   private final AhEvent2<AntiServerSwapEvent> holyPacketListener = event -> handlePacket(event.m_5619());
   private final AhEvent2<AhEvent> f_16032;
   private final AhEvent2<AhEvent3> f_16033;
   private final AhEvent2<AimAssistEvent.LeCf1iKfPVPci6zr> auctionOverlayListener = event -> this.renderAuctionOverlay();
   private Map<Integer, Integer> auctionPriceColors = Map.of();
   private Set<Integer> f_16035;
   private AbstractContainerScreen<?> highlightedAuction;
   private Map<Integer, String> priceTags = Map.of();
   private AbstractContainerScreen<?> analyzedScreen;
   private final List<ItemStack> analyzedStacks = new ArrayList<>();
   private int analyzedSettingsKey;
   private long f_16036;
   private long f_16037;
   private static final String f_16038 = "AhHelper";
   private static final String f_16039 = "Помощник аукциона";
   private static final String f_16040 = "Поиск предмета в руке";
   private static final String f_16040b = "Поиск предмета в руке market";
   private static final String f_16041 = "Подсветка цен";
   private static final String f_16042 = "Четыре выгодных за штуку";
   private static final String f_16043 = "Цена за 1 предмет";
   private static final String f_16044 = "Перевыставление предметов";
   private static final long f_16045 = -1L;
   private static final long f_16046 = 300L;
   private static final long f_16047 = 4L;
   private static final long f_16048 = 4L;
   private static final String f_16049 = "хранилище";
   private static final String f_16050 = "storage";
   private static final long f_16051 = -1L;
   private static final long f_16052 = 60100L;
   private static final String f_16053 = "причин";
   private static final String f_16054 = "reason";
   private static final String f_16055 = "продано";
   private static final String f_16056 = "sold";
   private static final double f_16057 = Double.MAX_VALUE;
   private static final double f_16058 = Double.MAX_VALUE;
   private static final String f_16059 = "Цена за 1 шт:";
   private static final String f_16060 = "Цена";
   private static final String f_16061 = ".*\\$\\s*[\\d,.]+.*";
   private static final String f_16062 = "аукцион";
   private static final String f_16063 = "аукционы";
   private static final String f_16064 = "auction";
   private static final String f_16065 = "поиск";
   private static final String f_16066 = "search";
   private static final String f_16067 = "п:";
   private static final String f_16068 = "0a2z";
   private static final String f_16069 = "^\\[★\\]\\s*";
   private static final String f_16070 = "[★]";
   private static final String f_16071 = "^\\[.*?]\\s*";
   private static final String f_16072 = "\\s+";
   private static final String f_16073 = " ";
   private static final String f_16074 = "(?i)§[0-9A-FK-OR]";
   private static final String f_16075 = "(?i)&[0-9A-FK-OR]";
   private static final String f_16076 = "\\[[^]]*]";
   private static final String f_16077 = "\\s+";
   private static final String f_16078 = " ";

   private static final String CMD_AH = "ah search";
   private static final String CMD_MARKET = "market search ";
   private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d(?:[\\d,.]*\\d)?");

   /** Аналіз аукціону дорогий (регулярки по лору кожного слота), тому робимо його лише коли змінились предмети, екран або налаштування. */
   private boolean auctionChanged(AbstractContainerScreen<?> screen, List<Slot> lots) {
      int settingsKey = this.settingsKey();
      boolean changed = screen != this.analyzedScreen || settingsKey != this.analyzedSettingsKey || lots.size() != this.analyzedStacks.size();
      for (int i = 0; !changed && i < lots.size(); i++) {
         changed = lots.get(i).getItem() != this.analyzedStacks.get(i);
      }
      if (changed) {
         this.analyzedScreen = screen;
         this.analyzedSettingsKey = settingsKey;
         this.analyzedStacks.clear();
         for (Slot slot : lots) this.analyzedStacks.add(slot.getItem());
      }
      return changed;
   }

   private int settingsKey() {
      return java.util.Objects.hash(this.isHolyWorld(), this.f_16028.m_8768(), this.f_16029.m_8768(), this.f_16030.m_8768(),
              this.priceSeparator.m_8768(), this.holyFeatures.settingsKey());
   }

   private void clearAuctionState() {
      this.highlightedAuction = null;
      this.auctionPriceColors = Map.of();
      this.f_16035 = Set.of();
      this.priceTags = Map.of();
      this.analyzedScreen = null;
      this.analyzedStacks.clear();
   }

   private void m_5588() {
      if (!(f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen)) {
         if (this.analyzedScreen != null) this.clearAuctionState();
         return;
      }
      List<Slot> lots = this.m_5604(screen);
      if (!this.auctionChanged(screen, lots)) return;
      this.analyzeAuction(screen, lots);
   }

   private void analyzeAuction(AbstractContainerScreen<?> screen, List<Slot> var6) {
      if (m_5603(screen)) {
         this.highlightedAuction = screen;
         if (this.f_16028.m_8768() && !this.isHolyWorld()) {
            Map<AuctionItemKey, Double> minimumPrices = new HashMap<>();
            for (Slot slot : var6) {
               if (this.m_5595(slot)) {
                  minimumPrices.merge(auctionItemKey(slot.getItem()), this.m_5605(slot), Math::min);
               }
            }
            List<AuctionHighlight> candidates = new ArrayList<>();
            for (Slot slot : var6) {
               if (this.m_5595(slot)) {
                  double unitPrice = this.m_5605(slot);
                  double minimum = minimumPrices.get(auctionItemKey(slot.getItem()));
                  candidates.add(new AuctionHighlight(slot.index, unitPrice / minimum, unitPrice));
               }
            }
            candidates.sort(Comparator.comparingDouble(AuctionHighlight::ratio)
                    .thenComparingDouble(AuctionHighlight::unitPrice)
                    .thenComparingInt(AuctionHighlight::slotIndex));
            Map<Integer, Integer> colors = new HashMap<>();
            for (AuctionHighlight candidate : candidates.subList(0, Math.min(6, candidates.size()))) {
               double ratio = candidate.ratio();
               colors.put(candidate.slotIndex(), ratio <= 1.10 ? 0x7000E64D : ratio <= 1.30 ? 0x70FF9800 : 0x70FF3030);
            }
            this.auctionPriceColors = Map.copyOf(colors);
         } else {
            this.auctionPriceColors = Map.of();
         }

         if (this.isHolyWorld()) {
            Map<Integer, Integer> colors = new HashMap<>(this.auctionPriceColors);
            this.holyFeatures.addHighlights(var6, colors);
            this.auctionPriceColors = Map.copyOf(colors);
         }
         if (this.f_16029.m_8768() && !this.isHolyWorld()) {
            this.f_16035 = var6.stream()
                    .filter(this::m_5595)
                    .filter(var0 -> (this.isHolyWorld() ? HolyWorldAuctionPrice.count(var0.getItem()) : var0.getItem().getCount()) > 1)
                    .map(var1x -> new AhHelper.am7zQAkzqcjJsWYv(var1x.index, this.auctionPrice(var1x.getItem()), this.m_5605(var1x)))
                    .sorted(Comparator.comparingDouble(AhHelper.am7zQAkzqcjJsWYv::unitPrice))
                    .limit(f_16048)
                    .map(AhHelper.am7zQAkzqcjJsWYv::m_5586)
                    .collect(Collectors.toUnmodifiableSet());
         } else {
            this.f_16035 = Set.of();
         }

         Map<Integer, String> tags = new HashMap<>();
         for (Slot slot : var6) {
            if (slot.hasItem() && (this.auctionPriceColors.containsKey(slot.index) || this.f_16035.contains(slot.index))) {
               String tag = priceTag(slot.getItem());
               if (!tag.isEmpty()) tags.put(slot.index, tag);
            }
         }
         this.priceTags = Map.copyOf(tags);

         if (this.f_16030.m_8768() && !this.isHolyWorld()) {
            for (Slot var4 : var6) {
               ItemStack var5 = var4.getItem();
               if (var5 != null && !var5.isEmpty() && var5.getCount() > 1) {
                  this.m_5598(var5);
               }
            }
         }

         if (this.priceSeparator.m_8768() && !this.isHolyWorld()) {
            for (Slot slot : var6) {
               if (slot != null && slot.hasItem()) {
                  AuctionPriceFormatter.formatLore(slot.getItem());
               }
            }
         }
      } else {
         this.highlightedAuction = null;
         this.auctionPriceColors = Map.of();
         this.f_16035 = Set.of();
         this.priceTags = Map.of();
      }
   }

   private static String m_5589(long var0) {
      String var1 = Long.toString(var0);
      StringBuilder var2 = new StringBuilder();
      int var3 = 0;

      for (int var4 = var1.length() - 1; var4 >= 0; var4--) {
         if (var3 > 0 && var3 % 3 == 0) {
            var2.insert(0, ',');
         }

         var2.insert(0, var1.charAt(var4));
         var3++;
      }

      return var2.toString();
   }

   private static String m_5592(String var0) {
      return var0 == null ? "" : var0.replaceAll(f_16074, "").replaceAll(f_16075, "").replaceAll(f_16076, "").replaceAll(f_16077, f_16078).trim();
   }

   private void m_5593() {
      this.m_5588();
      if (this.isHolyWorld()) this.holyFeatures.tick(); else { this.holyFeatures.reset(); this.m_5597(); }
   }

   public static boolean m_5594(int var0) {
      return auctionHighlightColor(var0) != 0;
   }

   public static int auctionHighlightColor(int slotIndex) {
      return f_16026 != null && f_16026.m_776() && (f_16026.isHolyWorld() || f_16026.f_16028.m_8768())
              ? f_16026.auctionPriceColors.getOrDefault(slotIndex, 0) : 0;
   }

   public static boolean isHighlightedAuction(AbstractContainerScreen<?> screen) {
      return f_16026 != null && f_16026.m_776() && f_16026.highlightedAuction == screen;
   }

   public static String priceTag(ItemStack stack) {
      long price = f_16026 != null ? f_16026.auctionPrice(stack) : AhUtils.readAuctionPrice(stack);
      return price > 0L ? AuctionPriceTag.format(price) : "";
   }

   /** Draw only the price labels after the vanilla GUI and its original slot highlights. */
   private void renderAuctionOverlay() {
      if (!(f_11537.gui.screen() instanceof AbstractContainerScreen<?> screen)
            || !isHighlightedAuction(screen) || !(screen instanceof AuctionScreenLayout layout)) return;
      float scaleX = (float)f_11537.getWindow().getScreenWidth() / f_11537.getWindow().getGuiScaledWidth();
      float scaleY = (float)f_11537.getWindow().getScreenHeight() / f_11537.getWindow().getGuiScaledHeight();
      if (!Float.isFinite(scaleX) || !Float.isFinite(scaleY) || scaleX <= 0 || scaleY <= 0) return;
      Matrix4f previousMatrix = new Matrix4f(AimbotComponent5.m_4853());
      float previousAlpha = AimbotComponent5.m_4821();
      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4864(255.0F);
      try {
         for (Slot slot : this.m_5604(screen)) {
            String price = this.priceTags.get(slot.index);
            if (price == null || !slot.hasItem()) continue;
            boolean cheapest = m_5594(slot.index);
            boolean unitCheapest = m_5601(slot.index);
            if (!cheapest && !unitCheapest) continue;
            int color = cheapest ? 0xff000000 | (auctionHighlightColor(slot.index) & 0x00ffffff) : 0xff4be1ae;
            float left = (layout.ahHelperLeft() + slot.x - 1.0F) * scaleX;
            float top = (layout.ahHelperTop() + slot.y - 1.0F) * scaleY;
            float width = 18.0F * scaleX;
            float tagWidth = price.codePointCount(0, price.length()) * 5.5F + 5.0F;
            float tagLeft = left + width - tagWidth;
            float tagTop = top - 6.0F;
            AimbotComponent5.m_4817(tagLeft, tagTop, tagWidth, 11.0F, 2.0F, 0xe1141418);
            var font = ArmorDurabilityUtils.m_9590();
            float textWidth = AimbotComponent5.m_4847(font, price, 9);
            AimbotComponent5.m_4866(font, price, left + width - 2.0F - textWidth, tagTop + 1.0F, 9, color);
         }
      } finally {
         AimbotComponent5.m_4814(previousMatrix);
         AimbotComponent5.m_4864(previousAlpha);
      }
   }

   private boolean m_5595(Slot var1) {
      if (var1 == null || !var1.hasItem()) {
         return false;
      } else {
         return this.m_5599(var1.getItem()) ? false : this.auctionPrice(var1.getItem()) > 0;
      }
   }

   private void m_5596(AhEvent var1) {
      if (f_11537.gui.screen() == null || f_11537.gui.screen() instanceof AbstractContainerScreen) {
         if (var1.m_2116() == 1) {
            int var9 = var1.m_2117();
            this.holyFeatures.key(var9);
            boolean var10 = var9 == this.f_16027.m_8768();
            boolean var11 = var9 == this.f_16079b.m_8768();
            if (var10 || var11) {
               if (System.currentTimeMillis() - this.f_16036 >= f_16046) {
                  if (f_11537.player != null) {
                     if (var10) {
                        f_11537.player.connection.sendCommand(CMD_AH);
                        this.f_16036 = System.currentTimeMillis();
                     } else {
                        ItemStack var2 = f_11537.player.getMainHandItem();
                        if (var2 != null && !var2.isEmpty()) {
                           String var3 = m_5607(m_5606(var2));
                           if (!var3.isBlank()) {
                              f_11537.player.connection.sendCommand(CMD_MARKET + var3);
                              this.f_16036 = System.currentTimeMillis();
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void m_5597() {
      if (this.f_16031.m_8768()) {
         if (f_11537.gui.screen() instanceof AbstractContainerScreen var1) {
            if (f_11537.player != null && f_11537.gameMode != null) {
               String var7 = m_5600(var1.getTitle().getString());
               if (var7.contains(f_16049) || var7.contains(f_16050)) {
                  long var3 = System.currentTimeMillis();
                  if (this.f_16037 == f_16051 || var3 - this.f_16037 >= f_16052) {
                     NonNullList var5 = var1.getMenu().slots;
                     if (var5.size() > 52) {
                        Slot var6 = (Slot)var5.get(52);
                        if (var6 != null && var6.hasItem()) {
                           f_11537.gameMode.handleContainerInput(var1.getMenu().containerId, 52, 0, ContainerInput.QUICK_MOVE, f_11537.player);
                           this.f_16037 = var3;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void m_5598(ItemStack var1) {
      long var2 = this.auctionPrice(var1);
      if (var2 > 0) {
         int var3 = var1.getCount();
         if (var3 > 1) {
            ItemLore var6 = (ItemLore)var1.get(DataComponents.LORE);
            ArrayList<Component> var7 = new ArrayList<>();
            if (var6 != null) {
               for (Component var9 : var6.lines()) {
                  if (var9.getString().contains(f_16059)) {
                     return;
                  }

                  var7.add(var9);
               }
            }

            String var4 = m_5589(Math.round((double) var2 / var3));

            int var13 = -1;
            for (int var15 = 0; var15 < var7.size(); var15++) {
               String var12 = var7.get(var15).getString();
               if (var12.contains(f_16060) || var12.matches(f_16061)) {
                  var13 = var15;
                  break;
               }
            }

            Component var5 = null;
            if (var13 >= 0) {
               var5 = this.m_5608(var7.get(var13), var4);
            }
            if (var5 == null) {
               var5 = Component.literal(f_16059 + " ")
                       .withStyle(ChatFormatting.GREEN)
                       .append(Component.literal("$" + var4).withStyle(ChatFormatting.GREEN));
            }

            var7.add(var13 >= 0 ? var13 + 1 : var7.size(), var5);
            var1.set(DataComponents.LORE, new ItemLore(var7));
         }
      }
   }

   private Component m_5608(Component var1, String var2) {
      List<Seg> var3 = new ArrayList<>();
      var1.visit((style, text) -> {
         if (!text.isEmpty()) var3.add(new Seg(text, style));
         return Optional.empty();
      }, Style.EMPTY);

      boolean var4 = false;
      boolean var5 = false;
      MutableComponent var6 = Component.empty();

      for (Seg var7 : var3) {
         String var8 = var7.text();
         if (!var4) {
            Matcher var9 = NUMBER_PATTERN.matcher(var8);
            if (var9.find()) {
               var8 = var8.substring(0, var9.start()) + var2 + var8.substring(var9.end());
               var4 = true;
            }
         }
         if (!var5 && var8.toLowerCase(Locale.ROOT).contains("цена")) {
            var8 = var8.replaceFirst("(?iu)цена", "Цена за 1 шт");
            var5 = true;
         }
         var6.append(Component.literal(var8).setStyle(var7.style()));
      }

      // Без підпису "Цена за 1 шт:" захист від дублів не спрацює — тоді беремо запасний варіант
      if (!var4 || !var5 || !var6.getString().contains(f_16059)) {
         return null;
      }
      return var6;
   }

   private boolean m_5599(ItemStack var1) {
      if (var1 != null && !var1.isEmpty()) {
         ItemLore var2 = (ItemLore)var1.get(DataComponents.LORE);
         if (var2 == null) {
            return false;
         }

         for (Component var4 : var2.lines()) {
            String var5 = m_5600(var4.getString());
            boolean var6 = var5.contains(f_16053) || var5.contains(f_16054);
            boolean var7 = var5.contains(f_16055) || var5.contains(f_16056);
            if (var6 && var7) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static String m_5600(String var0) {
      return var0 == null ? "" : var0.toLowerCase(Locale.ROOT).replace('\u00A0', ' ').trim();
   }

   public static boolean m_5601(int var0) {
      return f_16026 != null && f_16026.m_776() && !f_16026.isHolyWorld() && f_16026.f_16029.m_8768() && f_16026.f_16035.contains(var0);
   }

   public static List<Component> formatAuctionTooltip(List<Component> lines) {
      if (f_16026 == null || !f_16026.m_776() || !f_16026.priceSeparator.m_8768()
              || f_16026.isHolyWorld() || f_16026.highlightedAuction == null || f_11537.gui.screen() != f_16026.highlightedAuction) {
         return lines;
      }
      return AuctionPriceFormatter.formatLines(lines);
   }

   public AhHelper() {
      super(f_16038, f_16039, Category.MISC);
      this.f_16027 = new IntegerSetting(f_16040);
      this.f_16079b = new IntegerSetting(f_16040b);
      this.f_16028 = new CheckboxSetting(f_16041, true);
      this.f_16029 = new CheckboxSetting(f_16042, true);
      this.f_16030 = new CheckboxSetting(f_16043, true);
      this.f_16031 = new CheckboxSetting(f_16044, false);
      this.priceSeparator = new CheckboxSetting("Разделитель цены RW", true);
      this.serverMode = new MultiChoiceSetting("Режим", new ModuleEntry("Default"), new ModuleEntry("HolyWorld"));
      this.f_16027.m_822(() -> !this.isHolyWorld());
      this.f_16079b.m_822(() -> !this.isHolyWorld());
      this.f_16028.m_822(() -> !this.isHolyWorld());
      this.f_16029.m_822(() -> !this.isHolyWorld());
      this.f_16030.m_822(() -> !this.isHolyWorld());
      this.f_16031.m_822(() -> !this.isHolyWorld());
      this.priceSeparator.m_822(() -> !this.isHolyWorld());
      this.f_16032 = this::m_5596;
      this.f_16033 = var1 -> this.m_5593();
      this.auctionPriceColors = Map.of();
      this.f_16035 = Set.of();
      this.f_16037 = f_16045;
      f_16026 = this;
      this.m_795(this.f_16027, this.f_16079b, this.f_16028, this.f_16029, this.f_16030, this.priceSeparator, this.f_16031, this.serverMode);
      this.m_795(this.holyFeatures.settings());
   }

   public boolean isHolyWorld() { return this.serverMode != null && this.serverMode.m_7568("HolyWorld"); }

   @Override public void m_778() { this.holyFeatures.reset(); }
   @Override public void m_732() { this.holyFeatures.reset(); this.clearAuctionState(); }

   @Override
   public void m_791(com.google.gson.JsonObject config) {
      super.m_791(config);
      if (config != null && config.has("Settings") && config.get("Settings").isJsonObject()) {
         var settings = config.getAsJsonObject("Settings");
         if (!settings.has("Режим") && settings.has("Цены HolyWorld") && settings.get("Цены HolyWorld").isJsonPrimitive()) {
            try { if (settings.get("Цены HolyWorld").getAsBoolean()) this.serverMode.m_1766("HolyWorld"); } catch (RuntimeException ignored) { }
         }
      }
      this.holyFeatures.reset();
   }

   public boolean holyQuickBuy(AbstractContainerScreen<?> screen, Slot slot, int id, int button, ContainerInput action) {
      return this.m_776() && this.holyFeatures.click(screen, slot, id, button, action);
   }

   private void handlePacket(Packet<?> packet) {
      if (packet instanceof ClientboundBundlePacket bundle) { for (Packet<?> child : bundle.subPackets()) this.handlePacket(child); }
      else if (packet instanceof ClientboundSystemChatPacket chat) {
         String text = chat.content().getString();
         f_11537.execute(() -> { if (this.m_776()) this.holyFeatures.message(text); });
      }
   }

   private static boolean m_5603(AbstractContainerScreen<?> var0) {
      String var1 = m_5600(var0.getTitle().getString());
      if (var1.contains("хранилищ") || var1.contains("сховищ") || var1.contains("склад")
              || var1.contains("storage") || var1.contains("ender") || var1.contains("сундук")
              || var1.contains("chest") || var1.contains("инвентар") || var1.contains("inventory")) {
         return false;
      }
      if (var1.contains(f_16062)
              || var1.contains(f_16063)
              || var1.contains(f_16064)
              || var1.contains(f_16065)
              || var1.contains(f_16066)
              || var1.contains(f_16067)
              || var1.contains(f_16068)
              || var1.contains("рынок")
              || var1.contains("товар")
              || var1.contains("market")) {
         return true;
      }

      int prices = 0;
      List<Slot> slots = var0.getMenu().slots;
      int lotSlots = Math.min(45, Math.max(0, slots.size() - 36));
      for (int i = 0; i < lotSlots; i++) {
         Slot slot = slots.get(i);
         if (slot != null && slot.hasItem() && AhUtils.readAuctionPrice(slot.getItem()) > 0 && ++prices >= 2) {
            return true;
         }
      }
      return false;
   }

   private List<Slot> m_5604(AbstractContainerScreen<?> var1) {
      NonNullList var2 = var1.getMenu().slots;
      int lotSlots = var2 == null ? 0 : Math.min(45, Math.max(0, var2.size() - 36));
      return lotSlots > 0 ? var2.subList(0, lotSlots) : List.of();
   }

   private long auctionPrice(ItemStack stack) {
      return this.isHolyWorld() ? HolyWorldAuctionPrice.total(stack) : AhUtils.readAuctionPrice(stack);
   }

   private double m_5605(Slot var1) {
      if (var1 != null && var1.hasItem()) {
         long var2 = this.auctionPrice(var1.getItem());
         if (var2 <= 0) {
            return f_16058;
         }

         int var3 = this.isHolyWorld() ? HolyWorldAuctionPrice.count(var1.getItem()) : Math.max(1, var1.getItem().getCount());
         return (double)var2 / var3;
      } else {
         return f_16057;
      }
   }

   private static String m_5606(ItemStack var0) {
      String var1 = m_5592(var0.getHoverName().getString());
      if (var1.isBlank()) {
         var1 = m_5592(var0.getItemName().getString());
      }

      return var1.replaceAll(f_16069, "").replace(f_16070, "").replaceAll(f_16071, "").replaceAll(f_16072, f_16073).trim();
   }

   private static String m_5607(String var0) {
      if (var0 == null) return "";
      return var0.toLowerCase(Locale.ROOT)
              .replaceAll("(?iu)[^\\p{L}\\d\\s]", " ")
              .replaceAll("\\s+", " ")
              .trim();
   }

   private static AuctionItemKey auctionItemKey(ItemStack stack) {
      return new AuctionItemKey(stack.getItem(), stack.getHoverName().getString(),
              stack.get(DataComponents.ENCHANTMENTS), stack.get(DataComponents.STORED_ENCHANTMENTS));
   }

   private record AuctionItemKey(Object item, String name, Object enchantments, Object storedEnchantments) {}

   private record AuctionHighlight(int slotIndex, double ratio, double unitPrice) {}

   private record Seg(String text, Style style) {}

   private record am7zQAkzqcjJsWYv(int id, long price, double unitPrice) {
      public int m_5586() {
         return this.id;
      }
   }
}
