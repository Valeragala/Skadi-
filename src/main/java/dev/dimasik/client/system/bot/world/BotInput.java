package dev.dimasik.client.system.bot.world;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.phys.Vec2;

public final class BotInput extends ClientInput {
   public float movementForward;
   public float movementSideways;

   @Override
   public void tick() {
      this.movementForward = axis(this.keyPresses.forward(), this.keyPresses.backward());
      this.movementSideways = axis(this.keyPresses.left(), this.keyPresses.right());
      Vec2 movement = new Vec2(this.movementSideways, this.movementForward);
      this.moveVector = movement.lengthSquared() > 0.0F ? movement.normalized() : Vec2.ZERO;
   }

   private static float axis(boolean positive, boolean negative) {
      return positive == negative ? 0.0F : (positive ? 1.0F : -1.0F);
   }
}
