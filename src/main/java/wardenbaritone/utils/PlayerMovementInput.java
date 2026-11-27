/*
 * This file is part of Baritone.
 *
 * Baritone is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Baritone is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Baritone.  If not, see <https://www.gnu.org/licenses/>.
 */

package wardenbaritone.utils;

import baritone.api.utils.input.Input;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import wardenbaritone.pathing.movement.movements.MovementTraverse;
import baritone.api.utils.interfaces.IGoalRenderPos;

public class PlayerMovementInput extends ClientInput {

    private final InputOverrideHandler handler;
    private final WalkingVariation variation = new WalkingVariation();
    private WalkingVariation.Step walkingStep = WalkingVariation.Step.NONE;

    public boolean prefersWalking() {
        return walkingStep.walk();
    }

    PlayerMovementInput(InputOverrideHandler handler) {
        this.handler = handler;
    }

    private static Vec2 movementVector(boolean up, boolean down, boolean left, boolean right) {
        float forward = (up ? 1.0F : 0.0F) - (down ? 1.0F : 0.0F);
        float sideways = (left ? 1.0F : 0.0F) - (right ? 1.0F : 0.0F);
        return new Vec2(sideways, forward).normalized();
    }

    @Override
    public void tick() {
        boolean up = handler.isInputForcedDown(Input.MOVE_FORWARD);
        boolean down = handler.isInputForcedDown(Input.MOVE_BACK);
        boolean left = handler.isInputForcedDown(Input.MOVE_LEFT);
        boolean right = handler.isInputForcedDown(Input.MOVE_RIGHT);
        boolean jumping = handler.isInputForcedDown(Input.JUMP);
        boolean sneaking = handler.isInputForcedDown(Input.SNEAK);
        boolean sprinting = handler.isInputForcedDown(Input.SPRINT);

        var mc = Minecraft.getInstance();
        boolean eligible = up && !down && !left && !right && !sneaking && !jumping
                && ordinaryTravel(mc);
        walkingStep = variation.tick(eligible, mc.player != null && mc.player.onGround());
        if (walkingStep.pause()) up = down = left = right = false;
        if (walkingStep.walk()) sprinting = false;
        jumping |= walkingStep.jump();
        if (walkingStep.swing()) mc.player.swing(InteractionHand.MAIN_HAND);
        // LocalPlayer applies the sneaking-speed modifier when it consumes input.
        this.moveVector = movementVector(up, down, left, right);
        this.keyPresses = new net.minecraft.world.entity.player.Input(up, down, left, right, jumping, sneaking, sprinting);
    }

    private boolean ordinaryTravel(Minecraft mc) {
        var player = mc.player;
        if (player == null || mc.level == null || mc.gui.screen() != null || player.isUsingItem()
                || player.isInWater() || player.isInLava() || player.isFallFlying() || player.onClimbable()
                || player.isPassenger() || handler.isInputForcedDown(Input.CLICK_LEFT)
                || handler.isInputForcedDown(Input.CLICK_RIGHT)) return false;
        var pathing = handler.baritone.getPathingBehavior();
        var executor = pathing.getCurrent();
        if (executor == null) return false;
        var movements = executor.getPath().movements();
        int position = executor.getPosition();
        if (position < 0 || position >= movements.size()) return false;
        var movement = movements.get(position);
        if (!(movement instanceof MovementTraverse) || movement.getSrc().getY() != movement.getDest().getY()) return false;
        if (pathing.getGoal() instanceof IGoalRenderPos goal) {
            var target = goal.getGoalPos();
            if (player.distanceToSqr(target.getX() + 0.5, target.getY(), target.getZ() + 0.5) < 9.0) return false;
        }
        double dx = movement.getDest().getX() + 0.5 - player.getX();
        double dz = movement.getDest().getZ() + 0.5 - player.getZ();
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        if (Math.abs(Mth.wrapDegrees(desiredYaw - player.getYRot())) > 25.0F) return false;
        int floorY = movement.getSrc().getY();
        double radians = Math.toRadians(player.getYRot());
        // Keep optional actions on level, supported travel with enough room for a jump.
        for (int ahead = 0; ahead <= 2; ahead++) {
            BlockPos feet = BlockPos.containing(player.getX() - Math.sin(radians) * ahead,
                    floorY, player.getZ() + Math.cos(radians) * ahead);
            var floor = mc.level.getBlockState(feet.below());
            if (!floor.isCollisionShapeFullBlock(mc.level, feet.below()) || floor.is(Blocks.MAGMA_BLOCK)) return false;
            for (int height = 0; height <= 2; height++) {
                var at = feet.above(height);
                var state = mc.level.getBlockState(at);
                if (!state.getCollisionShape(mc.level, at).isEmpty() || !state.getFluidState().isEmpty()) return false;
            }
        }
        return true;
    }

}
