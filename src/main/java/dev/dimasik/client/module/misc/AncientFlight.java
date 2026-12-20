package dev.dimasik.client.module.misc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/** Six-axis flight through two-block columns. Costs: 0 air, positive dig time, negative impassable. */
final class AncientFlight {
   private static final Direction[] DIRECTIONS = Direction.values();
   private static final int NODE_LIMIT = 1600;
   /** The strongest server dynamite clears about 20 blocks. */
   private static final int CAVITY_RADIUS = 20;
   private static final int LAP_STOPS = 24;
   /** What the keys give in vanilla creative flight: speed gained per tick, and lost when pulling back. */
   private static final double PUSH = 0.05, BRAKE = 0.09;
   private static final double URGENT = 0.2;
   private record Node(BlockPos pos, Node parent, int cost, double score) {}
   private enum Mode { TRAVEL, AIR, DESCEND, ESCAPE }

   private final ToIntFunction<BlockPos> terrain;
   private final Map<BlockPos, Integer> sampled = new HashMap<>();

   AncientFlight(ToIntFunction<BlockPos> terrain) {
      this.terrain = terrain;
   }

   private int cost(BlockPos pos) {
      return sampled.computeIfAbsent(pos, terrain::applyAsInt);
   }

   /** Weighted A*. Return the best advancing segment if a long route exceeds the tick budget. */
   List<BlockPos> route(BlockPos start, BlockPos goal) {
      return search(start, goal, Mode.TRAVEL, goal::equals);
   }

   List<BlockPos> airRoute(BlockPos start, BlockPos goal) {
      return search(start, goal, Mode.AIR, goal::equals);
   }

   /** Stop in reach of a visible face. A buried block can be exposed by digging up to its neighbour. */
   List<BlockPos> approachOre(BlockPos start, BlockPos ore, Predicate<BlockPos> inReach) {
      return search(start, ore, Mode.TRAVEL, feet -> {
         if (feet.equals(ore) || feet.above().equals(ore)) return false;
         return feet.distManhattan(ore) == 1 || feet.above().distManhattan(ore) == 1
            || isOpen(feet) && inReach.test(feet);
      });
   }

   /** During a countdown only existing air corridors are usable. The future TNT cell is already occupied. */
   List<BlockPos> escape(BlockPos start, BlockPos charge) {
      return search(start, charge, Mode.ESCAPE, null);
   }

   private List<BlockPos> search(BlockPos start, BlockPos target, Mode mode, Predicate<BlockPos> reached) {
      sampled.clear();
      boolean escape = mode == Mode.ESCAPE;
      boolean airOnly = escape || mode == Mode.AIR;
      var open = new PriorityQueue<>(Comparator.comparingDouble(Node::score));
      Map<BlockPos, Integer> visited = new HashMap<>();
      Node best = new Node(start, null, 0, 0);
      open.add(best);
      visited.put(start, 0);
      for (int i = 0; i < NODE_LIMIT && !open.isEmpty(); i++) {
         Node node = open.remove();
         if (node.cost != visited.get(node.pos)) continue;
         if (escape) {
            if (node.pos.distSqr(target) > best.pos.distSqr(target)) best = node;
            if (best.pos.distSqr(target) >= 400) break;
            if (node.cost >= 22) continue;
         } else {
            if (reached.test(node.pos)) return path(node);
            if (node.pos.distManhattan(target) < best.pos.distManhattan(target)) best = node;
         }
         for (Direction dir : DIRECTIONS) {
            if (mode == Mode.DESCEND && (dir == Direction.UP || dir == Direction.DOWN && node.pos.getY() <= target.getY())) continue;
            BlockPos next = node.pos.relative(dir);
            BlockPos head = next.above();
            if (escape && (next.equals(target) || head.equals(target))) continue;
            int feetCost = cost(next);
            if (feetCost < 0 || airOnly && feetCost > 0) continue;
            int headCost = cost(head);
            if (headCost < 0 || airOnly && headCost > 0) continue;
            // On vertical moves the overlapping block was cleared on the previous step.
            int dig = (dir == Direction.UP ? 0 : feetCost) + (dir == Direction.DOWN ? 0 : headCost);
            int g = node.cost + 1 + dig;
            if (g >= visited.getOrDefault(next, Integer.MAX_VALUE)) continue;
            visited.put(next, g);
            // Prefer straight corridors to staircases of the same length.
            boolean turn = node.parent != null && !next.equals(node.pos.offset(node.pos.subtract(node.parent.pos)));
            double h = escape ? -2.0 * Math.sqrt(next.distSqr(target)) : 2.5 * next.distManhattan(target);
            open.add(new Node(next, node, g, g + h + (turn ? 0.5 : 0)));
         }
      }
      return escape || mode == Mode.TRAVEL && !open.isEmpty() ? path(best) : List.of();
   }

   /** Descending spiral from the upper rim to the floor. Exclude narrow shafts when measuring the cavity. */
   List<BlockPos> lap(BlockPos charge, BlockPos from) {
      sampled.clear();
      Set<BlockPos> cavity = cavity(charge);
      List<BlockPos> roomy = cavity.stream().filter(cell -> isRoomy(cell, cavity)).toList();
      if (roomy.isEmpty()) return List.of();
      var heights = roomy.stream().mapToInt(BlockPos::getY).summaryStatistics();
      int height = heights.getMax() - heights.getMin();
      int stops = height < 9 ? LAP_STOPS : LAP_STOPS * 3 / 2;
      double start = Math.atan2(from.getZ() - charge.getZ(), from.getX() - charge.getX());
      Set<BlockPos> room = new HashSet<>(roomy);
      // Narrow passages cost more but connections never dig or climb back to a higher layer.
      AncientFlight ring = new AncientFlight(pos -> room.contains(pos) ? 0 :
         cavity.contains(pos) || cavity.contains(pos.below()) ? 2 : -1);
      List<BlockPos> lap = new ArrayList<>();
      for (int i = 0; i <= stops; i++) {
         double angle = start + 2 * Math.PI * i / LAP_STOPS;
         double x = Math.cos(angle), z = Math.sin(angle);
         double y = heights.getMax() - (double)height * i / stops;
         BlockPos stop = null;
         double best = Double.NEGATIVE_INFINITY;
         for (BlockPos cell : roomy) {
            if (!lap.isEmpty() && cell.getY() > lap.getLast().getY()) continue;
            int dx = cell.getX() - charge.getX(), dz = cell.getZ() - charge.getZ();
            double radius = dx * x + dz * z;
            if (radius <= 0) continue;
            double score = radius - 2 * Math.abs(dx * z - dz * x) - 2.5 * Math.abs(cell.getY() - y);
            if (score > best) {
               best = score;
               stop = cell;
            }
         }
         if (stop == null) continue;
         if (lap.isEmpty()) lap.add(stop);
         else if (!stop.equals(lap.getLast())) lap.addAll(ring.search(lap.getLast(), stop, Mode.DESCEND, stop::equals));
      }
      return lap;
   }

   private static boolean isRoomy(BlockPos feet, Set<BlockPos> cavity) {
      int closed = 0;
      // Lone blocks are left standing in front of the walls, the flight goes between them.
      for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, 1, 1))) if (!cavity.contains(pos)) closed++;
      return closed <= 5;
   }

   /** Cells connected to the charge that can be flown through without digging. */
   private Set<BlockPos> cavity(BlockPos charge) {
      Set<BlockPos> cavity = new LinkedHashSet<>();
      ArrayDeque<BlockPos> queue = new ArrayDeque<>();
      // Debris can be left standing in the middle of the crater.
      for (BlockPos cell : BlockPos.withinManhattan(charge, 2, 2, 2)) {
         BlockPos pos = cell.immutable();
         if (!isOpen(pos)) continue;
         queue.add(pos);
         cavity.add(pos);
         break;
      }
      while (!queue.isEmpty()) {
         BlockPos pos = queue.remove();
         for (Direction dir : DIRECTIONS) {
            BlockPos next = pos.relative(dir);
            if (next.distSqr(charge) <= CAVITY_RADIUS * CAVITY_RADIUS && isOpen(next) && cavity.add(next)) queue.add(next);
         }
      }
      return cavity;
   }

   private boolean isOpen(BlockPos feet) {
      return cost(feet) == 0 && cost(feet.above()) == 0;
   }

   private static List<BlockPos> path(Node end) {
      ArrayDeque<BlockPos> path = new ArrayDeque<>();
      for (Node n = end; n.parent != null; n = n.parent) path.addFirst(n.pos);
      return List.copyOf(path);
   }

   static Vec3 center(BlockPos feet) {
      return Vec3.atBottomCenterOf(feet).add(0, 0.08, 0);
   }

   static boolean canRetreat(List<BlockPos> path, BlockPos charge, double speed) {
      if (path.isEmpty()) return false;
      List<Vec3> way = new ArrayList<>();
      for (BlockPos cell : path) way.add(center(cell));
      Vec3 at = way.getFirst(), velocity = Vec3.ZERO;
      int next = 0;
      // Reserve 15 ticks of the standard 80-tick fuse for turns and server corrections.
      for (int tick = 0; tick < 65; tick++) {
         while (next < way.size() - 1 && at.distanceToSqr(way.get(next)) < 0.1) next++;
         velocity = steer(at, velocity, way.subList(next, way.size()), speed, true);
         at = at.add(velocity);
      }
      return path.get(next).distSqr(charge) >= 144;
   }

   /**
    * The next velocity on the way through the given points: it changes as gradually as with the keys of vanilla flight,
    * slows down before bends and comes to rest at the last point.
    */
   static Vec3 steer(Vec3 from, Vec3 velocity, List<Vec3> way, double speed, boolean urgent) {
      double limit = speed, length = 0, brake = urgent ? URGENT : BRAKE;
      Vec3 previous = from;
      for (int i = 0; i < way.size() && length < 4; i++) {
         Vec3 leg = way.get(i).subtract(previous);
         length += leg.length();
         double pass = 0;
         if (i + 1 < way.size()) {
            double bend = leg.normalize().dot(way.get(i + 1).subtract(way.get(i)).normalize());
            pass = speed * Math.max(urgent ? 0.6 : 0.2, bend);
         }
         limit = Math.min(limit, Math.sqrt(pass * pass + brake * brake / 4 + 2 * brake * length) - brake / 2);
         previous = way.get(i);
      }
      Vec3 delta = way.getFirst().subtract(from);
      double distance = delta.length();
      Vec3 wanted = way.size() == 1 && distance <= limit || distance < 1.0E-6 ? delta : delta.scale(limit / distance);
      return approach(velocity, wanted, urgent);
   }

   /** Changes the velocity towards the wanted one, by no more than the keys of vanilla flight do in a tick. */
   static Vec3 approach(Vec3 velocity, Vec3 wanted, boolean urgent) {
      Vec3 change = wanted.subtract(velocity);
      double limit = urgent ? URGENT : change.dot(velocity) < 0 ? BRAKE : PUSH;
      return change.length() <= limit ? wanted : velocity.add(change.normalize().scale(limit));
   }

   /** The next turn in degrees per tick, given the previous one and the angle that is left. */
   static float turn(float previous, float left, float share, float limit) {
      float acceleration = limit * 0.2f;
      float braking = (float)Math.sqrt(2 * acceleration * Math.abs(left) + acceleration * acceleration / 4) - acceleration / 2;
      float speed = Math.min(limit, braking);
      float wanted = Math.clamp(left * share, -speed, speed);
      return previous + Math.clamp(wanted - previous, -acceleration, acceleration);
   }

   record Rotation(float yaw, float pitch) {}

   /** One sweep with a short correction. Both axes share the pace of the turn, including on a diagonal. */
   static Rotation sweep(float turn, float tilt, float yaw, float pitch, float share, float pace) {
      float distance = (float)Math.hypot(yaw, pitch / 0.75f);
      // Wide turns peak early. The last fraction of a degree finishes in one tick.
      float fraction = distance == 0 ? 0 : Math.min(1, (share + 0.26f) / (1 + distance / (5 * pace)) + 0.22f / distance);
      return new Rotation(sweepAxis(turn, yaw * fraction, pace), sweepAxis(tilt, pitch * fraction, pace * 0.75f));
   }

   private static float sweepAxis(float previous, float wanted, float pace) {
      float change = wanted - previous;
      float acceleration = pace * 0.42f;
      if (change * previous >= 0) {
         // Round the peak when accelerating, even if the target moves a little each tick.
         acceleration = Math.min(acceleration, Math.abs(change) * 0.6f + 0.6f);
      } else {
         // Brake promptly when a different target takes over mid-turn.
         acceleration = Math.max(acceleration, Math.abs(previous) * 0.6f);
      }
      return Math.abs(change) <= acceleration ? wanted : previous + Math.copySign(acceleration, change);
   }

   /** Monotone cubic from the previous tick's angle to this one, carrying angular velocity across frames. */
   static float view(float end, float previousStep, float step, float partial) {
      float t = Math.clamp(partial, 0, 1);
      float slope = step * previousStep <= 0 ? 0 : Math.copySign(Math.min(Math.abs(previousStep), 2 * Math.abs(step)), step);
      float remaining = 1 - t;
      return end - remaining * step + (slope - step) * t * remaining * remaining;
   }
}
