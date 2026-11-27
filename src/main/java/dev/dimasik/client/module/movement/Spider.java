package dev.dimasik.client.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.combat.AimbotEvent;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Spider extends Module {
   private final MultiChoiceSetting f_23512;
   private final ElapsedTimer f_23513;
   private final AhEvent2<AimbotEvent> f_23514;
   private final AhEvent2<AimbotEvent.Class_13dQBetjQQOBNsco> blockPlacementListener;

   // Стан Block-режиму (порт Zenith Spider)
   private BlockPos pendingTarget;   // SOLID сусід (опора), у яку клікаємо
   private BlockPos pendingFloor;    // позиція під гравцем, куди візьме поставлений блок
   private Direction pendingDirection;
   private Vec3 pendingHitVec;       // центр опори (точно як hitVec у Zenith)
   private InteractionHand pendingBlockHand;
   private int pendingBlockSlot = -1;
   private boolean blockTargetFound;
   private boolean blockRotationActive;
   private float blockYaw;
   private float blockPitch;
   private float previousBlockYaw;
   private float previousBlockPitch;
   private float blockServerYaw;
   private float blockServerPitch;
   private boolean blockServerKnown;

   private int f_23515;
   private int f_23516;
   private int f_23517;
   private boolean f_23518;
   private boolean f_23519;
   private int f_23520;
   private static final String f_23521 = "Spider";
   private static final String f_23522 = "Лазит по стенам";
   private static final String f_23523 = "Mode";
   private static final String f_23524 = "FunTimeV4";
   private static final String f_23525 = "WhiteFlags";
   private static final String f_23526 = "FunTime Прыжки";
   private static final String f_23528 = "Нужен сахарный тростник!";
   private static final String f_23529 = "WhiteFlags";
   private static final String f_23530 = "Нужен белый флаг!";
   private static final String f_23531 = "FunTime Прыжки";
   private static final String f_23532 = "FunTimeV4";
   private static final String f_23533 = "WhiteFlags";
   private static final float f_23534 = 130.0F;
   private static final String f_23535 = "Нужен сахарный тростник!";
   private static final float f_23536 = 50.0F;
   private static final String f_23537 = "Нужен белый флаг!";
   private static final float f_23538 = 50.0F;
   private static final float f_23539 = 90.0F;
   private static final float f_23540 = 90.0F;
   private static final float f_23550 = 90.0F;
   private static final double f_23541 = 0.03;
   private static final double f_23542 = 0.01;
   private static final double f_23543 = 0.01;
   private static final double f_23544 = 0.01;
   private static final double f_23545 = 0.01;
   private static final double f_23546 = 0.9;
   private static final double f_23547 = 0.01;
   private static final double f_23548 = 0.5;
   private static final double f_23549 = 0.5;

   private void m_7202() {
      if (f_11537.player != null && f_11537.gameMode != null) {
         Inventory var1 = f_11537.player.getInventory();
         if (this.f_23518 && this.f_23516 != -1 && this.f_23517 != -1) {
            f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId, this.f_23516, this.f_23517, ContainerInput.SWAP, f_11537.player);
         }

         if (this.f_23515 >= 0 && this.f_23515 < 9) {
            var1.setSelectedSlot(this.f_23515);
         }

         this.m_7207();
      } else {
         this.m_7207();
      }
   }

   private KeyMapping[] m_7203() {
      return new KeyMapping[]{
              f_11537.options.keyUp, f_11537.options.keyDown, f_11537.options.keyLeft, f_11537.options.keyRight, f_11537.options.keyJump, f_11537.options.keySprint
      };
   }

   private int m_7204() {
      if (f_11537.player == null) {
         return -1;
      }

      Inventory var1 = f_11537.player.getInventory();

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = var1.getItem(var2);
         if (!var3.isEmpty() && var3.is(Items.SUGAR_CANE)) {
            return var2;
         }
      }

      return -1;
   }

   private boolean m_7205() {
      BlockPos var1 = f_11537.player.blockPosition();
      BlockPos var2 = var1.above();
      return this.m_7206(var1) || this.m_7206(var2);
   }

   private boolean m_7206(BlockPos var1) {
      Block var2 = f_11537.level.getBlockState(var1).getBlock();
      return var2 == Blocks.BANNER.white() || var2 == Blocks.WALL_BANNER.white();
   }

   private void m_7207() {
      this.f_23518 = false;
      this.f_23516 = -1;
      this.f_23517 = -1;
   }

   private void m_7208(AimbotEvent var1) {
      int var2 = this.m_7204();
      if (var2 == -1) {
         AiTesterUtils.m_6731(f_23528);
         this.m_777();
      } else {
         if (this.f_23513.m_4457(f_23536) && f_11537.player.horizontalCollision) {
            this.m_7219(var1, var2, Spider.If0SBZL4IOm4DaEO.REED);
            this.f_23513.m_4459();
         }
      }
   }

   private boolean m_7209() {
      AABB var1 = f_11537.player.getBoundingBox().inflate(f_23541);
      int var2 = Mth.floor(var1.minX - f_23542);
      int var3 = Mth.floor(var1.maxX + f_23543);
      int var4 = Mth.floor(var1.minY);
      int var5 = Mth.floor(var1.maxY);
      int var6 = Mth.floor(var1.minZ - f_23544);
      int var7 = Mth.floor(var1.maxZ + f_23545);

      for (int var8 = var2; var8 <= var3; var8++) {
         for (int var9 = var4; var9 <= var5; var9++) {
            for (int var10 = var6; var10 <= var7; var10++) {
               BlockPos var11 = new BlockPos(var8, var9, var10);
               BlockState var12 = f_11537.level.getBlockState(var11);
               if (!var12.isAir()) {
                  VoxelShape var13 = var12.getCollisionShape(f_11537.level, var11);
                  if (!var13.isEmpty()) {
                     AABB var14 = var13.bounds().move(var11);
                     double var15 = var14.getXsize();
                     double var17 = var14.getYsize();
                     double var19 = var14.getZsize();
                     boolean var21 = (var15 < 1.0 || var19 < 1.0) && var17 >= f_23546;
                     if (var21) {
                        AABB var22 = new AABB(var11.getX(), var11.getY(), var11.getZ(), var11.getX() + 1.0, var11.getY() + 1.0, var11.getZ() + 1.0);
                        if (var1.intersects(var14) || var1.intersects(var22)) {
                           return true;
                        }
                     }
                  }
               }
            }
         }
      }

      return false;
   }

   private void m_7210(int var1) {
      if (f_11537.player != null && f_11537.gameMode != null) {
         Inventory var2 = f_11537.player.getInventory();
         int var3 = var2.getSelectedSlot();
         if (var1 != var3) {
            if (this.f_23518) {
               this.m_7202();
               var3 = var2.getSelectedSlot();
            }

            this.f_23515 = var3;
            if (var1 < 9) {
               var2.setSelectedSlot(var1);
            } else {
               f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId, var1, var3, ContainerInput.SWAP, f_11537.player);
               this.f_23516 = var1;
               this.f_23517 = var3;
               this.f_23518 = true;
            }
         }
      }
   }

   private void m_7211() {
      BlockPos var1 = BlockPos.containing(f_11537.player.getX(), f_11537.player.getY() - f_23547, f_11537.player.getZ());
      this.m_7220(var1);
   }

   private void m_7212(AimbotEvent var1) {
      if (this.f_23519) {
         this.m_7216(var1);
      } else {
         int var2 = this.m_7215();
         if (var2 == -1) {
            AiTesterUtils.m_6731(f_23537);
            this.m_777();
         } else {
            boolean var3 = f_11537.player.horizontalCollision || this.m_7205();
            if (this.f_23513.m_4457(f_23538) && var3) {
               if (var2 >= 9) {
                  var1.m_7400(f_23539);
                  this.m_7217(var2);
               } else {
                  this.m_7219(var1, var2, Spider.If0SBZL4IOm4DaEO.WHITE_FLAG);
               }

               this.f_23513.m_4459();
            }
         }
      }
   }

   @Override
   public void m_778() {
      this.m_7207();
      this.f_23519 = false;
      if (f_11537.player != null) {
         this.f_23515 = f_11537.player.getInventory().getSelectedSlot();
         if (this.f_23512.m_7568("FunTimeV4") && this.m_7204() == -1) {
            AiTesterUtils.m_6731(f_23528);
            this.m_789();
            return;
         }

         if (this.f_23512.m_7568("WhiteFlags") && this.m_7215() == -1) {
            AiTesterUtils.m_6731(f_23530);
            this.m_789();
            return;
         }
      }

      super.m_778();
   }

   private void m_7213() {
      for (KeyMapping var4 : this.m_7203()) {
         var4.setDown(false);
      }

      DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5158(true);
   }

   public void m_7214(AimbotEvent var1) {
      if (var1 instanceof AimbotEvent.Class_13dQBetjQQOBNsco) {
         return;
      }

      this.pendingTarget = null;
      this.pendingFloor = null;
      this.pendingDirection = null;
      this.pendingHitVec = null;
      this.blockTargetFound = false;
      if (f_11537.player != null && f_11537.level != null && f_11537.gameMode != null) {
         if (this.f_23512.m_7568("Block")) {
            if (!this.blockServerKnown) {
               this.blockServerYaw = var1.m_7396();
               this.blockServerPitch = var1.m_7397();
               this.blockServerKnown = true;
            }
            this.prepareBlockPlacement(var1);
            if (!this.blockTargetFound) {
               // Ротація існує тільки в тік, коли ми реально ставимо блок.
               this.blockRotationActive = false;
            }
            return;
         }

         this.blockRotationActive = false;
         this.blockServerKnown = false;

         f_11537.options.keyUse.setDown(false);
         if (this.f_23512.m_7568(f_23531)) {
            this.m_7221(var1);
         } else if (this.f_23512.m_7568(f_23532)) {
            this.m_7208(var1);
         } else {
            if (this.f_23512.m_7568(f_23533)) {
               this.m_7212(var1);
            }
         }
      }
   }

   private int m_7215() {
      if (f_11537.player == null) {
         return -1;
      }

      Inventory var1 = f_11537.player.getInventory();

      for (int var2 = 0; var2 < 36; var2++) {
         ItemStack var3 = var1.getItem(var2);
         if (!var3.isEmpty() && var3.is((Item)Items.BANNER.white())) {
            return var2;
         }
      }

      return -1;
   }

   @Override
   public void m_732() {
      this.resetBlockState();
      this.m_7202();
      this.m_7222();
      if (f_11537.options != null) {
         f_11537.options.keyUse.setDown(false);
      }

      super.m_732();
   }

   private void m_7216(AimbotEvent var1) {
      this.m_7213();
      var1.m_7400(f_23550);
      int var2 = DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5153().m_8768().intValue();
      if (f_11537.player.tickCount - this.f_23520 > var2) {
         int var3 = f_11537.player.getInventory().getSelectedSlot();
         this.m_7219(var1, var3, Spider.If0SBZL4IOm4DaEO.WHITE_FLAG);
         this.m_7222();
         this.f_23513.m_4459();
      }
   }

   public Spider() {
      super(f_23521, f_23522, Category.MOVEMENT);
      this.f_23512 = new MultiChoiceSetting(
              f_23523, new ModuleEntry(f_23524), new ModuleEntry(f_23525), new ModuleEntry(f_23526), new ModuleEntry("Block")
      );
      this.f_23513 = new ElapsedTimer();
      this.f_23514 = this::m_7214;
      this.blockPlacementListener = this::placePendingBlock;
      this.f_23515 = -1;
      this.f_23516 = -1;
      this.f_23517 = -1;
      this.f_23518 = false;
      this.m_795(this.f_23512);
   }

   private void m_7217(int var1) {
      this.m_7213();
      this.m_7210(var1);
      this.f_23520 = f_11537.player.tickCount;
      this.f_23519 = true;
   }

   private void m_7218() {
      BlockPos var1 = f_11537.player.blockPosition().below();

      for (int var2 = 0; var2 < 10; var2++) {
         BlockPos var3 = var1.above(var2);
         Block var4 = f_11537.level.getBlockState(var3).getBlock();
         if (var4 != Blocks.SUGAR_CANE) {
            break;
         }

         var1 = var3;
      }

      BlockPos var5 = var1.above();
      if (f_11537.level.getBlockState(var5).isAir()) {
         this.m_7220(var1);
      }
   }

   private void m_7219(AimbotEvent var1, int var2, Spider.If0SBZL4IOm4DaEO var3) {
      var1.m_7400(f_23540);
      var1.m_7393(true);
      f_11537.player.setOnGround(true);
      f_11537.player.verticalCollision = true;
      f_11537.player.needsSync = true;
      f_11537.player.jumpFromGround();
      this.m_7210(var2);
      switch (var3) {
         case REED:
            this.m_7218();
            break;
         case WHITE_FLAG:
            this.m_7211();
      }
   }

   private void m_7220(BlockPos var1) {
      if (f_11537.player != null && f_11537.gameMode != null) {
         Vec3 var2 = new Vec3(var1.getX() + f_23548, var1.getY() + 1.0, var1.getZ() + f_23549);
         BlockHitResult var3 = new BlockHitResult(var2, Direction.UP, var1, false);
         InteractionResult var4 = f_11537.gameMode.useItemOn(f_11537.player, InteractionHand.MAIN_HAND, var3);
         if (var4.consumesAction()) {
            f_11537.player.swing(InteractionHand.MAIN_HAND);
         }
      }
   }

   private void m_7221(AimbotEvent var1) {
      if (this.f_23513.m_4457(f_23534)) {
         if (this.m_7209()) {
            if (f_11537.options.keyJump.isDown()) {
               var1.m_7393(true);
               f_11537.player.setOnGround(true);
               f_11537.player.jumpFromGround();
            }
         }
      }
   }

   private void m_7222() {
      this.f_23519 = false;
      DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5158(false);
      if (f_11537.gui.screen() == null && f_11537.options != null) {
         for (KeyMapping var4 : this.m_7203()) {
            var4.setDown(InputConstants.isKeyDown(f_11537.getWindow(), var4.key.getValue()));
         }
      }
   }

   // ------------------------------------------------------------------
   //  Block mode (точний порт логіки Zenith Spider)
   // ------------------------------------------------------------------

   private void resetBlockState() {
      this.pendingTarget = null;
      this.pendingFloor = null;
      this.pendingDirection = null;
      this.pendingHitVec = null;
      this.blockTargetFound = false;
      this.blockRotationActive = false;
      this.blockServerKnown = false;
   }

   /** Стан гравця після N тіків симуляції (аналог SimulatedPlayer.simulateLocalPlayer у Zenith). */
   private static final class SimState {
      Vec3 pos;
      AABB box;
   }

   /** Симуляція руху локального гравця з урахуванням вводу, тертя, стрибка, гравітації та колізій. */
   private SimState simulatePlayer(int ticks) {
      var player = f_11537.player;
      SimState state = new SimState();
      state.pos = player.position();
      state.box = player.getBoundingBox();

      // Поточна моделювальна позиція/швидкість на кожному кроці реалізуються через власні поля.
      Vec3 motion = player.getDeltaMovement();
      AABB box = state.box;
      Vec3 pos = state.pos;
      boolean onGround = player.onGround();

      float yaw = player.getYRot();
      float sin = Mth.sin(yaw * ((float) Math.PI / 180F));
      float cos = Mth.cos(yaw * ((float) Math.PI / 180F));

      float forward = (f_11537.options.keyUp.isDown() ? 1.0F : 0.0F) - (f_11537.options.keyDown.isDown() ? 1.0F : 0.0F);
      float strafe = (f_11537.options.keyLeft.isDown() ? 1.0F : 0.0F) - (f_11537.options.keyRight.isDown() ? 1.0F : 0.0F);
      if (player.isShiftKeyDown()) {
         forward *= 0.3F;
         strafe *= 0.3F;
      }
      boolean jumping = f_11537.options.keyJump.isDown();
      boolean sprinting = player.isSprinting();
      float baseSpeed = player.getSpeed();
      int step = 0;

      while (step < ticks) {
         step++;
         double mx = motion.x;
         double my = motion.y;
         double mz = motion.z;
         if (Math.abs(mx) < 0.003) mx = 0.0;
         if (Math.abs(my) < 0.003) my = 0.0;
         if (Math.abs(mz) < 0.003) mz = 0.0;

         if (jumping && onGround) {
            my = 0.42;
            if (sprinting) {
               mx -= sin * 0.2F;
               mz += cos * 0.2F;
            }
         }

         BlockPos below = BlockPos.containing(pos.x, box.minY - 0.500001, pos.z);
         float blockFriction = onGround ? f_11537.level.getBlockState(below).getBlock().getFriction() : 1.0F;
         float friction = blockFriction * 0.91F;
         float accel = onGround
                 ? baseSpeed * (0.21600002F / (blockFriction * blockFriction * blockFriction))
                 : (sprinting ? 0.026F : 0.02F);

         double ix = strafe * 0.98;
         double iz = forward * 0.98;
         double lengthSqr = ix * ix + iz * iz;
         if (lengthSqr >= 1.0E-7) {
            if (lengthSqr > 1.0) {
               double length = Math.sqrt(lengthSqr);
               ix /= length;
               iz /= length;
            }
            ix *= accel;
            iz *= accel;
            mx += ix * cos - iz * sin;
            mz += iz * cos + ix * sin;
         }

         Vec3 wanted = new Vec3(mx, my, mz);
         Vec3 actual = this.collideMove(box, wanted);
         pos = pos.add(actual);
         box = box.move(actual);

         boolean verticalCollision = my != actual.y;
         onGround = verticalCollision && my < 0.0;
         if (mx != actual.x) mx = 0.0;
         if (mz != actual.z) mz = 0.0;
         if (verticalCollision) my = 0.0;

         my = (my - 0.08) * 0.98;
         mx *= friction;
         mz *= friction;
         motion = new Vec3(mx, my, mz);
      }

      state.pos = pos;
      state.box = box;
      return state;
   }

   private Vec3 collideMove(AABB box, Vec3 move) {
      List<VoxelShape> shapes = new ArrayList<>();
      for (VoxelShape shape : f_11537.level.getBlockCollisions(f_11537.player, box.expandTowards(move))) {
         shapes.add(shape);
      }

      double x = move.x;
      double y = move.y;
      double z = move.z;
      AABB current = box;

      if (y != 0.0) {
         y = this.collideAxis(Direction.Axis.Y, current, shapes, y);
         if (y != 0.0) current = current.move(0.0, y, 0.0);
      }
      boolean zFirst = Math.abs(x) < Math.abs(z);
      if (zFirst && z != 0.0) {
         z = this.collideAxis(Direction.Axis.Z, current, shapes, z);
         if (z != 0.0) current = current.move(0.0, 0.0, z);
      }
      if (x != 0.0) {
         x = this.collideAxis(Direction.Axis.X, current, shapes, x);
         if (x != 0.0) current = current.move(x, 0.0, 0.0);
      }
      if (!zFirst && z != 0.0) {
         z = this.collideAxis(Direction.Axis.Z, current, shapes, z);
      }
      return new Vec3(x, y, z);
   }

   private double collideAxis(Direction.Axis axis, AABB box, List<VoxelShape> shapes, double distance) {
      for (VoxelShape shape : shapes) {
         if (Math.abs(distance) < 1.0E-7) {
            return 0.0;
         }
         distance = shape.collide(axis, box, distance);
      }
      return distance;
   }

   /** Аналог canPlace() з Zenith: перевіряє форму СТАВЛЕНОГО блока на позиції ПІД ГРАВЦЕМ (floorPos). */
   private boolean canPlace(BlockPos floorPos, BlockItem blockItem) {
      if (floorPos.getY() >= f_11537.player.getBlockY()) return false;
      VoxelShape shape = blockItem.getBlock().defaultBlockState().getCollisionShape(f_11537.level, floorPos);
      if (shape.isEmpty()) return false;
      AABB placedBox = shape.bounds().move(floorPos);
      return !placedBox.intersects(f_11537.player.getBoundingBox())
              && placedBox.intersects(this.simulatePlayer(4).box);
   }

   /**
    * Аналог getBlockPos() з Zenith — блок під гравцем на наступний тік.
    */
   private BlockPos getFloorPos() {
      SimState next = this.simulatePlayer(1);
      return BlockPos.containing(next.pos.x, next.pos.y - 0.001, next.pos.z);
   }

   /**
    * Напрям стіни, на яку гравець реально дивиться (приціл).
    * Беремо блок з hitResult; якщо приціл у повітря / вгору / вниз — стіни немає.
    * Грань, у яку влучає приціл, дивиться НА гравця, тому стіна — у протилежний бік.
    */
   private Direction getAimedWallDirection() {
      HitResult hitResult = f_11537.hitResult;
      if (!(hitResult instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
         return null;
      }
      Direction face = blockHit.getDirection();
      if (face.getAxis().isVertical()) {
         return null;
      }
      return face.getOpposite();
   }

   /**
    * Опора ТІЛЬКИ по прицілу: це блок стіни на рівні floor у напрямку, куди дивиться гравець.
    * Жодного перебору сусідніх сторін — тому не перескакує на інші стіни і не веде вбік.
    */
   private BlockPos findSupportPos(BlockPos floor, Direction wall) {
      if (f_11537.level.getBlockState(floor).isSolid()) return null;
      BlockPos support = floor.relative(wall);
      if (!f_11537.level.getBlockState(support).isSolid()) return null;
      return support;
   }

   private void prepareBlockPlacement(AimbotEvent event) {
      ItemStack stack = f_11537.player.getOffhandItem();
      InteractionHand hand = InteractionHand.OFF_HAND;
      int slot = -1;
      if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem)) {
         hand = InteractionHand.MAIN_HAND;
         for (int index = 0; index < 9; index++) {
            ItemStack candidate = f_11537.player.getInventory().getItem(index);
            if (!candidate.isEmpty() && candidate.getItem() instanceof BlockItem blockItem) {
               stack = candidate;
               slot = index;
               break;
            }
         }
      }
      if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)
              || (hand == InteractionHand.MAIN_HAND && slot == -1)) {
         return;
      }

      // Працюємо тільки якщо гравець дивиться на стіну.
      Direction wall = this.getAimedWallDirection();
      if (wall == null) {
         return;
      }

      BlockPos floor = this.getFloorPos();
      BlockPos support = this.findSupportPos(floor, wall);
      if (support == null) {
         return;
      }

      // canPlace() з Zenith — на СВІЖОМУ стані гравця у тому ж тіку, що і установка.
      if (!this.canPlace(floor, blockItem)) {
         return;
      }

      // direction — від floor до опори (куди дивиться гравець);
      // aim — центр грані опори, повернутої до floor;
      // клік іде по грані side = direction.getOpposite(), тому блок гарантовано стає у floor.
      Vec3 vec = Vec3.atCenterOf(support);
      Direction direction = wall;
      Vec3 aim = vec.subtract(new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ()).scale(0.5));

      this.applySnap(event, aim);

      this.blockTargetFound = true;
      this.pendingTarget = support;
      this.pendingFloor = floor;
      this.pendingDirection = direction;
      this.pendingHitVec = vec;
      this.pendingBlockHand = hand;
      this.pendingBlockSlot = slot;
   }

   /** Snap-ротація (SnapSmoothMode) з підгонкою під GCD чутливості. */
   private void applySnap(AimbotEvent event, Vec3 aim) {
      float currentYaw = event.m_7396();
      float currentPitch = event.m_7397();
      this.previousBlockYaw = this.blockRotationActive ? this.blockYaw : currentYaw;
      this.previousBlockPitch = this.blockRotationActive ? this.blockPitch : currentPitch;
      if (!this.blockRotationActive) {
         this.blockServerYaw = currentYaw;
         this.blockServerPitch = currentPitch;
      }

      Vec3 delta = aim.subtract(f_11537.player.getEyePosition());
      float targetYaw = (float) Mth.wrapDegrees(Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
      float targetPitch = (float) Mth.wrapDegrees(Math.toDegrees(-Math.atan2(delta.y, Math.hypot(delta.x, delta.z))));

      float nextYaw = currentYaw + Mth.wrapDegrees(targetYaw - currentYaw);
      float nextPitch = currentPitch + Mth.wrapDegrees(targetPitch - currentPitch);

      double sensitivity = (Double) f_11537.options.sensitivity().get();
      double gcd = Math.pow(sensitivity * 0.6 + 0.2, 3.0) * 1.2;
      this.blockYaw = (float) (this.blockServerYaw + Math.round((nextYaw - this.blockServerYaw) / gcd) * gcd);
      this.blockPitch = Mth.clamp(
              (float) (this.blockServerPitch + Math.round((nextPitch - this.blockServerPitch) / gcd) * gcd), -90.0F, 90.0F
      );
      this.blockRotationActive = true;
      event.m_7395(this.blockYaw);
      event.m_7400(this.blockPitch);

      // «Дивний», але безфлаговий варіант: повертаємо САМОГО гравця на блок,
      // тому камера теж дивиться в стіну, а поворот у пакеті збігається з
      // реальним поворотом гравця (сервер не бачить розбіжності).
      f_11537.player.setYRot(this.blockYaw);
      f_11537.player.setXRot(this.blockPitch);
   }

   /**
    * Перевірка, що промінь з очей по ФАКТИЧНО відправленому повороту проходить крізь
    * грань опори (side). Якщо ні — блок не ставимо, щоб не отримати флаг.
    */
   private Vec3 getFaceHit(BlockPos support, Direction side, float yaw, float pitch) {
      Vec3 eye = f_11537.player.getEyePosition();
      Vec3 end = eye.add(Vec3.directionFromRotation(pitch, yaw).scale(4.5));
      Optional<Vec3> clip = new AABB(support).clip(eye, end);
      if (clip.isEmpty()) {
         return null;
      }

      Vec3 hit = clip.get();
      double epsilon = 1.0E-3;
      boolean onFace = switch (side.getAxis()) {
         case X -> Math.abs(hit.x - (support.getX() + (side.getStepX() > 0 ? 1.0 : 0.0))) < epsilon;
         case Y -> Math.abs(hit.y - (support.getY() + (side.getStepY() > 0 ? 1.0 : 0.0))) < epsilon;
         case Z -> Math.abs(hit.z - (support.getZ() + (side.getStepZ() > 0 ? 1.0 : 0.0))) < epsilon;
      };
      return onFace ? hit : null;
   }

   public boolean hasVisualBlockRotation() {
      return this.m_776() && this.f_23512.m_7568("Block") && this.blockRotationActive && f_11537.player != null;
   }

   public float getVisualBlockYaw(float partialTick) {
      return Mth.rotLerp(partialTick, this.previousBlockYaw, this.blockYaw);
   }

   public float getVisualBlockPitch(float partialTick) {
      return Mth.lerp(partialTick, this.previousBlockPitch, this.blockPitch);
   }

   private void placePendingBlock(AimbotEvent.Class_13dQBetjQQOBNsco event) {
      this.blockServerYaw = event.m_7396();
      this.blockServerPitch = event.m_7397();
      this.blockServerKnown = true;

      BlockPos support = this.pendingTarget;
      Direction direction = this.pendingDirection;
      Vec3 hitVec = this.pendingHitVec;
      this.pendingTarget = null;
      this.pendingFloor = null;
      this.pendingDirection = null;
      this.pendingHitVec = null;
      if (support == null || direction == null || hitVec == null
              || !this.f_23512.m_7568("Block") || f_11537.player == null || f_11537.gameMode == null) {
         return;
      }

      BlockItem blockItem = this.getHeldBlockItem(this.pendingBlockHand);
      if (blockItem == null) {
         return;
      }

      BlockPos freshFloor = this.getFloorPos();
      // 1. Опора все ще на місці, позація під гравцем все ще вільна.
      if (!f_11537.level.getBlockState(support).isSolid()
              || f_11537.level.getBlockState(freshFloor).isSolid()) {
         return;
      }
      // 1.1. Опора має лишатись сусідом freshFloor саме з боку прицілу (без перескоку на іншу стіну).
      if (!freshFloor.relative(direction).equals(support)) {
         return;
      }
      // 2. Свіжа canPlace (гравець міг зсунутись між тіками).
      if (!this.canPlace(freshFloor, blockItem)) {
         return;
      }

      Direction side = direction.getOpposite();
      // 3. Промінь по реально відправленому повороту має проходити крізь потрібну грань опори.
      if (this.getFaceHit(support, side, event.m_7396(), event.m_7397()) == null) {
         return;
      }

      // 4. Клік у ЦЕНТР опори з гранню side — як у Zenith (blockPos + direction.getOpposite()).
      BlockHitResult hit = new BlockHitResult(hitVec, side, support, false);

      int previousSlot = f_11537.player.getInventory().getSelectedSlot();
      try {
         if (this.pendingBlockHand == InteractionHand.MAIN_HAND) {
            f_11537.player.getInventory().setSelectedSlot(this.pendingBlockSlot);
            f_11537.gameMode.ensureHasSentCarriedItem();
         }
         InteractionResult result = f_11537.gameMode.useItemOn(f_11537.player, this.pendingBlockHand, hit);
         if (result.consumesAction()) {
            f_11537.player.swing(this.pendingBlockHand);
         }
      } finally {
         if (this.pendingBlockHand == InteractionHand.MAIN_HAND) {
            f_11537.player.getInventory().setSelectedSlot(previousSlot);
            f_11537.gameMode.ensureHasSentCarriedItem();
         }
      }
   }

   private BlockItem getHeldBlockItem(InteractionHand hand) {
      ItemStack stack = hand == InteractionHand.OFF_HAND
              ? f_11537.player.getOffhandItem()
              : f_11537.player.getInventory().getItem(this.pendingBlockSlot);
      if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
         return null;
      }
      return blockItem;
   }

   private enum If0SBZL4IOm4DaEO {
      REED,
      WHITE_FLAG;
   }
}