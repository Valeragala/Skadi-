package dev.dimasik.client.system.bot.world;

import dev.dimasik.client.system.bot.net.BotPlayHandler;
import com.google.common.collect.Lists;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.TryEmptyHandInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableObject;
import org.slf4j.Logger;

public final class BotInteractionManager {
   public static final Logger LOGGER = LogUtils.getLogger();
   public final BotPlayHandler networkHandler;
   public final BotPlayHandler connection;
   public BlockPos currentBreakingPos = new BlockPos(-1, -1, -1);
   public ItemStack selectedStack = ItemStack.EMPTY;
   public float currentBreakingProgress;
   public int blockBreakingCooldown;
   public boolean breakingBlock;
   public GameType gameMode = GameType.DEFAULT_MODE;
   public GameType previousGameMode;
   public int lastSelectedSlot;

   public BotInteractionManager(BotPlayHandler var1) {
      this.networkHandler = var1;
      this.connection = var1;
   }

   public BotPlayer player() {
      return this.connection.getPlayer();
   }

   public BotWorld world() {
      return this.connection.getWorld();
   }

   public void copyAbilities(Player var1) {
      this.gameMode.updatePlayerAbilities(var1.getAbilities());
   }

   public void setGameModes(GameType var1, GameType var2) {
      this.gameMode = var1;
      this.previousGameMode = var2;
      BotPlayer botplayer = this.player();
      if (botplayer != null) {
         this.gameMode.updatePlayerAbilities(botplayer.getAbilities());
      }
   }

   public void setGameMode(GameType var1) {
      if (var1 != this.gameMode) {
         this.previousGameMode = this.gameMode;
      }

      this.gameMode = var1;
      BotPlayer botplayer = this.player();
      if (botplayer != null) {
         this.gameMode.updatePlayerAbilities(botplayer.getAbilities());
      }
   }

   public boolean breakBlock(BlockPos var1) {
      BotPlayer botplayer = this.player();
      BotWorld botworld = this.world();
      if (botplayer == null || botworld == null) {
         return false;
      } else if (botplayer.blockActionRestricted(botworld, var1, this.gameMode)) {
         return false;
      } else {
         BlockState blockstate = botworld.getBlockState(var1);
         if (!this.gameMode.isCreative() && !botplayer.hasCorrectToolForDrops(blockstate)) {
            return false;
         } else {
            Block block = blockstate.getBlock();
            if (block instanceof GameMasterBlock && !botplayer.canUseGameMasterBlocks()) {
               return false;
            } else if (blockstate.isAir()) {
               return false;
            } else {
               block.playerWillDestroy(botworld, var1, blockstate, botplayer);
               FluidState fluidstate = botworld.getFluidState(var1);
               boolean flag = botworld.setBlock(var1, fluidstate.createLegacyBlock(), 11);
               if (flag) {
                  block.destroy(botworld, var1, blockstate);
               }

               return flag;
            }
         }
      }
   }

   public boolean attackBlock(BlockPos var1, Direction var2) {
      BotPlayer botplayer = this.player();
      BotWorld botworld = this.world();
      if (botplayer == null || botworld == null) {
         return false;
      } else if (botplayer.blockActionRestricted(botworld, var1, this.gameMode)) {
         return false;
      } else if (!botworld.getWorldBorder().isWithinBounds(var1)) {
         return false;
      } else {
         if (this.gameMode.isCreative()) {
            this.sendSequencedPacket(botworld, var3x -> {
               this.breakBlock(var1);
               return new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, var1, var2, var3x);
            });
            this.blockBreakingCooldown = 5;
         } else if (!this.breakingBlock || !this.isCurrentlyBreaking(var1)) {
            if (this.breakingBlock) {
               this.connection.send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, this.currentBreakingPos, var2));
            }

            BlockState blockstate = botworld.getBlockState(var1);
            this.sendSequencedPacket(botworld, var6 -> {
               boolean flag = !blockstate.isAir();
               if (flag && this.currentBreakingProgress == 0.0F) {
                  blockstate.attack(botworld, var1, botplayer);
               }

               if (flag && blockstate.getDestroyProgress(botplayer, botworld, var1) >= 1.0F) {
                  this.breakBlock(var1);
               } else {
                  this.breakingBlock = true;
                  this.currentBreakingPos = var1;
                  this.selectedStack = botplayer.getMainHandItem().copy();
                  this.currentBreakingProgress = 0.0F;
               }

               return new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, var1, var2, var6);
            });
         }

         return true;
      }
   }

   public void cancelBlockBreaking() {
      if (this.breakingBlock) {
         this.connection.send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, this.currentBreakingPos, Direction.DOWN));
         BotWorld botworld = this.world();
         BotPlayer botplayer = this.player();
         if (botworld != null && botplayer != null) {
            botworld.setBlockBreakingInfo(botplayer.getId(), this.currentBreakingPos, -1);
         }

         this.breakingBlock = false;
         this.currentBreakingProgress = 0.0F;
         if (botplayer != null) {
            botplayer.resetOnlyAttackStrengthTicker();
         }
      }
   }

   public boolean updateBlockBreakingProgress(BlockPos var1, Direction var2) {
      BotPlayer botplayer = this.player();
      BotWorld botworld = this.world();
      if (botplayer != null && botworld != null) {
         this.syncSelectedSlot();
         if (this.blockBreakingCooldown > 0) {
            this.blockBreakingCooldown--;
            return true;
         } else if (this.gameMode.isCreative() && botworld.getWorldBorder().isWithinBounds(var1)) {
            this.blockBreakingCooldown = 5;
            this.sendSequencedPacket(botworld, var3x -> {
               this.breakBlock(var1);
               return new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, var1, var2, var3x);
            });
            return true;
         } else if (this.isCurrentlyBreaking(var1)) {
            BlockState blockstate = botworld.getBlockState(var1);
            if (blockstate.isAir()) {
               this.breakingBlock = false;
               botworld.setBlockBreakingInfo(botplayer.getId(), var1, -1);
               return false;
            } else {
               this.currentBreakingProgress = this.currentBreakingProgress + blockstate.getDestroyProgress(botplayer, botworld, var1);
               if (this.currentBreakingProgress >= 1.0F) {
                  this.breakingBlock = false;
                  botworld.setBlockBreakingInfo(botplayer.getId(), var1, -1);
                  this.sendSequencedPacket(botworld, var3x -> {
                     this.breakBlock(var1);
                     return new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, var1, var2, var3x);
                  });
                  this.currentBreakingProgress = 0.0F;
                  this.blockBreakingCooldown = 5;
               } else {
                  botworld.setBlockBreakingInfo(botplayer.getId(), var1, this.getBlockBreakingProgress());
               }

               return true;
            }
         } else {
            return this.attackBlock(var1, var2);
         }
      } else {
         return false;
      }
   }

   public void sendSequencedPacket(BotWorld var1, BotInteractionManager_SequencedPacketCreator var2) {
      BotPendingUpdateManager botpendingupdatemanager = var1.getPendingUpdateManager().incrementSequence();

      try {
         int i = botpendingupdatemanager.getSequence();
         Packet packet = var2.predict(i);
         this.connection.send(packet);
      } catch (Throwable var7) {
         if (botpendingupdatemanager != null) {
            try {
               botpendingupdatemanager.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (botpendingupdatemanager != null) {
         botpendingupdatemanager.close();
      }
   }

   public void tick() {
      this.syncSelectedSlot();
   }

   public boolean isCurrentlyBreaking(BlockPos var1) {
      BotPlayer botplayer = this.player();
      if (botplayer == null) {
         return false;
      } else {
         ItemStack itemstack = botplayer.getMainHandItem();
         return var1.equals(this.currentBreakingPos) && ItemStack.matches(itemstack, this.selectedStack);
      }
   }

   public void syncSelectedSlot() {
      BotPlayer botplayer = this.player();
      if (botplayer != null) {
         int i = botplayer.getInventory().getSelectedSlot();
         if (i != this.lastSelectedSlot) {
            this.lastSelectedSlot = i;
            this.connection.send(new ServerboundSetCarriedItemPacket(this.lastSelectedSlot));
         }
      }
   }

   public InteractionResult interactBlock(BotPlayer var1, InteractionHand var2, BlockHitResult var3) {
      this.syncSelectedSlot();
      BotWorld botworld = this.world();
      if (botworld != null && botworld.getWorldBorder().isWithinBounds(var3.getBlockPos())) {
         MutableObject mutableobject = new MutableObject();
         this.sendSequencedPacket(botworld, var5x -> {
            mutableobject.setValue(this.interactBlockInternal(var1, var2, var3));
            return new ServerboundUseItemOnPacket(var2, var3, var5x);
         });
         return (InteractionResult)mutableobject.getValue();
      } else {
         return InteractionResult.FAIL;
      }
   }

   public InteractionResult interactBlockInternal(BotPlayer var1, InteractionHand var2, BlockHitResult var3) {
      BotWorld botworld = Objects.requireNonNull(this.world());
      BlockPos blockpos = var3.getBlockPos();
      ItemStack itemstack = var1.getItemInHand(var2);
      if (this.gameMode == GameType.SPECTATOR) {
         return InteractionResult.CONSUME;
      } else {
         boolean flag = !var1.getMainHandItem().isEmpty() || !var1.getOffhandItem().isEmpty();
         boolean flag1 = var1.isSecondaryUseActive() && flag;
         if (!flag1) {
            BlockState blockstate = botworld.getBlockState(blockpos);
            if (!blockstate.getBlock().requiredFeatures().isSubsetOf(this.connection.getEnabledFeatures())) {
               return InteractionResult.FAIL;
            }

            InteractionResult actionresult = blockstate.useItemOn(itemstack, botworld, var1, var2, var3);
            if (actionresult.consumesAction()) {
               return actionresult;
            }

            if (actionresult instanceof TryEmptyHandInteraction && var2 == InteractionHand.MAIN_HAND) {
               InteractionResult actionresult1 = blockstate.useWithoutItem(botworld, var1, var3);
               if (actionresult1.consumesAction()) {
                  return actionresult1;
               }
            }
         }

         if (!itemstack.isEmpty() && !var1.getCooldowns().isOnCooldown(itemstack)) {
            UseOnContext itemusagecontext = new UseOnContext(var1, var2, var3);
            InteractionResult actionresult2;
            if (this.gameMode.isCreative()) {
               int i = itemstack.getCount();
               actionresult2 = itemstack.useOn(itemusagecontext);
               itemstack.setCount(i);
            } else {
               actionresult2 = itemstack.useOn(itemusagecontext);
            }

            return actionresult2;
         } else {
            return InteractionResult.PASS;
         }
      }
   }

   public InteractionResult useItem(BotPlayer var1, InteractionHand var2) {
      return this.interactItem(var1, var2);
   }

   public InteractionResult useItemOn(BotPlayer var1, InteractionHand var2, BlockHitResult var3) {
      return this.interactBlock(var1, var2, var3);
   }

   public InteractionResult interactItem(BotPlayer var1, InteractionHand var2) {
      if (this.gameMode == GameType.SPECTATOR) {
         return InteractionResult.PASS;
      } else {
         BotWorld botworld = this.world();
         if (botworld == null) {
            return InteractionResult.PASS;
         } else {
            this.syncSelectedSlot();
            MutableObject mutableobject = new MutableObject();
            this.sendSequencedPacket(botworld, var4x -> {
               ServerboundUseItemPacket playerinteractitemc2spacket = new ServerboundUseItemPacket(var2, var4x, var1.getYRot(), var1.getXRot());
               ItemStack itemstack = var1.getItemInHand(var2);
               if (var1.getCooldowns().isOnCooldown(itemstack)) {
                  mutableobject.setValue(InteractionResult.PASS);
                  return playerinteractitemc2spacket;
               } else {
                  InteractionResult actionresult = itemstack.use(botworld, var1, var2);
                  ItemStack itemstack1;
                  if (actionresult instanceof Success success) {
                     itemstack1 = Objects.requireNonNullElseGet(success.heldItemTransformedTo(), () -> var1.getItemInHand(var2));
                  } else {
                     itemstack1 = var1.getItemInHand(var2);
                  }

                  if (itemstack1 != itemstack) {
                     var1.setItemInHand(var2, itemstack1);
                  }

                  mutableobject.setValue(actionresult);
                  return playerinteractitemc2spacket;
               }
            });
            return (InteractionResult)mutableobject.getValue();
         }
      }
   }

   public void attack(Player var1, Entity var2) {
      this.attackEntity((BotPlayer)var1, var2);
   }

   public void attack(BotPlayer var1, Entity var2) {
      this.attackEntity(var1, var2);
   }

   public void attackEntity(BotPlayer var1, Entity var2) {
      this.syncSelectedSlot();
      this.connection.send(new ServerboundAttackPacket(var2.getId()));
      if (this.gameMode != GameType.SPECTATOR) {
         var1.attack(var2);
         var1.resetOnlyAttackStrengthTicker();
      }
   }

   public InteractionResult interactEntity(BotPlayer var1, Entity var2, InteractionHand var3) {
      this.syncSelectedSlot();
      this.connection.send(new ServerboundInteractPacket(var2.getId(), var3, var2.position(), var1.isShiftKeyDown()));
      return (InteractionResult)(this.gameMode == GameType.SPECTATOR ? InteractionResult.PASS : var1.interactOn(var2, var3, var2.position()));
   }

   public InteractionResult interactEntityAtLocation(BotPlayer var1, Entity var2, EntityHitResult var3, InteractionHand var4) {
      this.syncSelectedSlot();
      Vec3 vec3d = var3.getLocation().subtract(var2.getX(), var2.getY(), var2.getZ());
      this.connection.send(new ServerboundInteractPacket(var2.getId(), var4, vec3d, var1.isShiftKeyDown()));
      return (InteractionResult)(this.gameMode == GameType.SPECTATOR ? InteractionResult.PASS : var2.interact(var1, var4, vec3d));
   }

   public void handleContainerInput(int var1, int var2, int var3, ContainerInput var4, Player var5) {
      this.clickSlot(var1, var2, var3, var4, var5);
   }

   public void handleContainerInput(int var1, int var2, int var3, ContainerInput var4, BotPlayer var5) {
      this.clickSlot(var1, var2, var3, var4, var5);
   }

   public void clickSlot(int var1, int var2, int var3, ContainerInput var4, Player var5) {
      AbstractContainerMenu screenhandler = var5.containerMenu;
      if (var1 != screenhandler.containerId) {
         LOGGER.warn("Ignoring click in mismatching container. Click in {}, player has {}.", var1, screenhandler.containerId);
      } else {
         NonNullList<Slot> defaultedlist = screenhandler.slots;
         int i = defaultedlist.size();
         ArrayList<Object> arraylist = Lists.newArrayListWithCapacity(i);

         for (Slot slot : defaultedlist) {
            arraylist.add(slot.getItem().copy());
         }

         screenhandler.clicked(var2, var3, var4, var5);
         Int2ObjectMap<HashedStack> changedStacks = new Int2ObjectOpenHashMap<>();

         for (int j = 0; j < i; j++) {
            ItemStack itemstack = (ItemStack)arraylist.get(j);
            ItemStack itemstack1 = defaultedlist.get(j).getItem();
            if (!ItemStack.matches(itemstack, itemstack1)) {
               changedStacks.put(j, HashedStack.create(itemstack1, this.connection.decoratedHashOpsGenenerator()));
            }
         }

         this.connection
            .send(
               new ServerboundContainerClickPacket(
                  var1,
                  screenhandler.getStateId(),
                  (short)var2,
                  (byte)var3,
                  var4,
                  changedStacks,
                  HashedStack.create(screenhandler.getCarried(), this.connection.decoratedHashOpsGenenerator())
               )
            );
      }
   }

   public void clickButton(int var1, int var2) {
      this.connection.send(new ServerboundContainerButtonClickPacket(var1, var2));
   }

   public void clickCreativeStack(ItemStack var1, int var2) {
      if (this.gameMode.isCreative() && var1.getItem().requiredFeatures().isSubsetOf(this.connection.getEnabledFeatures())) {
         this.connection.send(new ServerboundSetCreativeModeSlotPacket(var2, var1));
      }
   }

   public void stopUsingItem(Player var1) {
      this.syncSelectedSlot();
      this.connection.send(new ServerboundPlayerActionPacket(Action.RELEASE_USE_ITEM, BlockPos.ZERO, Direction.DOWN));
      var1.releaseUsingItem();
   }

   public void releaseUsingItem(Player var1) {
      this.stopUsingItem(var1);
   }

   public void releaseUsingItem(BotPlayer var1) {
      this.stopUsingItem(var1);
   }

   public boolean isFlyingLocked() {
      return this.gameMode == GameType.SPECTATOR;
   }

   public GameType getPreviousGameMode() {
      return this.previousGameMode;
   }

   public GameType getCurrentGameMode() {
      return this.gameMode;
   }

   public boolean isBreakingBlock() {
      return this.breakingBlock;
   }

   public int getBlockBreakingProgress() {
      return this.currentBreakingProgress > 0.0F ? (int)(this.currentBreakingProgress * 10.0F) : -1;
   }

   public void stopDestroyBlock() {
      this.cancelBlockBreaking();
   }

   public boolean continueDestroyBlock(BlockPos pos, Direction dir) {
      return this.updateBlockBreakingProgress(pos, dir);
   }
}
