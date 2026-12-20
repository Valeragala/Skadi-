package dev.dimasik.client.system.basefinder;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.border.WorldBorder;

public final class FlightRoute {
   public static final String CROSS = "Крест", SNAKE = "Змейка", BOTH = "Крест + Змейка";

   private FlightRoute() {}

   public static List<BlockPos> plan(String pattern, int minX, int maxX, int minZ, int maxZ, int radius,
                                      WorldBorder border, double px, double pz) {
      int x1 = Math.min(minX, maxX), x2 = Math.max(minX, maxX);
      int z1 = Math.min(minZ, maxZ), z2 = Math.max(minZ, maxZ);
      if (border != null) {
         x1 = Math.max(x1, (int)Math.ceil(border.getMinX() + 5));
         x2 = Math.min(x2, (int)Math.floor(border.getMaxX() - 5));
         z1 = Math.max(z1, (int)Math.ceil(border.getMinZ() + 5));
         z2 = Math.min(z2, (int)Math.floor(border.getMaxZ() - 5));
      }
      if (x1 > x2 || z1 > z2) return List.of();
      boolean west = Math.abs(px - x1) <= Math.abs(px - x2);
      boolean north = Math.abs(pz - z1) <= Math.abs(pz - z2);
      List<BlockPos> route = new ArrayList<>();
      if (pattern.equals(CROSS) || pattern.equals(BOTH)) {
         int midX = (x1 + x2) / 2, midZ = (z1 + z2) / 2;
         BlockPos[] points = {
            point(x1, z1), point(x2, z1), point(x2, z2), point(x1, z2),
            point(x1, midZ), point(x2, midZ), point(midX, z1), point(midX, z2)
         };
         // Diagonals, perimeter and both centre lines, starting in the nearest corner.
         int[] order = north
            ? (west ? new int[]{0,2,1,3,0,1,2,3,4,5,7,6} : new int[]{1,3,0,2,1,2,3,0,6,7,4,5})
            : (west ? new int[]{3,1,2,0,3,0,1,2,7,6,5,4} : new int[]{2,0,3,1,2,3,0,1,5,4,6,7});
         for (int index : order) route.add(points[index]);
      }
      if (pattern.equals(SNAKE) || pattern.equals(BOTH)) {
         int width = x2 - x1, step = Math.max(160, 2 * radius);
         int offset = Math.min(radius, width);
         while (true) {
            int x = west ? x1 + offset : x2 - offset;
            route.add(point(x, north ? z1 : z2));
            route.add(point(x, north ? z2 : z1));
            north = !north;
            if (offset + radius >= width) break;
            offset = offset + step <= width ? offset + step : width - radius;
         }
      }
      return route;
   }

   private static BlockPos point(int x, int z) {
      return new BlockPos(x, 64, z);
   }
}
