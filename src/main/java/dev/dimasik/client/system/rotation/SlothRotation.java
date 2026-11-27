package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.world.EntityUtils3;

import dev.dimasik.client.system.rotation.RotationStrategy;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import java.util.Random;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class SlothRotation extends RotationStrategy {
   private float progress;
   private static final float f_31776 = 0.08F;
   private static final float f_31777 = 0.02F;
   private static final float f_31778 = 0.01F;
   private static final double f_31779 = 0.01;
   private static final double f_31780 = 0.5;
   private static final double f_31781 = 0.015;
   private static final double f_31782 = 0.3;
   private static final float f_31783 = 0.5F;
   private static final float f_31784 = 0.4F;
   private static final float f_31785 = 0.5F;
   private static final float f_31786 = 0.2F;
   private static final float f_31787 = 90.0F;
   private static final float f_31788 = 90.0F;
   private static final float f_31789 = 20.0F;
   private static final long f_31790 = 10000L;
   private static final float f_31791 = 375.0F;
   private static final float f_31792 = 3.14F;
   private static final double f_31793 = Math.PI;
   private static final float f_31794 = 7.23F;
   private static final long f_31795 = 10000L;
   private static final float f_31796 = 425.0F;
   private static final float f_31797 = 3.14F;
   private static final double f_31798 = Math.PI;
   private static final float f_31799 = 15.2F;

   public SlothRotation(Vec3 var1) {
      super(var1);
   }

   @Override
   public void m_1801() {
      this.progress = 0.0F;
   }

   @Override
   public Vector2f calculateRotation(Vector2f currentRotation, Vector2f targetRotation) {
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      double yawDelta = Mth.wrapDegrees(targetRotation.x - currentRotation.x);
      double pitchDelta = targetRotation.y - currentRotation.y;
      float progressIncrement = (f_31776 + ((float)Math.random() * f_31777 - f_31778)) * aura.m_1159().m_8768();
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
         yawJitter = (float)(Math.sin(System.currentTimeMillis() * f_31779) * f_31780);
         pitchJitter = (float)(Math.cos(System.currentTimeMillis() * f_31781) * f_31782);
         if (Math.abs(yawDelta) > 1.0 || Math.abs(pitchDelta) > 1.0) {
            yawJitter += ((float)Math.random() - f_31783) * f_31784;
            pitchJitter += ((float)Math.random() - f_31785) * f_31786;
         }
      }

      float maxYaw = f_31787;
      float maxPitch = f_31788;
      float randomSpeed = new Random().nextFloat(f_31789);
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
      float yawWaveTime = (float)(System.currentTimeMillis() % f_31790) / f_31791;
      float yawWave = (float)Math.sin(yawWaveTime * f_31792 * f_31793) * f_31794;
      yaw += !this.f_25114 ? yawWave : 0.0F;
      float pitchWaveTime = (float)(System.currentTimeMillis() % f_31795) / f_31796;
      float pitchWave = (float)Math.sin(pitchWaveTime * f_31797 * f_31798) * f_31799;
      pitch += !this.f_25114 ? pitchWave : 0.0F;
      return new Vector2f(EntityUtils3.m_1201(yaw), EntityUtils3.m_1201(pitch));
   }
}
