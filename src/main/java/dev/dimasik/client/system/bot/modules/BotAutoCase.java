package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.util.BotCaseItems;
import dev.dimasik.client.system.bot.util.BotText;
import dev.dimasik.client.system.bot.setting.BooleanSetting;
import dev.dimasik.client.system.bot.setting.FloatSetting;
import dev.dimasik.client.system.bot.setting.StringSetting;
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
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.LoggerFactory;

public class BotAutoCase extends BotModule {
   private static final String WARP_COMMAND = "warp cases";
   private static final BlockPos TARGET_POS = new BlockPos(-191, 65, -176);
   private static final BlockPos ANCHOR_POS = new BlockPos(-191, 64, -176);
   public final FloatSetting startDelay = new FloatSetting("Задержка старта", 3.0F, 0.5F, 10.0F, 0.5F);
   public final FloatSetting tpDelay = new FloatSetting("Задержка ТП", 1.5F, 0.5F, 5.0F, 0.5F);
   public final FloatSetting caseOpenDelay = new FloatSetting("Ожидание кейса", 7.0F, 1.0F, 15.0F, 0.5F);
   public final FloatSetting priceMultiplier = new FloatSetting("Множитель цены", 0.96F, 0.5F, 1.0F, 0.01F);
   public final FloatSetting maxAuctionItems = new FloatSetting("Предметов на аукционе", 5.0F, 1.0F, 45.0F, 1.0F);
   public final StringSetting diamondSharp34Price = new StringSetting("Цена алм. 3-4", "100000");
   public final StringSetting netheriteSharp34Price = new StringSetting("Цена нез. 3-4", "250000");
   public final BooleanSetting autoDisable = new BooleanSetting("Авто-выключение", false);
   private final BotTimer timer = new BotTimer();
   private BotAutoCase.State state = BotAutoCase.State.IDLE;
   private float headNoiseTick = 0.0F;
   private int activeListingsCount = 0;
   private int relistClicksDone = 0;
   private float currentForward = 0.0F;
   private float currentStrafe = 0.0F;
   private boolean currentJump = false;
   private int moveChangeTicks = 0;
   private BotAutoCase.State lastLoggedState;

   public String getStateName() {
      return this.state.name();
   }

   public void resumeFrom(String name) {
      if (name != null) {
         String mapped = switch (name) {
            case "DROP_JUNK_TURN", "DROP_JUNK_THROW" -> "CHECK_EXP";
            case "SEND_AH_SELL" -> "WAIT_AFTER_SELL";
            default -> name;
         };

         try {
            this.state = BotAutoCase.State.valueOf(mapped);
            this.timer.reset();
         } catch (IllegalArgumentException var5) {
         }
      }
   }

   public BotAutoCase() {
      super("AutoCase", "Авто-открытие кейсов на HolyWorld");
      this.addSettings(
         this.startDelay,
         this.tpDelay,
         this.caseOpenDelay,
         this.priceMultiplier,
         this.maxAuctionItems,
         this.diamondSharp34Price,
         this.netheriteSharp34Price,
         this.autoDisable
      );
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.state = BotAutoCase.State.WAIT_START;
      this.headNoiseTick = 0.0F;
      this.activeListingsCount = 0;
      this.relistClicksDone = 0;
      this.currentForward = 0.0F;
      this.currentStrafe = 0.0F;
      this.currentJump = false;
      this.moveChangeTicks = 0;
      this.timer.reset();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.state = BotAutoCase.State.IDLE;
      this.activeListingsCount = 0;
      this.relistClicksDone = 0;
      this.currentForward = 0.0F;
      this.currentStrafe = 0.0F;
      this.currentJump = false;
      if (this.bot != null && this.bot.getPlayer() != null) {
         this.bot.getPlayer().setSprinting(false);
         this.bot.getPlayer().input.keyPresses = Input.EMPTY;
         this.bot.getPlayer().input.movementForward = 0.0F;
         this.bot.getPlayer().input.movementSideways = 0.0F;
      }
   }

   @BotEventTarget
   public void onChat(BotChatEvent event) {
      if (this.isEnabled() && this.bot != null) {
         if (event.InventorySetting() != null) {
            String message = event.InventorySetting().getString();
            this.handleChatMessage(message);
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

            String message = packet.content().getString();
            this.handleChatMessage(message);
         }
      }
   }

   private void handleChatMessage(String message) {
      String clean = BotText.stripFormatting(message).toLowerCase(Locale.ROOT);
      if (clean.contains("купил у вас") || clean.contains("купила у вас")) {
         this.activeListingsCount = Math.max(0, this.activeListingsCount - 1);
      }

      if (clean.contains("не можете больше выставлять товары") || clean.contains("не можете выставлять больше") || clean.contains("лимит товаров")) {
         this.activeListingsCount = this.maxAuctionItems.get().intValue();
         if (this.bot != null && this.bot.getPlayer() != null) {
            this.closeScreen(this.bot.getPlayer());
         }

         if (this.bot != null && this.bot.getPlayHandler() != null) {
            this.bot.getPlayHandler().sendCommand("warp zako");
         }

         this.state = BotAutoCase.State.ZAKO_WAIT_TP;
         this.timer.reset();
      }
   }

   @BotEventTarget
   public void onTick(BotTickEvent event) {
      if (this.isEnabled() && this.bot != null) {
         BotWorld world = event.getWorld();
         BotPlayer player = event.getPlayer();
         BotPlayHandler playHandler = this.bot.getPlayHandler();
         if (world != null && player != null && playHandler != null && this.state != BotAutoCase.State.IDLE) {
            BotInteractionManager interactionManager = playHandler.gameMode;
            if (this.state != this.lastLoggedState) {
               LoggerFactory.getLogger("BotAutoCase")
                  .info(
                     "[BotAutoCase] {} этап: {} -> {} (pos={} {} {}, мир={})",
                     player.getGameProfile().name(),
                     this.lastLoggedState,
                     this.state,
                     String.format("%.1f", player.getX()),
                     String.format("%.1f", player.getY()),
                     String.format("%.1f", player.getZ()),
                     world.dimension().identifier()
                  );
               this.lastLoggedState = this.state;
            }

            switch (this.state) {
               case WAIT_START:
                  this.eatFoodIfNeeded(player, interactionManager);
                  if (this.timer.finished((long)(this.startDelay.get() * 1000.0F))) {
                     playHandler.sendCommand("warp cases");
                     this.state = BotAutoCase.State.WAIT_WARP;
                     this.timer.reset();
                  }
                  break;
               case WAIT_WARP:
                  this.eatFoodIfNeeded(player, interactionManager);
                  if (this.timer.finished((long)(this.tpDelay.get() * 1000.0F))) {
                     this.state = BotAutoCase.State.CHECK_EXP;
                     this.timer.reset();
                  }
                  break;
               case CHECK_EXP:
                  if (player.experienceLevel < 35) {
                     this.state = BotAutoCase.State.BUY_EXP_SEARCH;
                     this.timer.reset();
                  } else {
                     this.state = BotAutoCase.State.NAVIGATING;
                     this.timer.reset();
                  }
                  break;
               case BUY_EXP_SEARCH:
                  this.updateHeadShake(player);
                  if (this.timer.finished(2000L)) {
                     playHandler.sendCommand("ah search 50");
                     this.state = BotAutoCase.State.BUY_EXP_WAIT_AH;
                     this.timer.reset();
                  }
                  break;
               case BUY_EXP_WAIT_AH:
                  this.updateHeadShake(player);
                  if (playHandler.hasOpenScreen() && player.containerMenu != null) {
                     AbstractContainerMenu handler = player.containerMenu;
                     if (this.timer.finished(400L) && BotCaseItems.hasAuctionItems(handler)) {
                        int cheapestSlot = BotCaseItems.findCheapestExpBottleSlot(handler);
                        if (cheapestSlot != -1) {
                           interactionManager.handleContainerInput(handler.containerId, cheapestSlot, 1, ContainerInput.PICKUP, player);
                           this.state = BotAutoCase.State.BUY_EXP_WAIT_DIALOG;
                           this.timer.reset();
                        } else if (this.timer.finished(5000L)) {
                           this.closeScreen(player);
                           this.state = BotAutoCase.State.CHECK_EXP;
                           this.timer.reset();
                        }
                     }
                  } else if (this.timer.finished(5000L)) {
                     this.closeScreen(player);
                     this.state = BotAutoCase.State.CHECK_EXP;
                     this.timer.reset();
                  }
                  break;
               case BUY_EXP_WAIT_DIALOG:
                  this.updateHeadShake(player);
                  if (playHandler.hasOpenScreen() && player.containerMenu != null) {
                     if (this.timer.finished(1000L)) {
                        AbstractContainerMenu handler = player.containerMenu;
                        int bottleSlot = BotCaseItems.findExpBottleSlotInDialog(handler);
                        interactionManager.handleContainerInput(handler.containerId, bottleSlot, 0, ContainerInput.PICKUP, player);
                        this.state = BotAutoCase.State.BUY_EXP_CLOSE_DIALOG;
                        this.timer.reset();
                     }
                  } else if (this.timer.finished(4000L)) {
                     this.closeScreen(player);
                     this.state = BotAutoCase.State.BUY_EXP_USE_BOTTLE;
                     this.timer.reset();
                  }
                  break;
               case BUY_EXP_CLOSE_DIALOG:
                  this.updateHeadShake(player);
                  if (this.timer.finished(500L)) {
                     this.closeScreen(player);
                     this.state = BotAutoCase.State.BUY_EXP_USE_BOTTLE;
                     this.timer.reset();
                  }
                  break;
               case BUY_EXP_USE_BOTTLE:
                  this.updateHeadShake(player);
                  if (!this.timer.finished(500L)) {
                     return;
                  }

                  if (this.takeExpBottleIntoHand(player)) {
                     interactionManager.useItem(player, InteractionHand.MAIN_HAND);
                     player.swing(InteractionHand.MAIN_HAND);
                  }

                  this.state = BotAutoCase.State.BUY_EXP_WAIT_AFTER_USE;
                  this.timer.reset();
                  break;
               case BUY_EXP_WAIT_AFTER_USE:
                  this.updateHeadShake(player);
                  if (this.timer.finished(3000L)) {
                     this.state = BotAutoCase.State.CHECK_EXP;
                     this.timer.reset();
                  }
                  break;
               case NAVIGATING:
                  double targetX = TARGET_POS.getX() + 0.5;
                  double targetZ = TARGET_POS.getZ() + 0.5;
                  double dx = targetX - player.getX();
                  double dz = targetZ - player.getZ();
                  double dist2d = Math.hypot(dx, dz);
                  float targetYaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
                  float currentYaw = player.getYRot();
                  if (player.tickCount % 20 == 0) {
                     LoggerFactory.getLogger("BotAutoCase")
                        .info(
                           "[BotAutoCase] {} иду к кейсам: pos={} {} {} цель={} yaw={} нужно={} dist={}",
                           player.getGameProfile().name(),
                           String.format("%.1f", player.getX()),
                           String.format("%.1f", player.getY()),
                           String.format("%.1f", player.getZ()),
                           TARGET_POS.toShortString(),
                           String.format("%.0f", Mth.wrapDegrees(currentYaw)),
                           String.format("%.0f", Mth.wrapDegrees(targetYaw)),
                           String.format("%.1f", dist2d)
                        );
                  }

                  float yawDiff = Mth.wrapDegrees(targetYaw - currentYaw);
                  float gcd = 0.15F;
                  float clampedYawDiff = Mth.clamp(yawDiff, -25.0F, 25.0F);
                  clampedYawDiff = Math.round(clampedYawDiff / gcd) * gcd;
                  player.setYRot(currentYaw + clampedYawDiff);
                  float currentPitch = player.getXRot();
                  float pitchDiff = Mth.wrapDegrees(10.0F - currentPitch);
                  float clampedPitchDiff = Mth.clamp(pitchDiff, -8.0F, 8.0F);
                  clampedPitchDiff = Math.round(clampedPitchDiff / gcd) * gcd;
                  player.setXRot(currentPitch + clampedPitchDiff);
                  boolean canSprint = player.canSprint() && !player.horizontalCollision && dist2d > 1.2;
                  boolean jump = player.onGround() && (player.horizontalCollision || this.isBlockInFront(world, player));
                  player.input.keyPresses = new Input(true, false, false, false, jump, false, canSprint);
                  player.input.movementForward = 1.0F;
                  player.input.movementSideways = 0.0F;
                  player.setSprinting(canSprint);
                  double reach = player.getEyePosition().distanceTo(Vec3.atCenterOf(ANCHOR_POS));
                  if (!(dist2d <= 0.65)
                     && (!(reach <= 3.5) || !player.onGround())
                     && (!(dist2d <= 1.2) || !(Math.abs(player.getY() - TARGET_POS.getY()) <= 1.5) || !this.timer.finished(3000L))) {
                     if (this.timer.finished(10000L)) {
                        player.input.keyPresses = Input.EMPTY;
                        player.input.movementForward = 0.0F;
                        player.input.movementSideways = 0.0F;
                        player.setSprinting(false);
                        playHandler.sendCommand("warp cases");
                        this.state = BotAutoCase.State.WAIT_WARP;
                        this.timer.reset();
                     }
                  } else {
                     player.input.keyPresses = Input.EMPTY;
                     player.input.movementForward = 0.0F;
                     player.input.movementSideways = 0.0F;
                     player.setSprinting(false);
                     this.state = BotAutoCase.State.WAIT_AT_ANCHOR;
                     this.timer.reset();
                  }
                  break;
               case WAIT_AT_ANCHOR:
                  this.eatFoodIfNeeded(player, interactionManager);
                  this.aimAtBlock(player, ANCHOR_POS);
                  if (this.timer.finished(1000L)) {
                     this.state = BotAutoCase.State.INTERACT_ANCHOR;
                     this.timer.reset();
                  }
                  break;
               case INTERACT_ANCHOR:
                  if (player.experienceLevel < 35) {
                     this.state = BotAutoCase.State.CHECK_EXP;
                     this.timer.reset();
                     return;
                  }

                  if (!this.timer.finished(200L)) {
                     return;
                  }

                  this.aimAtBlock(player, ANCHOR_POS);
                  this.interactWithBlock(world, player, interactionManager, ANCHOR_POS);
                  this.state = BotAutoCase.State.WAIT_CASE_GUI;
                  this.timer.reset();
                  break;
               case WAIT_CASE_GUI:
                  if (playHandler.hasOpenScreen() && player.containerMenu != null) {
                     AbstractContainerMenu handler = player.containerMenu;
                     int chestSlot = 22;
                     int limit = Math.min(54, handler.slots.size());

                     for (int i = 0; i < limit; i++) {
                        ItemStack stack = handler.getSlot(i).getItem();
                        if (stack != null && !stack.isEmpty() && (stack.is(Items.CHEST) || stack.is(Items.TRAPPED_CHEST) || stack.is(Items.ENDER_CHEST))) {
                           chestSlot = i;
                           break;
                        }
                     }

                     interactionManager.handleContainerInput(handler.containerId, chestSlot, 1, ContainerInput.PICKUP, player);
                     this.state = BotAutoCase.State.WAIT_CASE_OPENING;
                     this.timer.reset();
                  } else if (this.timer.finished(3500L)) {
                     this.state = BotAutoCase.State.WAIT_CASE_OPENING;
                     this.timer.reset();
                  }
                  break;
               case WAIT_CASE_OPENING:
                  if (this.timer.finished((long)(this.caseOpenDelay.get() * 1000.0F))) {
                     this.closeScreen(player);
                     this.state = BotAutoCase.State.TAKE_SWORD;
                     this.timer.reset();
                  }
                  break;
               case TAKE_SWORD:
                  this.updateHeadShake(player);
                  if (!this.timer.finished(2000L)) {
                     return;
                  }

                  if (this.activeListingsCount >= this.maxAuctionItems.get().intValue()) {
                     playHandler.sendCommand("warp zako");
                     this.state = BotAutoCase.State.ZAKO_WAIT_TP;
                     this.timer.reset();
                     return;
                  }

                  if (this.takeSwordIntoHand(player)) {
                     ItemStack hand = player.getMainHandItem();
                     int sharpness = BotCaseItems.getSharpnessLevel(hand);
                     boolean isDiamond = BotCaseItems.isDiamondSword(hand);
                     boolean isNetherite = BotCaseItems.isNetheriteSword(hand);
                     if (sharpness != 3 && sharpness != 4) {
                        playHandler.sendCommand("ah search");
                        this.state = BotAutoCase.State.SEARCH_AH;
                        this.timer.reset();
                     } else {
                        long sellPrice = isNetherite
                           ? BotCaseItems.parsePrice(this.netheriteSharp34Price.get(), 250000L)
                           : BotCaseItems.parsePrice(this.diamondSharp34Price.get(), 100000L);
                        playHandler.sendCommand("ah sell " + sellPrice);
                        this.activeListingsCount++;
                        this.state = BotAutoCase.State.WAIT_AFTER_SELL;
                        this.timer.reset();
                     }
                  } else {
                     if (this.activeListingsCount > 0) {
                        playHandler.sendCommand("warp zako");
                        this.state = BotAutoCase.State.ZAKO_WAIT_TP;
                     } else {
                        playHandler.sendCommand("warp cases");
                        this.state = BotAutoCase.State.WAIT_WARP;
                     }

                     this.timer.reset();
                  }
                  break;
               case SEARCH_AH:
                  this.updateHeadShake(player);
                  if (playHandler.hasOpenScreen() && player.containerMenu != null) {
                     AbstractContainerMenu handler = player.containerMenu;
                     if (this.timer.finished(1000L) && BotCaseItems.hasAuctionItems(handler)) {
                        ItemStack hand = player.getMainHandItem();
                        int targetSharp = BotCaseItems.getSharpnessLevel(hand);
                        long lowest = BotCaseItems.findLowestUnitPrice(handler, hand, targetSharp);
                        if (lowest > 0L) {
                           long calculated = Math.max(1000L, (long)Math.floor((double)lowest * this.priceMultiplier.get().floatValue()));
                           this.closeScreen(player);
                           playHandler.sendCommand("ah sell " + calculated);
                           this.activeListingsCount++;
                           this.state = BotAutoCase.State.WAIT_AFTER_SELL;
                           this.timer.reset();
                        } else if (this.timer.finished(4000L)) {
                           this.closeScreen(player);
                           this.state = BotAutoCase.State.TAKE_SWORD;
                           this.timer.reset();
                        }
                     }
                  } else if (this.timer.finished(5000L)) {
                     this.closeScreen(player);
                     this.state = BotAutoCase.State.TAKE_SWORD;
                     this.timer.reset();
                  }
                  break;
               case WAIT_AFTER_SELL:
                  this.updateHeadShake(player);
                  if (this.timer.finished(2000L)) {
                     if (this.activeListingsCount >= this.maxAuctionItems.get().intValue()) {
                        playHandler.sendCommand("warp zako");
                        this.state = BotAutoCase.State.ZAKO_WAIT_TP;
                        this.timer.reset();
                     } else if (this.hasSwordsInInventory(player)) {
                        this.state = BotAutoCase.State.TAKE_SWORD;
                        this.timer.reset();
                     } else {
                        playHandler.sendCommand("warp cases");
                        this.state = BotAutoCase.State.WAIT_WARP;
                        this.timer.reset();
                     }
                  }
                  break;
               case ZAKO_WAIT_TP:
                  this.updateHeadShake(player);
                  this.eatFoodIfNeeded(player, interactionManager);
                  if (this.timer.finished((long)(this.tpDelay.get() * 1000.0F))) {
                     this.state = BotAutoCase.State.ZAKO_RUNNING;
                     this.moveChangeTicks = 0;
                     this.timer.reset();
                  }
                  break;
               case ZAKO_RUNNING:
                  this.updateHeadShake(player);
                  if (--this.moveChangeTicks <= 0) {
                     this.moveChangeTicks = 20 + ThreadLocalRandom.current().nextInt(30);
                     float[] forwards = new float[]{0.8F, 0.8F, -0.8F, 0.0F};
                     float[] strafes = new float[]{0.0F, 0.8F, -0.8F, 0.0F};
                     this.currentForward = forwards[ThreadLocalRandom.current().nextInt(forwards.length)];
                     this.currentStrafe = strafes[ThreadLocalRandom.current().nextInt(strafes.length)];
                     if (this.currentForward == 0.0F && this.currentStrafe == 0.0F) {
                        this.currentForward = 0.8F;
                     }
                  }

                  player.setSprinting(false);
                  player.input.keyPresses = new Input(
                     this.currentForward > 0.0F, this.currentForward < 0.0F, this.currentStrafe < 0.0F, this.currentStrafe > 0.0F, false, false, false
                  );
                  player.input.movementForward = this.currentForward;
                  player.input.movementSideways = this.currentStrafe;
                  if (this.activeListingsCount < this.maxAuctionItems.get().intValue()) {
                     player.input.keyPresses = Input.EMPTY;
                     player.input.movementForward = 0.0F;
                     player.input.movementSideways = 0.0F;
                     player.setSprinting(false);
                     playHandler.sendCommand("warp cases");
                     this.state = BotAutoCase.State.WAIT_WARP;
                     this.timer.reset();
                     return;
                  }

                  if (this.timer.finished(60000L)) {
                     player.input.keyPresses = Input.EMPTY;
                     player.input.movementForward = 0.0F;
                     player.input.movementSideways = 0.0F;
                     player.setSprinting(false);
                     playHandler.sendCommand("ah");
                     this.state = BotAutoCase.State.RELIST_WAIT_AH;
                     this.timer.reset();
                  }
                  break;
               case RELIST_WAIT_AH:
                  this.updateHeadShake(player);
                  if (playHandler.hasOpenScreen() && player.containerMenu != null) {
                     if (this.timer.finished(2000L)) {
                        AbstractContainerMenu handler = player.containerMenu;
                        int enderSlot = BotCaseItems.findEnderChestSlot(handler);
                        if (enderSlot < handler.slots.size()) {
                           interactionManager.handleContainerInput(handler.containerId, enderSlot, 0, ContainerInput.PICKUP, player);
                        }

                        this.state = BotAutoCase.State.RELIST_WAIT_LISTINGS;
                        this.timer.reset();
                     }
                  } else if (this.timer.finished(6000L)) {
                     this.closeScreen(player);
                     this.state = BotAutoCase.State.ZAKO_WAIT_TP;
                     this.timer.reset();
                  }
                  break;
               case RELIST_WAIT_LISTINGS:
                  this.updateHeadShake(player);
                  if (this.timer.finished(1000L)) {
                     this.relistClicksDone = 0;
                     this.state = BotAutoCase.State.RELIST_CLICK_SLOT_0;
                     this.timer.reset();
                  }
                  break;
               case RELIST_CLICK_SLOT_0:
                  this.updateHeadShake(player);
                  int maxClicks = this.maxAuctionItems.get().intValue();
                  if (this.relistClicksDone >= maxClicks) {
                     this.state = BotAutoCase.State.RELIST_CLOSE_1;
                     this.timer.reset();
                     return;
                  }

                  if (playHandler.hasOpenScreen() && player.containerMenu != null) {
                     AbstractContainerMenu handler = player.containerMenu;
                     if (!handler.slots.isEmpty()) {
                        interactionManager.handleContainerInput(handler.containerId, 0, 0, ContainerInput.PICKUP, player);
                        this.relistClicksDone++;
                        this.state = BotAutoCase.State.RELIST_WAIT_CLICK;
                        this.timer.reset();
                     } else {
                        this.state = BotAutoCase.State.RELIST_CLOSE_1;
                        this.timer.reset();
                     }
                  } else {
                     this.state = BotAutoCase.State.RELIST_CLOSE_1;
                     this.timer.reset();
                  }
                  break;
               case RELIST_WAIT_CLICK:
                  this.updateHeadShake(player);
                  if (this.timer.finished(1000L)) {
                     int relistLimit = this.maxAuctionItems.get().intValue();
                     if (this.relistClicksDone < relistLimit) {
                        this.state = BotAutoCase.State.RELIST_CLICK_SLOT_0;
                     } else {
                        this.state = BotAutoCase.State.RELIST_CLOSE_1;
                     }

                     this.timer.reset();
                  }
                  break;
               case RELIST_CLOSE_1:
                  this.updateHeadShake(player);
                  this.closeScreen(player);
                  this.state = BotAutoCase.State.RELIST_WAIT_CLOSE_1;
                  this.timer.reset();
                  break;
               case RELIST_WAIT_CLOSE_1:
                  this.updateHeadShake(player);
                  if (this.timer.finished(500L)) {
                     this.state = BotAutoCase.State.RELIST_CLOSE_2;
                     this.timer.reset();
                  }
                  break;
               case RELIST_CLOSE_2:
                  this.updateHeadShake(player);
                  this.closeScreen(player);
                  this.state = BotAutoCase.State.RELIST_WAIT_CLOSE_2;
                  this.timer.reset();
                  break;
               case RELIST_WAIT_CLOSE_2:
                  this.updateHeadShake(player);
                  if (this.timer.finished(500L)) {
                     this.activeListingsCount = 0;
                     this.state = BotAutoCase.State.TAKE_SWORD;
                     this.timer.reset();
                  }
            }
         }
      }
   }

   private void aimAtBlock(BotPlayer player, BlockPos target) {
      Vec3 eyes = player.getEyePosition();
      Vec3 targetCenter = new Vec3(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
      double dx = targetCenter.x - eyes.x;
      double dy = targetCenter.y - eyes.y;
      double dz = targetCenter.z - eyes.z;
      double dist2d = Math.hypot(dx, dz);
      float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
      float pitch = (float)(-Math.toDegrees(Math.atan2(dy, dist2d)));
      player.setYRot(yaw);
      player.setXRot(pitch);
   }

   private void interactWithBlock(BotWorld world, BotPlayer player, BotInteractionManager im, BlockPos pos) {
      Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
      BlockHitResult hit = new BlockHitResult(center, Direction.UP, pos, false);
      im.useItemOn(player, InteractionHand.MAIN_HAND, hit);
   }

   private void closeScreen(BotPlayer player) {
      player.closeContainer();
   }

   private void updateHeadShake(BotPlayer player) {
      this.headNoiseTick += 0.02F;
      float yawOffset = (float)(Math.sin(this.headNoiseTick * 0.5) * 12.0);
      float pitchTarget = (float)(Math.sin(this.headNoiseTick * 0.7) * 6.0 + 5.0);
      float currentYaw = player.getYRot();
      float currentPitch = player.getXRot();
      float targetYaw = currentYaw + yawOffset * 0.03F;
      float targetPitch = currentPitch + (pitchTarget - currentPitch) * 0.02F;
      targetPitch = Mth.clamp(targetPitch, -15.0F, 30.0F);
      float gcd = 0.15F;
      float deltaYaw = targetYaw - currentYaw;
      deltaYaw = Math.round(deltaYaw / gcd) * gcd;
      float deltaPitch = targetPitch - currentPitch;
      deltaPitch = Math.round(deltaPitch / gcd) * gcd;
      player.setYRot(currentYaw + deltaYaw);
      player.setXRot(currentPitch + deltaPitch);
   }

   private boolean takeSwordIntoHand(BotPlayer player) {
      ItemStack mainHand = player.getMainHandItem();
      if (!BotCaseItems.isDiamondSword(mainHand) && !BotCaseItems.isNetheriteSword(mainHand)) {
         for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (BotCaseItems.isDiamondSword(stack) || BotCaseItems.isNetheriteSword(stack)) {
               player.getInventory().setSelectedSlot(i);
               return true;
            }
         }

         for (int ix = 9; ix < 36; ix++) {
            ItemStack stack = player.getInventory().getItem(ix);
            if ((BotCaseItems.isDiamondSword(stack) || BotCaseItems.isNetheriteSword(stack)) && this.bot != null && this.bot.getPlayHandler() != null) {
               int selected = player.getInventory().getSelectedSlot();
               this.bot.getPlayHandler().gameMode.handleContainerInput(player.containerMenu.containerId, ix, selected, ContainerInput.SWAP, player);
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private boolean takeExpBottleIntoHand(BotPlayer player) {
      ItemStack mainHand = player.getMainHandItem();
      if (mainHand != null && !mainHand.isEmpty() && BotCaseItems.isExpBottle(mainHand)) {
         return true;
      } else {
         for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && !stack.isEmpty() && BotCaseItems.isExpBottle(stack)) {
               player.getInventory().setSelectedSlot(i);
               return true;
            }
         }

         for (int ix = 9; ix < 36; ix++) {
            ItemStack stack = player.getInventory().getItem(ix);
            if (stack != null && !stack.isEmpty() && BotCaseItems.isExpBottle(stack) && this.bot != null && this.bot.getPlayHandler() != null) {
               int selected = player.getInventory().getSelectedSlot();
               this.bot.getPlayHandler().gameMode.handleContainerInput(player.containerMenu.containerId, ix, selected, ContainerInput.SWAP, player);
               return true;
            }
         }

         return false;
      }
   }

   private boolean hasSwordsInInventory(BotPlayer player) {
      for (int i = 0; i < 36; i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (stack != null && !stack.isEmpty() && (BotCaseItems.isDiamondSword(stack) || BotCaseItems.isNetheriteSword(stack))) {
            return true;
         }
      }

      return false;
   }

   private boolean isBlockInFront(BotWorld world, BotPlayer player) {
      Vec3 look = player.getViewVector(1.0F);
      BlockPos checkPos = player.blockPosition().offset((int)Math.round(look.x), 0, (int)Math.round(look.z));
      BlockState state = world.getBlockState(checkPos);
      BlockState aboveState = world.getBlockState(checkPos.above());
      if (state.isAir()) {
         return false;
      } else {
         VoxelShape shape = state.getCollisionShape(world, checkPos);
         if (shape.isEmpty()) {
            return false;
         } else {
            double top = checkPos.getY() + shape.max(Axis.Y);
            return top - player.getY() <= player.maxUpStep() + 0.001
               ? false
               : aboveState.isAir() || aboveState.getCollisionShape(world, checkPos.above()).isEmpty();
         }
      }
   }

   private boolean eatFoodIfNeeded(BotPlayer player, BotInteractionManager im) {
      if (player.getFoodData().getFoodLevel() >= 16) {
         return false;
      } else {
         for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack != null && !stack.isEmpty() && stack.has(DataComponents.FOOD)) {
               player.getInventory().setSelectedSlot(i);
               im.syncSelectedSlot();
               im.useItem(player, InteractionHand.MAIN_HAND);
               return true;
            }
         }

         for (int ix = 9; ix < 36; ix++) {
            ItemStack stack = player.getInventory().getItem(ix);
            if (stack != null
               && !stack.isEmpty()
               && stack.has(DataComponents.FOOD)
               && this.bot != null
               && this.bot.getPlayHandler() != null
               && player.containerMenu != null) {
               int selected = player.getInventory().getSelectedSlot();
               this.bot.getPlayHandler().gameMode.handleContainerInput(player.containerMenu.containerId, ix, selected, ContainerInput.SWAP, player);
               return true;
            }
         }

         return false;
      }
   }

   public static enum State {
      IDLE,
      WAIT_START,
      WAIT_WARP,
      CHECK_EXP,
      BUY_EXP_SEARCH,
      BUY_EXP_WAIT_AH,
      BUY_EXP_WAIT_DIALOG,
      BUY_EXP_CLOSE_DIALOG,
      BUY_EXP_USE_BOTTLE,
      BUY_EXP_WAIT_AFTER_USE,
      NAVIGATING,
      WAIT_AT_ANCHOR,
      INTERACT_ANCHOR,
      WAIT_CASE_GUI,
      WAIT_CASE_OPENING,
      TAKE_SWORD,
      SEARCH_AH,
      WAIT_AFTER_SELL,
      ZAKO_WAIT_TP,
      ZAKO_RUNNING,
      RELIST_WAIT_AH,
      RELIST_WAIT_LISTINGS,
      RELIST_CLICK_SLOT_0,
      RELIST_WAIT_CLICK,
      RELIST_CLOSE_1,
      RELIST_WAIT_CLOSE_1,
      RELIST_CLOSE_2,
      RELIST_WAIT_CLOSE_2;
   }
}
