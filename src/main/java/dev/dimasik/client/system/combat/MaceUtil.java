package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.core.MinecraftContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MaceUtil implements MinecraftContext {
   private MaceUtil() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static boolean isHoldingMace() {
      return f_11537.player != null && f_11537.player.getMainHandItem().is(Items.MACE);
   }

   /** Predicts where the current fall will land, so we only equip a mace for a usable smash. */
   public static Optional<Vec3> findLandingPosition() {
      if (f_11537.player == null || f_11537.level == null) return Optional.empty();
      return findLandingPosition(f_11537.player, f_11537.level);
   }

   public static Optional<Vec3> findLandingPosition(net.minecraft.client.player.LocalPlayer player, Level world) {
      if (world == null || player.onGround()) {
         return Optional.empty();
      }
      if (player.getAbilities().flying || player.isFallFlying() || player.isPassenger() || player.onClimbable()) {
         return Optional.empty();
      }
      if (player.hasEffect(MobEffects.LEVITATION)) {
         return Optional.empty();
      }
      if (player.isInWater() || player.isInLava()) {
         return Optional.empty();
      }
      double gravity = player.getGravity();
      AABB baseBox = player.getBoundingBox();
      double ox = 0.0;
      double oy = 0.0;
      double oz = 0.0;
      Vec3 velocity = player.getDeltaMovement();
      List<VoxelShape> shapes = new ArrayList<>();
      for (int tick = 0; tick < 400; tick++) {
         double drag = 0.98;
         double vx = velocity.x * drag;
         double vy = (velocity.y - gravity) * drag;
         double vz = velocity.z * drag;
         Vec3 step = new Vec3(vx, vy, vz);
         AABB simBox = baseBox.move(ox, oy, oz);
         shapes.clear();
         Vec3 allowed = Entity.collideBoundingBox(player, step, simBox, world, shapes);
         if (step.y < -1.0E-5 && allowed.y > step.y + 1.0E-5) {
            return Optional.of(player.position().add(ox + allowed.x, oy + allowed.y, oz + allowed.z));
         }
         ox += allowed.x;
         oy += allowed.y;
         oz += allowed.z;
         if (isDangerousLiquid(world, baseBox.move(ox, oy, oz))) {
            return Optional.of(player.position().add(ox, oy, oz));
         }
         if (Math.abs(allowed.x - step.x) > 1.0E-5) {
            vx = 0.0;
         }
         if (Math.abs(allowed.y - step.y) > 1.0E-5) {
            vy = 0.0;
         }
         if (Math.abs(allowed.z - step.z) > 1.0E-5) {
            vz = 0.0;
         }
         velocity = new Vec3(vx, vy, vz);
         if (velocity.lengthSqr() < 1.0E-12 && step.y >= -1.0E-5) {
            break;
         }
      }
      return Optional.empty();
   }

   private static boolean isDangerousLiquid(Level world, AABB box) {
      for (BlockPos pos : BlockPos.betweenClosed(
            BlockPos.containing(box.minX, box.minY, box.minZ),
            BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
         FluidState fluid = world.getBlockState(pos).getFluidState();
         if (!fluid.isEmpty() && (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA))) {
            return true;
         }
      }
      return false;
   }

   private static boolean isBlockedLanding(Level world, AABB box) {
      BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
      BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
      for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
         BlockState state = world.getBlockState(pos);
         if (state.is(Blocks.COBWEB) || state.is(Blocks.SWEET_BERRY_BUSH)) {
            return true;
         }
         FluidState fluid = state.getFluidState();
         if (!fluid.isEmpty() && (fluid.is(FluidTags.WATER) || fluid.is(FluidTags.LAVA))) {
            return true;
         }
      }
      return false;
   }

   public static boolean willLandNextTick() {
      if (f_11537.level == null || f_11537.player == null) return false;
      double offsetY = 0.0;
      Vec3 velocity = f_11537.player.getDeltaMovement();
      double gravity = f_11537.player.getGravity();
      for (int tick = 0; tick < 2; tick++) {
         double nextVy = (velocity.y - gravity) * 0.98;
         Vec3 step = new Vec3(0.0, nextVy, 0.0);
         AABB box = f_11537.player.getBoundingBox().move(0.0, offsetY, 0.0);
         List<VoxelShape> shapes = new ArrayList<>();
         Vec3 allowed = Entity.collideBoundingBox(f_11537.player, step, box, f_11537.level, shapes);
         if (nextVy < -1.0E-5 && allowed.y > nextVy + 1.0E-5) {
            return true;
         }
         if (nextVy < 0.0 && isBlockedLanding(f_11537.level, box.move(allowed.x, allowed.y, allowed.z))) {
            return true;
         }
         offsetY += allowed.y;
         velocity = new Vec3(velocity.x, allowed.y, velocity.z);
      }
      return false;
   }

   public static double getFallDistance() {
      return f_11537.player != null ? f_11537.player.fallDistance : 0.0;
   }

   public static boolean canMaceCrit() {
      return f_11537.player != null
            && f_11537.player.fallDistance > 1.5F
            && !f_11537.player.onGround()
            && !f_11537.player.isFallFlying();
   }
}
