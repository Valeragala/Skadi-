package dev.dimasik.client.module.misc;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class AncientFlightCheck {
   private static final BlockPos START = new BlockPos(0, 30, 0);

   private static void require(boolean condition, String message) {
      if (!condition) throw new AssertionError(message);
   }

   private static void checkPath(List<BlockPos> path, ToIntFunction<BlockPos> cost, BlockPos goal) {
      BlockPos from = START;
      for (BlockPos pos : path) {
         require(from.distManhattan(pos) == 1, "non-adjacent step");
         require(cost.applyAsInt(pos) >= 0 && cost.applyAsInt(pos.above()) >= 0, "obstruction");
         from = pos;
      }
      require(from.equals(goal), "did not reach " + goal + ", stopped at " + from);
   }

   /** Cells that a vanilla explosion clears in solid netherrack. */
   private static Set<BlockPos> blast(BlockPos charge, float power) {
      Set<BlockPos> blown = new HashSet<>();
      Random random = new Random(1);
      for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
         if (x % 15 != 0 && y % 15 != 0 && z % 15 != 0) continue;
         Vec3 step = new Vec3(x / 7.5 - 1, y / 7.5 - 1, z / 7.5 - 1).normalize().scale(0.3);
         Vec3 at = Vec3.atBottomCenterOf(charge).add(0, 0.06, 0);
         for (float left = power * (0.7F + random.nextFloat() * 0.6F); left > 0; left -= 0.225F) {
            BlockPos pos = BlockPos.containing(at);
            if (!pos.equals(charge)) left -= 0.21F;
            if (left > 0) blown.add(pos);
            at = at.add(step);
         }
      }
      return blown;
   }

   /** The lap has to go all the way around in one unbroken line, close to the walls, and bring them into view. */
   private static void checkLap(float power, double seenShare, double reach) {
      Set<BlockPos> crater = blast(START, power);
      BlockPos tunnel = START.west(19);
      for (BlockPos pos = tunnel; !pos.equals(START); pos = pos.east()) {
         crater.add(pos);
         crater.add(pos.above());
      }
      // Debris outlasts the blast, even where the charge stood.
      crater.remove(START);
      ToIntFunction<BlockPos> cost = pos -> crater.contains(pos) ? 0 : pos.equals(START) ? 8 : 1;
      AncientFlight flight = new AncientFlight(cost);
      List<BlockPos> lap = flight.lap(START, tunnel);
      Set<Integer> quarters = new HashSet<>();
      double distance = 0;
      Set<BlockPos> views = new HashSet<>();
      BlockPos at = tunnel;
      for (BlockPos stop : lap) {
         require(cost.applyAsInt(stop) == 0 && cost.applyAsInt(stop.above()) == 0, "stop inside a wall: " + stop);
         quarters.add((stop.getX() >= 0 ? 1 : 0) + (stop.getZ() >= 0 ? 2 : 0));
         require(at.equals(tunnel) || at.distManhattan(stop) == 1, "gap in the lap at " + stop);
         require(at.equals(tunnel) || stop.getY() <= at.getY(), "lap climbed at " + stop);
         distance += Math.hypot(stop.getX() - START.getX(), stop.getZ() - START.getZ()) / lap.size();
         views.add(stop);
         at = stop;
      }
      require(quarters.size() == 4, "lap does not surround the charge: " + lap);
      require(lap.getFirst().getX() < 0, "lap starts on the far side: " + lap);
      require(lap.getFirst().getY() > START.getY() && lap.getLast().getY() < START.getY(), "missed the rim or bottom: " + lap);
      require(views.size() < 160, "lap is too long: " + views.size());
      require(distance > reach, "power " + power + ": the lap stays " + distance + " blocks from the charge");
      int walls = 0, seen = 0;
      for (BlockPos air : crater) for (Direction side : Direction.values()) {
         if (crater.contains(air.relative(side))) continue;
         walls++;
         Vec3 face = Vec3.atCenterOf(air).add(side.getStepX() * 0.45, side.getStepY() * 0.45, side.getStepZ() * 0.45);
         if (views.stream().anyMatch(view -> sees(AncientFlight.center(view).add(0, 1.62, 0), face, crater))) seen++;
      }
      require(seen > walls * seenShare, "power " + power + ": only " + seen + " of " + walls + " wall faces in view");
      System.out.println("Lap after power " + power + ": " + views.size() + " cells from Y=" + lap.getFirst().getY()
         + " to " + lap.getLast().getY() + ", " + 100 * seen / walls + "% of " + walls + " wall faces in view.");
   }

   private static boolean sees(Vec3 eye, Vec3 face, Set<BlockPos> air) {
      Vec3 way = face.subtract(eye);
      int steps = (int)Math.ceil(way.length() / 0.2);
      for (int i = 0; i <= steps; i++) if (!air.contains(BlockPos.containing(eye.add(way.scale((double)i / steps))))) return false;
      return true;
   }

   private static void checkWalking() {
      BlockPos goal = START.east(7);
      ToIntFunction<BlockPos> corridor = p -> p.getZ() == 0 && p.getY() >= START.getY() && p.getY() <= START.getY() + 1 ? 0 : -1;
      AncientWalk flat = new AncientWalk(corridor, p -> p.getY() == START.getY() - 1 && p.getZ() == 0);
      checkPath(flat.route(START, goal, goal::equals, 0), corridor, goal);
      require(!flat.route(START, goal.above(2), goal.above(2)::equals, 0).contains(goal.above(2)), "walked vertically");
      var exit = flat.escape(START, START.west());
      require(AncientWalk.canRetreat(exit, START.west()), "safe corridor rejected");
      require(!AncientWalk.canRetreat(exit.subList(0, 10), START.west()), "short retreat");
      var gap = new AncientWalk(p -> p.getZ() == 0 && p.getY() >= 29 && p.getY() <= 31 ? 0 : -1,
         p -> p.getZ() == 0 && p.getY() == 29 && (p.getX() < 1 || p.getX() > 3));
      require(gap.route(START, goal, goal::equals, 2).isEmpty(), "bridge without enough blocks");
      checkPath(gap.route(START, goal, goal::equals, 3), corridor, goal);
      require(gap.escape(START, START.west()).isEmpty(), "planned retreat across a gap");
      require(gap.inspect(START, goal).isEmpty(), "walked off crater rim");
      // A short detour still works with an empty hotbar. A fluid-filled gap cannot accept a support.
      BlockPos hole = START.east(3);
      ToIntFunction<BlockPos> bank = p -> p.getZ() >= 0 && p.getZ() <= 1 && p.getY() >= 30 && p.getY() <= 31 ? 0 : -1;
      var detour = new AncientWalk(bank, p -> p.getY() == 29 && !p.equals(hole.below()));
      var around = detour.route(START, goal, goal::equals, 0);
      checkPath(around, bank, goal);
      require(!around.contains(hole), "crossed the gap without a block");
      var fluid = new AncientWalk(corridor, p -> p.getY() == 29 && !p.equals(hole.below()));
      require(!fluid.route(START, goal, goal::equals, 32).contains(hole), "placed a support in a blocked cell");
      BlockPos step = START.east().above(), ledge = START.east(2).above(2);
      var stair = new AncientWalk(p -> p.getZ() == 0 && p.getY() >= 30 && p.getY() <= 33 ? 0 : -1,
         p -> p.equals(START.below()) || p.equals(step.below(2)) || p.equals(ledge.below()));
      require(stair.route(START, ledge, ledge::equals, 0).isEmpty(), "two-block jump");
      require(stair.route(START, ledge, ledge::equals, 1).equals(List.of(step, ledge)), "did not build stair");
      var ceiling = new AncientWalk(p -> p.getZ() == 0 && p.getY() >= 30 && p.getY() <= 33
         && !p.equals(START.above(2)) ? 0 : -1, p -> p.equals(START.below()) || p.equals(step.below(2)) || p.equals(ledge.below()));
      require(ceiling.route(START, ledge, ledge::equals, 1).isEmpty(), "jumped into a solid ceiling");
      require(AncientWalk.clearance(START, step).contains(START.above(2)), "missing jump clearance");
      require(AncientWalk.clearance(step, START).contains(START.above(2)), "missing step-down clearance");
      System.out.println("AncientFarm ground routing, steps, bridge budget and retreat passed.");
   }

   private static void checkSweep(float yaw, float pitch, float share, float pace, int budget) {
      float turn = 0, tilt = 0;
      double speed = 0;
      int ticks = 0;
      boolean braking = false;
      while (yaw != 0 || pitch != 0) {
         require(++ticks <= budget, "camera kept creeping after the turn");
         var step = AncientFlight.sweep(turn, tilt, yaw, pitch, share, pace);
         require(Math.hypot(step.yaw() - turn, step.pitch() - tilt) < 5.3, "abrupt change of direction");
         double next = Math.hypot(step.yaw(), step.pitch());
         require(next < 21 && next != speed, "flat or excessive turn speed");
         if (next < speed) braking = true;
         require(!braking || next <= speed, "sped up again on the same target");
         checkAxis(yaw, turn, step.yaw());
         checkAxis(pitch, tilt, step.pitch());
         yaw -= turn = step.yaw();
         pitch -= tilt = step.pitch();
         speed = next;
      }
      var rest = AncientFlight.sweep(turn, tilt, 0, 0, share, pace);
      require(rest.yaw() == 0 && rest.pitch() == 0, "drifted off a stationary target");
   }

   private static void checkAxis(float remaining, float previous, float step) {
      require(step * remaining >= 0 && Math.abs(step) <= Math.abs(remaining), "passed the target");
      float shown = 0;
      for (int frame = 1; frame <= 12; frame++) {
         float sample = AncientFlight.view(step, previous, step, frame / 12f);
         require((sample - shown) * Math.signum(step) >= -0.0001f && Math.abs(sample - shown) < 2,
            "frame reversed or jumped in a sweep");
         shown = sample;
      }
      require(shown == step, "camera missed the tick boundary");
   }

   private static void checkAiming() {
      for (float yaw : new float[]{-180, -90, -20, -0.1f, 0, 2, 45, 90, 179}) {
         for (float pitch : new float[]{-150, -80, -6, 0, 0.1f, 30, 90, 155}) {
            checkSweep(yaw, pitch, 0.3f, 10, 23);
            checkSweep(yaw, pitch, 0.18f, 7, 34);
         }
      }
      checkSweep(90, 0, 0.3f, 10, 14);
      checkSweep(-180, 0, 0.3f, 10, 18);
      checkSweep(0.1f, -0.1f, 0.3f, 10, 1);
      var brake = AncientFlight.sweep(18, -9, -55, 50, 0.3f, 10);
      require(brake.yaw() > 0 && brake.yaw() < 9 && brake.pitch() < 0 && brake.pitch() > -4.5,
         "did not brake before changing targets");

      // Keep up with the crater wall while the pilot varies its speed and height on a full lap.
      float yaw = 0, pitch = 0, turn = 0, tilt = 0;
      for (int tick = 1; tick <= 120; tick++) {
         float targetYaw = 3 * tick + 1.8f * (float)Math.sin(tick * 0.45);
         float targetPitch = 18 * (float)Math.sin(tick * 0.09);
         var step = AncientFlight.sweep(turn, tilt, targetYaw - yaw, targetPitch - pitch, 0.18f, 7);
         require(step.yaw() > 0 && Math.hypot(step.yaw() - turn, step.pitch() - tilt) < 2, "stutter on the lap");
         yaw += turn = step.yaw();
         pitch += tilt = step.pitch();
         require(Math.hypot(targetYaw - yaw, targetPitch - pitch) < 8, "lost the wall on a turn");
      }
      System.out.println("AncientFarm camera sweeps, tracking and braking passed.");
   }

   public static void main(String[] args) {
      checkAiming();
      checkWalking();
      BlockPos goal = START.east(8);
      ToIntFunction<BlockPos> hazard = pos -> pos.getX() == 4 && pos.getZ() == 0 ? -1 : 0;
      checkPath(new AncientFlight(hazard).route(START, goal), hazard, goal);
      ToIntFunction<BlockPos> overhang = pos -> pos.equals(START.east(3).above()) ? -1 : 0;
      checkPath(new AncientFlight(overhang).route(START, goal), overhang, goal);
      ToIntFunction<BlockPos> climb = pos -> pos.getX() == 4 && pos.getY() < 33 ? -1 : 0;
      checkPath(new AncientFlight(climb).route(START, goal), climb, goal);
      ToIntFunction<BlockPos> tunnel = pos -> pos.getZ() == 0 && (pos.getY() == 30 || pos.getY() == 31) ? 1 : -1;
      checkPath(new AncientFlight(tunnel).route(START, goal), tunnel, goal);
      require(new AncientFlight(tunnel).airRoute(START, goal).isEmpty(), "dug a new tunnel to rejoin the lap");
      ToIntFunction<BlockPos> around = pos -> hazard.applyAsInt(pos) < 0 ? 1 : 0;
      checkPath(new AncientFlight(around).airRoute(START, goal), hazard, goal);
      ToIntFunction<BlockPos> lowCeiling = pos -> pos.equals(goal) ? 8 : pos.equals(goal.above()) ? -1 : 0;
      checkPath(new AncientFlight(lowCeiling).approachOre(START, goal, p -> p.distSqr(goal) <= 9), lowCeiling, goal.west(3));
      checkPath(new AncientFlight(tunnel).approachOre(START, goal, p -> false), tunnel, goal.west());
      checkPath(new AncientFlight(pos -> 0).approachOre(START, START.above(6), p -> false), pos -> 0, START.above(4));
      require(new AncientFlight(pos -> -1).route(START, goal).isEmpty(), "sealed room");
      require(new AncientFlight(tunnel).escape(START, START.west()).isEmpty(), "escape must not require mining");

      ToIntFunction<BlockPos> air = pos -> tunnel.applyAsInt(pos) > 0 ? 0 : -1;
      List<BlockPos> escape = new AncientFlight(air).escape(START, START.east());
      checkPath(escape, air, START.west(19));
      require(!escape.contains(START.east()), "charge obstructs corridor");
      require(AncientFlight.canRetreat(escape, START.east(), 0.45), "viable retreat rejected");
      require(!AncientFlight.canRetreat(escape, START.east(), 0.1), "slow flight accepted");
      require(!AncientFlight.canRetreat(escape.subList(0, 6), START.east(), 0.45), "short tunnel accepted");
      Vec3 current = AncientFlight.center(START), velocity = Vec3.ZERO;
      List<Vec3> way = List.of(AncientFlight.center(START.west(10)), AncientFlight.center(START.west(10).north(10)));
      int ticks = 0, bend = 0;
      double drift = 0;
      while (current.distanceTo(way.getLast()) > 0.01) {
         if (bend == 0 && current.distanceTo(way.getFirst()) < 0.1) bend = 1;
         Vec3 next = AncientFlight.steer(current, velocity, way.subList(bend, 2), 0.45, false);
         require(next.length() <= 0.450001, "speed limit exceeded");
         require(next.distanceTo(velocity) <= 0.090001, "jerk");
         require(next.length() > 0.04 || ticks == 0 || current.distanceTo(way.getLast()) < 0.2, "stop on the way");
         drift = Math.max(drift, Math.min(Math.abs(current.z - way.getFirst().z), Math.abs(current.x - way.getLast().x)));
         current = current.add(next);
         velocity = next;
         require(++ticks < 90, "slow flight");
      }
      // Bends are rounded in the open. Next to a wall the pilot slows down on top of this.
      require(drift < 0.6, "wide bend: " + drift);
      float turn = 0, left = 170;
      for (int i = 0; i < 25; i++) {
         float next = AncientFlight.turn(turn, left, 0.5F, 28);
         require(Math.abs(next) <= 28 && Math.abs(next - turn) <= 11.21F, "jerky view");
         left -= turn = next;
      }
      require(Math.abs(left) < 0.5, "view is off by " + left);
      for (float angle : new float[]{-179, -55, -8, 0.1f, 7, 82, 180}) {
         turn = 0;
         left = angle;
         float camera = 179;
         for (int i = 0; i < 45; i++) {
            float next = AncientFlight.turn(turn, left, 0.3f, 10);
            require(Math.abs(next) <= 10 && Math.abs(next - turn) <= 2.001f, "abrupt mining turn");
            require(Math.abs(next) <= Math.abs(left) + 0.001f, "overshot target");
            float end = camera + next;
            require(Math.abs(AncientFlight.view(end, turn, next, 0) - camera) < 0.0001, "tick boundary snap");
            for (int frame = 1; frame <= 12; frame++) {
               float shown = AncientFlight.view(end, turn, next, frame / 12f);
               require((shown - camera) * Math.signum(angle) >= -0.0001, "camera reversed within a turn");
               require(Math.abs(shown - camera) <= 0.91, "single-frame jump");
               camera = shown;
            }
            require(camera == end, "camera did not reach tick rotation");
            left -= turn = next;
         }
         require(Math.abs(left) < 0.05f, "failed to settle on debris");
      }
      for (float speed : new float[]{-10, -3, 0, 3, 10}) {
         require(AncientFlight.view(30, speed, speed, 0.5f) == 30 - speed * 0.5f, "uneven constant turn");
      }
      checkLap(4, 0.9, 1.5);
      checkLap(20, 0.5, 8);
      require(new AncientFlight(pos -> -1).lap(START, START.west()).isEmpty(), "lap through a flooded crater");
      System.out.println("AncientFarm flight checks passed. Twenty blocks around a corner in " + ticks + " ticks.");
   }
}
