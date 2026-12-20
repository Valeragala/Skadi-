package dev.dimasik.client.module.misc;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.autobuy.AutoSellRules;
import dev.dimasik.client.module.autobuy.autoparser.AutoParserRules;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.graphics.TextureComponent2;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.rotation.AppleFarmerRotation;
import dev.dimasik.client.system.world.WorldMode2;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class PvPSell extends Module {
   private static PvPSell instance;
   private final Minecraft mc = Minecraft.getInstance();
   private final AppleFarmerRotation rotation = new AppleFarmerRotation();
   private final AhEvent2<AhEvent3> updateListener = e -> onUpdate();
   private final AhEvent2<AntiServerSwapEvent> packetListener = e -> processPacket(e.m_5619());
   private final AhEvent2<AuraEvent2> moveListener = this::onMoveInput;

   private final PvpNumber maxAuctionItems = new PvpNumber("Предметов на аукционе", 5.0, 1.0, 45.0, 1.0);
   private final PvpNumber priceMultiplier = new PvpNumber("Выставлять по цене", 0.96, 0.5, 1.0, 0.01);
   private final PvpNumber sellDelay = new PvpNumber("Задержка продажи", 0.4, 0.1, 3.0, 0.1, " с");
   private final PvpBool relist = new PvpBool("Перевыставление", true);
   private final PvpNumber relistInterval = new PvpNumber("Кд перевыставления", 90.0, 30.0, 300.0, 10.0, " с").setVisible(this.relist::isEnabled);
   private final PvpBool lootContainers = new PvpBool("Забирать из сундуков", true);
   private final PvpBool rotateHead = new PvpBool("Крутить головой", false);
   private final PvpNumber rotateSpeed = new PvpNumber("Скорость вращения", 10.0, 1.0, 45.0, 1.0, "°").setVisible(this.rotateHead::isEnabled);
   private final PvpBool showInfo = new PvpBool("Отображать инфо", true);
   private final List<PvPSell.ListedItem> activeListings = new ArrayList<>();
   private static final Pattern NUM_PATTERN = Pattern.compile("(\\d{1,3}(?:[\\s,._]\\d{3})+|\\d+)");
   private static final Pattern COUNT_X = Pattern.compile("(?i)\\bx\\s*(\\d{1,4})\\b");
   private static final Pattern COUNT_PCS = Pattern.compile("(?i)\\b(\\d{1,4})\\s*(?:шт|штук|pcs)\\b");
   private static final Pattern COUNT_LABEL = Pattern.compile("(?i)(?:Количество|Count)[:\\s]+(\\d+)");
   private static final Pattern FUNTIME_PRICE_PATTERN = Pattern.compile("\\$\\s*([0-9][0-9 ,._\\u00A0\\u202F]*)");
   private static final Pattern HW_UNIT_PRICE_PATTERN = Pattern.compile("(?iu)цена\\s+за\\s+1\\s+ед\\.?\\s*:\\s*\\$?\\s*([0-9][0-9 ,._\\u00A0\\u202F]*)");
   private static final Pattern HW_TOTAL_PRICE_PATTERN = Pattern.compile("(?iu)(?:^|[^\\p{L}])цена\\s*:\\s*\\$?\\s*([0-9][0-9 ,._\\u00A0\\u202F]*)");
   private static final Pattern PURCHASE_PATTERN = Pattern.compile("(?i)купил у вас\\s+(.+?)(?:\\s+x(\\d+))?\\s+за\\s+([^\\n\\r]+)");
   private static final Pattern DURABILITY_PATTERN = Pattern.compile("(?i)(?:прочность|durability)[:\\s]+(\\d+)\\s*[/]\\s*(\\d+)");
   private static final long AUCTION_RESPONSE_TIMEOUT_MS = 4000L;
   private static final long AUCTION_PAGE_SETTLE_MS = 350L;
   private static final int MAX_SEARCH_PAGES = 8;
   private static final long SEARCH_DEADLINE_MS = 30_000L;
   private static final long STORAGE_FULL_PAUSE_MS = 60_000L;
   private PvPSell.TeleportState teleportState = PvPSell.TeleportState.NONE;
   private long teleportTimer = 0L;
   private PvPSell.SellFlowState sellFlowState = PvPSell.SellFlowState.IDLE;
   private PvPSell.PeriodicAhState periodicAhState = PvPSell.PeriodicAhState.NONE;
   private PvPSell.RelistState relistState = PvPSell.RelistState.NONE;
   private PvPSell.ContainerState containerState = PvPSell.ContainerState.NONE;
   private final Set<BlockPos> emptyContainers = new HashSet<>();
   private BlockPos targetContainerPos = null;
   private long containerTimer = 0L;
   private long containerLootTimer = 0L;
   private long lastAhPeriodicTime = 0L;
   private long periodicAhTimer = 0L;
   private long searchTimer = 0L;
   private long screenTimer = 0L;
   private long sellTimer = 0L;
   private long nextAuctionCommandAt;
   private long parsedUnitPrice = -1L;
   private Screen searchScreen;
   private List<ItemStack> previousPage = List.of();
   private int searchPages;
   private boolean namedSearch;
   private int listingSlot = -1;
   private boolean listingAcknowledged;
   private long relistTimer = 0L;
   private int relistClicksDone = 0;
   private long lastSaleTime = 0L;
   private float currentForward = 0.0F;
   private float currentStrafe = 0.0F;
   private boolean currentJump = false;
   private float headAnimTimer = 0.0F;
   private final PvPSellGuard guard = new PvPSellGuard();
   private String searchedKey = "";
   private long searchStartedAt;
   private int listedCount;
   private long storageFullUntil;
   private long startTime = 0L;
   private long totalEarned = 0L;
   private ItemStack searchedStack = ItemStack.EMPTY;
   private String lastSoldMessage = "";
   private long lastSoldTime = 0L;
   private static final String[] NO_SKIP = new String[0];
   private static final String[] PROTECTION_SKIP = new String[]{
      "projectile", "fire", "blast", "fall", "feather", "снарядов", "огня", "взрывов", "взрывоустойчивость", "падения"
   };
   private static final String[] ROMAN_BY_LEVEL = new String[]{"x", "ix", "viii", "vii", "vi", "v", "iv", "iii", "ii", "i"};

   public PvPSell() {
      super("PvP Sell", "Авто-продажа предметов на аукционе", Category.MISC);
      instance = this;
      
      this.m_795(
         this.maxAuctionItems,
         this.priceMultiplier,
         this.sellDelay,
         this.relist,
         this.relistInterval,
         this.lootContainers,
         this.rotateHead,
         this.rotateSpeed,
         this.showInfo
      );
   }

   public static PvPSell getInstance() {
      return instance;
   }

   public long getTotalEarned() {
      return this.totalEarned;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public boolean showHud() { return this.m_776() && this.showInfo.isEnabled(); }

   private void syncHud() {

   }

   private void resetState() {
      this.teleportState = PvPSell.TeleportState.NONE;
      this.teleportTimer = 0L;
      this.clearSaleAttempt();
      this.sellFlowState = PvPSell.SellFlowState.IDLE;
      this.nextAuctionCommandAt = 0L;
      this.periodicAhState = PvPSell.PeriodicAhState.NONE;
      this.relistState = PvPSell.RelistState.NONE;
      this.relistTimer = 0L;
      this.relistClicksDone = 0;
      this.containerState = PvPSell.ContainerState.NONE;
      this.emptyContainers.clear();
      this.targetContainerPos = null;
      this.containerTimer = 0L;
      this.containerLootTimer = 0L;
      this.activeListings.clear();
      this.guard.reset();
      this.storageFullUntil = 0L;
      this.currentForward = 0.0F;
      this.currentStrafe = 0.0F;
      this.currentJump = false;
      this.headAnimTimer = 0.0F;
   }

   @Override
   public void m_778() {

      this.resetState();
      long now = System.currentTimeMillis();
      this.lastAhPeriodicTime = now;
      this.lastSaleTime = now;
      this.searchTimer = 0L;
      this.screenTimer = 0L;
      this.sellTimer = 0L;
      this.parsedUnitPrice = -1L;
      this.startTime = now;
      this.totalEarned = 0L;
      this.lastSoldMessage = "";
      this.lastSoldTime = 0L;
      this.syncHud();
   }

   @Override
   public void m_732() {

      this.resetState();
      this.stopRotation();
      this.syncHud();
   }

   private void stopRotation() {
      DimasikClient.m_9057().m_9049().m_2813().clearRotation(this.rotation);
   }

   private void sendCommand(String command) {
      if (this.mc.getConnection() != null) {
         this.mc.getConnection().sendCommand(command);
      }
   }

      private void processPacket(Packet<?> received) {
      if (received instanceof ClientboundBundlePacket bundle) {
         for (Packet<?> child : bundle.subPackets()) processPacket(child);
         return;
      }
      if (received instanceof ClientboundSystemChatPacket chat) mc.execute(() -> { if (this.m_776()) handleChat(chat); });
   }

   private void handleChat(ClientboundSystemChatPacket packet) {
      if (packet != null && this.mc.player != null) {
         String message = packet.content().getString();
         if (message.contains("Вы телепортированы")) {
            this.teleportState = PvPSell.TeleportState.WAITING_FOR_SPAWN;
            this.teleportTimer = System.currentTimeMillis();
            this.clearSaleAttempt();
            this.sellFlowState = PvPSell.SellFlowState.IDLE;
            this.periodicAhState = PvPSell.PeriodicAhState.NONE;
            this.relistState = PvPSell.RelistState.NONE;
            this.relistTimer = 0L;
            this.relistClicksDone = 0;
            this.containerState = PvPSell.ContainerState.NONE;
            this.emptyContainers.clear();
            this.targetContainerPos = null;
            this.containerTimer = 0L;
            this.containerLootTimer = 0L;
            this.currentForward = 0.0F;
            this.currentStrafe = 0.0F;
            this.currentJump = false;
            this.closeScreen();
            this.stopRotation();
         } else {
            this.handleAuctionReply(message, System.currentTimeMillis());
            if (packet.overlay()) return;
            String clean = this.stripFormatting(message);
            Matcher matcher = PURCHASE_PATTERN.matcher(clean);
            if (matcher.find()) {
               long now = System.currentTimeMillis();
               if (!clean.equals(this.lastSoldMessage) || now - this.lastSoldTime >= 2000L) {
                  this.lastSoldMessage = clean;
                  this.lastSoldTime = now;
                  this.lastSaleTime = now;
                  String itemName = matcher.group(1).trim();
                  int count = matcher.group(2) != null ? this.safeInt(matcher.group(2)) : 1;
                  if (count <= 0) {
                     count = 1;
                  }

                  this.handleItemSold(itemName, count);
                  this.storageFullUntil = 0L;
                  this.guard.recovered();
                  if (matcher.groupCount() >= 3 && matcher.group(3) != null) {
                     Matcher priceMatcher = NUM_PATTERN.matcher(matcher.group(3));
                     if (priceMatcher.find()) {
                        long price = this.parseDigits(priceMatcher.group(1));
                        if (price > 0L) {
                           this.totalEarned += price;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void handleAuctionReply(String message, long now) {
      long cooldown = AutoSellRules.commandCooldownMillis(message);
      if (cooldown > 0L) {
         this.nextAuctionCommandAt = Math.max(this.nextAuctionCommandAt, now + cooldown + 350L);
         if (this.sellFlowState == SellFlowState.SEARCH_SENT && this.searchScreen == null) {
            this.sellFlowState = SellFlowState.WAIT_BEFORE_SEARCH;
         } else if (this.sellFlowState == SellFlowState.WAIT_LISTING && !this.listingAcknowledged) {
            this.sellFlowState = SellFlowState.SEND_LISTING;
         }
      } else if (this.sellFlowState == SellFlowState.WAIT_LISTING) {
         if (AutoSellRules.listingConfirmed(message)) {
            this.listingAcknowledged = true;
         } else if (AutoSellRules.storageFull(message)) {
            this.storageFullUntil = now + STORAGE_FULL_PAUSE_MS;
            this.chatNotice("Аукцион заполнен, жду продажу или перевыставление");
            this.finishSaleAttempt(now);
         }
      }
   }

   private void handleItemSold(String soldName, int count) {
      int toDeduct = count;
      String cleanSoldName = this.stripFormatting(soldName).trim().toLowerCase(Locale.ROOT);
      Iterator<PvPSell.ListedItem> iterator = this.activeListings.iterator();

      while (iterator.hasNext() && toDeduct > 0) {
         PvPSell.ListedItem item = iterator.next();
         String cleanItemName = this.stripFormatting(item.name).trim().toLowerCase(Locale.ROOT);
         if (cleanItemName.contains(cleanSoldName) || cleanSoldName.contains(cleanItemName)) {
            if (item.remainingCount <= toDeduct) {
               toDeduct -= item.remainingCount;
               iterator.remove();
            } else {
               item.remainingCount -= toDeduct;
               toDeduct = 0;
            }
         }
      }
   }

      public void onUpdate() {
      if (this.mc.player != null) {
         long now = System.currentTimeMillis();
         if (this.teleportState == PvPSell.TeleportState.WAITING_FOR_SPAWN) {
            if (now - this.teleportTimer >= 2000L) {
               this.sendCommand("spawn");
               this.teleportState = PvPSell.TeleportState.WAITING_AFTER_SPAWN;
               this.teleportTimer = System.currentTimeMillis();
            }
         } else if (this.teleportState == PvPSell.TeleportState.WAITING_AFTER_SPAWN) {
            if (now - this.teleportTimer >= 3000L) {
               this.teleportState = PvPSell.TeleportState.NONE;
            }
         } else {
            this.currentForward = 0.0F;
            this.currentStrafe = 0.0F;
            this.currentJump = false;
            if (this.rotateHead.isEnabled()
               && this.containerState == PvPSell.ContainerState.NONE
               && DimasikClient.m_9057().m_9049().m_2813().getActiveRotation() == null) {
               float speed = (float)this.rotateSpeed.getValue();
               this.headAnimTimer = this.headAnimTimer + Math.max(0.1F, speed / 10.0F);
               float yawDelta = speed + (float)(Math.sin(this.headAnimTimer * 0.06) * speed * 0.4F);
               float newYaw = Mth.wrapDegrees(this.mc.player.getYRot() + yawDelta);
               float newPitch = (float)(Math.sin(this.headAnimTimer * 0.035) * 50.0 + Math.cos(this.headAnimTimer * 0.08) * 35.0);
               newPitch = Mth.clamp(newPitch, -89.0F, 89.0F);
               this.mc.player.setYRot(newYaw);
               this.mc.player.setXRot(newPitch);
               this.mc.player.setYHeadRot(newYaw);
               this.mc.player.setYBodyRot(newYaw);
            }

            if (this.containerState != PvPSell.ContainerState.NONE) {
               if (this.lootContainers.isEnabled()) {
                  if (this.handleContainerStateMachine(now)) {
                     return;
                  }
               } else {
                  this.containerState = PvPSell.ContainerState.NONE;
                  this.targetContainerPos = null;
               }
            }

            if (this.relist.isEnabled() && this.relistState == PvPSell.RelistState.NONE) {
               long intervalMs = (long)(this.relistInterval.getValue() * 1000.0);
               if (now - this.lastSaleTime >= intervalMs
                  && now >= this.nextAuctionCommandAt
                  && (this.sellFlowState == PvPSell.SellFlowState.IDLE || this.sellFlowState == PvPSell.SellFlowState.WAIT_NEXT_ITEM)) {
                  this.relistState = PvPSell.RelistState.SEND_AH;
                  this.relistTimer = now;
                  this.relistClicksDone = 0;
                  this.periodicAhState = PvPSell.PeriodicAhState.NONE;
                  return;
               }
            }

            if (this.relistState != PvPSell.RelistState.NONE) {
               this.handleRelistStateMachine(now);
            } else {
               if (this.periodicAhState == PvPSell.PeriodicAhState.NONE) {
                  if (now - this.lastAhPeriodicTime >= 120000L
                     && now >= this.nextAuctionCommandAt
                     && (this.sellFlowState == PvPSell.SellFlowState.IDLE || this.sellFlowState == PvPSell.SellFlowState.WAIT_NEXT_ITEM)) {
                     this.sendCommand("ah");
                     this.periodicAhState = PvPSell.PeriodicAhState.WAITING_TO_CLOSE;
                     this.periodicAhTimer = now;
                     this.lastAhPeriodicTime = now;
                     return;
                  }
               } else if (this.periodicAhState == PvPSell.PeriodicAhState.WAITING_TO_CLOSE) {
                  if (now - this.periodicAhTimer >= 500L) {
                     this.closeScreen();
                     this.periodicAhState = PvPSell.PeriodicAhState.NONE;
                  }

                  return;
               }

               switch (this.sellFlowState) {
                  case IDLE:
                     if (now < this.nextAuctionCommandAt || now < this.storageFullUntil || this.guard.paused(now)) break;
                     if (this.activeListings.size() < this.maxAuctionItems.getInt()) {
                        if (this.takeItemIntoHand()) {
                           this.searchedStack = this.mc.player.getMainHandItem().copy();
                           this.searchedKey = this.itemKey(this.searchedStack);
                           this.listingSlot = this.mc.player.getInventory().getSelectedSlot();
                           this.namedSearch = !this.supportsHandSearch() || this.isTalismanTotem(this.searchedStack);
                           this.sellFlowState = PvPSell.SellFlowState.WAIT_BEFORE_SEARCH;
                           this.searchTimer = now;
                        } else if (this.lootContainers.isEnabled()) {
                           this.handleContainerStateMachine(now);
                        }
                     } else if (this.lootContainers.isEnabled() && !this.hasSellableItems()) {
                        this.handleContainerStateMachine(now);
                     }
                     break;
                  case WAIT_BEFORE_SEARCH:
                     if (!this.isSameHandStack() || this.mc.gui.screen() != null) {
                        this.finishSaleAttempt(now);
                     } else if (now - this.searchTimer >= 100L && now >= this.nextAuctionCommandAt) {
                        this.sendCommand(this.namedSearch ? "ah search " + this.searchQuery(this.searchedStack) : "ah search");
                        this.searchScreen = null;
                        this.previousPage = List.of();
                        this.searchPages = 1;
                        this.sellFlowState = SellFlowState.SEARCH_SENT;
                        this.searchTimer = now;
                        this.searchStartedAt = now;
                     }
                     break;
                  case SEARCH_SENT:
                     this.readSearchResults(now);
                     break;
                  case SEND_LISTING:
                     this.sendListing(now);
                     break;
                  case WAIT_LISTING:
                     this.waitForListing(now);
                     break;
                  case WAIT_NEXT_ITEM:
                     long delayMs = Math.max(50L, (long)(this.sellDelay.getValue() * 1000.0));
                     if (now - this.sellTimer >= delayMs) {
                        this.sellFlowState = PvPSell.SellFlowState.IDLE;
                     }
               }
            }
         }
      }
   }

   private boolean supportsHandSearch() {
      var server = this.mc.getConnection() == null ? null : this.mc.getConnection().getServerData();
      if (server == null) return false;
      String host = ServerAddress.parseString(server.ip).getHost().toLowerCase(Locale.ROOT);
      return WorldMode2.HOLY_WORLD.m_7618(host) || host.equals("holyworld.me") || host.endsWith(".holyworld.me");
   }

   private String searchQuery(ItemStack stack) {
      if (this.isTalismanTotem(stack)) return "Тотем бессмертия";
      ItemEnchantments enchantments = stack.get(DataComponents.STORED_ENCHANTMENTS);
      if (stack.is(Items.ENCHANTED_BOOK) && enchantments != null && enchantments.keySet().size() == 1) {
         String enchantment = enchantments.keySet().iterator().next().value().description().getString().toLowerCase(Locale.ROOT);
         return "Книга " + enchantment;
      }
      String name = this.stripFormatting(this.safeName(stack)).replaceAll("\\p{Cntrl}", " ")
         .replaceAll("^(?:\\[[^\\p{L}\\p{N}]+]\\s*)+", "").strip();
      if (name.isBlank()) name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace('_', ' ');
      String alias = AutoParserRules.searchQuery(name);
      return alias.equals(AutoParserRules.normalize(name)) ? name : alias;
   }

   private boolean isSameHandStack() {
      return !this.searchedStack.isEmpty() && this.mc.player.getInventory().getSelectedSlot() == this.listingSlot
         && this.isSearchedItem(this.mc.player.getMainHandItem());
   }

   private boolean isSearchedItem(ItemStack stack) {
      return !stack.isEmpty() && stack.is(this.searchedStack.getItem()) && this.searchedKey.equals(this.itemKey(stack));
   }

   private String itemKey(ItemStack stack) {
      String key = BuiltInRegistries.ITEM.getKey(stack.getItem()) + "|" + this.stripFormatting(this.safeName(stack))
         + "|" + stack.get(DataComponents.ENCHANTMENTS) + "|" + stack.get(DataComponents.STORED_ENCHANTMENTS)
         + "|" + stack.get(DataComponents.POTION_CONTENTS) + "|" + stack.getDamageValue();
      return this.isMythicSphere(stack) ? key + "|" + this.getSphereStats(stack) : key;
   }

   private void readSearchResults(long now) {
      Screen screen = this.mc.gui.screen();
      AbstractContainerMenu menu = this.auctionMenu(screen);
      AbstractContainerMenu unknown = menu == null && screen instanceof AbstractContainerScreen<?> container
         && !(container.getMenu() instanceof InventoryMenu) ? container.getMenu() : null;
      // A title we do not know is still the auction when it lists prices.
      if (unknown != null && this.hasPricedAuctionItems(unknown)) menu = unknown;

      if (!this.isSameHandStack()) {
         if (menu != null) this.closeScreen();
         this.abortSaleAttempt(now);
         return;
      }
      if (now - this.searchStartedAt >= SEARCH_DEADLINE_MS) {
         if (menu != null || unknown != null) this.closeScreen();
         this.failSaleAttempt(now);
         return;
      }
      if (menu == null && screen != null) {
         if (unknown == null) {
            // The player's own screen: chat, inventory or the client menu.
            this.finishSaleAttempt(now);
         } else if (now - this.searchTimer >= AUCTION_RESPONSE_TIMEOUT_MS) {
            this.closeScreen();
            this.failSaleAttempt(now);
         }
         return;
      }

      if (menu != null && screen != this.searchScreen) {
         this.searchScreen = screen;
         this.screenTimer = this.searchTimer = now;
         this.previousPage = List.of();
      }

      if (menu != null && now - this.screenTimer >= AUCTION_PAGE_SETTLE_MS
         && (this.previousPage.isEmpty() || !ItemStack.listMatches(this.previousPage, auctionLots(menu)))) {
         long unitPrice = this.findLowestUnitPrice(menu, this.searchedStack);
         if (unitPrice > 0L) {
            this.parsedUnitPrice = unitPrice;
            this.closeScreen();
            this.sellFlowState = SellFlowState.SEND_LISTING;
            this.sellTimer = now;
            return;
         }
         int nextSlot = this.findNextPageSlot(menu);
         if (nextSlot >= 0 && this.searchPages < MAX_SEARCH_PAGES && this.mc.gameMode != null
            && this.hasPricedAuctionItems(menu)) {
            this.previousPage = auctionLots(menu).stream().map(ItemStack::copy).toList();
            this.mc.gameMode.handleContainerInput(menu.containerId, nextSlot, 0, ContainerInput.PICKUP, this.mc.player);
            this.searchPages++;
            this.screenTimer = this.searchTimer = now;
            return;
         }
         // Loading menus can contain controls before their listings arrive.
         this.screenTimer = now;
      }

      if (now - this.searchTimer >= AUCTION_RESPONSE_TIMEOUT_MS
         || menu != null && AutoParserRules.noResults(screen.getTitle().getString())) {
         if (menu != null) this.closeScreen();
         if (!this.namedSearch) {
            this.namedSearch = true;
            this.sellFlowState = SellFlowState.WAIT_BEFORE_SEARCH;
            this.searchTimer = now;
         } else {
            this.failSaleAttempt(now);
         }
      }
   }

   private void sendListing(long now) {
      Screen screen = this.mc.gui.screen();
      if (!this.isSameHandStack()) {
         this.abortSaleAttempt(now);
      } else if (this.auctionMenu(screen) != null) {
         // A late page can reopen the auction after it was closed.
         this.closeScreen();
      } else if (screen != null) {
         this.finishSaleAttempt(now);
      } else if (now - this.sellTimer >= 100L && now >= this.nextAuctionCommandAt) {
         long percent = Math.round(this.priceMultiplier.getValue() * 100.0);
         long discountedUnitPrice = Math.max(1L, this.parsedUnitPrice / 100 * percent + this.parsedUnitPrice % 100 * percent / 100);
         try {
            int count = this.mc.player.getMainHandItem().getCount();
            long total = Math.multiplyExact(discountedUnitPrice, count);
            this.sendCommand("ah sell " + total);
            this.listedCount = count;
            this.sellFlowState = SellFlowState.WAIT_LISTING;
            this.sellTimer = now;
         } catch (ArithmeticException ignored) {
            this.failSaleAttempt(now);
         }
      }
   }

   private void waitForListing(long now) {
      boolean stillThere = this.isSearchedItem(this.mc.player.getInventory().getItem(this.listingSlot));
      boolean timedOut = now - this.sellTimer >= AUCTION_RESPONSE_TIMEOUT_MS;
      // The lot leaving the hand counts even when the server's wording is unfamiliar.
      if (this.listingAcknowledged && (!stillThere || timedOut) || timedOut && !stillThere) {
         this.activeListings.add(new ListedItem(this.safeName(this.searchedStack), this.listedCount));
         this.guard.listed(this.searchedKey);
         this.finishSaleAttempt(now);
      } else if (timedOut) {
         this.failSaleAttempt(now);
      }
   }

   private void failSaleAttempt(long now) {
      this.reportPause(this.guard.failed(this.searchedKey, now));
      this.finishSaleAttempt(now);
   }

   private void abortSaleAttempt(long now) {
      this.reportPause(this.guard.aborted(now));
      this.finishSaleAttempt(now);
   }

   private void reportPause(long pause) {
      if (pause > 0L) this.chatNotice("Не получается выставить предметы, пауза " + pause / 1000L + " с");
   }

   private void chatNotice(String text) {
      if (this.mc.player != null) {
         this.mc.gui.hud.getChat().addClientSystemMessage(Component.literal("§b[PvP Sell] §7" + text));
      }
   }

   private void clearSaleAttempt() {
      this.searchedStack = ItemStack.EMPTY;
      this.searchScreen = null;
      this.previousPage = List.of();
      this.parsedUnitPrice = -1L;
      this.listingSlot = -1;
      this.listingAcknowledged = false;
   }

   private void finishSaleAttempt(long now) {
      this.clearSaleAttempt();
      this.sellFlowState = PvPSell.SellFlowState.WAIT_NEXT_ITEM;
      this.sellTimer = now;
   }

   private void handleRelistStateMachine(long now) {
      switch (this.relistState) {
         case NONE:
         default:
            break;
         case SEND_AH:
            this.sendCommand("ah");
            this.relistState = PvPSell.RelistState.WAIT_AH_SCREEN;
            this.relistTimer = now;
            break;
         case WAIT_AH_SCREEN:
            AbstractContainerMenu handler = this.containerMenu(this.mc.gui.screen());
            if (handler != null) {
               if (now - this.relistTimer >= 150L) {
                  int enderSlot = this.findEnderChestSlot(handler);
                  if (enderSlot == -1) {
                     enderSlot = 45;
                  }

                  if (this.mc.gameMode != null && enderSlot < handler.slots.size()) {
                     this.mc.gameMode.handleContainerInput(handler.containerId, enderSlot, 0, ContainerInput.PICKUP, this.mc.player);
                  }

                  this.relistState = PvPSell.RelistState.WAIT_AFTER_ENDER_CHEST;
                  this.relistTimer = now;
               }
            } else if (now - this.relistTimer >= 3000L) {
               this.closeScreen();
               this.relistState = PvPSell.RelistState.NONE;
               this.lastSaleTime = now;
            }
            break;
         case WAIT_AFTER_ENDER_CHEST:
            if (now - this.relistTimer >= 200L) {
               this.relistClicksDone = 0;
               this.relistState = PvPSell.RelistState.CLICK_SLOT_0;
               this.relistTimer = now;
            }
            break;
         case CLICK_SLOT_0:
            if (this.relistClicksDone >= this.maxAuctionItems.getInt()) {
               this.relistState = PvPSell.RelistState.CLOSE_1;
               this.relistTimer = now;
               return;
            }

            AbstractContainerMenu handlerx = this.containerMenu(this.mc.gui.screen());
            if (handlerx != null && !handlerx.slots.isEmpty() && this.mc.gameMode != null) {
               this.mc.gameMode.handleContainerInput(handlerx.containerId, 0, 0, ContainerInput.PICKUP, this.mc.player);
               this.relistClicksDone++;
               this.relistState = PvPSell.RelistState.WAIT_BETWEEN_CLICKS;
            } else {
               this.relistState = PvPSell.RelistState.CLOSE_1;
            }

            this.relistTimer = now;
            break;
         case WAIT_BETWEEN_CLICKS:
            if (now - this.relistTimer >= 80L) {
               this.relistState = this.relistClicksDone < this.maxAuctionItems.getInt() ? PvPSell.RelistState.CLICK_SLOT_0 : PvPSell.RelistState.CLOSE_1;
               this.relistTimer = now;
            }
            break;
         case CLOSE_1:
            this.closeScreen();
            this.relistState = PvPSell.RelistState.WAIT_CLOSE_1;
            this.relistTimer = now;
            break;
         case WAIT_CLOSE_1:
            if (now - this.relistTimer >= 100L) {
               this.relistState = PvPSell.RelistState.CLOSE_2;
               this.relistTimer = now;
            }
            break;
         case CLOSE_2:
            this.closeScreen();
            this.relistState = PvPSell.RelistState.WAIT_CLOSE_2;
            this.relistTimer = now;
            break;
         case WAIT_CLOSE_2:
            if (now - this.relistTimer >= 100L) {
               this.activeListings.clear();
               this.storageFullUntil = 0L;
               this.lastSaleTime = now;
               this.lastAhPeriodicTime = now;
               this.sellFlowState = PvPSell.SellFlowState.IDLE;
               this.relistState = PvPSell.RelistState.NONE;
            }
      }
   }

   private int findEnderChestSlot(AbstractContainerMenu handler) {
      if (handler == null) {
         return -1;
      } else {
         int limit = Math.min(54, handler.slots.size());

         for (int i = 0; i < limit; i++) {
            ItemStack stack = handler.getSlot(i).getItem();
            if (stack != null && !stack.isEmpty() && stack.is(Items.ENDER_CHEST)) {
               return i;
            }
         }

         return -1;
      }
   }

      public void onMoveInput(AuraEvent2 event) {
      boolean moving = this.containerState == PvPSell.ContainerState.APPROACHING;
      float forward = moving ? this.currentForward : 0;
      float strafe = moving ? this.currentStrafe : 0;
      event.m_7590(forward); event.m_7596(strafe);
      event.m_7587(forward > 0); event.m_7597(forward < 0);
      event.m_7599(strafe > 0); event.m_7594(strafe < 0);
      event.m_7604(moving && this.currentJump); event.m_7593(moving);
   }

   private void lookAtBlock(BlockPos pos) {
      if (this.mc.player != null && pos != null) {
         Vec3 targetVec = Vec3.atCenterOf(pos);
         Vec3 eyes = this.mc.player.getEyePosition();
         double diffX = targetVec.x - eyes.x;
         double diffY = targetVec.y - eyes.y;
         double diffZ = targetVec.z - eyes.z;
         double diffXZ = Math.sqrt(diffX * diffX + diffZ * diffZ);
         float yaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0F;
         float pitch = (float)(-Math.toDegrees(Math.atan2(diffY, diffXZ)));
         this.rotation.m_2950(yaw, pitch);
         DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.rotation, 10, 1);
      }
   }

   private void selectEmptyOrToolSlot() {
      if (this.mc.player != null) {
         for (int i = 0; i < 9; i++) {
            ItemStack stack = this.mc.player.getInventory().getItem(i);
            if (stack == null || stack.isEmpty()) {
               selectHotbarSlot(i);
               return;
            }
         }
      }
   }

   private void openTargetContainer(long now) {
      if (this.mc.gameMode != null && this.mc.player != null && this.targetContainerPos != null) {
         var target = this.rotation.getTargetRotation();
         if (DimasikClient.m_9057().m_9049().m_2813().getActiveRotation() != this.rotation
               || Math.abs(Mth.wrapDegrees(this.mc.player.getYRot() - target.x)) > 4.0F
               || Math.abs(this.mc.player.getXRot() - target.y) > 4.0F) return;
         Vec3 targetVec = Vec3.atCenterOf(this.targetContainerPos);
         BlockHitResult hitResult = new BlockHitResult(targetVec, Direction.UP, this.targetContainerPos, false);
         this.mc.gameMode.useItemOn(this.mc.player, InteractionHand.MAIN_HAND, hitResult);
         this.mc.player.swing(InteractionHand.MAIN_HAND);
         this.containerState = PvPSell.ContainerState.OPENING;
         this.containerTimer = now;
      }
   }

   private boolean handleContainerStateMachine(long now) {
      if (this.containerState == PvPSell.ContainerState.NONE) {
         if (this.sellFlowState == PvPSell.SellFlowState.IDLE
            && this.relistState == PvPSell.RelistState.NONE
            && this.periodicAhState == PvPSell.PeriodicAhState.NONE) {
            if (!this.hasSellableItems() || this.hasFreeInventorySpace() && this.activeListings.size() >= this.maxAuctionItems.getInt()) {
               BlockPos target = this.findNearestContainer();
               if (target != null && this.mc.player != null) {
                  this.targetContainerPos = target;
                  this.containerTimer = now;
                  this.lookAtBlock(target);
                  double distSq = this.mc.player.distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
                  if (!(distSq > 12.25)) {
                     this.containerState = PvPSell.ContainerState.APPROACHING;
                     this.selectEmptyOrToolSlot();
                     this.openTargetContainer(now);
                     return true;
                  } else {
                     this.containerState = PvPSell.ContainerState.APPROACHING;
                     this.currentForward = 1.0F;
                     this.currentStrafe = 0.0F;
                     this.currentJump = this.mc.player.horizontalCollision && this.mc.player.onGround();
                     return true;
                  }
               } else {
                  return false;
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else if (this.containerState == PvPSell.ContainerState.APPROACHING) {
         if (this.targetContainerPos != null && now - this.containerTimer < 8000L && this.mc.player != null) {
            this.lookAtBlock(this.targetContainerPos);
            double distSq = this.mc
               .player
               .distanceToSqr(this.targetContainerPos.getX() + 0.5, this.targetContainerPos.getY() + 0.5, this.targetContainerPos.getZ() + 0.5);
            if (distSq <= 12.25) {
               this.currentForward = 0.0F;
               this.currentStrafe = 0.0F;
               this.currentJump = false;
               this.selectEmptyOrToolSlot();
               this.openTargetContainer(now);
               return true;
            } else {
               this.currentForward = 1.0F;
               this.currentStrafe = 0.0F;
               this.currentJump = this.mc.player.horizontalCollision && this.mc.player.onGround();
               return true;
            }
         } else {
            if (this.targetContainerPos != null) {
               this.emptyContainers.add(this.targetContainerPos);
            }

            this.containerState = PvPSell.ContainerState.NONE;
            this.targetContainerPos = null;
            this.currentForward = 0.0F;
            this.currentStrafe = 0.0F;
            this.currentJump = false;
            return false;
         }
      } else if (this.containerState == PvPSell.ContainerState.OPENING) {
         if (this.isContainerScreenOpen()) {
            if (now - this.containerTimer >= 100L) {
               this.containerState = PvPSell.ContainerState.LOOTING;
               this.containerLootTimer = now;
            }

            return true;
         } else if (now - this.containerTimer >= 2000L) {
            if (this.targetContainerPos != null) {
               this.emptyContainers.add(this.targetContainerPos);
            }

            this.closeScreen();
            this.containerState = PvPSell.ContainerState.NONE;
            this.targetContainerPos = null;
            return false;
         } else {
            return true;
         }
      } else if (this.containerState == PvPSell.ContainerState.LOOTING) {
         if (!this.isContainerScreenOpen()) {
            this.containerState = PvPSell.ContainerState.NONE;
            this.targetContainerPos = null;
            return false;
         } else {
            int containerSlots = this.getContainerSlotCount();
            if (this.hasFreeInventorySpace() && containerSlots > 0) {
               if (now - this.containerLootTimer >= 40L) {
                  int nextSlot = -1;

                  for (int i = 0; i < containerSlots; i++) {
                     Slot slot = this.mc.player.containerMenu.getSlot(i);
                     if (slot != null && slot.hasItem() && !slot.getItem().isEmpty()) {
                        nextSlot = i;
                        break;
                     }
                  }

                  if (nextSlot != -1 && this.mc.gameMode != null) {
                     this.mc.gameMode.handleContainerInput(this.mc.player.containerMenu.containerId, nextSlot, 0, ContainerInput.QUICK_MOVE, this.mc.player);
                     this.containerLootTimer = now;
                  } else {
                     if (this.targetContainerPos != null) {
                        this.emptyContainers.add(this.targetContainerPos);
                     }

                     this.closeScreen();
                     this.containerState = PvPSell.ContainerState.CLOSING;
                     this.containerTimer = now;
                  }
               }

               return true;
            } else {
               this.closeScreen();
               this.containerState = PvPSell.ContainerState.CLOSING;
               this.containerTimer = now;
               return true;
            }
         }
      } else if (this.containerState == PvPSell.ContainerState.CLOSING) {
         if (now - this.containerTimer >= 100L) {
            this.containerState = PvPSell.ContainerState.NONE;
            this.targetContainerPos = null;
            this.sellFlowState = PvPSell.SellFlowState.IDLE;
         }

         return true;
      } else {
         return false;
      }
   }

   private boolean isContainerBlock(Block block) {
      return block instanceof ChestBlock
         || block instanceof TrappedChestBlock
         || block instanceof BarrelBlock
         || block instanceof ShulkerBoxBlock
         || block instanceof EnderChestBlock;
   }

   private BlockPos findNearestContainer() {
      if (this.mc.player != null && this.mc.level != null) {
         BlockPos playerPos = this.mc.player.blockPosition();
         BlockPos bestPos = null;
         double bestDistSq = 64.0;
         int reach = 8;

         for (int x = -reach; x <= reach; x++) {
            for (int y = -3; y <= 3; y++) {
               for (int z = -reach; z <= reach; z++) {
                  BlockPos pos = playerPos.offset(x, y, z);
                  if (!this.emptyContainers.contains(pos) && this.isContainerBlock(this.mc.level.getBlockState(pos).getBlock())) {
                     double distSq = this.mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                     if (distSq < bestDistSq) {
                        bestDistSq = distSq;
                        bestPos = pos;
                     }
                  }
               }
            }
         }

         return bestPos;
      } else {
         return null;
      }
   }

   private boolean hasFreeInventorySpace() {
      if (this.mc.player == null) {
         return false;
      } else {
         for (int i = 0; i < 36; i++) {
            ItemStack stack = this.mc.player.getInventory().getItem(i);
            if (stack == null || stack.isEmpty()) {
               return true;
            }
         }

         return false;
      }
   }

   private boolean hasSellableItems() {
      if (this.mc.player == null) {
         return false;
      } else {
         ItemStack mainHand = this.mc.player.getMainHandItem();
         if (this.canPrice(mainHand)) {
            return true;
         } else {
            for (int i = 0; i < 36; i++) {
               ItemStack stack = this.mc.player.getInventory().getItem(i);
               if (this.canPrice(stack)) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private boolean isContainerScreenOpen() {
      if (this.mc.player == null || this.mc.player.containerMenu == null || this.mc.gui.screen() == null) {
         return false;
      } else if (this.mc.player.containerMenu instanceof InventoryMenu) {
         return false;
      } else {
         return this.isAuctionScreen(this.mc.gui.screen()) ? false : this.getContainerSlotCount() > 0;
      }
   }

   private int getContainerSlotCount() {
      if (this.mc.player != null && this.mc.player.containerMenu != null) {
         if (this.mc.player.containerMenu instanceof ChestMenu chestMenu) {
            return this.isAuctionScreen(this.mc.gui.screen()) ? -1 : chestMenu.getRowCount() * 9;
         } else if (this.mc.player.containerMenu instanceof ShulkerBoxMenu) {
            return 27;
         } else if (this.mc.player.containerMenu instanceof DispenserMenu) {
            return 9;
         } else {
            return this.mc.player.containerMenu instanceof HopperMenu ? 5 : -1;
         }
      } else {
         return -1;
      }
   }

   private boolean takeItemIntoHand() {
      if (this.mc.player == null) {
         return false;
      } else if (this.mc.gui.screen() != null) {
         return false;
      } else {
         ItemStack mainHand = this.mc.player.getMainHandItem();
         if (this.canPrice(mainHand)) {
            return true;
         } else {
            for (int i = 0; i < 9; i++) {
               ItemStack stack = this.mc.player.getInventory().getItem(i);
               if (this.canPrice(stack)) {
                  selectHotbarSlot(i);
                  return true;
               }
            }

            for (int ix = 9; ix < 36; ix++) {
               ItemStack stack = this.mc.player.getInventory().getItem(ix);
               if (this.canPrice(stack)) {
                  int selected = this.mc.player.getInventory().getSelectedSlot();
                  if (swapInventorySlot(ix, selected)) {
                     return true;
                  }
               }
            }

            return false;
         }
      }
   }

   private boolean canPrice(ItemStack stack) {
      return !stack.isEmpty() && !this.guard.skips(this.itemKey(stack), System.currentTimeMillis());
   }

   private int findNextPageSlot(AbstractContainerMenu handler) {
      int end = handler.slots.size() - 36;
      int[] pages = AutoParserRules.pageNumbers(this.searchScreen.getTitle().getString());
      if (pages != null && pages[0] >= pages[1]) return -1;
      int legacyNext = -1;
      for (int i = Math.max(0, end - 9); i < end; i++) {
         ItemStack stack = handler.getSlot(i).getItem();
         String name = this.stripFormatting(this.safeName(stack)).toLowerCase(Locale.ROOT);
         if (name.contains("следующая страница") || name.contains("следующая стр.") || name.contains("next page")
            || name.equals("вперёд") || name.equals("вперед")) {
            return i;
         }
         if (end == 54 && stack.is(Items.DYE.lime()) && (pages != null || this.supportsHandSearch())) legacyNext = i;
      }
      return legacyNext;
   }

   private boolean isNetheriteSword(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.is(Items.NETHERITE_SWORD)) {
         return true;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
         if (path.equals("netherite_sword")) {
            return true;
         } else {
            String name = this.safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("незерит") && (name.contains("меч") || name.contains("sword"));
         }
      }
   }

   private int getSharpnessLevel(ItemStack stack) {
      return this.getEnchantLevel(stack, Enchantments.SHARPNESS, "sharpness", NO_SKIP, "острота", "sharpness");
   }

   private int getProtectionLevel(ItemStack stack) {
      return this.getEnchantLevel(stack, Enchantments.PROTECTION, "protection", PROTECTION_SKIP, "защита", "protection");
   }

   private int getEnchantLevel(ItemStack stack, ResourceKey<Enchantment> key, String idPart, String[] skipParts, String ruWord, String enWord) {
      if (stack != null && !stack.isEmpty()) {
         try {
            ItemEnchantments comp = stack.get(DataComponents.ENCHANTMENTS);
            if (comp == null && stack.is(Items.ENCHANTED_BOOK)) {
               comp = stack.get(DataComponents.STORED_ENCHANTMENTS);
            }

            if (comp != null) {
               for (Entry<Holder<Enchantment>> entry : comp.entrySet()) {
                  String id = entry.getKey().getRegisteredName().toLowerCase(Locale.ROOT);
                  if (id.contains(idPart) && !containsAny(id, skipParts)) {
                     return entry.getIntValue();
                  }
               }
            }
         } catch (Exception var15) {
            
         }

         try {
            int lvl = enchantmentLevel(stack, key);
            if (lvl > 0) {
               return lvl;
            }
         } catch (Exception var14) {
            
         }

         for (String line : this.collectTooltipLines(stack)) {
            if (line != null && !line.isEmpty()) {
               String clean = romanToDigits(this.stripFormatting(line).trim().toLowerCase(Locale.ROOT));
               if ((clean.contains(ruWord) || clean.contains(enWord)) && !containsAny(clean, skipParts)) {
                  int level = levelFromWord(clean, ruWord, enWord);
                  if (level > 0) {
                     return level;
                  }

                  Matcher m = NUM_PATTERN.matcher(clean);

                  while (m.find()) {
                     long parsed = this.parseDigits(m.group(1));
                     if (parsed >= 1L && parsed <= 100L) {
                        return (int)parsed;
                     }
                  }
               }
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   private static boolean containsAny(String haystack, String[] needles) {
      for (String needle : needles) {
         if (haystack.contains(needle)) {
            return true;
         }
      }

      return false;
   }

   private static String romanToDigits(String s) {
      return s.replace('Ⅹ', 'x')
         .replace('Ⅸ', '9')
         .replace('Ⅷ', '8')
         .replace('Ⅶ', '7')
         .replace('Ⅵ', '6')
         .replace('Ⅴ', '5')
         .replace('Ⅳ', '4')
         .replace('Ⅲ', '3')
         .replace('Ⅱ', '2')
         .replace('Ⅰ', '1');
   }

   private static int levelFromWord(String clean, String ruWord, String enWord) {
      for (int level = 10; level >= 1; level--) {
         String digits = String.valueOf(level);
         String roman = ROMAN_BY_LEVEL[10 - level];
         if (clean.contains(ruWord + " " + digits)
            || clean.contains(enWord + " " + digits)
            || clean.contains(ruWord + " " + roman)
            || clean.contains(enWord + " " + roman)) {
            return level;
         }
      }

      return 0;
   }

   private boolean isTalismanTotem(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (!stack.is(Items.TOTEM_OF_UNDYING)) {
         return false;
      } else {
         String cleanName = this.stripFormatting(this.safeName(stack)).toLowerCase(Locale.ROOT);
         return cleanName.contains("обычный талисман") || cleanName.contains("эпический талисман");
      }
   }

   private boolean isMythicSphere(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String cleanName = this.stripFormatting(this.safeName(stack)).toLowerCase(Locale.ROOT);
         return cleanName.contains("мифическая сфера") || cleanName.contains("сфера");
      } else {
         return false;
      }
   }

   private List<String> getSphereStats(ItemStack stack) {
      List<String> stats = new ArrayList<>();
      if (stack != null && !stack.isEmpty()) {
         for (String line : this.collectTooltipLines(stack)) {
            if (line != null && !line.isEmpty()) {
               String clean = this.stripFormatting(line).trim().toLowerCase(Locale.ROOT);
               if (clean.startsWith("•") || clean.startsWith("-") || clean.startsWith("*")) {
                  clean = clean.substring(1).trim();
               }

               if (clean.contains("урон")
                  || clean.contains("броня")
                  || clean.contains("сила")
                  || clean.contains("скорость")
                  || clean.contains("здоров")
                  || clean.contains("реген")
                  || clean.contains("вампир")
                  || clean.contains("сопротив")
                  || clean.contains("удача")
                  || clean.contains("крит")
                  || clean.contains("эффект")) {
                  stats.add(clean);
               }
            }
         }

         return stats;
      } else {
         return stats;
      }
   }

   private boolean areSphereStatsMatching(ItemStack handStack, ItemStack auctionStack) {
      List<String> handStats = this.getSphereStats(handStack);
      List<String> auctionStats = this.getSphereStats(auctionStack);
      if (handStats.isEmpty()) {
         return this.isMythicSphere(auctionStack);
      } else if (handStats.size() != auctionStats.size()) {
         return false;
      } else {
         for (String hs : handStats) {
            boolean found = false;

            for (String as : auctionStats) {
               if (as.equals(hs) || as.contains(hs) || hs.contains(as)) {
                  found = true;
                  break;
               }
            }

            if (!found) {
               return false;
            }
         }

         return true;
      }
   }

   private boolean isArmorOrElytra(ItemStack stack) {
      if (stack == null || stack.isEmpty()) {
         return false;
      } else if (stack.is(Items.ELYTRA)) {
         return true;
      } else {
         String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().toLowerCase(Locale.ROOT);
         if (!path.endsWith("_helmet")
            && !path.endsWith("_chestplate")
            && !path.endsWith("_leggings")
            && !path.endsWith("_boots")
            && !path.equals("turtle_helmet")) {
            String name = this.safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("шлем")
               || name.contains("нагрудник")
               || name.contains("поножи")
               || name.contains("ботинки")
               || name.contains("элитры")
               || name.contains("helmet")
               || name.contains("chestplate")
               || name.contains("leggings")
               || name.contains("boots")
               || name.contains("elytra");
         } else {
            return true;
         }
      }
   }

   private double getDurabilityPercent(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         for (String line : this.collectTooltipLines(stack)) {
            Matcher m = DURABILITY_PATTERN.matcher(this.stripFormatting(line));
            if (m.find()) {
               long cur = this.parseDigits(m.group(1));
               long max = this.parseDigits(m.group(2));
               if (max > 0L) {
                  return (double)cur / max * 100.0;
               }
            }
         }

         int maxDmg = stack.getMaxDamage();
         return maxDmg > 0 ? (double)(maxDmg - stack.getDamageValue()) / maxDmg * 100.0 : 100.0;
      } else {
         return 100.0;
      }
   }

   private String getCustomItemTag(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         String name = this.stripFormatting(this.safeName(stack)).toLowerCase(Locale.ROOT);
         if (name.contains("eternity") || name.contains("этернити")) {
            return "eternity";
         } else if (name.contains("титан")) {
            return "титан";
         } else if (name.contains("крушител")) {
            return "крушитель";
         } else if (name.contains("дракон")) {
            return "дракон";
         } else if (name.contains("ангел")) {
            return "ангел";
         } else if (name.contains("хаос")) {
            return "хаос";
         } else if (name.contains("призрак")) {
            return "призрак";
         } else if (name.contains("аполон") || name.contains("аполлон")) {
            return "аполлон";
         } else {
            return name.contains("※") ? name : "";
         }
      } else {
         return "";
      }
   }

   private static List<ItemStack> auctionLots(AbstractContainerMenu handler) {
      int limit = Math.clamp(handler.slots.size() - 36, 0, 45);
      return handler.getItems().subList(0, limit);
   }

   private boolean hasPricedAuctionItems(AbstractContainerMenu handler) {
      return auctionLots(handler).stream().anyMatch(stack -> this.getUnitPrice(stack) > 0L);
   }

   private long findLowestUnitPrice(AbstractContainerMenu handler, ItemStack targetStack) {
      if (handler == null) {
         return -1L;
      } else {
         long lowest = Long.MAX_VALUE;
         boolean isArmor = this.isArmorOrElytra(targetStack);
         double targetDur = isArmor ? this.getDurabilityPercent(targetStack) : 100.0;
         int targetProt = isArmor ? this.getProtectionLevel(targetStack) : 0;
         boolean isSword = this.isNetheriteSword(targetStack);
         int targetSharpness = isSword ? this.getSharpnessLevel(targetStack) : 0;
         boolean isSphere = this.isMythicSphere(targetStack);
         String targetCustomTag = this.getCustomItemTag(targetStack);

         for (ItemStack stack : auctionLots(handler)) {
            if (stack != null
               && !stack.isEmpty()
               && stack.getItem() != Items.AIR
               && !this.isIgnoredAuctionItem(stack)
               && stack.is(targetStack.getItem())
               && (!targetStack.is(Items.ENCHANTED_BOOK) || Objects.equals(
                  targetStack.get(DataComponents.STORED_ENCHANTMENTS), stack.get(DataComponents.STORED_ENCHANTMENTS)))) {
               String stackCustomTag = this.getCustomItemTag(stack);
               if ((
                     !targetCustomTag.isEmpty()
                        ? !stackCustomTag.isEmpty() && (stackCustomTag.equals(targetCustomTag) || stackCustomTag.contains(targetCustomTag) || targetCustomTag.contains(stackCustomTag))
                        : stackCustomTag.isEmpty()
                  )
                  && (!isSphere || this.isMythicSphere(stack) && this.areSphereStatsMatching(targetStack, stack))
                  && (!isSword || this.isNetheriteSword(stack) && (targetSharpness <= 0 || this.getSharpnessLevel(stack) == targetSharpness))) {
                  if (isArmor) {
                     if (targetProt > 0 && this.getProtectionLevel(stack) != targetProt) {
                        continue;
                     }

                     double stackDur = this.getDurabilityPercent(stack);
                     if (targetDur >= 15.0 && targetDur < 30.0
                        ? stackDur < 15.0 || stackDur >= 30.0
                        : (targetDur >= 30.0 && targetDur < 65.0 ? stackDur < 30.0 || stackDur >= 65.0 : targetDur >= 65.0 && stackDur < 65.0)) {
                        continue;
                     }
                  }

                  long unit = this.getUnitPrice(stack);
                  if (unit > 0L && unit < lowest) {
                     lowest = unit;
                  }
               }
            }
         }

         return lowest == Long.MAX_VALUE ? -1L : lowest;
      }
   }

   private long getUnitPrice(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (this.isIgnoredAuctionItem(stack)) {
            return -1L;
         } else {
            List<String> lines = this.collectTooltipLines(stack);
            int count = Math.max(1, this.parseRealCount(stack, lines));

            for (String line : lines) {
               Matcher m = HW_UNIT_PRICE_PATTERN.matcher(this.stripFormatting(line).replace(' ', ' '));
               if (m.find()) {
                  long val = this.parseDigits(m.group(1));
                  if (val > 0L) {
                     return val;
                  }
               }
            }

            for (String linex : lines) {
               Matcher m = HW_TOTAL_PRICE_PATTERN.matcher(this.stripFormatting(linex).replace(' ', ' '));
               if (m.find()) {
                  long val = this.parseDigits(m.group(1));
                  if (val > 0L) {
                     return Math.max(1L, val / count);
                  }
               }
            }

            for (String linexx : lines) {
               Matcher m = FUNTIME_PRICE_PATTERN.matcher(this.stripFormatting(linexx));
               if (m.find()) {
                  long val = this.parseDigits(m.group(1));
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
                     } catch (Exception var11) {
                        
                     }
                  }
               }
            }

            for (String linexxx : lines) {
               String clean = this.stripFormatting(linexxx).toLowerCase(Locale.ROOT);
               if (clean.contains("цена") || clean.contains("price") || clean.contains("стоим") || clean.contains("$")) {
                  Matcher m = NUM_PATTERN.matcher(clean);
                  if (m.find()) {
                     long v = this.parseDigits(m.group(1));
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

   private boolean isIgnoredAuctionItem(ItemStack stack) {
      if (stack != null && !stack.isEmpty()) {
         if (stack.getItem() != Items.BARRIER && stack.getItem() != Items.AIR) {
            String name = this.safeName(stack).toLowerCase(Locale.ROOT);
            return name.contains("назад") || name.contains("вперед") || name.contains("следующая") || name.contains("предыдущая");
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   private boolean isAuctionScreen(Screen screen) {
      if (screen instanceof AbstractContainerScreen<?> containerScreen) {
         String title = containerScreen.getTitle() != null ? containerScreen.getTitle().getString() : "";
         if (title.isEmpty()) {
            return false;
         } else {
            String lower = this.stripFormatting(title).toLowerCase(Locale.ROOT);
            return TextureComponent2.m_6468(title) || lower.contains("поиск") || lower.contains("search")
               || lower.matches("^ah(?:\\W.*)?$") || AutoParserRules.pageNumbers(title) != null;
         }
      } else {
         return false;
      }
   }

   private AbstractContainerMenu auctionMenu(Screen screen) {
      if (!(screen instanceof AbstractContainerScreen<?> containerScreen)) return null;
      return this.isAuctionScreen(screen) || AutoParserRules.noResults(screen.getTitle().getString())
         ? containerScreen.getMenu() : null;
   }

   private AbstractContainerMenu containerMenu(Screen screen) {
      return screen instanceof AbstractContainerScreen<?> containerScreen ? containerScreen.getMenu() : null;
   }

   private List<String> collectTooltipLines(ItemStack stack) {
      List<String> list = new ArrayList<>();
      if (stack != null && !stack.isEmpty()) {
         try {
            TooltipContext ctx = this.mc.level != null ? TooltipContext.of(this.mc.level) : TooltipContext.EMPTY;
            List<Component> tooltip = stack.getTooltipLines(ctx, this.mc.player, TooltipFlag.ADVANCED);
            if (tooltip != null) {
               for (Component text : tooltip) {
                  if (text != null) {
                     list.add(text.getString());
                  }
               }
            }
         } catch (Exception var7) {
            
         }

         if (list.isEmpty()) {
            list.add(this.safeName(stack));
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

   private int parseRealCount(ItemStack stack, List<String> lines) {
      if (stack != null && !stack.isEmpty()) {
         for (String line : lines) {
            int c = this.countFromText(this.stripFormatting(line));
            if (c > 0) {
               return c;
            }
         }

         int c = this.countFromText(this.safeName(stack));
         return c > 0 ? c : Math.max(1, stack.getCount());
      } else {
         return 1;
      }
   }

   private int countFromText(String text) {
      Matcher mx = COUNT_X.matcher(text);
      if (mx.find()) {
         int c = this.safeInt(mx.group(1));
         if (c > 0) {
            return c;
         }
      }

      Matcher mp = COUNT_PCS.matcher(text);
      if (mp.find()) {
         int c = this.safeInt(mp.group(1));
         if (c > 0) {
            return c;
         }
      }

      Matcher ml = COUNT_LABEL.matcher(text);
      if (ml.find()) {
         int c = this.safeInt(ml.group(1));
         if (c > 0) {
            return c;
         }
      }

      return -1;
   }

   private String safeName(ItemStack stack) {
      try {
         return stack.getHoverName().getString();
      } catch (Exception var3) {
         return "";
      }
   }

   private String stripFormatting(String s) {
      if (s != null && !s.isEmpty()) {
         StringBuilder out = new StringBuilder(s.length());

         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == 167) {
               i++;
            } else {
               out.append(c);
            }
         }

         return out.toString();
      } else {
         return "";
      }
   }

   private long parseDigits(String raw) {
      if (raw == null) {
         return -1L;
      } else {
         long v = 0L;
         boolean has = false;

         for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '0' && c <= '9') {
               v = v * 10L + (c - '0');
               has = true;
            }
         }

         return has ? v : -1L;
      }
   }

   private int safeInt(String s) {
      try {
         return Integer.parseInt(s);
      } catch (Exception var3) {
         return -1;
      }
   }

   private void closeScreen() {
      if (this.mc.player != null && this.mc.gui.screen() != null) {
         this.mc.player.closeContainer();
      }
   }

   private static enum ContainerState {
      NONE,
      APPROACHING,
      OPENING,
      LOOTING,
      CLOSING;
   }

   private static final class ListedItem {
      private final String name;
      private int remainingCount;

      private ListedItem(String name, int count) {
         this.name = name;
         this.remainingCount = count;
      }
   }

   private static enum PeriodicAhState {
      NONE,
      WAITING_TO_CLOSE;
   }

   private static enum RelistState {
      NONE,
      SEND_AH,
      WAIT_AH_SCREEN,
      WAIT_AFTER_ENDER_CHEST,
      CLICK_SLOT_0,
      WAIT_BETWEEN_CLICKS,
      CLOSE_1,
      WAIT_CLOSE_1,
      CLOSE_2,
      WAIT_CLOSE_2;
   }

   private static enum SellFlowState {
      IDLE,
      WAIT_BEFORE_SEARCH,
      SEARCH_SENT,
      SEND_LISTING,
      WAIT_LISTING,
      WAIT_NEXT_ITEM;
   }

   private static enum TeleportState {
      NONE,
      WAITING_FOR_SPAWN,
      WAITING_AFTER_SPAWN;
   }

   private static final class PvpBool extends CheckboxSetting {
      PvpBool(String name, boolean value) { super(name, value); }
      boolean isEnabled() { return m_8768(); }
   }
   private static final class PvpNumber extends SliderSetting {
      PvpNumber(String name, double value, double min, double max, double step) {
         super(name, (float)value, (float)min, (float)max); m_828((float)step);
      }
      PvpNumber(String name, double value, double min, double max, double step, String suffix) { this(name, value, min, max, step); }
      PvpNumber setVisible(java.util.function.BooleanSupplier visible) { m_822(visible); return this; }
      double getValue() { return m_8768(); }
      int getInt() { return Math.round(m_8768()); }
   }
   private void selectHotbarSlot(int slot) {
      if (mc.player == null || mc.player.connection == null) return;
      mc.player.getInventory().setSelectedSlot(slot);
      mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
   }
   private boolean swapInventorySlot(int slot, int hotbar) {
      if (mc.player == null || mc.gameMode == null || mc.gui.screen() != null || mc.player.containerMenu != mc.player.inventoryMenu || !mc.player.inventoryMenu.getCarried().isEmpty()) return false;
      mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, mc.player);
      return true;
   }
   private static int enchantmentLevel(ItemStack stack, ResourceKey<Enchantment> key) {
      ItemEnchantments data = stack.is(Items.ENCHANTED_BOOK) ? stack.get(DataComponents.STORED_ENCHANTMENTS) : stack.get(DataComponents.ENCHANTMENTS);
      if (data != null) for (Entry<Holder<Enchantment>> entry : data.entrySet()) if (entry.getKey().is(key)) return entry.getIntValue();
      return 0;
   }
}
