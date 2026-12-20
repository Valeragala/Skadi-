package dev.dimasik.client.module.misc;

import dev.dimasik.client.system.combat.AimAssistEvent2;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class AncientPilot implements MinecraftContext {
   private static final Direction[] SIDES = Direction.values();
   /** A next route cell farther than this means that the server moved the player. */
   private static final double STEP = 2.0;
   /** Cells of the way that matter for bends and braking. */
   private static final int HORIZON = 12;
   /** Share of the open way flown per tick while its end is being dug. */
   private static final double DIG_PACE = 0.1;
   /** Ticks of drift that have to be free of walls at full speed, and the share of the speed that is used otherwise. */
   private static final double DRIFT = 5, CAREFUL = 0.4;
   private static final double[] FACE_OFFSETS = {0, -0.32, 0.32};
   enum Result { MOVING, ARRIVED, BLOCKED }
   private enum Purpose { TRAVEL, MINE, JOIN_LAP }

   private final LocalPlayer player;
   private final ClientLevel level;
   final AncientWalker walker;
   private final AncientFlight flight = new AncientFlight(this::cost);
   private final ArrayDeque<BlockPos> path = new ArrayDeque<>();
   private BlockPos destination;
   private BlockPos breaking;
   private Vec3 focus;
   private int digTicks, stalled, segments;
   private double lastDistance = Double.POSITIVE_INFINITY;
   private double leash = STEP;
   private Vec3 lastPosition, velocity = Vec3.ZERO;
   private float previousTurn, previousTilt, turn, tilt, renderedPartial;
   private int turnedAt = -1;
   /** How far along the crater wall the pilot looks for the next point. Larger values cut its bays. */
   private double lapReach;
   int pickaxe;
   boolean lively;

   AncientPilot(LocalPlayer player, ClientLevel level, AncientSupplies supplies, boolean walking) {
      this.player = player;
      this.level = level;
      walker = walking ? new AncientWalker(this, supplies, player, level) : null;
   }

   /** Ground mode only measures motion. The game applies all ground movement and gravity. */
   void beginTick() {
      if (turnedAt != player.tickCount - 1) turn = tilt = 0;
      Vec3 moved = lastPosition == null ? Vec3.ZERO : player.position().subtract(lastPosition);
      lastPosition = player.position();
      velocity = moved.length() > 1 ? Vec3.ZERO : moved;
      if (walker != null) return;
      var abilities = player.getAbilities();
      if (!abilities.flying && abilities.mayfly) {
         abilities.flying = true;
         player.onUpdateAbilities();
      }
      Vec3 rest = AncientFlight.approach(velocity, Vec3.ZERO, false);
      for (BlockPos pos : BlockPos.betweenClosed(player.getBoundingBox().expandTowards(rest.scale(2)))) {
         if (!level.getFluidState(pos).isEmpty()) rest = Vec3.ZERO;
      }
      // Staying grounded cancels vanilla flight on the next tick.
      player.setDeltaMovement(rest.x, player.onGround() ? 0.08 : rest.y, rest.z);
   }

   double speed() {
      return Math.clamp(player.getAbilities().getFlyingSpeed() * 9.0, 0.1, 0.55);
   }

   int cost(BlockPos pos) {
      if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) || !level.hasChunkAt(pos)) return -1;
      var state = level.getBlockState(pos);
      if (!state.getFluidState().isEmpty()) return -1;
      if (state.isAir()) return 0;
      if (state.is(Blocks.ANCIENT_DEBRIS)) return 8;
      if (state.is(Blocks.NETHERRACK) || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL)
         || state.is(Blocks.GRAVEL) || state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)
         || state.is(Blocks.BASALT) || state.is(Blocks.BLACKSTONE) || state.is(Blocks.CRIMSON_NYLIUM)
         || state.is(Blocks.WARPED_NYLIUM) || state.is(Blocks.MAGMA_BLOCK)) {
         for (Direction dir : SIDES) {
            BlockPos neighbour = pos.relative(dir);
            if (!level.hasChunkAt(neighbour) || !level.getFluidState(neighbour).isEmpty()) return -1;
         }
         return state.is(Blocks.NETHERRACK) ? 1 : 3;
      }
      return -1;
   }

   void reset() {
      stopDig();
      if (walker != null) walker.reset();
      path.clear();
      destination = null;
      segments = 0;
      resetProgress();
   }

   private void resetProgress() {
      stalled = 0;
      lastDistance = Double.POSITIVE_INFINITY;
      leash = STEP;
   }

   boolean ownsDig(MultiPlayerGameMode mode) {
      return breaking != null && player == f_11537.player && mode != null && mode.isDestroying()
         && breaking.equals(((MultiPlayerGameModeMixin)mode).skadi$getDestroyBlockPos());
   }

   void stopDig() {
      if (ownsDig(f_11537.gameMode)) f_11537.gameMode.stopDestroyBlock();
      breaking = null;
      focus = null;
      digTicks = 0;
   }

   BlockPos highlight() {
      return breaking != null ? breaking : path.peekFirst();
   }

   List<BlockPos> remainingPath() {
      return walker == null ? List.copyOf(path) : walker.remaining();
   }

   boolean onLap() {
      return destination == null && !path.isEmpty();
   }

   /** Join at the next unvisited section, then follow the wall without cutting across the crater. */
   Result cruise(Deque<BlockPos> lap, BlockPos center) {
      if (!isNear(lap.getFirst())) {
         return travel(lap.getFirst(), Purpose.JOIN_LAP) == Result.BLOCKED ? Result.BLOCKED : Result.MOVING;
      }
      if (destination != null) reset();
      leash = lapReach + STEP;
      while (lap.size() > 1) {
         BlockPos passed = lap.removeFirst();
         if (isNear(lap.getFirst())) {
            resetProgress();
            leash = lapReach + STEP;
            continue;
         }
         lap.addFirst(passed);
         break;
      }
      path.clear();
      lap.stream().limit(HORIZON).forEach(path::add);
      Result result = follow(false, false);
      Vec3 wall = player.position().subtract(Vec3.atCenterOf(center)).multiply(1, 0, 1).normalize();
      // The tangent follows the continuous arc, independent of voxel steps and lookahead changes.
      if (wall.lengthSqr() > 0) face(wall.add(-wall.z * 0.8, -0.28, wall.x * 0.8), 0.18f, 7);
      return result;
   }

   private boolean isNear(BlockPos cell) {
      return player.position().distanceTo(AncientFlight.center(cell)) <= lapReach && isClear(player.position(), cell);
   }

   List<BlockPos> lap(BlockPos charge) {
      List<BlockPos> lap = flight.lap(charge, player.blockPosition());
      lapReach = Math.clamp(lap.size() / 20.0, 1, 3);
      return lap;
   }

   Result travel(BlockPos goal) {
      if (walker != null) return walker.travel(goal);
      return travel(goal, Purpose.TRAVEL);
   }

   private Result travel(BlockPos goal, Purpose purpose) {
      if (!goal.equals(destination)) {
         reset();
         destination = goal;
      }
      if (path.isEmpty()) {
         BlockPos start = player.blockPosition();
         if (!start.equals(goal)) {
            if (++segments > 8) return Result.BLOCKED;
            switch (purpose) {
               case TRAVEL -> path.addAll(flight.route(start, goal));
               case JOIN_LAP -> path.addAll(flight.airRoute(start, goal));
               case MINE -> path.addAll(flight.approachOre(start, goal, feet -> canMineFrom(feet, goal)));
            }
            if (path.isEmpty() && !(purpose == Purpose.MINE && canMineFrom(start, goal))) return Result.BLOCKED;
         }
         path.addFirst(start);
      }
      cutCorners();
      Result step = follow(false, purpose != Purpose.JOIN_LAP);
      if (breaking == null) {
         Vec3 eye = player.getEyePosition(), center = Vec3.atCenterOf(goal);
         if (purpose == Purpose.MINE && trace(goal, eye, center, 9) != null) face(center.subtract(eye), 0.24f, 9);
         else faceForward();
      }
      if (step == Result.BLOCKED && segments < 8 && digTicks < 800) {
         // A falling block, fluid update or server correction invalidated the planned segment.
         stopDig();
         path.clear();
         resetProgress();
         return Result.MOVING;
      }
      if (step == Result.ARRIVED && purpose == Purpose.MINE) return Result.MOVING;
      return step == Result.ARRIVED && !player.blockPosition().equals(goal) ? Result.MOVING : step;
   }

   /** Leaves the burning charge as fast as the flight allows, then turns around to it. */
   Result flee(BlockPos charge) {
      if (walker != null) return walker.flee(charge);
      cutCorners();
      Result result = follow(true, false);
      if (result == Result.ARRIVED) watch(charge);
      else faceForward();
      return result;
   }

   void watch(BlockPos pos) {
      face(Vec3.atCenterOf(pos).subtract(player.getEyePosition()), 0.2f, 9);
   }

   boolean lookingDown() {
      if (player.getXRot() >= 89) return true;
      face(new Vec3(0, -1, 0), 0.3f, 10);
      return false;
   }

   private void faceForward() {
      if (path.isEmpty()) return;
      Vec3 way = AncientFlight.center(path.getFirst()).subtract(player.position());
      // Short and vertical legs are no reason to turn.
      if (way.horizontalDistance() < 1) return;
      face(new Vec3(way.x, Math.clamp(way.y, -way.horizontalDistance(), way.horizontalDistance()) * 0.6, way.z), 0.2f, 10);
   }

   private void cutCorners() {
      while (path.size() > 1) {
         BlockPos corner = path.removeFirst();
         if (!isClear(player.position(), path.getFirst())) {
            path.addFirst(corner);
            return;
         }
         resetProgress();
         leash = player.position().distanceTo(AncientFlight.center(path.getFirst())) + STEP;
      }
   }

   /** True when nothing but air lies on the straight way of the player's box to the cell. */
   private boolean isClear(Vec3 from, BlockPos cell) {
      Vec3 way = AncientFlight.center(cell).subtract(from);
      AABB body = player.getBoundingBox().move(from.subtract(player.position())).inflate(0.05);
      int steps = Mth.ceil(way.length() / 0.25);
      for (int i = 1; i <= steps; i++) {
         AABB box = body.move(way.scale((double)i / steps));
         for (BlockPos pos : BlockPos.betweenClosed(box)) if (cost(pos) != 0) return false;
      }
      return true;
   }

   List<BlockPos> escape(BlockPos tnt) {
      return walker == null ? flight.escape(player.blockPosition(), tnt) : walker.escape(tnt);
   }

   boolean canRetreat(List<BlockPos> route, BlockPos tnt) {
      return walker == null ? AncientFlight.canRetreat(route, tnt, speed()) : walker.canRetreat(route, tnt);
   }

   void retreat(List<BlockPos> route) {
      reset();
      if (walker == null) path.addAll(route);
      else walker.retreat(route);
   }

   /** Flies to the end of the open part of the path, and meanwhile digs the block behind it. */
   private Result follow(boolean escaping, boolean allowDig) {
      while (!path.isEmpty() && player.position().distanceTo(AncientFlight.center(path.getFirst())) < 0.1) {
         path.removeFirst();
         resetProgress();
      }
      if (path.isEmpty()) {
         stopDig();
         return Result.ARRIVED;
      }
      double distance = player.position().distanceTo(AncientFlight.center(path.getFirst()));
      if (distance > leash) return Result.BLOCKED;
      List<BlockPos> open = new ArrayList<>();
      BlockPos wall = null;
      boolean upper = false;
      for (BlockPos cell : path) {
         int feet = cost(cell), head = cost(cell.above());
         if (feet < 0 || head < 0 || !allowDig && feet + head > 0) break;
         if (feet + head > 0) {
            upper = head > 0;
            wall = upper ? cell.above() : cell;
            break;
         }
         open.add(cell);
         if (open.size() == HORIZON) break;
      }
      // Aiming near the seam between the two blocks of a step saves the view from nodding at every block.
      Vec3 point = wall == null ? null : Vec3.atCenterOf(wall).add(0, upper ? -0.3 : 0.3, 0);
      if (open.isEmpty()) return wall == null ? Result.BLOCKED : dig(wall, point);
      if (wall != null && trace(wall, point) != null) {
         if (dig(wall, point) == Result.BLOCKED) return Result.BLOCKED;
         // Following the digging at its own pace keeps the flight going without a stop at every block.
         lastDistance = Double.POSITIVE_INFINITY;
      } else {
         stopDig();
      }
      List<Vec3> way = straighten(open);
      stalled = distance < lastDistance - 0.01 ? 0 : stalled + 1;
      lastDistance = distance;
      if (stalled > 20) return Result.BLOCKED;
      double speed = breaking == null ? speed() : Math.min(speed(), DIG_PACE * length(way));
      Vec3 next = AncientFlight.steer(player.position(), velocity, way, speed, escaping);
      // The flight drifts on while it changes direction. Slow down where that would end in a wall.
      if (!isFree(next.scale(DRIFT))) next = AncientFlight.steer(player.position(), velocity, way, speed * CAREFUL, escaping);
      player.setDeltaMovement(next);
      return Result.MOVING;
   }

   private boolean isFree(Vec3 move) {
      AABB body = player.getBoundingBox().deflate(0.01);
      for (int i = 1; i <= 4; i++) {
         for (BlockPos pos : BlockPos.betweenClosed(body.move(move.scale(i / 4.0)))) if (cost(pos) != 0) return false;
      }
      return true;
   }

   /** The bends that remain when the cells are flown through in straight lines. */
   private List<Vec3> straighten(List<BlockPos> cells) {
      List<Vec3> way = new ArrayList<>();
      way.add(AncientFlight.center(cells.getFirst()));
      for (int i = 1; i < cells.size(); i++) {
         if (i + 1 == cells.size() || !isClear(way.getLast(), cells.get(i + 1))) way.add(AncientFlight.center(cells.get(i)));
      }
      return way;
   }

   private double length(List<Vec3> way) {
      double length = player.position().distanceTo(way.getFirst());
      for (int i = 1; i < way.size(); i++) length += way.get(i).distanceTo(way.get(i - 1));
      return length;
   }

   Result mine(BlockPos pos) {
      if (walker != null && (!walker.standing() || walker.supportsPlayer(pos))) return walker.approachOre(pos);
      Vec3 point = visiblePoint(pos);
      if (walker != null) {
         if (point == null) return walker.approachOre(pos);
         walker.reset();
         return dig(pos, point);
      }
      if (point == null) return travel(pos, Purpose.MINE);
      if (destination != null) reset();
      return dig(pos, point);
   }

   boolean canMineFrom(BlockPos feet, BlockPos pos) {
      Vec3 origin = walker == null ? AncientFlight.center(feet) : Vec3.atBottomCenterOf(feet);
      Vec3 eye = origin.add(0, player.getEyeHeight(), 0);
      return trace(pos, eye, Vec3.atCenterOf(pos), player.blockInteractionRange() - 0.6) != null;
   }

   /** Keep the same aim while braking. If the centre is hidden, sample the exposed parts of the near faces. */
   private Vec3 visiblePoint(BlockPos pos) {
      Vec3 eye = player.getEyePosition(), center = Vec3.atCenterOf(pos);
      if (center.distanceTo(eye) > player.blockInteractionRange() + 0.87) return null;
      if (pos.equals(breaking) && focus != null && trace(pos, focus) != null) return focus;
      if (trace(pos, center) != null) return center;
      Vec3 offset = eye.subtract(center);
      Vec3 best = null;
      double score = Double.NEGATIVE_INFINITY;
      for (Direction side : SIDES) {
         Vec3 normal = Vec3.atLowerCornerOf(side.getUnitVec3i());
         if (offset.dot(normal) <= 0.5) continue;
         Vec3 face = center.add(normal.scale(0.49));
         for (double u : FACE_OFFSETS) for (double v : FACE_OFFSETS) {
            Vec3 point = switch (side.getAxis()) {
               case X -> face.add(0, u, v);
               case Y -> face.add(u, 0, v);
               case Z -> face.add(u, v, 0);
            };
            double value = point.subtract(eye).normalize().dot(player.getLookAngle()) - 2 * (u * u + v * v);
            if (value > score && trace(pos, point) != null) {
               best = point;
               score = value;
            }
         }
      }
      return best;
   }

   Result dig(BlockPos pos) {
      return dig(pos, Vec3.atCenterOf(pos));
   }

   Result digExposed(BlockPos pos, BlockPos tunnelFeet) {
      if (tunnelFeet != null) {
         Vec3 seam = Vec3.atCenterOf(pos).add(0, pos.equals(tunnelFeet) ? 0.3 : -0.3, 0);
         if (trace(pos, seam) != null) return dig(pos, seam);
      }
      Vec3 point = visiblePoint(pos);
      return point == null ? Result.BLOCKED : dig(pos, point);
   }

   private Result dig(BlockPos pos, Vec3 point) {
      if (!pos.equals(breaking)) {
         stopDig();
         breaking = pos;
      }
      if (++digTicks > 800 || cost(pos) <= 0) return Result.BLOCKED;
      if (trace(pos, point) == null) return Result.BLOCKED;
      focus = point;
      BlockHitResult hit = aim(pos, point, pickaxe);
      if (hit != null && (!level.getBlockState(pos).is(Blocks.ANCIENT_DEBRIS) || velocity.length() < 0.12)
         && f_11537.gameMode.continueDestroyBlock(pos, hit.getDirection())) {
         player.swing(InteractionHand.MAIN_HAND);
      }
      return Result.MOVING;
   }

   private BlockHitResult trace(BlockPos pos, Vec3 point) {
      return trace(pos, player.getEyePosition(), point, player.blockInteractionRange());
   }

   private BlockHitResult trace(BlockPos pos, Vec3 eye, Vec3 point, double reach) {
      if (eye.distanceTo(point) > reach + 1.74) return null;
      var hit = level.clip(new ClipContext(eye, point, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
      return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)
         && hit.getLocation().distanceToSqr(eye) <= reach * reach ? hit : null;
   }

   /** The server knows the view of the last tick, so only what that view already points at can be used. */
   BlockHitResult aim(BlockPos pos, Vec3 point, int slot) {
      Vec3 eye = player.getEyePosition();
      double reach = player.blockInteractionRange();
      var hit = trace(pos, eye, eye.add(player.getLookAngle().scale(reach)), reach);
      // A stable pickaxe hit inside the face is enough. Placement still needs the requested side.
      boolean hold = lively && hit != null && pos.equals(breaking) && velocity.lengthSqr() < 0.01
         && Math.hypot(turn, tilt) < 2 && hit.getLocation().distanceToSqr(Vec3.atCenterOf(pos)) < 0.39;
      if (!hold) face(point.subtract(eye), 0.3f, 10, true);
      if (player.getInventory().getSelectedSlot() != slot) {
         player.getInventory().setSelectedSlot(slot);
         return null;
      }
      return hit != null && trace(pos, eye, eye.add(player.getLookAngle().scale(reach)), reach) != null ? hit : null;
   }

   void face(Vec3 direction, float share, float limit) {
      face(direction, share, limit, false);
   }

   private void face(Vec3 direction, float share, float limit, boolean precise) {
      float left = direction.horizontalDistance() < 0.05 ? 0
         : Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-direction.x, direction.z)) - player.getYRot());
      if (Math.abs(left) > 170 && left * turn < 0) left -= Math.copySign(360f, left);
      float up = (float)-Math.toDegrees(Math.atan2(direction.y, direction.horizontalDistance())) - player.getXRot();
      if (lively && !precise && Math.hypot(left, up) < 0.8 && Math.hypot(turn, tilt) < 0.6) return;
      previousTurn = turn;
      previousTilt = tilt;
      if (lively) {
         var step = AncientFlight.sweep(turn, tilt, left, up, share, limit);
         turn = step.yaw();
         tilt = step.pitch();
      } else {
         turn = AncientFlight.turn(turn, left, share, limit);
         tilt = AncientFlight.turn(tilt, up, share, limit * 0.75f);
      }
      float pitch = Math.clamp(player.getXRot() + tilt, -90, 90);
      tilt = pitch - player.getXRot();
      player.setYRot(player.getYRot() + turn);
      player.setXRot(pitch);
      turnedAt = player.tickCount;
      renderedPartial = 0;
   }

   /** Interpolate before Camera.setRotation. Rendering must never rewind the player's tick rotation. */
   void look(AimAssistEvent2 event, float partial) {
      if (turnedAt != player.tickCount) return;
      // A second render pass can supply an earlier fraction for the same player tick.
      renderedPartial = Math.max(renderedPartial, partial);
      event.m_6349(AncientFlight.view(event.m_6348(), previousTurn, turn, renderedPartial));
      event.m_6350(AncientFlight.view(event.m_6351(), previousTilt, tilt, renderedPartial));
   }
}
