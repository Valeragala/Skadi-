package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.core.MinecraftContext;

import lombok.Generated;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class RotationStrategy implements MinecraftContext {
   private RotationStrategy.Speed rotationSpeed = RotationStrategy.Speed.SLOW;
   private boolean f_25112 = false;
   private boolean f_25113 = false;
   protected boolean f_25114 = false;
   protected Vec3 targetPosition;

   @Generated
   public boolean m_7463() {
      return this.f_25114;
   }

   /** Calculates yaw (x) and pitch (y) from the player to the target position. */
   public Vector2f getTargetRotation() {
      Vec3 eyePosition = f_11537.player.getEyePosition();
      Vec3 direction = this.targetPosition.subtract(eyePosition).normalize();
      float yaw = (float)Math.toDegrees(Math.atan2(-direction.x, direction.z));
      float pitch = -(float)Math.toDegrees(Math.asin(direction.y));
      return new Vector2f(yaw, pitch);
   }

   @Generated
   public void m_7464(boolean var1) {
      this.f_25114 = var1;
   }

   @Generated
   public Vec3 getTargetPosition() {
      return this.targetPosition;
   }

   public void setTargetPosition(Vec3 var1) {
      this.targetPosition = var1;
      this.f_25114 = false;
   }

   public void m_3874() {
   }

   @Generated
   public RotationStrategy.Speed getRotationSpeed() {
      return this.rotationSpeed;
   }

   public Vector2f calculateRotation(Vector2f var1, Vector2f var2) {
      return new Vector2f();
   }

   @Generated
   public boolean m_7468() {
      return this.f_25113;
   }

   public RotationStrategy(Vec3 var1) {
      this.targetPosition = var1;
   }

   @Generated
   public void setRotationSpeed(RotationStrategy.Speed var1) {
      this.rotationSpeed = var1;
   }

   public void m_1801() {
   }

   @Generated
   public void m_7470(boolean var1) {
      this.f_25113 = var1;
   }

   public Vector2f m_4621(Vector2f var1, Vector2f var2) {
      return new Vector2f();
   }

   @Generated
   public boolean m_2678() {
      return this.f_25112;
   }

   public RotationStrategy(Vec3 var1, RotationStrategy.Speed var2) {
      this.targetPosition = var1;
      this.rotationSpeed = var2;
   }

   @Generated
   public void m_7471(boolean var1) {
      this.f_25112 = var1;
   }

   public enum Speed {
      SLOW,
      MEDIUM,
      FAST;
   }
}
