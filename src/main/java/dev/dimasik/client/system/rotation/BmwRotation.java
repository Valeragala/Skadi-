package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.rotation.RotationStrategy;

import dev.dimasik.client.system.rotation.RotationSensitivity;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class BmwRotation extends RotationStrategy {
   private float progress;
   private static final float f_6781 = 0.08F;
   private static final float f_6782 = 0.02F;
   private static final float f_6783 = 0.01F;
   private static final float f_6784 = 0.01F;
   private static final double f_6785 = 0.001;
   private static final double f_6786 = 0.5;
   private static final double f_6787 = 0.0015;
   private static final double f_6788 = 0.3;
   private static final float f_6789 = 0.5F;
   private static final float f_6790 = 0.4F;
   private static final float f_6791 = 0.5F;
   private static final float f_6792 = 0.2F;
   private static final float f_6793 = 90.0F;
   private static final float f_6794 = 90.0F;
   private static final float f_6795 = 5.0F;
   private static final long f_6796 = 10000L;
   private static final float f_6797 = 375.0F;
   private static final float f_6798 = 3.14F;
   private static final double f_6799 = Math.PI;
   private static final float f_6800 = 7.23F;
   private static final float f_6801 = 0.083333336F;
   private static final long f_6802 = 10000L;
   private static final float f_6803 = 425.0F;
   private static final float f_6804 = 3.14F;
   private static final double f_6805 = Math.PI;
   private static final float f_6806 = 15.2F;
   private static final float f_6807 = 0.083333336F;

   @Override
   public Vector2f calculateRotation(Vector2f currentRotation, Vector2f targetRotation) {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      double yawDelta = Mth.wrapDegrees(targetRotation.x - currentRotation.x);
      double pitchDelta = targetRotation.y - currentRotation.y;
      float progressIncrement = (f_6781 + ((float)Math.random() * f_6782 - f_6783)) * f_6784;
      this.progress += progressIncrement;
      this.progress = Math.clamp(this.progress, 0.0F, 1.0F);
      float progress = this.progress;
      float yawJitter = 0.0F;
      float pitchJitter = 0.0F;
      LivingEntity target = DimasikClient.m_9057().m_9049().m_2801().m_3576().m_1114();
      if (f_11537.hitResult instanceof EntityHitResult hit && hit.getEntity() == target && !this.f_25114) {
         this.progress = 0.0F;
         progress = 0.0F;
      } else {
         yawJitter = (float)(Math.sin(System.currentTimeMillis() * f_6785) * f_6786);
         pitchJitter = (float)(Math.cos(System.currentTimeMillis() * f_6787) * f_6788);
         if (Math.abs(yawDelta) > 1.0 || Math.abs(pitchDelta) > 1.0) {
            yawJitter += ((float)Math.random() - f_6789) * f_6790;
            pitchJitter += ((float)Math.random() - f_6791) * f_6792;
         }
      }

      float maxYaw = f_6793;
      float maxPitch = f_6794;
      float randomSpeed = new Random().nextFloat(f_6795);
      double distance = Math.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
      if (distance == 0.0) {
         return new Vector2f(currentRotation.x, currentRotation.y);
      }

      double yawRatio = Math.abs(yawDelta / distance);
      double pitchRatio = Math.abs(pitchDelta / distance);
      double yawLimit = (maxYaw + randomSpeed) * yawRatio;
      double pitchLimit = (maxPitch + randomSpeed) * pitchRatio;
      float yawStep = (float)Math.max(Math.min(yawDelta, yawLimit), -yawLimit) + yawJitter;
      float pitchStep = (float)Math.max(Math.min(pitchDelta, pitchLimit), -pitchLimit) + pitchJitter;
      float yaw = currentRotation.x + yawStep * progress;
      float pitch = currentRotation.y + pitchStep * progress;
      float yawWaveTime = (float)(System.currentTimeMillis() % f_6796) / f_6797;
      float yawWave = (float)Math.sin(yawWaveTime * f_6798 * f_6799) * f_6800 * f_6801;
      yaw -= !this.f_25114 ? yawWave : 0.0F;
      float pitchWaveTime = (float)(System.currentTimeMillis() % f_6802) / f_6803;
      float pitchWave = (float)Math.sin(pitchWaveTime * f_6804 * f_6805) * f_6806 * f_6807;
      pitch += !this.f_25114 ? pitchWave : 0.0F;
      return new Vector2f(RotationSensitivity.quantizeDelta(yaw), RotationSensitivity.quantizeDelta(pitch));
   }

   public BmwRotation(Vec3 var1) {
      super(var1, RotationStrategy.Speed.FAST);
   }
}
