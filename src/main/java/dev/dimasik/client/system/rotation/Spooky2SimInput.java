package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.core.MinecraftContext;
import net.minecraft.world.entity.player.Input;

/**
 * Снимок ввода игрока для крит-симуляции spooky2 (порт SimulatedPlayerInput из
 * Relevant). Ввод берётся из последнего отправленного на сервер {@link Input},
 * как это делает {@code NoFallComponent}.
 */
public final class Spooky2SimInput implements MinecraftContext {
   public float movementForward;
   public float movementSideways;
   public boolean forward;
   public boolean backward;
   public boolean left;
   public boolean right;
   public boolean jumping;
   public boolean sprinting;
   public boolean sneaking;
   public boolean forceSafeWalk = false;

   public Spooky2SimInput(boolean forward, boolean backward, boolean left, boolean right,
                          boolean jumping, boolean sneaking, boolean sprinting) {
      this.forward = forward;
      this.backward = backward;
      this.left = left;
      this.right = right;
      this.jumping = jumping;
      this.sneaking = sneaking;
      this.sprinting = sprinting;
   }

   public void update() {
      if (this.forward != this.backward) {
         this.movementForward = this.forward ? 1.0F : -1.0F;
      } else {
         this.movementForward = 0.0F;
      }

      if (this.left == this.right) {
         this.movementSideways = 0.0F;
      } else {
         this.movementSideways = this.left ? 1.0F : -1.0F;
      }

      if (this.sneaking) {
         this.movementSideways *= 0.3F;
         this.movementForward *= 0.3F;
      }
   }

   public static Spooky2SimInput fromClientPlayer() {
      if (f_11537.player == null) {
         return new Spooky2SimInput(false, false, false, false, false, false, false);
      }
      Input input = f_11537.player.getLastSentInput();
      if (input == null) {
         return new Spooky2SimInput(false, false, false, false, false, false, false);
      }
      return new Spooky2SimInput(
            input.forward(),
            input.backward(),
            input.left(),
            input.right(),
            input.jump(),
            input.shift(),
            input.sprint()
      );
   }
}
