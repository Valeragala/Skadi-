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

package baritone.utils;

import baritone.api.utils.input.Input;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;

public class PlayerMovementInput extends ClientInput {

    private final InputOverrideHandler handler;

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

        // LocalPlayer applies the sneaking-speed modifier when it consumes input.
        this.moveVector = movementVector(up, down, left, right);
        this.keyPresses = new net.minecraft.world.entity.player.Input(up, down, left, right, jumping, sneaking, sprinting);
    }

}
