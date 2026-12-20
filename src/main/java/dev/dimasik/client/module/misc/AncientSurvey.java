package dev.dimasik.client.module.misc;

import java.util.Collection;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** Incremental survey. All chunk reads stay on the client thread. */
final class AncientSurvey {
   private static final int RADIUS = 48;
   private static final int STEP = 8;
   private final BlockPos origin;
   private final boolean walking;
   private final int low, high;
   private final Collection<BlockPos> recent;
   private int x = -RADIUS, z = -RADIUS, y;
   private double bestScore = Double.NEGATIVE_INFINITY;
   private final BlockPos.MutableBlockPos sample = new BlockPos.MutableBlockPos();
   private BlockPos best;

   AncientSurvey(BlockPos origin, boolean upper, Collection<BlockPos> recent, boolean walking) {
      this.origin = origin;
      this.walking = walking;
      this.recent = recent;
      int bottom = upper ? 90 : 20, top = upper ? 120 : 60;
      low = walking ? Math.clamp(origin.getY(), bottom, top) : bottom;
      high = walking ? low : top;
      y = low;
   }

   boolean advance(ClientLevel level) {
      for (int n = 0; n < 32 && x <= RADIUS; n++) {
         consider(level, new BlockPos(origin.getX() + x, y, origin.getZ() + z));
         y += STEP;
         if (y > high) {
            y = low;
            z += STEP;
            if (z > RADIUS) {
               z = -RADIUS;
               x += STEP;
            }
         }
      }
      return x > RADIUS;
   }

   BlockPos result() {
      return best;
   }

   private void consider(ClientLevel level, BlockPos center) {
      // Leave enough horizontal tunnel for a straight run back after lighting the charge.
      if (walking && Math.max(Math.abs(x), Math.abs(z)) < 16) return;
      if (!level.getWorldBorder().isWithinBounds(center.offset(-20, 0, -20))
         || !level.getWorldBorder().isWithinBounds(center.offset(20, 0, 20))
         || !level.hasChunkAt(center) || center.distSqr(origin) < 100) return;
      for (BlockPos used : recent) if (used.distSqr(center) < 144) return;
      var block = level.getBlockState(center);
      if (!block.is(Blocks.NETHERRACK) && !block.is(Blocks.SOUL_SOIL) && !block.is(Blocks.SOUL_SAND)) return;
      int solid = 0, total = 0;
      for (int dx = -20; dx <= 20; dx += 10) {
         for (int dz = -20; dz <= 20; dz += 10) {
            sample.set(center.getX() + dx, center.getY(), center.getZ() + dz);
            if (!level.hasChunkAt(sample)) continue;
            for (int dy = -20; dy <= 20; dy += 10) {
               sample.setY(center.getY() + dy);
               if (level.isOutsideBuildHeight(sample)) continue;
               var biome = level.getBiome(sample);
               if (biome.is(Biomes.BASALT_DELTAS) || biome.is(Biomes.WARPED_FOREST)) return;
               var state = level.getBlockState(sample);
               if (!state.isAir() && state.getFluidState().isEmpty()) solid++;
               total++;
            }
         }
      }
      if (total < 25) return;
      double score = (double)solid / total - 0.0025 * Math.sqrt(center.distSqr(origin));
      if (walking) score -= 0.01 * Math.min(Math.abs(x), Math.abs(z));
      if (score > bestScore) {
         bestScore = score;
         best = center;
      }
   }
}
