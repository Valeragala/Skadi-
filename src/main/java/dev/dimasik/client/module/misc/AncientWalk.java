package dev.dimasik.client.module.misc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Ground navigation. Every edge has a floor, a horizontal step and enough clearance for the whole player. */
final class AncientWalk {
   private static final int[] HEIGHTS = {0, 1, -1};
   private static final int MAX_NODES = 2400;
   private final ToIntFunction<BlockPos> cost;
   private final Predicate<BlockPos> floor;
   private record Node(BlockPos feet, Node parent, int cost, int priority, int placed) {}

   AncientWalk(ToIntFunction<BlockPos> cost, Predicate<BlockPos> floor) {
      this.cost = cost;
      this.floor = floor;
   }

   /** Ordered so that each obstruction can be reached from the previous step. */
   static List<BlockPos> clearance(BlockPos from, BlockPos to) {
      int rise = to.getY() - from.getY();
      if (rise > 0) return List.of(from.above(2), to, to.above());
      if (rise < 0) return List.of(to.above(2), to.above(), to);
      return List.of(to.above(), to);
   }

   List<BlockPos> route(BlockPos start, BlockPos target, Predicate<BlockPos> reached, int blocks) {
      return search(start, target, reached, true, blocks);
   }

   /** Find the nearest reachable view of the crater, without cutting a tunnel through it. */
   List<BlockPos> inspect(BlockPos start, BlockPos center) {
      return search(start, center, p -> p.distSqr(center) <= 9, false, 0);
   }

   private List<BlockPos> search(BlockPos start, BlockPos target, Predicate<BlockPos> reached, boolean dig, int budget) {
      var queue = new PriorityQueue<>(Comparator.comparingInt(Node::priority));
      Map<BlockPos, Integer> visited = new HashMap<>(), blocks = new HashMap<>();
      Map<BlockPos, Boolean> supports = new HashMap<>();
      Node best = new Node(start, null, 0, 0, 0);
      queue.add(best);
      visited.put(start, 0);
      for (int i = 0; i < MAX_NODES && !queue.isEmpty(); i++) {
         Node node = queue.remove();
         BlockPos here = node.feet;
         if (visited.get(here) != node.cost) continue;
         if (reached.test(here)) return path(node);
         if (here.distSqr(target) < best.feet.distSqr(target)) best = node;
         for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos side = here.relative(dir);
            if (node.parent != null && side.getX() == node.parent.feet.getX() && side.getZ() == node.parent.feet.getZ()) continue;
            height:
            for (int dy : HEIGHTS) {
               BlockPos next = side.above(dy);
               BlockPos support = next.below();
               boolean build = !supports.computeIfAbsent(support, floor::test);
               // A bridge attaches to the last support. A stair needs a solid base of its own.
               if (build && (node.placed >= budget || dy < 0 || blocks.computeIfAbsent(support, cost::applyAsInt) != 0
                  || dy > 0 && !supports.computeIfAbsent(support.below(), floor::test))) continue;
               int weight = node.cost + 4 + Math.abs(dy) * 5 + (build ? 14 : 0);
               if (weight >= visited.getOrDefault(next, Integer.MAX_VALUE)) continue;
               for (BlockPos cell : clearance(here, next)) {
                  int c = blocks.computeIfAbsent(cell, cost::applyAsInt);
                  if (c < 0 || c >= 8 || !dig && c != 0) continue height;
                  weight += c * 4;
               }
               if (weight >= visited.getOrDefault(next, Integer.MAX_VALUE)) continue;
               visited.put(next, weight);
               boolean bend = node.parent != null && !here.relative(dir.getOpposite()).equals(node.parent.feet);
               int h = next.distManhattan(target) * 9;
               queue.add(new Node(next, node, weight, weight + h + (bend ? 3 : 0), node.placed + (build ? 1 : 0)));
            }
         }
      }
      // A partial tunnel can be extended later. Do not start a bridge that cannot reach its far side.
      return !dig || !queue.isEmpty() && best.placed == 0 ? path(best) : List.of();
   }

   private static List<BlockPos> path(Node node) {
      var path = new ArrayDeque<BlockPos>();
      for (; node.parent != null; node = node.parent) path.addFirst(node.feet);
      return List.copyOf(path);
   }

   /** Only straight, level runs count as exits. Never count on jumping or breaking a block during retreat. */
   List<BlockPos> escape(BlockPos start, BlockPos charge) {
      List<BlockPos> best = List.of();
      double distance = start.distSqr(charge);
      for (Direction dir : Direction.Plane.HORIZONTAL) {
         List<BlockPos> run = new ArrayList<>();
         for (int i = 1; i <= 20; i++) {
            BlockPos next = start.relative(dir, i);
            if (next.equals(charge) || next.above().equals(charge) || !floor.test(next.below())
               || cost.applyAsInt(next) != 0 || cost.applyAsInt(next.above()) != 0) break;
            run.add(next);
         }
         if (!run.isEmpty() && run.getLast().distSqr(charge) > distance) {
            distance = run.getLast().distSqr(charge);
            best = run;
         }
      }
      return best;
   }

   static boolean canRetreat(List<BlockPos> path, BlockPos charge) {
      return path.size() >= 13 && path.get(12).distSqr(charge) >= 144;
   }
}
