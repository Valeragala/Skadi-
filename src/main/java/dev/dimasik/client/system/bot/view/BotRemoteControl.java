package dev.dimasik.client.system.bot.view;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotInteractionManager;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.BotLog;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Fail;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class BotRemoteControl {
   public final BotClient client;
   public volatile boolean forward;
   public volatile boolean backward;
   public volatile boolean left;
   public volatile boolean right;
   public volatile boolean jump;
   public volatile boolean sneak;
   public volatile boolean sprint;
   public volatile boolean attackHeld;
   public volatile boolean useHeld;
   public final AtomicInteger attackPresses = new AtomicInteger();
   public final AtomicInteger usePresses = new AtomicInteger();
   public final AtomicInteger requestedSlot = new AtomicInteger(-1);
   public final AtomicInteger dropRequest = new AtomicInteger();
   public volatile boolean swapHandsRequested;
   public volatile boolean uiScreenOpen;
   public int attackCooldown;
   public int itemUseCooldown;
   public boolean wasMovementActive;
   public boolean wasAttackActive;
   public boolean wasUseActive;
   public volatile HitResult crosshairTarget;
   public volatile boolean attached;
   public final Object turnLock = new Object();
   public double pendingYaw;
   public double pendingPitch;
   public volatile long updateCount;

   public BotRemoteControl(BotClient var1) {
      this.client = var1;
   }

   public void attach() {
      if (!this.attached) {
         this.attached = true;
         this.client.attachRemoteControl(this);
      }
   }

   public void detach() {
      if (this.attached) {
         this.attached = false;
         this.client.detachRemoteControl(this);
         this.client.execute(() -> {
            this.releaseAll();
            BotPlayer botplayer = this.client.getPlayer();
            BotPlayHandler botplayhandler = this.client.getPlayHandler();
            if (botplayer != null && botplayhandler != null) {
               if (this.wasMovementActive) {
                  clearMovementInput(botplayer);
                  this.wasMovementActive = false;
               }

               try {
                  if (this.wasAttackActive) {
                     botplayhandler.gameMode.stopDestroyBlock();
                  }

                  if (this.wasUseActive && botplayer.isUsingItem()) {
                     botplayhandler.gameMode.releaseUsingItem(botplayer);
                  }
               } catch (IllegalStateException var4) {
               }

               this.wasAttackActive = false;
               this.wasUseActive = false;
            }
         });
      }
   }

   public void setMovement(boolean var1, boolean var2, boolean var3, boolean var4, boolean var5, boolean var6, boolean var7) {
      this.forward = var1;
      this.backward = var2;
      this.left = var3;
      this.right = var4;
      this.jump = var5;
      this.sneak = var6;
      this.sprint = var7;
   }

   public void releaseAll() {
      this.forward = this.backward = this.left = this.right = this.jump = this.sneak = this.sprint = false;
      this.attackHeld = false;
      this.useHeld = false;
      this.attackPresses.set(0);
      this.usePresses.set(0);
      this.dropRequest.set(0);
      this.swapHandsRequested = false;
      synchronized (this.turnLock) {
         this.pendingYaw = 0.0;
         this.pendingPitch = 0.0;
      }
   }

   public void setUiScreenOpen(boolean var1) {
      this.uiScreenOpen = var1;
   }

   public void pressAttack() {
      this.attackHeld = true;
      this.attackPresses.incrementAndGet();
   }

   public void releaseAttack() {
      this.attackHeld = false;
   }

   public void pressUse() {
      this.useHeld = true;
      this.usePresses.incrementAndGet();
   }

   public void releaseUse() {
      this.useHeld = false;
   }

   public void requestSlot(int var1) {
      if (var1 >= 0 && var1 <= 8) {
         this.requestedSlot.set(var1);
      }
   }

   public void requestDrop(boolean var1) {
      this.dropRequest.set(var1 ? 2 : 1);
   }

   public void requestSwapHands() {
      this.swapHandsRequested = true;
   }

   public void turn(double var1, double var3) {
      synchronized (this.client.getRenderStateLock()) {
         BotPlayer player = this.client.getPlayer();
         if (player != null) {
            player.turn(var1, var3);
            player.yHeadRot = player.getYRot();
            player.yBodyRot = player.getYRot();
            player.xRotO = player.getXRot();
            player.yRotO = player.getYRot();
         }
      }
   }

   public void clickSlot(int var1, int var2, ContainerInput var3) {
      this.client.execute(() -> {
         BotPlayer botplayer = this.client.getPlayer();
         BotPlayHandler botplayhandler = this.client.getPlayHandler();
         if (botplayer != null && botplayhandler != null) {
            try {
               botplayhandler.gameMode.handleContainerInput(botplayer.containerMenu.containerId, var1, var2, var3, botplayer);
            } catch (Exception var7) {
               BotLog.swallow(var7);
            }
         }
      });
   }

   public void closeScreen() {
      this.client.execute(() -> {
         BotPlayer botplayer = this.client.getPlayer();
         if (botplayer != null) {
            botplayer.closeContainer();
         }
      });
   }

   public HitResult getCrosshairTarget() {
      return this.crosshairTarget;
   }

   public void onBotUpdate(BotTickEvent var1) {
      this.updateCount++;
      BotWorld botworld = var1.getWorld();
      BotPlayer botplayer = var1.getPlayer();
      BotPlayHandler botplayhandler = this.client.getPlayHandler();
      if (botworld != null && botplayer != null && botplayhandler != null) {
         BotInteractionManager botinteractionmanager;
         try {
            botinteractionmanager = botplayhandler.gameMode;
         } catch (IllegalStateException var12) {
            return;
         }

         if (this.attackCooldown > 0) {
            this.attackCooldown--;
         }

         if (this.itemUseCooldown > 0) {
            this.itemUseCooldown--;
         }

         this.applyPendingTurn(botplayer);
         boolean flag = this.uiScreenOpen || botplayhandler.hasOpenScreen();
         this.crosshairTarget = findCrosshairTarget(botplayer);
         int i = this.requestedSlot.getAndSet(-1);
         if (i >= 0) {
            botplayer.getInventory().setSelectedSlot(i);
            botplayhandler.send(new ServerboundSetCarriedItemPacket(i));
         }

         if (flag) {
            this.attackPresses.set(0);
            this.usePresses.set(0);
            if (this.wasMovementActive) {
               clearMovementInput(botplayer);
               this.wasMovementActive = false;
            }

            if (this.wasAttackActive) {
               botinteractionmanager.stopDestroyBlock();
               this.wasAttackActive = false;
            }

            if (this.wasUseActive) {
               if (botplayer.isUsingItem()) {
                  botinteractionmanager.releaseUsingItem(botplayer);
               }

               this.wasUseActive = false;
            }
         } else {
            boolean flag1 = this.forward || this.backward || this.left || this.right || this.jump || this.sneak || this.sprint;
            if (flag1 || this.wasMovementActive) {
               this.applyMovementInput(botplayer);
            }

            this.wasMovementActive = flag1;
            int j = this.dropRequest.getAndSet(0);
            if (j > 0 && !botplayer.isSpectator()) {
               botplayer.dropSelectedItem(j == 2);
            }

            if (this.swapHandsRequested) {
               this.swapHandsRequested = false;
               if (!botplayer.isSpectator()) {
                  botplayhandler.send(new ServerboundPlayerActionPacket(Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
               }
            }

            if (botplayer.isUsingItem()) {
               if (!this.useHeld && this.wasUseActive) {
                  botinteractionmanager.releaseUsingItem(botplayer);
                  this.wasUseActive = false;
               }

               this.attackPresses.set(0);
               this.usePresses.set(0);
            } else {
               this.wasUseActive = false;
               int k = this.attackPresses.getAndSet(0);

               for (int l = 0; l < k; l++) {
                  this.doAttack(botworld, botplayer, botinteractionmanager);
               }

               if ((this.useHeld || this.usePresses.getAndSet(0) > 0) && this.itemUseCooldown == 0) {
                  this.doItemUse(botworld, botplayer, botinteractionmanager);
                  this.wasUseActive = true;
               }
            }

            boolean flag2 = this.attackHeld;
            if (flag2 || this.wasAttackActive) {
               this.handleBlockBreaking(botworld, botplayer, botinteractionmanager, flag2);
            }

            this.wasAttackActive = flag2;
         }
      }
   }

   public boolean isAttached() {
      return this.attached;
   }

   public long getUpdateCount() {
      return this.updateCount;
   }

   public void applyMovementInput(BotPlayer var1) {
      boolean sprintActive = this.sprint;
      if (!sprintActive && this.forward && this.client.getModules() != null) {
         BotModule autoSprint = this.client.getModules().getModule("AutoSprint");
         if (autoSprint != null && autoSprint.isEnabled()) {
            sprintActive = true;
         }
      }

      var1.input.keyPresses = new Input(this.forward, this.backward, this.left, this.right, this.jump, this.sneak, sprintActive);
      var1.input.movementForward = movementMultiplier(this.forward, this.backward);
      var1.input.movementSideways = movementMultiplier(this.left, this.right);
   }

   public void applyPendingTurn(BotPlayer var1) {
   }

   public static void clearMovementInput(BotPlayer var0) {
      var0.input.keyPresses = Input.EMPTY;
      var0.input.movementForward = 0.0F;
      var0.input.movementSideways = 0.0F;
      var0.xxa = 0.0F;
      var0.zza = 0.0F;
   }

   public static float movementMultiplier(boolean var0, boolean var1) {
      if (var0 == var1) {
         return 0.0F;
      } else {
         return var0 ? 1.0F : -1.0F;
      }
   }

   public void doAttack(BotWorld var1, BotPlayer var2, BotInteractionManager var3) {
      if (this.attackCooldown <= 0) {
         HitResult hitresult = this.crosshairTarget;
         if (hitresult != null && !var2.isPassenger()) {
            ItemStack itemstack = var2.getItemInHand(InteractionHand.MAIN_HAND);
            if (itemstack.isItemEnabled(var1.enabledFeatures())) {
               switch (hitresult.getType()) {
                  case ENTITY:
                     var3.attack(var2, ((EntityHitResult)hitresult).getEntity());
                     break;
                  case BLOCK:
                     BlockHitResult blockhitresult = (BlockHitResult)hitresult;
                     BlockPos blockpos = blockhitresult.getBlockPos();
                     if (!var1.getBlockState(blockpos).isAir()) {
                        var3.attackBlock(blockpos, blockhitresult.getDirection());
                     } else {
                        this.onAttackMiss(var2, var3);
                     }
                     break;
                  case MISS:
                     this.onAttackMiss(var2, var3);
               }

               var2.swing(InteractionHand.MAIN_HAND);
            }
         }
      }
   }

   public void onAttackMiss(BotPlayer var1, BotInteractionManager var2) {
      if (var2.getCurrentGameMode() != GameType.CREATIVE) {
         this.attackCooldown = 10;
      }

      var1.resetAttackStrengthTicker();
   }

   public void doItemUse(BotWorld var1, BotPlayer var2, BotInteractionManager var3) {
      if (!var3.isBreakingBlock()) {
         this.itemUseCooldown = 4;
         if (!var2.isPassenger()) {
            HitResult hitresult = this.crosshairTarget;

            for (InteractionHand hand : InteractionHand.values()) {
               ItemStack itemstack = var2.getItemInHand(hand);
               if (!itemstack.isItemEnabled(var1.enabledFeatures())) {
                  return;
               }

               if (hitresult != null) {
                  switch (hitresult.getType()) {
                     case ENTITY:
                        EntityHitResult entityhitresult = (EntityHitResult)hitresult;
                        Entity entity = entityhitresult.getEntity();
                        if (!var1.getWorldBorder().isWithinBounds(entity.blockPosition())) {
                           return;
                        }

                        InteractionResult actionresult1 = var3.interactEntityAtLocation(var2, entity, entityhitresult, hand);
                        if (!actionresult1.consumesAction()) {
                           actionresult1 = var3.interactEntity(var2, entity, hand);
                        }

                        if (actionresult1.consumesAction()) {
                           if (actionresult1 instanceof Success success1 && success1.swingSource() == SwingSource.CLIENT) {
                              var2.swing(hand);
                           } else if (actionresult1 != InteractionResult.PASS) {
                              var2.swing(hand);
                           }

                           return;
                        }
                        break;
                     case BLOCK:
                        BlockHitResult blockhitresult = (BlockHitResult)hitresult;
                        InteractionResult actionresult = var3.useItemOn(var2, hand, blockhitresult);
                        if (actionresult.consumesAction()) {
                           if (actionresult instanceof Success success && success.swingSource() == SwingSource.CLIENT) {
                              var2.swing(hand);
                           } else if (actionresult != InteractionResult.PASS) {
                              var2.swing(hand);
                           }

                           return;
                        }

                        if (actionresult instanceof Fail) {
                           return;
                        }
                  }
               }

               if (!itemstack.isEmpty()) {
                  InteractionResult actionresult2 = var3.useItem(var2, hand);
                  if (actionresult2.consumesAction()) {
                     if (actionresult2 instanceof Success success2 && success2.swingSource() == SwingSource.CLIENT) {
                        var2.swing(hand);
                     } else if (actionresult2 != InteractionResult.PASS) {
                        var2.swing(hand);
                     }

                     return;
                  }
               }
            }
         }
      }
   }

   public void handleBlockBreaking(BotWorld var1, BotPlayer var2, BotInteractionManager var3, boolean var4) {
      if (!var4) {
         this.attackCooldown = 0;
      }

      if (this.attackCooldown <= 0 && !var2.isUsingItem()) {
         HitResult hitresult = this.crosshairTarget;
         if (var4 && hitresult != null && hitresult.getType() == Type.BLOCK) {
            BlockHitResult blockhitresult = (BlockHitResult)hitresult;
            BlockPos blockpos = blockhitresult.getBlockPos();
            if (!var1.getBlockState(blockpos).isAir() && var3.continueDestroyBlock(blockpos, blockhitresult.getDirection())) {
               var2.swing(InteractionHand.MAIN_HAND);
            }
         } else {
            var3.stopDestroyBlock();
         }
      }
   }

   public static HitResult findCrosshairTarget(BotPlayer var0) {
      double d0 = var0.blockInteractionRange();
      double d1 = var0.entityInteractionRange();
      double d2 = Math.max(d0, d1);
      double d3 = Mth.square(d2);
      Vec3 vec3d = var0.getEyePosition(1.0F);
      HitResult hitresult = var0.pick(d2, 1.0F, false);
      double d4 = hitresult.getLocation().distanceToSqr(vec3d);
      if (hitresult.getType() != Type.MISS) {
         d3 = d4;
         d2 = Math.sqrt(d4);
      }

      Vec3 vec3d1 = var0.getViewVector(1.0F);
      Vec3 vec3d2 = vec3d.add(vec3d1.x * d2, vec3d1.y * d2, vec3d1.z * d2);
      AABB box = var0.getBoundingBox().expandTowards(vec3d1.scale(d2)).inflate(1.0, 1.0, 1.0);
      EntityHitResult entityhitresult = ProjectileUtil.getEntityHitResult(var0, vec3d, vec3d2, box, EntitySelector.CAN_BE_PICKED, d3);
      return entityhitresult != null && entityhitresult.getLocation().distanceToSqr(vec3d) < d4
         ? ensureTargetInRange(entityhitresult, vec3d, d1)
         : ensureTargetInRange(hitresult, vec3d, d0);
   }

   public static HitResult ensureTargetInRange(HitResult var0, Vec3 var1, double var2) {
      Vec3 vec3d = var0.getLocation();
      if (!vec3d.closerThan(var1, var2)) {
         Direction direction = Direction.getApproximateNearest(vec3d.x - var1.x, vec3d.y - var1.y, vec3d.z - var1.z);
         return BlockHitResult.miss(vec3d, direction, BlockPos.containing(vec3d));
      } else {
         return var0;
      }
   }

   public void handleContainerInput(int slot, int button, ContainerInput actionType) {
      this.clickSlot(slot, button, actionType);
   }
}
