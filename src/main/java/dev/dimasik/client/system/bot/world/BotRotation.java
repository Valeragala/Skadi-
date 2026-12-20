package dev.dimasik.client.system.bot.world;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record BotRotation(float yaw, float pitch) {
   public static final BotRotation ZERO = new BotRotation(0.0F, 0.0F);

   public BotRotation(float yaw, float pitch) {
      this.yaw = yaw;
      this.pitch = Mth.clamp(pitch, -90.0F, 90.0F);
   }

   public Vec3 getDirection() {
      return Vec3.directionFromRotation(this.pitch, this.yaw);
   }

   public Vec3 int202() {
      return this.getDirection();
   }
}
