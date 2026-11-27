package dev.dimasik.client.system.movement;

import dev.dimasik.client.system.event.ClientEvent;
import net.minecraft.world.phys.Vec3;

public class AirStuckEvent implements ClientEvent {
   private Vec3 movement;

   public AirStuckEvent(Vec3 movement) {
      this.movement = movement;
   }

   public Vec3 movement() {
      return this.movement;
   }

   public void setMovement(Vec3 movement) {
      this.movement = movement;
   }
}
