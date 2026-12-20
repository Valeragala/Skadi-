package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.module.misc.PvPSellGuard;
import dev.dimasik.client.system.bot.setting.BooleanSetting;
import dev.dimasik.client.system.bot.setting.FloatSetting;
import dev.dimasik.client.system.bot.event.BotChatEvent;
import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotPacketEvent;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotInteractionManager;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.util.BotTimer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class BotPvPSell extends BotModule {
   public final FloatSetting maxAuctionItems = new FloatSetting("Предметов на аукционе", 5.0F, 1.0F, 45.0F, 1.0F);
   public final FloatSetting priceMultiplier = new FloatSetting("Выставлять по цене", 0.96F, 0.5F, 1.0F, 0.01F);
   public final FloatSetting sellDelay = new FloatSetting("Задержка продажи", 0.4F, 0.1F, 3.0F, 0.1F);
   public final BooleanSetting relist = new BooleanSetting("Перевыставление", true);
   public final FloatSetting relistInterval = new FloatSetting("Кд перевыставления", 90.0F, 30.0F, 300.0F, 10.0F);
   public final BooleanSetting lootContainers = new BooleanSetting("Забирать из сундуков", true);
   public final BooleanSetting rotateHead = new BooleanSetting("Крутить головой", false);
   public final FloatSetting rotateSpeed = new FloatSetting("Скорость вращения", 10.0F, 1.0F, 45.0F, 1.0F);
   private static final Pattern HW_UNIT_PRICE_PATTERN = Pattern.compile("(?i)Цена за 1 ед\\.?:\\s*([\\d\\s\\u00A0]+)");
   private static final Pattern HW_TOTAL_PRICE_PATTERN = Pattern.compile("(?i)(?:^|\\n|\\r|[^а-яa-z])Цена:\\s*([\\d\\s\\u00A0]+)");
   private static final Pattern FUNTIME_PRICE_PATTERN = Pattern.compile("\\$([0-9][0-9\\s,._]*)");
   private static final Pattern PURCHASE_PATTERN = Pattern.compile("(?i)купил у вас\\s+(.+?)(?:\\s+x(\\d+))?\\s+за\\s+([^\\n\\r]+)");
   private BotPvPSell.SellState sellState = BotPvPSell.SellState.IDLE;
   private BotPvPSell.RelistState relistState = BotPvPSell.RelistState.NONE;
   private BotPvPSell.ContainerState containerState = BotPvPSell.ContainerState.NONE;
   private final BotTimer timer = new BotTimer();
   private long lastRelistTime = 0L;
   private int relistClicksDone = 0;
   private long parsedUnitPrice = 1L;
   private int activeSlot = -1;
   private BlockPos targetContainerPos = null;
   private final Set<BlockPos> emptyContainers = new HashSet<>();
   private final PvPSellGuard guard = new PvPSellGuard();
   private String sellingKey = "";
   private float headNoiseTick = 0.0F;
   private int activeListingsCount = 0;

   public BotPvPSell() {
      super("PvPSell", "Авто-продажа предметов на аукционе");
      this.addSettings(
         this.maxAuctionItems, this.priceMultiplier, this.sellDelay, this.relist, this.relistInterval, this.lootContainers, this.rotateHead, this.rotateSpeed
      );
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.sellState = BotPvPSell.SellState.IDLE;
      this.relistState = BotPvPSell.RelistState.NONE;
      this.containerState = BotPvPSell.ContainerState.NONE;
      this.emptyContainers.clear();
      this.guard.reset();
      this.targetContainerPos = null;
      this.activeSlot = -1;
      this.parsedUnitPrice = 1L;
      this.lastRelistTime = System.currentTimeMillis();
      this.timer.reset();
      this.headNoiseTick = 0.0F;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.sellState = BotPvPSell.SellState.IDLE;
      this.relistState = BotPvPSell.RelistState.NONE;
      this.containerState = BotPvPSell.ContainerState.NONE;
      this.activeSlot = -1;
   }

   @BotEventTarget
   public void onChat(BotChatEvent event) {
      if (this.isEnabled() && this.bot != null) {
         if (event.InventorySetting() != null) {
            this.handleChatMessage(event.InventorySetting().getString());
         }
      }
   }

   @BotEventTarget
   public void onPacket(BotPacketEvent event) {
      if (this.isEnabled() && this.bot != null) {
         if (event.ItemScroller() instanceof ClientboundSystemChatPacket packet) {
            if (packet.overlay()) {
               return;
            }

            this.handleChatMessage(packet.content().getString());
         }
      }
   }

   private void handleChatMessage(String msg) {
      if (msg != null && !msg.isEmpty()) {
         String clean = msg.replaceAll("§.", "").trim();
         String lower = clean.toLowerCase(Locale.ROOT);
         if (lower.contains("вы успешно выставили") || lower.contains("предмет выставлен")) {
            this.activeListingsCount++;
            this.timer.reset();
            this.sellState = BotPvPSell.SellState.WAIT_NEXT_ITEM;
         }

         if (lower.contains("у вас уже выставлено максимальное количество") || lower.contains("максимум лотов")) {
            this.activeListingsCount = this.maxAuctionItems.get().intValue();
            this.sellState = BotPvPSell.SellState.IDLE;
            this.timer.reset();
         }

         Matcher m = PURCHASE_PATTERN.matcher(clean);
         if (m.find() && this.activeListingsCount > 0) {
            this.activeListingsCount--;
            this.guard.recovered();
         }
      }
   }

   @BotEventTarget
   public void onTick(BotTickEvent event) {
      if (this.isEnabled() && this.bot != null) {
         BotPlayer player = event.getPlayer();
         BotWorld world = event.getWorld();
         if (player != null && world != null) {
            if (this.rotateHead.get()) {
               this.headNoiseTick = this.headNoiseTick + this.rotateSpeed.get() * 0.1F;
               float yawNoise = Mth.sin(this.headNoiseTick * 0.05F) * 15.0F;
               float pitchNoise = Mth.cos(this.headNoiseTick * 0.03F) * 8.0F;
               player.setYRot(player.getYRot() + yawNoise * 0.1F);
               player.setXRot(Mth.clamp(player.getXRot() + pitchNoise * 0.1F, -80.0F, 80.0F));
            }

            if (this.relist.get()
               && this.relistState == BotPvPSell.RelistState.NONE
               && this.sellState == BotPvPSell.SellState.IDLE
               && this.containerState == BotPvPSell.ContainerState.NONE) {
               long now = System.currentTimeMillis();
               if (now - this.lastRelistTime >= (long)(this.relistInterval.get() * 1000.0F)) {
                  this.lastRelistTime = now;
                  this.relistState = BotPvPSell.RelistState.SEND_AH;
                  this.timer.reset();
               }
            }

            if (this.relistState != BotPvPSell.RelistState.NONE) {
               this.handleRelistFlow(player);
            } else if (this.lootContainers.get() && this.containerState != BotPvPSell.ContainerState.NONE) {
               this.handleContainerLooting(player, world);
            } else {
               if (this.lootContainers.get() && this.sellState == BotPvPSell.SellState.IDLE && this.countSellableItems(player) == 0) {
                  BlockPos nearby = this.findNearbyContainer(player, world);
                  if (nearby != null) {
                     this.targetContainerPos = nearby;
                     this.containerState = BotPvPSell.ContainerState.OPENING;
                     this.timer.reset();
                     return;
                  }
               }

               this.handleSellFlow(player);
            }
         }
      }
   }

   private void handleRelistFlow(BotPlayer player) {
      BotPlayHandler ph = this.bot.getPlayHandler();
      BotInteractionManager im = ph != null ? ph.gameMode : null;
      switch (this.relistState) {
         case SEND_AH:
            if (this.timer.finished(300L)) {
               this.bot.sendChat("/ah");
               this.relistState = BotPvPSell.RelistState.WAIT_AH_SCREEN;
               this.timer.reset();
            }
            break;
         case WAIT_AH_SCREEN:
            AbstractContainerMenu handler = player.containerMenu;
            if (handler instanceof ChestMenu) {
               this.relistClicksDone = 0;
               this.relistState = BotPvPSell.RelistState.CLICK_SLOT_0;
               this.timer.reset();
            } else if (this.timer.finished(3500L)) {
               this.relistState = BotPvPSell.RelistState.CLOSE_1;
               this.timer.reset();
            }
            break;
         case CLICK_SLOT_0:
            if (this.timer.finished(400L)) {
               AbstractContainerMenu handlerx = player.containerMenu;
               if (handlerx instanceof ChestMenu && im != null) {
                  im.handleContainerInput(handlerx.containerId, 0, 0, ContainerInput.PICKUP, player);
                  this.relistClicksDone++;
                  this.relistState = BotPvPSell.RelistState.WAIT_BETWEEN_CLICKS;
                  this.timer.reset();
               } else {
                  this.relistState = BotPvPSell.RelistState.CLOSE_1;
                  this.timer.reset();
               }
            }
            break;
         case WAIT_BETWEEN_CLICKS:
            if (this.timer.finished(350L)) {
               if (this.relistClicksDone < 6) {
                  this.relistState = BotPvPSell.RelistState.CLICK_SLOT_0;
               } else {
                  this.relistState = BotPvPSell.RelistState.CLOSE_1;
               }

               this.timer.reset();
            }
            break;
         case CLOSE_1:
            if (this.timer.finished(250L)) {
               player.closeContainer();
               this.relistState = BotPvPSell.RelistState.WAIT_CLOSE_1;
               this.timer.reset();
            }
            break;
         case WAIT_CLOSE_1:
            if (this.timer.finished(300L)) {
               this.relistState = BotPvPSell.RelistState.NONE;
               this.activeListingsCount = 0;
               this.timer.reset();
            }
            break;
         default:
            this.relistState = BotPvPSell.RelistState.NONE;
      }
   }

   private void handleContainerLooting(BotPlayer player, BotWorld world) {
      if (this.targetContainerPos == null) {
         this.containerState = BotPvPSell.ContainerState.NONE;
      } else {
         BotPlayHandler ph = this.bot.getPlayHandler();
         BotInteractionManager im = ph != null ? ph.gameMode : null;
         switch (this.containerState) {
            case OPENING:
               if (this.timer.finished(200L)) {
                  Vec3 hit = Vec3.atCenterOf(this.targetContainerPos);
                  BlockHitResult bhr = new BlockHitResult(hit, Direction.UP, this.targetContainerPos, false);
                  if (im != null) {
                     im.useItemOn(player, InteractionHand.MAIN_HAND, bhr);
                  }

                  this.containerState = BotPvPSell.ContainerState.LOOTING;
                  this.timer.reset();
               }
               break;
            case LOOTING:
               AbstractContainerMenu handler = player.containerMenu;
               if (handler instanceof ChestMenu container) {
                  if (this.timer.finished(300L)) {
                     boolean lootedAny = false;
                     int containerSlots = container.slots.size() - 36;

                     for (int i = 0; i < containerSlots; i++) {
                        ItemStack stack = container.getSlot(i).getItem();
                        if (!stack.isEmpty() && this.isSellableItem(stack)) {
                           if (im != null) {
                              im.handleContainerInput(handler.containerId, i, 0, ContainerInput.QUICK_MOVE, player);
                           }

                           lootedAny = true;
                           break;
                        }
                     }

                     if (!lootedAny) {
                        this.emptyContainers.add(this.targetContainerPos);
                        this.containerState = BotPvPSell.ContainerState.CLOSING;
                        this.timer.reset();
                     }
                  }
               } else if (this.timer.finished(2500L)) {
                  this.containerState = BotPvPSell.ContainerState.CLOSING;
                  this.timer.reset();
               }
               break;
            case CLOSING:
               if (this.timer.finished(200L)) {
                  player.closeContainer();
                  this.containerState = BotPvPSell.ContainerState.NONE;
                  this.targetContainerPos = null;
                  this.timer.reset();
               }
               break;
            default:
               this.containerState = BotPvPSell.ContainerState.NONE;
         }
      }
   }

   private void handleSellFlow(BotPlayer player) {
      if (this.activeListingsCount < this.maxAuctionItems.get().intValue()) {
         BotPlayHandler ph = this.bot.getPlayHandler();
         BotInteractionManager im = ph != null ? ph.gameMode : null;
         switch (this.sellState) {
            case IDLE:
               if (this.guard.paused(System.currentTimeMillis())) break;
               int slot = this.findNextSellableSlot(player);
               if (slot != -1) {
                  this.activeSlot = slot;
                  this.sellingKey = this.itemKey(player.getInventory().getItem(slot));
                  this.sellState = BotPvPSell.SellState.WAIT_BEFORE_SEARCH;
                  this.timer.reset();
               }
               break;
            case WAIT_BEFORE_SEARCH:
               if (this.timer.finished((long)(this.sellDelay.get() * 1000.0F))) {
                  ItemStack stack = player.getInventory().getItem(this.activeSlot);
                  if (stack.isEmpty()) {
                     this.sellState = BotPvPSell.SellState.IDLE;
                     return;
                  }

                  String searchName = this.getSearchQuery(stack);
                  if (searchName == null || searchName.isEmpty()) {
                     this.guard.failed(this.sellingKey, System.currentTimeMillis());
                     this.sellState = BotPvPSell.SellState.IDLE;
                     return;
                  }

                  this.bot.sendChat("/ah search " + searchName);
                  this.sellState = BotPvPSell.SellState.WAIT_AH_SCREEN;
                  this.timer.reset();
               }
            case SEARCH_SENT:
            default:
               break;
            case WAIT_AH_SCREEN:
               AbstractContainerMenu handler = player.containerMenu;
               if (handler instanceof ChestMenu) {
                  this.sellState = BotPvPSell.SellState.PARSE_PRICES;
                  this.timer.reset();
               } else if (this.timer.finished(3000L)) {
                  this.guard.failed(this.sellingKey, System.currentTimeMillis());
                  this.sellState = BotPvPSell.SellState.IDLE;
                  this.timer.reset();
               }
               break;
            case PARSE_PRICES:
               if (this.timer.finished(250L)) {
                  if (player.containerMenu instanceof ChestMenu container) {
                     ItemStack targetStack = player.getInventory().getItem(this.activeSlot);
                     this.parsedUnitPrice = this.extractLowestPrice(container, targetStack);
                  }

                  this.sellState = BotPvPSell.SellState.WAIT_BEFORE_CLOSE;
                  this.timer.reset();
               }
               break;
            case WAIT_BEFORE_CLOSE:
               if (this.timer.finished(200L)) {
                  player.closeContainer();
                  this.sellState = BotPvPSell.SellState.WAIT_BEFORE_SELL_COMMAND;
                  this.timer.reset();
               }
               break;
            case WAIT_BEFORE_SELL_COMMAND:
               if (this.timer.finished(300L)) {
                  if (this.activeSlot >= 0 && this.activeSlot < 9) {
                     player.getInventory().setSelectedSlot(this.activeSlot);
                     if (im != null) {
                        im.syncSelectedSlot();
                     }
                  }

                  long finalPrice = Math.max(1L, (long)((float)this.parsedUnitPrice * this.priceMultiplier.get()));
                  this.bot.sendChat("/ah sell " + finalPrice);
                  this.sellState = BotPvPSell.SellState.WAIT_NEXT_ITEM;
                  this.timer.reset();
               }
               break;
            case WAIT_NEXT_ITEM:
               if (this.timer.finished(2000L)) {
                  ItemStack left = player.getInventory().getItem(this.activeSlot);
                  if (!left.isEmpty() && this.itemKey(left).equals(this.sellingKey)) {
                     this.guard.failed(this.sellingKey, System.currentTimeMillis());
                  } else {
                     this.guard.listed(this.sellingKey);
                  }

                  this.sellState = BotPvPSell.SellState.IDLE;
                  this.timer.reset();
               }
         }
      }
   }

   private int findNextSellableSlot(BotPlayer player) {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (!stack.isEmpty() && this.isSellableItem(stack) && !this.guard.skips(this.itemKey(stack), System.currentTimeMillis())) {
            return i;
         }
      }

      return -1;
   }

   private String itemKey(ItemStack stack) {
      return BuiltInRegistries.ITEM.getKey(stack.getItem()) + "|" + stack.getHoverName().getString()
         + "|" + stack.get(DataComponents.ENCHANTMENTS) + "|" + stack.get(DataComponents.STORED_ENCHANTMENTS)
         + "|" + stack.get(DataComponents.POTION_CONTENTS) + "|" + stack.getDamageValue();
   }

   private int countSellableItems(BotPlayer player) {
      int count = 0;

      for (int i = 0; i < 36; i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (!stack.isEmpty() && this.isSellableItem(stack)) {
            count++;
         }
      }

      return count;
   }

   private boolean isSellableItem(ItemStack stack) {
      Item item = stack.getItem();
      if (item == Items.AIR) {
         return false;
      } else {
         return item == Items.COMPASS || item == Items.CLOCK ? false : item != Items.WOODEN_PICKAXE && item != Items.WOODEN_AXE && item != Items.WOODEN_SHOVEL;
      }
   }

   private String getSearchQuery(ItemStack stack) {
      Component custom = stack.getHoverName();
      return custom != null && !custom.getString().isEmpty()
         ? custom.getString().replaceAll("§.", "").trim()
         : stack.getHoverName().getString().replaceAll("§.", "").trim();
   }

   private long extractLowestPrice(ChestMenu container, ItemStack targetStack) {
      long lowest = 100000L;
      boolean foundAny = false;

      for (int i = 0; i < Math.min(45, container.slots.size()); i++) {
         Slot slot = container.getSlot(i);
         ItemStack stack = slot.getItem();
         if (!stack.isEmpty()) {
            List<Component> lore = new ArrayList<>();
            ItemLore loreComponent = stack.get(DataComponents.LORE);
            if (loreComponent != null) {
               lore.addAll(loreComponent.lines());
            }

            for (Component line : lore) {
               String str = line.getString().replaceAll("§.", "").trim();
               Matcher mUnit = HW_UNIT_PRICE_PATTERN.matcher(str);
               if (mUnit.find()) {
                  try {
                     long price = Long.parseLong(mUnit.group(1).replaceAll("[\\s\\u00A0,._]", ""));
                     if (price > 0L) {
                        lowest = foundAny ? Math.min(lowest, price) : price;
                        foundAny = true;
                     }
                  } catch (NumberFormatException var21) {
                  }
               }

               Matcher mTot = HW_TOTAL_PRICE_PATTERN.matcher(str);
               if (mTot.find()) {
                  try {
                     long price = Long.parseLong(mTot.group(1).replaceAll("[\\s\\u00A0,._]", ""));
                     if (price > 0L) {
                        long unit = price / Math.max(1, stack.getCount());
                        lowest = foundAny ? Math.min(lowest, unit) : unit;
                        foundAny = true;
                     }
                  } catch (NumberFormatException var22) {
                  }
               }

               Matcher mFt = FUNTIME_PRICE_PATTERN.matcher(str);
               if (mFt.find()) {
                  try {
                     long price = Long.parseLong(mFt.group(1).replaceAll("[\\s,._]", ""));
                     if (price > 0L) {
                        long unit = price / Math.max(1, stack.getCount());
                        lowest = foundAny ? Math.min(lowest, unit) : unit;
                        foundAny = true;
                     }
                  } catch (NumberFormatException var23) {
                  }
               }
            }
         }
      }

      return foundAny ? lowest : 50000L;
   }

   private BlockPos findNearbyContainer(BotPlayer player, BotWorld world) {
      BlockPos playerPos = player.blockPosition();
      int radius = 4;

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -2; dy <= 3; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               BlockPos pos = playerPos.offset(dx, dy, dz);
               if (!this.emptyContainers.contains(pos)) {
                  BlockState state = world.getBlockState(pos);
                  if (state.getBlock() instanceof ChestBlock || state.getBlock() instanceof ShulkerBoxBlock || state.getBlock() instanceof BarrelBlock) {
                     return pos;
                  }
               }
            }
         }
      }

      return null;
   }

   private static enum ContainerState {
      NONE,
      OPENING,
      LOOTING,
      CLOSING;
   }

   private static enum RelistState {
      NONE,
      SEND_AH,
      WAIT_AH_SCREEN,
      CLICK_SLOT_0,
      WAIT_BETWEEN_CLICKS,
      CLOSE_1,
      WAIT_CLOSE_1;
   }

   private static enum SellState {
      IDLE,
      WAIT_BEFORE_SEARCH,
      SEARCH_SENT,
      WAIT_AH_SCREEN,
      PARSE_PRICES,
      WAIT_BEFORE_CLOSE,
      WAIT_BEFORE_SELL_COMMAND,
      WAIT_NEXT_ITEM;
   }
}
