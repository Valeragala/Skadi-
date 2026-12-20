package dev.dimasik.client.module.autobuy;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.autobuy.autoparser.AutoParser;
import dev.dimasik.client.module.autobuy.holyworld.AutoBuyIcons;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.module.autobuy.holyworld.AutoBuyCatalog;
import dev.dimasik.client.module.autobuy.holyworld.AutoPayAmounts;
import dev.dimasik.client.module.autobuy.telegram.TelegramBot;
import dev.dimasik.client.module.autobuy.telegram.TelegramGameHost;
import dev.dimasik.client.system.core.AhUtils;
import dev.dimasik.client.system.feature.AutoBuyComponent;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.graphics.TextureComponent2;
import dev.dimasik.client.system.event.AhEvent2;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

public class AutoBuy extends Module {
   private enum Catalog {
      SPOOKY("Spooky"),
      FUNTIME("Funtime"),
      HOLY_WORLD("HolyWorld");

      private final String label;

      Catalog(String label) {
         this.label = label;
      }

      Catalog next() {
         return switch (this) {
            case SPOOKY -> FUNTIME;
            case FUNTIME -> HOLY_WORLD;
            case HOLY_WORLD -> SPOOKY;
         };
      }
   }

   private static final long f_11149 = 900L;
   private static final long f_11150 = 100L;
   private static final long f_11151 = 100L;
   private static final long f_11152 = 100L;
   private static final long f_11153 = 350L;
   private static final long f_11154 = 150L;
   private static final long f_11155 = 8000L;
   private static final int f_11156 = 2;
   private static final long f_11157 = 12000L;
   private static final long f_11158 = 120000L;
   private static final long f_11159 = 80000L;
   private static final long f_11160 = 30000L;
   private static final long f_11161 = 350L;
   private static final long f_11162 = 3500L;
   private static final long f_11163 = 250L;
   private static final int f_11164 = 49;
   private static final long REJECTED_LOT_RETRY_MS = 3000L;
   private static final long SPOOKY_RATE_LIMIT_RETRY_MS = 3000L;
   private static final long SPOOKY_REJOIN_SETTLE_MS = 1500L;
   private static final long PARSER_REOPEN_RETRY_MS = 1500L;
   private static final int PARSER_REOPEN_ATTEMPTS = 3;
   public static final int MAX_REPARSE_MINUTES = 60;
   public static final int MIN_SALE_DELAY_SECONDS = 3;
   public static final int MAX_SALE_DELAY_SECONDS = 10;
   private final AhEvent2<AhEvent3> f_11165 = this::m_3915;
   private final AhEvent2<AntiServerSwapEvent> f_11166 = this::m_3932;
   private boolean f_11167;
   private final List<AutoBuy.EfEV0McZpW4GEOT8> spookyItems = new ArrayList<>();
   private final List<AutoBuy.EfEV0McZpW4GEOT8> funtimeItems = new ArrayList<>();
   private final List<AutoBuy.EfEV0McZpW4GEOT8> holyItems = new ArrayList<>();
   private Catalog catalog = Catalog.SPOOKY;
   private final FuntimeAuction funtimeAuction = new FuntimeAuction();
   private Object funtimeConnection;
   private int lastFuntimeAnarchy = -1;
   private final java.util.List<String> holyBannedSellers = new java.util.ArrayList<>();
   private boolean holyBanListEnabled = true;
   private boolean staffDownloading;
   private String staffImportStatus = "";
   private String staffApiStatus = "";
   private String staffImportDebug = "Нажмите «Выкачать модераторов» для диагностики.";
   private final BotClient bot;
   private final AuctionSession session;
   private final HolyWorldBuyer holyBuyer;
   private final CheckboxSetting f_11169;
   private final CheckboxSetting f_11170;
   private final SliderSetting f_11172;
   private final SliderSetting refreshDelay = new SliderSetting("Задержка обновления (мс)", 500.0F, 100.0F, 5000.0F).m_828(50.0F);
   private final SliderSetting reparseInterval = new SliderSetting("Интервал ReParse (мин)", 0.0F, 0.0F, MAX_REPARSE_MINUTES).m_828(1.0F);
   private final CheckboxSetting autoSellEnabled = new CheckboxSetting("Автопродажа", false);
   private final CheckboxSetting autoSellV2 = new CheckboxSetting("Авто продажа в2", false);
   private final CheckboxSetting autoResell = new CheckboxSetting("Авто-реселл", false);
   private final SliderSetting saleDelay = new SliderSetting("Интервал продаж (с)", 3.0F,
      MIN_SALE_DELAY_SECONDS, MAX_SALE_DELAY_SECONDS).m_828(1.0F);
   private final SliderSetting sellMarkup = new SliderSetting("Наценка (%)", 10.0F, 0.0F, 100.0F).m_828(1.0F);
   /** Global durability floor for every damageable item, independent of the per-item settings. */
   private final SliderSetting minDurability = new SliderSetting("Мин. прочность (%)", 0.0F, 0.0F, 100.0F).m_828(1.0F);
   private final AutoSell autoSell;
   private final AutoBuyAntiAfk antiAfk = new AutoBuyAntiAfk();
   private final SpookyAfkRejoin spookyAfkRejoin = new SpookyAfkRejoin();
   private Object spookyCommandConnection;
   private long spookyCommandUntil;
   private String lastSpookyCommand;
   private int spookySwitchRetry;
   private final dev.dimasik.client.module.autobuy.history.PurchaseHistory purchaseHistory = new dev.dimasik.client.module.autobuy.history.PurchaseHistory();
   private final TelegramBot telegram;
   private boolean f_11173;
   private int f_11175;
   private long f_11176;
   private long f_11177;
   private long f_11178;
   private long f_11179;
   private volatile long f_11180;
   private volatile long f_11181;
   private volatile int f_11182;
   private volatile int f_11183;
   private volatile int f_11184;
   private int f_11185;
   private double f_11186;
   private int f_11187;
   private int f_11188;
   private long f_11189;
   private volatile boolean f_11190;
   private int f_11192;
   private AuctionAttempt auctionAttempt;
   private final Map<Integer, RejectedLot> rejectedLots = new HashMap<>();
   private final Map<String, Long> f_11195;
   private boolean f_11196;
   private long f_11197;
   private double f_11198;
   private double f_11199;
   private final AutoParser autoParser;
   private boolean autoBuyDisabledDuringParsing;
   private long reparseSince;
   private long parserAuctionReopenAt;
   private int parserAuctionOpenAttempts;
   private record AuctionAttempt(AbstractContainerMenu menu, int slot, ItemStack stack, String itemName) {}
   private record RejectedLot(AbstractContainerMenu menu, ItemStack stack, long retryAt) {}
   private static final String f_11205 = "Spooky";
   private static final String f_11206 = "AutoBuy";
   private static final String f_11207 = "Авто-бай";
   private static final String f_11208 = "Парсить цены";
   private static final String f_11210 = "Скидка парсинга";
   private static final float f_11211 = 30.0F;
   private static final float f_11212 = 100.0F;
   private static final String f_11214 = "выкл";
   private static final long f_11215 = 1000000L;
   private static final double f_11216 = 1000000.0;
   private static final long f_11217 = 1000L;
   private static final double f_11218 = 1000.0;
   private static final String f_11219 = "%,d";
   private static final String f_11221 = "block.note_block.basedrum";
   private static final String f_11222 = "sound";
   private static final String f_11223 = "inventory";
   private static final long f_11224 = 1000L;
   private static final String f_11227 = "недостаточно";
   private static final String f_11228 = "не хватает";
   private static final long f_11229 = 30000L;
   private static final float f_11230 = 1.0E9F;
   private static final float f_11231 = 100.0F;
   private static final long f_11232 = 8000L;
   private static final long f_11233 = 8000L;
   private static final long f_11234 = 100L;
   private static final long f_11235 = 100L;
   private static final long f_11236 = 100L;
   private static final long f_11237 = 900L;
   private static final long f_11238 = 900L;
   private static final String f_11239 = "ah";
   private static final long f_11244 = 12000L;
   private static final long f_11245 = 350L;
   private static final double f_11246 = 150.0;
   private static final double f_11247 = 0.9;
   private static final double f_11248 = 0.1;
   private static final String f_11249 = "подтверждение покупки";
   private static final String f_11250 = "подозрительная цена";
   private static final String f_11251 = "[^\\p{L}\\p{N}$¤]+";
   private static final String f_11252 = " ";
   private static final String f_11253 = "[★]";
   private static final String f_11254 = "[⚡]";
   private static final String f_11255 = "xxx";
   private static final double f_11256 = 0.05;
   private static final String f_11257 = "%.0f";
   private static final String f_11258 = "%.1f";
   private static final String f_11259 = "\\.0$";
   private static final long f_11260 = 75L;
   private static final double f_11261 = 0.0025;
   private static final double f_11262 = 4.0;
   private static final long f_11263 = 350L;
   private static final long f_11264 = 3500L;
   private static final long f_11265 = 250L;
   private static final long f_11266 = -1L;
   private static final long f_11267 = -1L;

   private boolean m_3896(ItemStack var1) {
      return var1 != null && !var1.isEmpty() && !this.m_3916(var1);
   }

   private boolean m_3897(AutoBuy.EfEV0McZpW4GEOT8 var1, ItemStack var2) {
      if (var1.holyEntry() != null) {
         var lot = session.parseLot(-1, var2);
         return lot != null && dev.dimasik.client.module.autobuy.holyworld.ItemMatcher.matches(var1.holyEntry(), lot);
      }
      return this.matchesStandardLot(var1, var2, this.m_3930(var2));
   }

   private boolean matchesStandardLot(EfEV0McZpW4GEOT8 item, ItemStack stack, String searchableText) {
      if (!stack.is(item.catalogEntry().item())) {
         return false;
      }
      if (AutoBuyCatalog.isTrialKeyName(item.name())) {
         return AutoBuyCatalog.matchesTrialKeyName(item.name(), stack.getHoverName().getString());
      }
      return this.m_3904(item, searchableText) && item.catalogEntry().matches(stack);
   }

   public boolean matchesParserItem(AutoBuy.EfEV0McZpW4GEOT8 item, ItemStack stack) {
      return !stack.isEmpty() && this.m_3897(item, stack);
   }

   public String getParserProgress() {
      return this.autoParser.getProgress();
   }

   public long getRefreshDelayMillis() {
      return Mth.clamp(Math.round(this.refreshDelay.m_8768()), 100, 5000);
   }

   public void setRefreshDelayMillis(int millis) {
      this.refreshDelay.m_823((float)millis);
   }

   public int getReparseIntervalMinutes() {
      return Mth.clamp(Math.round(this.reparseInterval.m_8768()), 0, MAX_REPARSE_MINUTES);
   }

   public void setReparseIntervalMinutes(int minutes) {
      if (this.getReparseIntervalMinutes() != minutes) {
         this.reparseInterval.m_823((float)minutes);
         this.reparseSince = 0L;
      }
   }

   public boolean isAutoSellEnabled() { return this.autoSellEnabled.m_8768(); }
   public boolean isAutoSellBusy() { return this.autoSell.isBusy(); }
   public void setAutoSellEnabled(boolean enabled) {
      this.autoSellEnabled.m_823(enabled);
      if (!enabled) this.autoSell.cancel();
   }
   public boolean isAutoSellV2Enabled() { return this.autoSellV2.m_8768(); }
   public void setAutoSellV2Enabled(boolean enabled) { this.autoSellV2.m_823(enabled); }
   public boolean isAutoResellEnabled() { return this.autoResell.m_8768(); }
   public void setAutoResellEnabled(boolean enabled) { this.autoResell.m_823(enabled); }
   public int getSaleDelaySeconds() { return Mth.clamp(Math.round(this.saleDelay.m_8768()), MIN_SALE_DELAY_SECONDS, MAX_SALE_DELAY_SECONDS); }
   public void setSaleDelaySeconds(int seconds) { this.saleDelay.m_823((float)seconds); }
   public int getSellMarkupPercent() { return Mth.clamp(Math.round(this.sellMarkup.m_8768()), 0, 100); }
   public void setSellMarkupPercent(int percent) { this.sellMarkup.m_823((float)percent); }
   public int getMinDurabilityPercent() { return Mth.clamp(Math.round(this.minDurability.m_8768()), 0, 100); }
   public void setMinDurabilityPercent(int percent) { this.minDurability.m_823((float)Mth.clamp(percent, 0, 100)); }
   /** True when a damageable stack at or above the global durability floor may be bought. */
   public boolean durabilityAllowed(ItemStack stack) {
      int floor = this.getMinDurabilityPercent();
      if (floor <= 0 || stack == null || stack.isEmpty() || stack.getMaxDamage() <= 0) return true;
      return durabilityPercent(stack) >= floor;
   }
   public int durabilityPercent(ItemStack stack) {
      StringBuilder lore = new StringBuilder();
      ItemLore component = (ItemLore)stack.getComponents().get(DataComponents.LORE);
      if (component != null) {
         for (Component line : component.lines()) lore.append(this.m_3903(line.getString())).append('\n');
      }
      return dev.dimasik.client.module.autobuy.holyworld.AutoBuyDurability.remaining(
         stack.getMaxDamage(), stack.getDamageValue(), lore.toString());
   }
   public TelegramBot getTelegram() { return this.telegram; }
   public AuctionSession auctionSession() { return this.session; }

   private boolean foregroundEvents() {
      return bot == null ? BotAttach.getModuleOwner() == null && BotAttach.shouldDispatch(this)
         : BotAttach.isAttached(bot) && !BotAttach.isProcessingMainSession();
   }

   private void dispatchAuctionMessage(String message) {
      if (bot != null) {
         this.handleAuctionMessage(message);
      } else {
         f_11537.execute(() -> {
            if (this.m_776() && foregroundEvents()) this.handleAuctionMessage(message);
         });
      }
   }

   @Override
   public void m_792() {
      if (bot == null) super.m_792();
      else { this.m_790(true); DimasikClient.m_9057().m_9051().m_9713(this); }
   }

   @Override
   public void m_777() {
      if (bot == null) super.m_777();
      else {
         this.m_790(false);
         DimasikClient.m_9057().m_9051().m_9715(this);
         this.m_732();
      }
   }

   public boolean saveAuctionSettings() {
      if (bot == null) return DimasikClient.m_9057().m_9049().m_2802().saveModuleSettings();
      return bot.saveAuctionSettings(this.m_782());
   }
   public String getAutoSellStatus() { return this.autoSell.status(); }
   public dev.dimasik.client.module.autobuy.history.PurchaseHistory getPurchaseHistory() { return this.purchaseHistory; }
   public boolean pauseForAutoSell() {
      boolean wasBuying = this.f_11173;
      // Keep the module subscribed: switching the module off would also stop AutoSell ticks.
      this.f_11173 = false;
      this.f_11169.m_823(false);
      this.m_3909();
      return wasBuying;
   }
   public void resumeAfterAutoSell(boolean wasBuying) {
      if (wasBuying && this.m_776()) {
         this.f_11173 = true;
         this.f_11169.m_823(true);
      }
      this.resetAfterAutoSell();
   }
   public void resetAfterAutoSell() {
      this.m_3909();
      this.f_11176 = System.currentTimeMillis();
      this.f_11189 = this.f_11176 + 1000L;
   }

   @Override
   public JsonObject m_782() {
      JsonObject config = super.m_782();
      // Starting a parser is an action, never a state to resume on config load.
      config.getAsJsonObject("Settings").addProperty(f_11208, false);
      config.addProperty("catalog", this.catalog.label);
      config.addProperty("holyBanListEnabled", holyBanListEnabled);
      com.google.gson.JsonArray bans = new com.google.gson.JsonArray();
      holyBannedSellers.forEach(bans::add);
      config.add("holyBannedSellers", bans);
      return config;
   }

   @Override
   public void m_791(JsonObject config) {
      this.spookyAfkRejoin.reset();
      this.autoSell.cancel();
      this.autoParser.stopParsing();
      this.reparseSince = 0L;
      this.parserAuctionReopenAt = 0L;
      this.funtimeAuction.reset();
      this.catalog = readCatalog(config);
      holyBannedSellers.clear();
      holyBanListEnabled = true;
      if (config != null) {
         try { if (config.has("holyBanListEnabled")) holyBanListEnabled = config.get("holyBanListEnabled").getAsBoolean(); } catch (RuntimeException ignored) {}
         if (config.has("holyBannedSellers") && config.get("holyBannedSellers").isJsonArray())
            for (var value : config.getAsJsonArray("holyBannedSellers")) {
               try { addHolyBannedSeller(value.getAsString()); } catch (RuntimeException ignored) {}
            }
      }
      super.m_791(config);
      this.f_11170.m_823(false);
   }

   private static Catalog readCatalog(JsonObject config) {
      if (config == null) return Catalog.SPOOKY;
      JsonElement selected = config.get("catalog");
      if (selected != null && selected.isJsonPrimitive()) {
         for (Catalog mode : Catalog.values()) {
            if (mode.label.equalsIgnoreCase(selected.getAsString())) return mode;
         }
      }
      if (config.get("Settings") instanceof JsonObject settings) {
         JsonElement legacy = settings.get("HolyWorld AutoBuy");
         if (legacy != null && legacy.isJsonPrimitive() && legacy.getAsBoolean()) return Catalog.HOLY_WORLD;
      }
      return Catalog.SPOOKY;
   }

   boolean tryOpenAuction(long now) {
      return this.isAutoSellEnabled() ? this.autoSell.tryOpenAuction(now) : this.sendAuctionCommand(f_11239, now);
   }

   long spookyCommandReadyAt() {
      if (this.catalog != Catalog.SPOOKY) return 0L;
      Object connection = session.connection();
      if (connection != this.spookyCommandConnection) {
         this.spookyCommandConnection = connection;
         this.spookyCommandUntil = 0L;
         this.lastSpookyCommand = null;
         this.spookySwitchRetry = 0;
      }
      return this.spookyCommandUntil;
   }

   public boolean sendAuctionCommand(String command, long now) {
      if (now < this.spookyCommandReadyAt()) return false;
      if (this.catalog == Catalog.SPOOKY) this.lastSpookyCommand = command;
      session.command(command);
      return true;
   }

    private boolean m_3898(long now) {
       if (!this.tryOpenAuction(now)) return false;
       this.f_11176 = now;
      this.f_11189 = 0L;
       return true;
   }

   private boolean m_3899(String var1) {
      Long var2 = this.f_11195.get(var1);
      if (var2 == null) {
         return false;
      } else if (System.currentTimeMillis() >= var2) {
         this.f_11195.remove(var1);
         return false;
      } else {
         return true;
      }
   }

   public String m_3901(long var1) {
      if (var1 <= 0L) {
         return f_11214;
      } else if (var1 >= f_11215) {
         double var5 = var1 / f_11216;
         return this.m_3938(var5) + "";
      } else if (var1 >= f_11217) {
         double var3 = var1 / f_11218;
         return this.m_3938(var3) + "";
      } else {
         return String.format(Locale.ROOT, f_11219, var1).replace(',', ' ');
      }
   }

   private void m_3902(boolean left, boolean right) {
      session.movement(false, false, left, right);
   }

   private String m_3903(String var1) {
      return StringUtil.stripColor(var1 == null ? "" : var1).toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll(f_11251, f_11252).trim();
   }

   private boolean m_3904(AutoBuy.EfEV0McZpW4GEOT8 var1, String var2) {
      if (var2.contains(var1.normalizedName())) {
         return true;
      }

      for (String var6 : var1.aliases()) {
         if (!var6.isEmpty() && var2.contains(var6)) {
            return true;
         }
      }

      return false;
   }

   private void m_3905(int var1, long var2) {
      this.f_11192 = var1;
      this.auctionAttempt = null;
      this.rejectedLots.clear();
      this.m_3940();
      this.f_11184 = -1;
      this.f_11185 = -1;
      this.f_11178 = 0L;
      this.m_3945();
      this.f_11190 = false;
      if (session.screenOpen()) {
         session.closeLocally();
      }

      this.sendAuctionCommand(Integer.toString(var1), var2);
      this.f_11176 = var2;
      this.f_11189 = var2 + f_11244;
   }

   public void m_3906() {
      this.m_3941(!this.f_11173);
   }

   private int m_3907(AbstractContainerMenu var1) {
      return Math.max(0, Math.min(54, var1.slots.size() - 36));
   }

   public List<AutoBuy.EfEV0McZpW4GEOT8> m_3908() {
      return Collections.unmodifiableList(switch (this.catalog) {
         case SPOOKY -> this.spookyItems;
         case FUNTIME -> this.funtimeItems;
         case HOLY_WORLD -> this.holyItems;
      });
   }

   @Override
   public void m_778() {
      this.m_3909();
   }

   private void m_3909() {
      this.funtimeAuction.reset();
      this.lastSpookyCommand = null;
      this.spookySwitchRetry = 0;
      this.f_11176 = 0L;
      this.f_11177 = 0L;
      this.f_11178 = 0L;
      this.f_11179 = 0L;
      this.auctionAttempt = null;
      this.rejectedLots.clear();
      this.m_3940();
      this.f_11184 = -1;
      this.f_11185 = -1;
      this.m_3945();
      this.f_11190 = false;
      this.f_11189 = 0L;
      this.f_11195.clear();
   }

   private boolean startScheduledParser(long now) {
      int minutes = this.getReparseIntervalMinutes();
      if (minutes == 0) return false;
      if (this.reparseSince == 0L) this.reparseSince = now;
      if (now - this.reparseSince < minutes * 60_000L || now < this.f_11189
         || now - this.f_11177 < 1000L || this.funtimeAuction.switching()
         || !this.autoSell.canBuy() || this.holyBuyer.isPurchasing() || !this.m_3934()) return false;

      var screen = session.container();
      if (session.screenOpen() && (screen == null
         || !this.isAuctionScreen(screen) || !screen.menu().getCarried().isEmpty())) return false;
      this.m_3939();
      return this.autoParser.isRunning();
   }

   private boolean isAuctionScreen(AuctionSession.Container screen) {
      return this.isHolyWorld()
         ? HolyWorldBuyer.auction(screen.title().getString()) && !HolyWorldBuyer.confirmation(screen.title().getString())
         : this.m_3921() && !this.m_3928(screen);
   }

   private boolean tickParserAuctionReopen(long now) {
      if (this.parserAuctionReopenAt == 0L) return false;
      var screen = session.container();
      if ((screen != null && this.isAuctionScreen(screen))
         || (now >= this.parserAuctionReopenAt && this.parserAuctionOpenAttempts >= PARSER_REOPEN_ATTEMPTS)) {
         this.parserAuctionReopenAt = 0L;
         return false;
      }
       if (screen == null && now >= this.parserAuctionReopenAt && this.autoSell.canBuy() && this.m_3898(now)) {
         this.parserAuctionOpenAttempts++;
         this.parserAuctionReopenAt = now + PARSER_REOPEN_RETRY_MS;
      }
      return true;
   }

   private void m_3912() {
      if (this.f_11169.m_8768() != this.f_11173) {
         this.m_3941(this.f_11169.m_8768());
      }

      this.f_11175 = Mth.clamp(Math.round(this.f_11172.m_8768()), 0, 100);
      if (this.f_11170.m_8768() != this.autoParser.isRunning()) {
         this.m_3939();
      }
   }

   private void m_3913() {
      session.movement(false, false, false, false);
   }

   private void m_3914(String var1, long var2) {
      if (this.f_11180 != 0L) {
         this.f_11180 = 0L;
         this.f_11182 = -1;
         this.f_11183 = -1;
      }
   }

   public void m_3915(AhEvent3 var1) {
      if (!foregroundEvents()) return;
      this.tickAuction();
   }

   public void tickAuction() {
      if (!this.m_776()) return;
      this.m_3912();
      long now = System.currentTimeMillis();
      if (this.spookyAfkRejoin.isRunning()) {
         switch (this.spookyAfkRejoin.tick(session, this, now)) {
            case JOINED -> {
               this.reparseSince = now;
               this.f_11189 = now + SPOOKY_REJOIN_SETTLE_MS;
            }
            case FAILED -> this.stopAfterSpookyRejoinFailure("Не удалось вернуться на анархию из хаба.");
            case WAITING -> { }
         }
         return;
      }
      if (session.player() != null && session.level() != null && session.connection() != null) {
         this.antiAfk.tick(session.player(),
            this.catalog != Catalog.SPOOKY && (this.f_11173 || this.autoParser.isRunning()), now);
         if (this.autoParser.isRunning()) {
            this.autoParser.tick();
            this.f_11170.m_823(this.autoParser.isRunning());
            if (!this.autoParser.isRunning()) {
               if (!this.f_11173 && !this.autoBuyDisabledDuringParsing) {
                  this.m_3941(true);
               } else {
                  this.m_3909();
               }
               this.reparseSince = System.currentTimeMillis();
               this.parserAuctionReopenAt = this.reparseSince + 350L;
               this.parserAuctionOpenAttempts = 0;
            }
         } else {
             if (this.autoSell.tick() || this.tickParserAuctionReopen(now)) return;
            this.m_3946();
             if (this.f_11173 && !this.startScheduledParser(now)) {
               switch (this.catalog) {
                  case FUNTIME -> this.tickFuntime();
                  case HOLY_WORLD -> this.holyBuyer.tick();
                   case SPOOKY -> this.m_3947();
               }
            }
         }
      } else {
         this.antiAfk.reset();
         this.funtimeAuction.reset();
         this.funtimeConnection = null;
         this.lastFuntimeAnarchy = -1;
          this.reparseSince = 0L;
          this.parserAuctionReopenAt = 0L;
         this.autoSell.cancel();
         this.autoParser.stopParsing();
         this.f_11170.m_823(false);
         if (this.f_11196) {
            this.m_3922();
         }
      }
   }

   private boolean m_3916(ItemStack var1) {
      Item var2 = var1.getItem();
      return var2 == Items.BARRIER
         || var2 == Items.CHEST
         || var2 == Items.ENDER_CHEST
         || var2 == Items.HOPPER
         || var2 == Items.COMPASS
         || var2 == Items.ARROW
         || var2 == Items.SPECTRAL_ARROW
         || var2 == Items.PAPER
         || var2 == Items.STAINED_GLASS_PANE.green()
         || var2 == Items.STAINED_GLASS_PANE.black()
         || var2 == Items.STAINED_GLASS_PANE.lime()
         || var2 == Items.STAINED_GLASS_PANE.red()
         || var2 == Items.STAINED_GLASS_PANE.gray()
         || var2 == Items.STAINED_GLASS_PANE.white()
         || var2 == Items.STAINED_GLASS_PANE.orange()
         || var2 == Items.STAINED_GLASS_PANE.yellow()
         || var2 == Items.DYE.gray();
   }

   public int m_3917() {
      int var1 = 0;

      for (AutoBuy.EfEV0McZpW4GEOT8 var3 : this.m_3908()) {
         if (var3.enabled()) {
            var1++;
         }
      }

      return var1;
   }

   private static String m_3918(String var0) {
      return var0.replace(f_11253, "").replace(f_11254, "").replace(f_11255, "").trim();
   }

   public void m_3919(int var1) {
      this.f_11175 = Mth.clamp(var1, 0, 100);
      this.f_11172.m_823((float)this.f_11175);
   }

   private boolean m_3921() {
      var container = session.container();
      return container != null && TextureComponent2.m_6468(container.title().getString());
   }

   private void m_3922() {
      this.f_11196 = false;
      this.m_3913();
   }

   private void m_3923(long var1) {
      int var3;
      do {
         var3 = ThreadLocalRandom.current().nextBoolean() ? ThreadLocalRandom.current().nextInt(205, 231) : ThreadLocalRandom.current().nextInt(305, 325);
      } while (var3 == this.f_11192);

      this.m_3905(var3, var1);
   }

   private synchronized void m_3924(String var1, long var2) {
      boolean var4 = var2 >= f_11245;
      boolean var5 = this.f_11187 >= 2 && var2 >= this.f_11186 + f_11246;
      if (!var4 && !var5) {
         this.f_11188 = 0;
         this.f_11186 = this.f_11187 == 0 ? var2 : this.f_11186 * f_11247 + var2 * f_11248;
         this.f_11187++;
      } else {
         this.f_11188++;
      }

      this.f_11190 = this.f_11188 >= 2;
   }

   private Boolean m_3927(boolean var1) {
      if (session.player() == null) {
         return var1;
      } else {
         double var2 = session.player().getX() - this.f_11198;
         double var4 = session.player().getZ() - this.f_11199;
         double var6 = var2 * var2 + var4 * var4;
         if (var6 <= 1.0) {
            return var1;
         } else {
            double var8 = Math.toRadians(session.player().getYRot());
            double var10 = Math.cos(var8) * -var2 + Math.sin(var8) * -var4;
            if (Math.abs(var10) > f_11261) {
               return var10 > 0.0;
            } else {
               return var6 >= f_11262 ? null : var1;
            }
         }
      }
   }

   private boolean m_3928(AuctionSession.Container var1) {
      String var2 = this.m_3903(var1.title().getString());
      return var2.contains(f_11249) || var2.contains(f_11250);
   }

   private AutoBuy.EfEV0McZpW4GEOT8 m_3929(ItemStack var1) {
      String var2 = this.m_3930(var1);

      for (AutoBuy.EfEV0McZpW4GEOT8 var4 : this.isFuntime() ? this.funtimeItems : this.spookyItems) {
         if (var4.enabled() && this.matchesStandardLot(var4, var1, var2)) {
            return var4;
         }
      }

      return null;
   }

   private String m_3930(ItemStack var1) {
      StringBuilder var2 = new StringBuilder(this.m_3903(var1.getHoverName().getString()));
      ItemLore var3 = (ItemLore)var1.getComponents().get(DataComponents.LORE);
               if (var3 != null) {
         for (Component var5 : var3.lines()) {
            var2.append(' ').append(this.m_3903(var5.getString()));
         }
      }

      return var2.toString();
   }


   public void m_3932(AntiServerSwapEvent var1) {
      if (!foregroundEvents()) return;
      AuctionPackets.forEach(var1.m_5619(), this::handleAuctionPacket);
   }

   public void handleAuctionPacket(Packet<?> packet) {
      if (!this.m_776()) return;
      long var2 = System.currentTimeMillis();
      if (packet instanceof ClientboundSoundPacket var11) {
         if (this.f_11173
            && session.player() != null
            && session.container() != null
            && ((SoundEvent)var11.getSound().value()).location().getPath().equals(f_11221)
            && this.m_3921()) {
            long var16 = this.f_11181;
            if (var16 != 0L) {
               this.f_11181 = 0L;
               this.m_3924(f_11222, var2 - var16);
            }

            this.f_11184 = session.player().containerMenu.containerId;
         }
      } else if (packet instanceof ClientboundContainerSetContentPacket var10) {
         if (this.f_11173 && this.f_11180 != 0L && var10.containerId() == this.f_11182) {
            this.m_3914(f_11223, var2);
         }
      } else if (packet instanceof ClientboundContainerSetSlotPacket var9) {
         if (this.f_11173 && this.f_11180 != 0L && var9.getContainerId() == this.f_11182 && var9.getSlot() >= 0 && var9.getSlot() < 45) {
            this.m_3914(var9.getSlot() + "", var2);
         }
      } else if (packet instanceof ClientboundSystemChatPacket var4) {
         String var15 = StringUtil.stripColor(var4.content().getString());
         dispatchAuctionMessage(var15);
      } else if (packet instanceof ClientboundDisguisedChatPacket chat) {
         String message = StringUtil.stripColor(chat.message().getString());
         if (this.isFuntime()) dispatchAuctionMessage(message);
      }
   }

   public void onFuntimeAuctionContent(ClientboundContainerSetContentPacket packet) {
      var screen = session.container();
      if (this.m_776() && this.f_11173 && this.isFuntime()
         && screen != null
         && screen.menu().containerId == packet.containerId() && this.m_3921() && !this.m_3928(screen)) {
         this.funtimeAuction.receivedPage(screen.menu());
      }
   }

   private void handleAuctionMessage(String message) {
      long now = System.currentTimeMillis();
      String cleaned = AutoSellRules.clean(message);
      if (this.catalog == Catalog.SPOOKY) {
         long wait = AutoSellRules.spookyCommandCooldownMillis(cleaned);
         if (wait >= 0L) {
            this.handleSpookyCommandCooldown(now, wait);
            return;
         }
      }
      boolean afkKick = this.catalog == Catalog.SPOOKY && isSpookyAfkMessage(cleaned);
      if (this.spookyAfkRejoin.isRunning()) {
         if (afkKick) this.spookyAfkRejoin.retryHub(now);
         return;
      }
      if (afkKick && this.f_11173) {
         this.startSpookyRejoin(now);
         return;
      }
      long cooldown = TextureComponent2.m_6467(message);
      long delay = cooldown > 0L ? Math.min(cooldown, 60L) * f_11224 : 0L;
      if (this.catalog == Catalog.SPOOKY && this.f_11173 && !this.autoParser.isRunning()
         && cleaned.contains("не так быстро")) {
         delay = Math.max(delay, SPOOKY_RATE_LIMIT_RETRY_MS);
         this.resumeSpookyAfterRateLimit(now, delay);
      }
      if (delay > 0L) {
         this.autoParser.delayFor(delay);
         if (this.parserAuctionReopenAt != 0L) {
            this.parserAuctionReopenAt = Math.max(this.parserAuctionReopenAt, now + delay + 100L);
         }
      }

      this.purchaseHistory.onMessage(message, now);
      this.holyBuyer.onMessage(message);
      if (AutoSellRules.purchaseConfirmed(message)) {
         this.auctionAttempt = null;
      } else if (this.f_11173 && this.auctionAttempt != null && now - this.f_11177 < f_11232
         && AutoSellRules.purchaseFailed(message)) {
         this.resumeAfterRejectedLot(cleaned, now);
      }
      this.autoSell.onMessage(message);
      if (AutoSellRules.saleConfirmed(message)) {
         AutoSellRules.Sale sale = AutoSellRules.parseSale(message);
         this.telegram.notify(sale == null
            ? "✅ Купили у вас\n" + message.strip()
            : "✅ Купили " + sale.item() + (sale.count() > 1 ? " x" + sale.count() : "")
               + " за " + sale.price() + sale.currency() + "\n👤 " + sale.buyer());
      }
   }

   private void handleSpookyCommandCooldown(long now, long wait) {
      this.spookyCommandUntil = Math.max(this.spookyCommandReadyAt(), now + Math.max(250L, wait));
      String command = this.lastSpookyCommand;
      this.lastSpookyCommand = null;
      if (command == null) return;

      if (command.equals("hub")) {
         this.spookyAfkRejoin.retryHub(now);
      } else if (command.startsWith("ah search ")) {
         this.autoParser.retrySpookySearch(now);
      } else if (command.equals(Integer.toString(this.f_11192))) {
         this.spookySwitchRetry = this.f_11192;
      } else {
         if (command.equals(f_11239) && this.parserAuctionReopenAt != 0L && this.parserAuctionOpenAttempts > 0) {
            this.parserAuctionOpenAttempts--;
            this.parserAuctionReopenAt = this.spookyCommandUntil;
         }
         this.autoSell.onSpookyCommandRejected(command);
      }
   }

   /** "Недопустимо нажимать в режиме AFK" / "Данная команда недоступна в режиме AFK". */
   private static boolean isSpookyAfkMessage(String cleaned) {
      return cleaned.contains("режиме afk")
         && (cleaned.contains("недопустимо нажимать") || cleaned.contains("недоступна"));
   }

   private void startSpookyRejoin(long now) {
      if (this.auctionAttempt != null) this.purchaseHistory.rejectAttempt(this.f_11177);
      this.autoSell.rejectPurchase();
      this.autoParser.stopParsing();
      this.f_11170.m_823(false);
      this.parserAuctionReopenAt = 0L;
      this.antiAfk.reset();
      this.m_3909();
      if (!this.spookyAfkRejoin.start(session, now)) {
         this.stopAfterSpookyRejoinFailure("Не удалось определить анархию по скорборду.");
      }
   }

   private void stopAfterSpookyRejoinFailure(String reason) {
      this.m_3941(false);
      session.message("[AutoBuy] " + reason + " Авто-бай остановлен.");
   }

   private void resumeSpookyAfterRateLimit(long now, long delay) {
      this.f_11189 = Math.max(this.f_11189, now + delay);
      if (this.auctionAttempt != null && now - this.f_11177 < f_11232) {
         this.auctionAttempt = null;
         this.purchaseHistory.rejectAttempt(this.f_11177);
         this.autoSell.rejectPurchase();
      }
      this.m_3945();
       this.resetAfterAuctionRejection();
    }

   private void resumeAfterRejectedLot(String message, long now) {
      AuctionAttempt attempt = this.auctionAttempt;
      this.auctionAttempt = null;
      if (AutoSellRules.lotUnavailable(message)) {
         this.rejectUnavailableLot(attempt.menu(), attempt.slot(), attempt.stack(), now);
      } else {
         long cooldown = message.contains(f_11227) || message.contains(f_11228) ? f_11229 : REJECTED_LOT_RETRY_MS;
         this.f_11195.put(attempt.itemName(), now + cooldown);
      }
      this.funtimeAuction.resetPages();
       this.resetAfterAuctionRejection();
    }

   private void resetAfterAuctionRejection() {
      this.m_3940();
      this.f_11184 = this.f_11185 = -1;
      this.f_11190 = false;
      var screen = session.container();
      if (session.player() != null && screen != null && this.m_3928(screen)) {
         session.closeContainer();
         this.f_11176 = 0L;
      }
   }

   @Override
   public void m_732() {
      this.spookyAfkRejoin.reset();
      this.antiAfk.reset();
      this.funtimeAuction.reset();
      this.funtimeConnection = null;
      this.lastFuntimeAnarchy = -1;
      this.holyBuyer.reset();
      this.purchaseHistory.cancelPending();
      this.autoSell.cancel();
      this.f_11173 = false;
      this.f_11169.m_823(false);
      this.f_11170.m_823(false);
      this.autoParser.stopParsing();
      this.reparseSince = 0L;
      this.parserAuctionReopenAt = 0L;
      this.auctionAttempt = null;
      this.rejectedLots.clear();
      this.m_3940();
      this.f_11184 = -1;
      this.f_11185 = -1;
      this.m_3945();
      this.f_11189 = 0L;
      this.f_11190 = false;
      this.m_3922();
   }

   private EfEV0McZpW4GEOT8 catalogItem(AutoBuyComponent.Class_3w2x36ewkoAH3rZP entry, String settingPrefix) {
      String name = entry.name();
      SliderSetting price = new SliderSetting(settingPrefix + name, 0.0F, 0.0F, f_11230).m_828(f_11231);
      return new EfEV0McZpW4GEOT8(name, price, this.m_3903(name), new String[0], entry);
   }

   private boolean m_3934() {
      for (AutoBuy.EfEV0McZpW4GEOT8 var2 : this.m_3908()) {
         if (var2.enabled()) {
            return true;
         }
      }

      return false;
   }

   public int m_3935() {
      return Mth.clamp(Math.round(this.f_11172.m_8768()), 0, 100);
   }

   private int m_3937(AbstractContainerMenu var1, long now) {
      String var2 = session.player().getName().getString();
      int var3 = Math.min(45, this.m_3907(var1));

      for (int var4 = 0; var4 < var3; var4++) {
         ItemStack var5 = var1.getSlot(var4).getItem();
         if (this.m_3896(var5) && !this.isRejectedLot(var1, var4, var5, now)) {
            long var6 = this.auctionLotPrice(var5);
            if (var6 > 0L) {
               String var8 = TextureComponent2.m_6483(var5);
               if (var8 == null || !var8.equalsIgnoreCase(var2)) {
                  int var9 = Math.max(1, var5.getCount());
                  long var10 = var6 / var9 + (var6 % var9 == 0 ? 0 : 1);
                  // Never buy a breakable item below the configured durability floor.
                  AutoBuy.EfEV0McZpW4GEOT8 var12 = this.durabilityAllowed(var5) ? this.m_3929(var5) : null;
                  if (var12 != null && var10 <= var12.price() && !this.m_3899(var12.name())) {
                     return var4;
                  }
               }
            }
         }
      }

      return -1;
   }

   void rejectUnavailableLot(AbstractContainerMenu menu, int slot, ItemStack stack, long now) {
      long retryDelay = Math.max(REJECTED_LOT_RETRY_MS, this.getRefreshDelayMillis() + 1000L);
      this.rejectedLots.put(slot, new RejectedLot(menu, stack, now + retryDelay));
   }

   boolean isRejectedLot(AbstractContainerMenu menu, int slot, ItemStack stack, long now) {
      RejectedLot rejected = this.rejectedLots.get(slot);
      if (rejected == null) return false;
      if (now >= rejected.retryAt() || menu != rejected.menu() || !ItemStack.matches(stack, rejected.stack())) {
         this.rejectedLots.remove(slot);
         return false;
      }
      return true;
   }

   public long auctionLotPrice(ItemStack stack) {
      return this.isFuntime() ? AhUtils.readAuctionPrice(stack) : TextureComponent2.m_6475(stack);
   }

   private String m_3938(double var1) {
      return Math.abs(var1 - Math.rint(var1)) < f_11256
         ? String.format(Locale.ROOT, f_11257, var1)
         : String.format(Locale.ROOT, f_11258, var1).replaceAll(f_11259, "");
   }

   public void m_3939() {
      if (this.spookyAfkRejoin.isRunning()) {
         this.f_11170.m_823(false);
         return;
      }
      if (this.autoParser.isRunning()) {
         this.f_11170.m_823(false);
         this.autoParser.stopParsing();
         this.reparseSince = 0L;
         this.m_3922();
      } else {
         if (this.autoSell.isBusy()) {
            session.message("Сначала завершите покупку или автопродажу.");
            this.f_11170.m_823(false);
            return;
         }
         this.m_3922();
         this.f_11175 = Mth.clamp(Math.round(this.f_11172.m_8768()), 0, 100);
         boolean started = this.autoParser.startParsing();
         this.f_11170.m_823(started);
         if (started) {
            this.autoBuyDisabledDuringParsing = false;
            this.parserAuctionReopenAt = 0L;
         }
      }
      this.m_3909();
   }

   public AutoBuy() {
      this(null, null);
   }

   public AutoBuy(BotClient bot, TelegramBot sharedTelegram) {
      super(f_11205, f_11206, Category.AUTOBUY);
      this.bot = bot;
      this.session = new AuctionSession(bot);
      this.holyBuyer = new HolyWorldBuyer(this);
      this.autoSell = new AutoSell(this);
      this.autoParser = new AutoParser(this);
      this.telegram = sharedTelegram != null ? sharedTelegram : new TelegramBot(
         net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("skadi/telegram.json"),
         "https://api.telegram.org", new TelegramGameHost());
      this.f_11169 = new CheckboxSetting(f_11207, false);
      this.f_11170 = new CheckboxSetting(f_11208, false);
      this.f_11172 = new SliderSetting(f_11210, f_11211, 0.0F, f_11212).m_828(1.0F);
      this.f_11175 = Math.round(this.f_11172.m_8768());
      this.f_11182 = -1;
      this.f_11183 = -1;
      this.f_11184 = -1;
      this.f_11185 = -1;
      this.f_11192 = -1;
      this.f_11195 = new HashMap<>();

      for (AutoBuyComponent.Class_3w2x36ewkoAH3rZP var2 : AutoBuyComponent.f_13386) {
         this.spookyItems.add(this.catalogItem(var2, ""));
         this.funtimeItems.add(this.catalogItem(var2, "FT: "));
      }

      for (var entry : dev.dimasik.client.module.autobuy.holyworld.ItemDatabase.getDatabase("HolyWorld")) {
         String label = entry.displayName == null || entry.displayName.isBlank() ? entry.itemId : entry.displayName;
         SliderSetting price = new SliderSetting("HW: " + label, 0.0F, 0.0F, f_11230).m_828(f_11231);
         this.holyItems.add(new AutoBuy.EfEV0McZpW4GEOT8(label, price, this.m_3903(label), new String[0], null, entry));
      }
      // Keep the catalog clustered by category (armor, swords, spheres, ...) instead of JSON order.
      this.holyItems.sort((left, right) -> dev.dimasik.client.module.autobuy.holyworld.AutoBuyCatalog.ORDER
         .compare(left.holyEntry(), right.holyEntry()));
      this.m_795(this.f_11169, this.f_11170, this.f_11172, this.refreshDelay, this.reparseInterval,
         this.minDurability, this.autoSellEnabled, this.autoSellV2, this.autoResell, this.saleDelay, this.sellMarkup);
      this.m_795(this.holyItems.stream().map(AutoBuy.EfEV0McZpW4GEOT8::setting).toArray(SliderSetting[]::new));
      this.m_795(this.spookyItems.stream().map(AutoBuy.EfEV0McZpW4GEOT8::setting).toArray(SliderSetting[]::new));
      this.m_795(this.funtimeItems.stream().map(AutoBuy.EfEV0McZpW4GEOT8::setting).toArray(SliderSetting[]::new));
      this.purchaseHistory.onPurchase(entry -> this.telegram.notify("🛒 Купил " + entry.displayName()
         + " за " + AutoPayAmounts.format(entry.price())));
      if (bot == null) this.telegram.start();
   }

   private void m_3940() {
      this.f_11180 = 0L;
      this.f_11181 = 0L;
      this.f_11182 = -1;
      this.f_11183 = -1;
   }

   public void m_3941(boolean var1) {
      if (!var1) {
         this.spookyAfkRejoin.reset();
         this.autoBuyDisabledDuringParsing = this.autoParser.isRunning();
         this.autoSell.cancel();
         this.holyBuyer.reset();
      }
      if (var1 != this.f_11173) this.reparseSince = 0L;
      this.f_11173 = var1;
      this.f_11169.m_823(var1);
      this.m_3909();
   }

   public boolean m_3942() {
      return this.f_11173;
   }

   public boolean m_3943() {
      return this.autoParser.isRunning();
   }

   private void m_3944(AbstractContainerMenu var1, int var2, ContainerInput var3) {
      HashedStack var4 = session.hash(var1.getCarried());
      session.send(new ServerboundContainerClickPacket(var1.containerId, var1.getStateId(), (short)var2, (byte)0, var3, Int2ObjectMaps.emptyMap(), var4));
   }

   private synchronized void m_3945() {
      this.f_11186 = 0.0;
      this.f_11187 = 0;
      this.f_11188 = 0;
   }

   private void m_3946() {
      boolean var1 = false;
      if (!var1) {
         if (this.f_11196) {
            this.m_3922();
         }
      } else {
         if (!this.f_11196) {
            this.f_11196 = true;
            this.f_11197 = System.currentTimeMillis();
            this.f_11198 = session.player().getX();
            this.f_11199 = session.player().getZ();
         }

         long var2 = Math.max(0L, System.currentTimeMillis() - this.f_11197);
         boolean var4 = (var2 / f_11260 & 1L) == 0L;
         Boolean var5 = this.m_3927(var4);
         if (var5 == null) {
            this.m_3913();
         } else {
            this.m_3902(var5, !var5);
         }
      }
   }

   private void tickFuntime() {
      Object connection = session.connection();
      if (this.funtimeConnection != connection) {
         this.funtimeConnection = connection;
         this.lastFuntimeAnarchy = -1;
         this.funtimeAuction.reset();
      }
      if (!session.canInteract() || !this.m_3934()) return;

      this.funtimeAuction.tick();
      long now = System.currentTimeMillis();
      var screen = session.container();
      if (this.funtimeAuction.switching()) {
          if (this.funtimeAuction.canReopen(session.player().tickCount)
             && (screen == null ? this.m_3898(now)
                : this.m_3921() && !this.m_3928(screen))) {
            this.funtimeAuction.reset();
         }
         return;
      }

      if (screen == null) {
         this.funtimeAuction.resetPages();
         if (screen == null && this.autoSell.canBuy() && now >= this.f_11189 && now - this.f_11176 >= f_11238) {
            this.m_3898(now);
         }
         return;
      }

      AbstractContainerMenu menu = screen.menu();
      if (this.m_3928(screen)) {
          if (this.auctionAttempt != null && menu.slots.size() > 1
            && now - this.f_11177 < f_11232 && now - this.f_11179 >= f_11234) {
            this.clickFuntime(menu, 1, ContainerInput.QUICK_MOVE);
            this.f_11179 = now;
         }
         return;
      }
      if (!this.m_3921() || now < this.f_11189 || !this.autoSell.canBuy()) return;
      if (this.funtimeAuction.isSlow(menu)) {
         int destination = FuntimeAuction.nextAnarchy(ThreadLocalRandom.current(), session.funtimeAnarchy(), this.lastFuntimeAnarchy);
         this.lastFuntimeAnarchy = destination;
         this.funtimeAuction.startSwitch();
         this.f_11195.clear();
          this.auctionAttempt = null;
          this.rejectedLots.clear();
         session.closeContainer();
         session.command("an" + destination);
         session.message("Аукцион отвечает медленно, переходим на анархию " + destination);
         return;
      }
      if (this.funtimeAuction.awaitingPage()) {
         if (now - this.f_11178 < f_11232) return;
         this.funtimeAuction.resetPages();
      }
      if (!menu.getCarried().isEmpty()) return;

      int lot = this.m_3937(menu, now);
      if (lot >= 0) {
         if (now - this.f_11177 >= f_11235) this.buyAuctionLot(menu, lot, now);
         return;
      }
      if (now - this.f_11178 < this.getRefreshDelayMillis()) return;

      boolean next = !this.funtimeAuction.preferPrevious();
      int button = FuntimeAuction.pageSlot(menu, next);
      if (button < 0) {
         next = !next;
         button = FuntimeAuction.pageSlot(menu, next);
      }
      if (button >= 0) {
         this.funtimeAuction.pageClicked(next);
         this.f_11178 = now;
         this.clickFuntime(menu, button, ContainerInput.PICKUP);
      }
   }

   private void clickFuntime(AbstractContainerMenu menu, int slot, ContainerInput action) {
      session.click(menu.containerId, slot, 0, action);
   }

   private void buyAuctionLot(AbstractContainerMenu menu, int slot, long now) {
      ItemStack purchase = menu.getSlot(slot).getItem();
      long cost = this.auctionLotPrice(purchase);
      EfEV0McZpW4GEOT8 item = this.m_3929(purchase);
      if (item == null) return;
      this.auctionAttempt = new AuctionAttempt(menu, slot, purchase.copy(), item.name());
      this.purchaseHistory.attempt(purchase, item.name(), cost, TextureComponent2.m_6483(purchase), now);
      this.autoSell.beforePurchase(purchase, cost, item);
      if (this.isFuntime()) {
         this.clickFuntime(menu, slot, ContainerInput.QUICK_MOVE);
      } else {
         this.m_3944(menu, slot, ContainerInput.QUICK_MOVE);
      }
      this.f_11177 = now;
   }

   private void m_3947() {
      if (session.canInteract() && session.player().containerMenu != null) {
         if (this.m_3934()) {
            long var1 = System.currentTimeMillis();
             if (var1 < this.spookyCommandReadyAt()) return;
             if (this.spookySwitchRetry != 0) {
                this.m_3905(this.spookySwitchRetry, var1);
                this.spookySwitchRetry = 0;
                return;
             }
            if (this.f_11180 != 0L && var1 - this.f_11180 >= f_11232 || this.f_11181 != 0L && var1 - this.f_11181 >= f_11233) {
               this.f_11190 = true;
            }

            if (this.f_11190) {
               this.m_3923(var1);
            } else if (var1 >= this.f_11189) {
               var var3 = session.container();
               if (var3 != null) {
                  AbstractContainerMenu var7 = var3.menu();
                  if (this.m_3928(var3)) {
                     this.m_3940();
                     this.f_11184 = -1;
                     this.f_11185 = -1;
                     this.f_11178 = 0L;
                     this.m_3945();
                     if (var1 - this.f_11179 >= f_11234) {
                        if (var7.slots.size() > 1) {
                           this.m_3944(var7, 1, ContainerInput.QUICK_MOVE);
                        }

                        this.f_11179 = var1;
                     }
                  } else if (this.m_3921()) {
                     if (!this.autoSell.canBuy()) return;
                     if (this.f_11185 != var7.containerId) {
                        long var5 = this.f_11181;
                        if (var5 != 0L) {
                           this.f_11181 = 0L;
                           this.m_3924("" + this.f_11185 + var7.containerId, var1 - var5);
                           if (this.f_11190) {
                              this.m_3923(var1);
                              return;
                           }
                        }

                        this.m_3940();
                        this.f_11185 = var7.containerId;
                        this.f_11184 = var7.containerId;
                     }

                     if (this.f_11180 != 0L && this.f_11182 == var7.containerId && this.f_11183 != var7.getStateId()) {
                        this.m_3914("" + this.f_11183 + var7.getStateId(), var1);
                     }

                      int var8 = this.m_3937(var7, var1);
                     if (var8 != -1) {
                        this.m_3940();
                        this.f_11178 = 0L;
                        this.m_3945();
                        if (var1 - this.f_11177 >= f_11235) {
                           this.buyAuctionLot(var7, var8, var1);
                        }
                     } else {
                        if (var7.slots.size() > 49 && this.f_11184 == var7.containerId && var1 - this.f_11178 >= this.getRefreshDelayMillis()) {
                           ContainerInput var6 = ThreadLocalRandom.current().nextInt(100) < 25 ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
                           this.m_3944(var7, 49, var6);
                           this.f_11178 = var1;
                           this.f_11184 = -1;
                           this.f_11180 = var1;
                           this.f_11181 = var1;
                           this.f_11182 = var7.containerId;
                           this.f_11183 = var7.getStateId();
                        }
                     }
                  } else {
                     this.m_3940();
                     this.f_11184 = -1;
                     this.f_11185 = -1;
                     this.f_11178 = 0L;
                     this.m_3945();
                     if (var1 - this.f_11176 >= f_11237) {
                        session.closeLocally();
                        this.m_3898(var1);
                     }
                  }
               } else {
                  if (!session.screenOpen() && var1 - this.f_11176 >= f_11238) {
                     this.m_3898(var1);
                  }
               }
            }
         }
      }
   }

   public boolean isStaffDownloading() { return staffDownloading; }
   public String getStaffImportStatus() { return staffImportStatus; }
   public String getStaffApiStatus() { return staffApiStatus; }
   public void copyStaffImportDebug() { net.minecraft.client.Minecraft.getInstance().keyboardHandler.setClipboard(staffImportDebug); }
   public void importHolyStaffClipboard() {
      if (staffDownloading) return;
      java.util.List<String> names;
      try {
         String json = net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard();
         if (json == null || json.isBlank() || json.length() > 2_000_000) throw new IllegalArgumentException("Empty or too large clipboard");
         names = HolyWorldStaffImporter.parse(json);
      } catch (RuntimeException invalid) {
         staffImportStatus = "Импорт не выполнен: нужен JSON списка";
         staffApiStatus = "Откройте API в браузере: Ctrl+A, Ctrl+C";
         staffImportDebug = "Clipboard import rejected: " + HolyWorldStaffImporter.describe(invalid);
         return;
      }
      int before = holyBannedSellers.size();
      names.forEach(this::addHolyBannedSeller);
      int added = holyBannedSellers.size() - before;
      staffImportStatus = "Буфер · всего: " + names.size() + ", новых: " + added;
      staffApiStatus = "JSON из браузера импортирован";
      staffImportDebug = "Source: clipboard JSON\nEntries: " + names.size() + "\nAdded to ban list: " + added + "\n";
      this.saveAuctionSettings();
   }
   public void downloadHolyStaff() {
      if (staffDownloading) return;
      staffDownloading = true;
      staffImportStatus = "Загрузка...";
      staffApiStatus = "API: ожидание ответа";
      staffImportDebug = "Запрос выполняется.";
      HolyWorldStaffImporter.download().whenComplete((result, error) -> net.minecraft.client.Minecraft.getInstance().execute(() -> {
         try {
            if (error != null) {
               staffImportStatus = "Ошибка загрузки";
               staffApiStatus = HolyWorldStaffImporter.describe(error);
               staffImportDebug = staffApiStatus + "\nПодробности: logs/skadi-holyworld-staff-debug.log";
               return;
            }
            int before = holyBannedSellers.size();
            result.names().forEach(this::addHolyBannedSeller);
            int added = holyBannedSellers.size() - before;
            staffImportStatus = result.source() + " · всего: " + result.names().size() + ", новых: " + added;
            staffApiStatus = result.apiStatus();
            staffImportDebug = result.debug() + "Added to ban list: " + added + "\n";
            this.saveAuctionSettings();
         } finally { staffDownloading = false; }
      }));
   }
   public boolean isHolyBanListEnabled() { return holyBanListEnabled; }
   public void setHolyBanListEnabled(boolean enabled) { holyBanListEnabled = enabled; }
   public java.util.List<String> holyBannedSellers() { return java.util.Collections.unmodifiableList(holyBannedSellers); }
   public boolean isHolySellerBanned(String name) {
      return holyBanListEnabled && name != null && holyBannedSellers.stream().anyMatch(s -> s.equalsIgnoreCase(name.trim()));
   }
   public void addHolyBannedSeller(String name) {
      if (name == null) return;
      String trimmed = name.trim();
      if (trimmed.matches("[A-Za-z0-9_]{1,32}") && holyBannedSellers.stream().noneMatch(s -> s.equalsIgnoreCase(trimmed))) holyBannedSellers.add(trimmed);
   }
   public void removeHolyBannedSeller(String name) { holyBannedSellers.removeIf(s -> s.equalsIgnoreCase(name)); }
   public void clearHolyBannedSellers() { holyBannedSellers.clear(); }

   public boolean isHolyWorld() { return this.catalog == Catalog.HOLY_WORLD; }
   public boolean isFuntime() { return this.catalog == Catalog.FUNTIME; }
   public String catalogName() { return this.catalog.label; }
   public void toggleServerMode() {
      this.m_3941(false);
      this.autoParser.stopParsing();
      this.parserAuctionReopenAt = 0L;
      this.f_11170.m_823(false);
      this.holyBuyer.reset();
      this.purchaseHistory.cancelPending();
      this.catalog = this.catalog.next();
   }
   public boolean canHolyBuy() { return this.autoSell.canBuy(); }
   public void holyPurchaseAttempt(ItemStack stack, long cost, String seller, EfEV0McZpW4GEOT8 item) {
      this.purchaseHistory.attempt(stack, item.name(), cost, seller, System.currentTimeMillis());
      this.autoSell.beforePurchase(stack, cost, item);
   }

   /**
    * Resolves a history icon even when the receipt arrived through chat and no ItemStack was
    * captured. HolyWorld spheres get the Brokke skull textures instead of a plain player head.
    */
   public ItemStack historyIcon(dev.dimasik.client.module.autobuy.history.PurchaseHistory.Entry entry) {
      if (entry == null) {
         return ItemStack.EMPTY;
      }
      ItemStack captured = entry.icon();
      boolean bareHead = captured.is(Items.PLAYER_HEAD) && captured.get(DataComponents.PROFILE) == null;
      if (!captured.isEmpty() && !bareHead) {
         return captured;
      }
      String entryName = entry.name() == null ? "" : entry.name().trim();
      if (AutoBuyCatalog.matchesTrialKeyName(AutoBuyCatalog.TRIAL_KEY_NAME, entryName)) {
         return new ItemStack(Items.TRIAL_KEY);
      }
      if (AutoBuyCatalog.matchesTrialKeyName(AutoBuyCatalog.OMINOUS_TRIAL_KEY_NAME, entryName)) {
         return new ItemStack(Items.OMINOUS_TRIAL_KEY);
      }
      for (var item : this.m_3908()) {
         if (!entryName.isEmpty() && AutoSellRules.sameDisplayName(item.name(), entryName)) {
            ItemStack icon = item.stack();
            if (!icon.isEmpty()) {
               return icon;
            }
         }
      }
      ItemStack catalog = AutoBuyIcons.byName(entry.name());
      if (!catalog.isEmpty()) {
         return catalog;
      }
      return bareHead ? AutoBuyIcons.stack(null, entry.name()) : captured;
   }

   public record EfEV0McZpW4GEOT8(
      String name, SliderSetting setting, String normalizedName, String[] aliases, AutoBuyComponent.Class_3w2x36ewkoAH3rZP catalogEntry,
      dev.dimasik.client.module.autobuy.holyworld.ItemEntry holyEntry
   ) {
      public EfEV0McZpW4GEOT8(String name, SliderSetting setting, String normalizedName, String[] aliases, AutoBuyComponent.Class_3w2x36ewkoAH3rZP catalogEntry) {
         this(name, setting, normalizedName, aliases, catalogEntry, null);
      }
      public ItemStack stack() {
         if (this.holyEntry != null) {
            return AutoBuyIcons.stack(this.holyEntry);
         }
         ItemStack var1 = TextureComponent2.m_6478(AutoBuy.m_3918(this.name));
         if (var1 != null) {
            return var1.copy();
         }
         ItemStack fallback = this.catalogEntry == null ? ItemStack.EMPTY : this.catalogEntry.stack();
         if (fallback.is(Items.PLAYER_HEAD) && fallback.get(DataComponents.PROFILE) == null) {
            ItemStack icon = AutoBuyIcons.byName(this.name);
            if (!icon.isEmpty()) {
               return icon;
            }
         }
         return fallback;
      }

      public long price() {
         return this.setting.m_8768().longValue();
      }

      public boolean enabled() {
         return this.price() > 0L;
      }
   }
}

