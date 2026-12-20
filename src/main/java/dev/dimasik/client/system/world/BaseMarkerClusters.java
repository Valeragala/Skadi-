package dev.dimasik.client.system.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;

/** Nearby findings share a marker. Coordinates and ordering survive a group rebuild. */
final class BaseMarkerClusters {
   // Blocks with at most one intervening block join the same group, including diagonals.
   static final int GROUP_RADIUS = 2;

   static final class Cluster {
      private Cluster parent = this;
      private final BlockPos anchor;
      private final String firstName;
      private final long order;
      private int tier;
      private int count = 1;
      private final Map<String, Integer> names = new LinkedHashMap<>();

      Cluster(Cell cell) {
         anchor = cell.pos;
         firstName = cell.name;
         names.put(cell.name, 1);
         tier = cell.tier;
         order = cell.order;
      }

      int tier() { return tier; }
      boolean active() { return parent == this; }
      WaypointEntry waypoint() {
         String label = names.entrySet().stream().map(entry -> entry.getKey() + (entry.getValue() > 1 ? " ×" + entry.getValue() : ""))
            .collect(java.util.stream.Collectors.joining(", "));
         return new WaypointEntry(label, anchor);
      }
   }

   private static final class Cell {
      final BlockPos pos;
      final String name;
      final int tier;
      final long order;
      Cluster cluster;

      Cell(BlockPos pos, String name, int tier, long order) {
         this.pos = pos;
         this.name = name;
         this.tier = tier;
         this.order = order;
      }
   }

   private final Map<BlockPos, Cell> positions = new HashMap<>();
   private final Map<BlockPos, Cluster> roots = new LinkedHashMap<>();
   private final ArrayDeque<Cell> verification = new ArrayDeque<>();
   private long nextOrder;

   void clear() {
      positions.clear();
      roots.clear();
      verification.clear();
      nextOrder = 0;
   }

   Collection<Cluster> clusters() { return roots.values(); }

   void add(BlockPos pos, String name, int tier) {
      if (positions.containsKey(pos)) return;
      Cell cell = new Cell(pos.immutable(), name, tier, nextOrder++);
      verification.addLast(cell);
      insert(cell);
   }

   /** Validate changed positions first, then a bounded round-robin of all known blocks. */
   boolean reconcile(Collection<BlockPos> changed, int budget, BiPredicate<BlockPos, String> valid,
                     Consumer<BlockPos> invalidated) {
      Map<BlockPos, Cell> invalid = new LinkedHashMap<>();
      for (BlockPos pos : changed) {
         Cell cell = positions.get(pos);
         if (cell != null && !valid.test(cell.pos, cell.name)) invalid.put(cell.pos, cell);
      }
      int checks = Math.min(budget, verification.size());
      for (int i = 0; i < checks; i++) {
         Cell cell = verification.removeFirst();
         if (positions.get(cell.pos) != cell) continue;
         verification.addLast(cell);
         if (!valid.test(cell.pos, cell.name)) invalid.put(cell.pos, cell);
      }
      if (invalid.isEmpty()) return false;

      var affected = new HashSet<Cluster>();
      for (Cell cell : invalid.values()) affected.add(root(cell.cluster));
      List<Cell> survivors = new ArrayList<>();
      for (Cell cell : positions.values()) {
         if (affected.contains(root(cell.cluster)) && !invalid.containsKey(cell.pos)) survivors.add(cell);
      }
      for (Cluster group : affected) {
         roots.remove(group.anchor);
         // Cached render lists can still hold this former root.
         group.parent = null;
      }
      for (Cell cell : survivors) positions.remove(cell.pos);
      for (Cell cell : invalid.values()) {
         positions.remove(cell.pos);
         invalidated.accept(cell.pos);
      }
      survivors.sort(Comparator.comparingLong(cell -> cell.order));
      for (Cell cell : survivors) insert(cell);
      return true;
   }

   private void insert(Cell cell) {
      Cluster cluster = new Cluster(cell);
      cell.cluster = cluster;
      positions.put(cell.pos, cell);
      roots.put(cell.pos, cluster);
      BlockPos.MutableBlockPos neighbor = new BlockPos.MutableBlockPos();
      for (int dx = -GROUP_RADIUS; dx <= GROUP_RADIUS; dx++) {
         for (int dy = -GROUP_RADIUS; dy <= GROUP_RADIUS; dy++) {
            for (int dz = -GROUP_RADIUS; dz <= GROUP_RADIUS; dz++) {
               if (dx == 0 && dy == 0 && dz == 0) continue;
               Cell other = positions.get(neighbor.set(cell.pos.getX() + dx, cell.pos.getY() + dy, cell.pos.getZ() + dz));
               if (other != null) cluster = merge(cluster, other.cluster);
            }
         }
      }
   }

   private static Cluster root(Cluster node) {
      Cluster top = node;
      while (top.parent != top) top = top.parent;
      while (node.parent != node) {
         Cluster next = node.parent;
         node.parent = top;
         node = next;
      }
      return top;
   }

   private Cluster merge(Cluster left, Cluster right) {
      left = root(left);
      right = root(right);
      if (left == right) return left;
      if (left.order > right.order) {
         Cluster swap = left;
         left = right;
         right = swap;
      }
      right.parent = left;
      roots.remove(right.anchor);
      left.count += right.count;
      left.tier = Math.max(left.tier, right.tier);
      for (var entry : right.names.entrySet()) left.names.merge(entry.getKey(), entry.getValue(), Integer::sum);
      return left;
   }
}
