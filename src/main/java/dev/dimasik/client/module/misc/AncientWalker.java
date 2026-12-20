package dev.dimasik.client.module.misc;

import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.core.MinecraftContext;
import java.util.ArrayDeque;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static dev.dimasik.client.module.misc.AncientPilot.Result;

/** Feeds ordinary movement input to the player. Gravity, collision and jumping are handled by the game. */
final class AncientWalker implements MinecraftContext {
   private enum Task { TRAVEL, MINE, INSPECT }
   private final AncientPilot pilot;
   private final AncientSupplies supplies;
   private final LocalPlayer player;
   private final ClientLevel level;
   private final AncientWalk planner;
   private final ArrayDeque<BlockPos> path = new ArrayDeque<>();
   private BlockPos anchor, goal, bridge;
   private int stalled, attempts, placeAfter, commandTick = -1;
   private boolean sneak, jump, sprint;
   private int forward, left;

   AncientWalker(AncientPilot pilot, AncientSupplies supplies, LocalPlayer player, ClientLevel level) {
      this.pilot = pilot;
      this.supplies = supplies;
      this.player = player;
      this.level = level;
      planner = new AncientWalk(pilot::cost, this::floor);
   }

   private boolean floor(BlockPos pos) {
      if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
      var state = level.getBlockState(pos);
      return state.getFluidState().isEmpty() && !state.is(Blocks.MAGMA_BLOCK) && !state.is(Blocks.SOUL_SAND)
         && !state.is(Blocks.GRAVEL) && state.isCollisionShapeFullBlock(level, pos);
   }

   void reset() {
      commandTick = -1;
      path.clear();
      anchor = goal = bridge = null;
      stalled = attempts = 0;
   }

   List<BlockPos> remaining() {
      return List.copyOf(path);
   }

   void input(AuraEvent2 event) {
      if (commandTick != player.tickCount || player != f_11537.player || player.getAbilities().flying) return;
      event.m_7590(forward);
      event.m_7596(left);
      event.m_7587(forward > 0);
      event.m_7597(forward < 0);
      event.m_7599(left > 0);
      event.m_7594(left < 0);
      event.m_7604(jump);
      event.m_7592(sneak);
      event.m_7593(sprint);
   }

   private void move(Vec3 direction, boolean jump, boolean sneak, boolean run) {
      double yaw = Math.toRadians(player.getYRot());
      Vec3 unit = direction.multiply(1, 0, 1).normalize();
      forward = axis(unit.z * Math.cos(yaw) - unit.x * Math.sin(yaw));
      left = axis(unit.x * Math.cos(yaw) + unit.z * Math.sin(yaw));
      this.jump = jump;
      this.sneak = sneak;
      sprint = run && forward > 0 && left == 0;
      commandTick = player.tickCount;
   }

   private static int axis(double amount) {
      return amount > 0.3827 ? 1 : amount < -0.3827 ? -1 : 0;
   }

   List<BlockPos> escape(BlockPos charge) {
      return planner.escape(player.blockPosition(), charge);
   }

   boolean canRetreat(List<BlockPos> exit, BlockPos charge) {
      return player.onGround() && player.getAttributeValue(Attributes.MOVEMENT_SPEED) >= 0.099
         && AncientWalk.canRetreat(exit, charge);
   }

   void retreat(List<BlockPos> exit) {
      reset();
      anchor = player.blockPosition();
      path.addAll(exit);
   }

   Result flee(BlockPos charge) {
      if (path.isEmpty()) {
         pilot.watch(charge);
         return Result.ARRIVED;
      }
      return follow(true, false);
   }

   Result travel(BlockPos pos) {
      return navigate(pos, Task.TRAVEL);
   }

   Result inspect(BlockPos charge) {
      return navigate(charge, Task.INSPECT);
   }

   Result approachOre(BlockPos ore) {
      return navigate(ore, Task.MINE);
   }

   boolean standing() {
      // A ray can briefly reach the ore while sneaking over a gap. Finish that step before changing tasks.
      return player.onGround() && floor(player.blockPosition().below()) && player.tickCount >= placeAfter
         && (path.isEmpty() || reached(path.getFirst()));
   }

   private boolean miningSpot(BlockPos feet, BlockPos ore) {
      if (feet.below().equals(ore) || feet.equals(ore) || feet.above().equals(ore)) return false;
      return feet.distManhattan(ore) == 1 || feet.above().distManhattan(ore) == 1
         || feet.distSqr(ore) <= 36 && pilot.canMineFrom(feet, ore);
   }

   private Result navigate(BlockPos pos, Task task) {
      if (!pos.equals(goal)) {
         reset();
         pilot.stopDig();
         goal = pos;
      }
      if (anchor == null) {
         if (!player.onGround()) return ++stalled < 60 ? Result.MOVING : Result.BLOCKED;
         BlockPos feet = player.blockPosition();
         if (!floor(feet.below())) {
            // A pickup can finish while the player's centre is already past the lip of the last support.
            for (BlockPos base : BlockPos.betweenClosed(feet.offset(-1, -1, -1), feet.offset(1, -1, 1))) {
               if (supportsPlayer(base) && floor(base)) return center(base.above());
            }
            return Result.BLOCKED;
         }
         if (++attempts > 5) return Result.BLOCKED;
         anchor = feet;
         if (task == Task.INSPECT) {
            path.addAll(planner.inspect(anchor, pos));
         } else {
            Predicate<BlockPos> reached = task == Task.MINE ? cell -> miningSpot(cell, pos) : pos::equals;
            if (!reached.test(anchor)) {
               path.addAll(planner.route(anchor, pos, reached, supplies.blocks()));
               if (path.isEmpty()) return Result.BLOCKED;
            }
         }
      }
      Result result = follow(false, task != Task.INSPECT);
      if (result == Result.ARRIVED && task == Task.INSPECT) {
         pilot.watch(pos);
         return result;
      }
      if (result == Result.BLOCKED || result == Result.ARRIVED && (task == Task.MINE || !anchor.equals(pos))) {
         pilot.stopDig();
         path.clear();
         anchor = null;
         stalled = 0;
         return Result.MOVING;
      }
      return result;
   }

   private Result follow(boolean retreat, boolean modify) {
      while (!path.isEmpty() && reached(path.getFirst())) {
         anchor = path.removeFirst();
         stalled = 0;
      }
      if (path.isEmpty()) {
         if (!reached(anchor)) return center(anchor);
         return Result.ARRIVED;
      }
      BlockPos next = path.getFirst();
      Vec3 delta = Vec3.atBottomCenterOf(next).subtract(player.position());
      if (delta.horizontalDistance() > 2 || Math.abs(delta.y) > 2.5 || ++stalled > 90) return Result.BLOCKED;
      if (!player.onGround() && !floor(next.below())) {
         move(Vec3.ZERO, false, true, false);
         return Result.MOVING;
      }
      if (player.onGround()) {
         if (player.tickCount < placeAfter) {
            move(Vec3.ZERO, false, true, false);
            return Result.MOVING;
         }
         // Clear overhangs before edging out to place the support below them.
         for (BlockPos cell : AncientWalk.clearance(anchor, next)) {
            int cost = pilot.cost(cell);
            if (cost == 0) continue;
            if (!modify || cost < 0 || cost >= 8) return Result.BLOCKED;
            if (!reached(anchor)) return center(anchor);
            if (supportsPlayer(cell)) return Result.BLOCKED;
            stalled = 0;
            return pilot.digExposed(cell, next.getY() == anchor.getY() ? next : null);
         }
         if (!floor(next.below())) {
            if (!modify || !floor(anchor.below())) return Result.BLOCKED;
            return build(next);
         }
      }
      pilot.stopDig();
      Vec3 axis = Vec3.atLowerCornerOf(next.subtract(anchor)).multiply(1, 0, 1);
      // Keep looking back at the bridge instead of turning 180 degrees for each block.
      if (!next.equals(bridge)) {
         boolean tunnel = path.size() > 1 && pilot.cost(next.offset(next.subtract(anchor)).above()) > 0;
         pilot.face(tunnel ? axis.add(0, -0.45, 0) : axis, 0.23f, 10);
      }
      boolean up = next.getY() > anchor.getY() && player.getY() + 0.5 < next.getY();
      // Release the direction early enough for momentum to run out at corners and edges.
      Vec3 drift = player.getDeltaMovement().multiply(1, 0, 1);
      Vec3 wanted = delta.multiply(1, 0, 1);
      if (player.onGround()) {
         if ((!retreat || path.size() == 1) && !up && wanted.subtract(drift.scale(2)).horizontalDistance() < 0.18) wanted = Vec3.ZERO;
      } else if (wanted.horizontalDistance() < 0.18 || drift.dot(wanted) > wanted.lengthSqr() * 0.25) {
         wanted = Vec3.ZERO;
      }
      boolean edge = !retreat && !up && delta.y > -0.4 && delta.horizontalDistance() < 0.55
         && !floor(next.offset(next.subtract(anchor)).atY(next.getY() - 1));
      move(wanted, up && player.onGround(), edge, retreat);
      return Result.MOVING;
   }

   private boolean reached(BlockPos cell) {
      return player.onGround() && Math.abs(cell.getY() - player.getY()) < 0.1
         && Vec3.atBottomCenterOf(cell).subtract(player.position()).horizontalDistance() < 0.23;
   }

   private Result center(BlockPos cell) {
      if (++stalled > 90) return Result.BLOCKED;
      Vec3 to = Vec3.atBottomCenterOf(cell).subtract(player.position());
      move(to, false, true, false);
      return Result.MOVING;
   }

   boolean supportsPlayer(BlockPos pos) {
      return player.getBoundingBox().move(0, -0.08, 0).intersects(new AABB(pos));
   }

   /** Sneak to the lip for side placement. Walk onto the new support only after the world shows it. */
   private Result build(BlockPos next) {
      pilot.stopDig();
      BlockPos support = next.below();
      int slot = supplies.buildingSlot();
      if (slot < 0 || pilot.cost(support) != 0 || next.getY() < anchor.getY()) return Result.BLOCKED;
      boolean step = next.getY() > anchor.getY();
      BlockPos base = step ? support.below() : anchor.below();
      if (!floor(base)) return Result.BLOCKED;
      Direction side = Direction.getNearest(support.subtract(base), Direction.UP);
      Vec3 normal = Vec3.atLowerCornerOf(side.getUnitVec3i());
      Vec3 face = Vec3.atCenterOf(base).add(normal.scale(0.499));
      move(Vec3.ZERO, false, true, false);
      if (step && player.getBoundingBox().inflate(0.02).intersects(new AABB(support))) return center(anchor);
      if (!step) {
         bridge = next;
         Vec3 offset = player.position().subtract(face);
         Vec3 across = new Vec3(-normal.z, 0, normal.x);
         double lateral = offset.dot(across);
         double overhang = offset.dot(normal);
         if (overhang < 0.08) {
            pilot.face(normal.scale(-0.2).add(0, -1.9, 0), 0.3f, 10);
            // Settle after landing. Brake before the lip instead of relying on sneak to stop a jump.
            double drift = player.getDeltaMovement().dot(normal);
            if (player.getXRot() > 70 && overhang + 2 * drift < 0.08) {
               move(Math.abs(lateral) < 0.12 ? normal : normal.add(across.scale(-Math.signum(lateral))), false, true, false);
            }
            return Result.MOVING;
         }
         face = face.add(across.scale(Math.clamp(lateral, -0.3, 0.3)));
      }
      if (player.tickCount < placeAfter) return Result.MOVING;
      var hit = pilot.aim(base, face, slot);
      if (hit != null && hit.getDirection() == side) {
         placeAfter = player.tickCount + 4;
         if (f_11537.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            player.swing(InteractionHand.MAIN_HAND);
         }
      }
      return Result.MOVING;
   }
}
