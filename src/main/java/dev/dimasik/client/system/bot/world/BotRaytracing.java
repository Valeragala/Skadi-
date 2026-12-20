package dev.dimasik.client.system.bot.world;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BotRaytracing {
   public static BlockHitResult rayTracePos(BotWorld var0, BotPlayer var1, Vec3 var2, BotRotation var3, double var4, Predicate<BlockHitResult> var6) {
      Vec3 vec3d = var3.int202();
      Vec3 vec3d1 = var2.add(vec3d.x * var4, vec3d.y * var4, vec3d.z * var4);
      ClipContext raycastcontext = new ClipContext(var2, vec3d1, Block.OUTLINE, Fluid.NONE, var1);
      return BlockGetter.traverseBlocks(raycastcontext.getFrom(), raycastcontext.getTo(), raycastcontext, (var2x, var3x) -> {
         BlockState blockstate = var0.getBlockState(var3x);
         FluidState fluidstate = var0.getFluidState(var3x);
         Vec3 vec3d2 = var2x.getFrom();
         Vec3 vec3d3 = var2x.getTo();
         VoxelShape voxelshape = var2x.getBlockShape(blockstate, var0, var3x);
         BlockHitResult blockhitresult = var0.clipWithInteractionOverride(vec3d2, vec3d3, var3x, voxelshape, blockstate);
         VoxelShape voxelshape1 = var2x.getFluidShape(fluidstate, var0, var3x);
         BlockHitResult blockhitresult1 = voxelshape1.clip(vec3d2, vec3d3, var3x);
         double d0 = blockhitresult == null ? Double.MAX_VALUE : vec3d2.distanceToSqr(blockhitresult.getLocation());
         double d1 = blockhitresult1 == null ? Double.MAX_VALUE : vec3d2.distanceToSqr(blockhitresult1.getLocation());
         BlockHitResult blockhitresult2 = d0 <= d1 ? blockhitresult : blockhitresult1;
         return !var6.test(blockhitresult2) ? null : blockhitresult2;
      }, var0x -> {
         Vec3 vec3d2 = var0x.getFrom().subtract(var0x.getTo());
         return BlockHitResult.miss(var0x.getTo(), Direction.getApproximateNearest(vec3d2.x, vec3d2.y, vec3d2.z), BlockPos.containing(var0x.getTo()));
      });
   }
}
