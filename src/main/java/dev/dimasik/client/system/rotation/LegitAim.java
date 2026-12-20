package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.core.MinecraftContext;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

/**
 * Порт ротации "Legit" из Deluxe ({@code SmoothAuraRotation}): плавно доводит настоящую камеру
 * к ближайшей точке хитбокса после каждого движения мыши. Тихой ротации нет, поэтому
 * коррекция движения не нужна.
 */
public final class LegitAim implements MinecraftContext {
   private float yawVelocity;
   private float pitchVelocity;
   private float accumulatedYaw;
   private float accumulatedPitch;
   private long lastUpdateMillis;
   private LivingEntity lastTarget;

   public void reset() {
      this.yawVelocity = this.pitchVelocity = 0.0F;
      this.accumulatedYaw = this.accumulatedPitch = 0.0F;
      this.lastUpdateMillis = 0L;
      this.lastTarget = null;
   }

   public void apply(LivingEntity target) {
      LocalPlayer player = f_11537.player;
      if (target == null || player == null || f_11537.level == null) {
         return;
      }
      if (target != this.lastTarget) {
         // Deluxe сбрасывает наведение при смене цели.
         this.reset();
         this.lastTarget = target;
      }
      long now = System.currentTimeMillis();
      float dt = Math.max(1.0F, Math.min((float)(now - this.lastUpdateMillis), 100.0F)) / 50.0F;
      this.lastUpdateMillis = now;

      Vec3 eye = player.getEyePosition();
      AABB box = target.getBoundingBox().deflate(target.getBbWidth() * 0.25, target.getBbHeight() * 0.2, target.getBbWidth() * 0.25);
      Vec3 look = eye.add(Vec3.directionFromRotation(player.getXRot(), player.getYRot()).scale(eye.distanceTo(box.getCenter())));
      Vec3 point = new Vec3(
         Mth.clamp(look.x, box.minX, box.maxX),
         Mth.clamp(look.y, box.minY, box.maxY),
         Mth.clamp(look.z, box.minZ, box.maxZ)
      );
      Vector2f rotation = HitboxAimPoint.rotationTo(eye, point);
      float yawDelta = Mth.wrapDegrees(rotation.x - player.getYRot());
      float pitchDelta = rotation.y - player.getXRot();
      float fov = Mth.clamp((100.0F - (float)Math.hypot(yawDelta, pitchDelta)) / 25.0F, 0.0F, 1.0F);
      if (fov <= 0.0F) {
         return;
      }

      float yawTarget = Mth.clamp(yawDelta * 0.15F, -15.0F, 15.0F) * fov;
      float pitchTarget = Mth.clamp(pitchDelta * 0.15F, -5.0F, 5.0F) * fov;
      float blend = Mth.clamp(0.4F * dt, 0.0F, 1.0F);
      this.yawVelocity = this.yawVelocity + (yawTarget - this.yawVelocity) * blend;
      this.pitchVelocity = this.pitchVelocity + (pitchTarget - this.pitchVelocity) * blend;
      this.accumulatedYaw = this.accumulatedYaw + Mth.clamp(this.yawVelocity * dt, -Math.abs(yawDelta), Math.abs(yawDelta));
      this.accumulatedPitch = this.accumulatedPitch + Mth.clamp(this.pitchVelocity * dt, -Math.abs(pitchDelta), Math.abs(pitchDelta));
      float yawStep = RotationSensitivity.quantize(this.accumulatedYaw);
      float pitchStep = RotationSensitivity.quantize(this.accumulatedPitch);
      this.accumulatedYaw -= yawStep;
      this.accumulatedPitch -= pitchStep;
      player.setYRot(player.getYRot() + yawStep);
      player.setXRot(Mth.clamp(player.getXRot() + pitchStep, -90.0F, 90.0F));
      player.yRotO += yawStep;
      player.xRotO = Mth.clamp(player.xRotO + pitchStep, -90.0F, 90.0F);
   }
}
