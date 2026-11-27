package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.rotation.RotationStrategy;
import dev.dimasik.client.system.combat.AutoTotemComponent;
import dev.dimasik.client.system.feature.RgExploitComponent;

import dev.dimasik.client.system.rotation.RotationSensitivity;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class FuntimeRotation extends RotationStrategy {
   private final RgExploitComponent f_11050;
   private final AutoTotemComponent f_11051;
   private static final float f_11059 = 15.0F;

   // ---- точка прицілювання в хітбоксі (нормалізовані зміщення) ----
   // fx/fz: -0.5..0.5 від ширини, fy: 0..1 від висоти
   private double fx, fy = 0.65, fz;
   private double goalX, goalY = 0.65, goalZ;
   private int retargetTicks;

   // ---- стан наведення ----
   private float yawVelocity;
   private float pitchVelocity;
   private float overshootYaw;
   private float overshootPitch;
   private float tremorYaw;
   private float tremorPitch;
   private float speedNoise = 1.0F;
   private LivingEntity lastTarget;

   private static double rnd() {
      return Math.random();
   }

   private void pickNewGoal() {
      // ширина/глибина: майже весь хітбокс, але ближче до центру частіше
      this.goalX = ((rnd() + rnd()) * 0.5 - 0.5) * 0.85;
      this.goalZ = ((rnd() + rnd()) * 0.5 - 0.5) * 0.85;
      // висота: від грудей до голови, іноді нижче (корпус/ноги)
      double r = rnd();
      if (r < 0.12) {
         this.goalY = 0.2 + rnd() * 0.25;
      } else if (r < 0.55) {
         this.goalY = 0.45 + rnd() * 0.25;
      } else {
         this.goalY = 0.7 + rnd() * 0.22;
      }
      this.retargetTicks = 5 + (int)(rnd() * 16);
   }

   @Override
   public Vector2f getTargetRotation() {
      LivingEntity target = DimasikClient.m_9057().m_9049().m_2801().m_3576().m_1114();

      // нова ціль -> одразу нова точка
      if (target != this.lastTarget) {
         this.lastTarget = target;
         this.pickNewGoal();
         this.fx = this.goalX;
         this.fy = this.goalY;
         this.fz = this.goalZ;
      }

      if (--this.retargetTicks <= 0) {
         this.pickNewGoal();
      }

      // плавно "пливемо" до нової точки + дрібний шум, а не стрибаємо
      double follow = 0.10 + rnd() * 0.08;
      this.fx += (this.goalX - this.fx) * follow + (rnd() - 0.5) * 0.02;
      this.fy += (this.goalY - this.fy) * follow + (rnd() - 0.5) * 0.02;
      this.fz += (this.goalZ - this.fz) * follow + (rnd() - 0.5) * 0.02;

      Vec3 aimPoint;
      if (target != null) {
         AABB box = target.getBoundingBox();
         double px = (box.minX + box.maxX) * 0.5 + this.fx * box.getXsize();
         double py = box.minY + this.fy * box.getYsize();
         double pz = (box.minZ + box.maxZ) * 0.5 + this.fz * box.getZsize();
         double margin = 0.05;
         px = Mth.clamp(px, box.minX + margin, box.maxX - margin);
         py = Mth.clamp(py, box.minY + margin, box.maxY - margin);
         pz = Mth.clamp(pz, box.minZ + margin, box.maxZ - margin);
         aimPoint = new Vec3(px, py, pz);
      } else {
         Vec3 jitter = new Vec3(
                 (rnd() - 0.5) * f_11537.player.getBbWidth() * 0.6,
                 (rnd() - 0.3) * f_11537.player.getBbHeight() * 0.5,
                 (rnd() - 0.5) * f_11537.player.getBbWidth() * 0.6
         );
         aimPoint = this.targetPosition.add(jitter);
      }

      Vec3 eye = f_11537.player.getEyePosition();
      Vec3 dir = aimPoint.subtract(eye).normalize();
      float yaw = (float)Math.toDegrees(Math.atan2(-dir.x, dir.z));
      float pitch = (float)Math.toDegrees(Math.asin(dir.y));
      return new Vector2f(yaw, -pitch);
   }

   @Override
   public Vector2f calculateRotation(Vector2f currentRotation, Vector2f targetRotation) {
      float currentYaw = currentRotation.x;
      float currentPitch = currentRotation.y;

      double yawDelta = Mth.wrapDegrees(targetRotation.x - currentYaw);
      double pitchDelta = targetRotation.y - currentPitch;

      // повільно змінюваний "темп" руки (0.8..1.2)
      this.speedNoise += (float)((rnd() - 0.5) * 0.08);
      this.speedNoise = Math.clamp(this.speedNoise, 0.8F, 1.2F);

      // коротка людська "переліт-корекція" на великих кутах
      double rawDist = Math.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
      if (rawDist > 20.0 && Math.abs(this.overshootYaw) < 0.1F && rnd() < 0.03) {
         this.overshootYaw = (float)Math.signum(yawDelta) * (1.0F + (float)rnd() * 3.0F);
         this.overshootPitch = (float)Math.signum(pitchDelta) * (0.3F + (float)rnd() * 1.0F);
      }
      yawDelta += this.overshootYaw;
      pitchDelta += this.overshootPitch;
      this.overshootYaw *= 0.8F;
      this.overshootPitch *= 0.8F;

      // мікротремор руки (низькочастотний шум)
      this.tremorYaw = this.tremorYaw * 0.85F + (float)((rnd() - 0.5) * 0.12);
      this.tremorPitch = this.tremorPitch * 0.85F + (float)((rnd() - 0.5) * 0.08);

      double distance = Math.sqrt(yawDelta * yawDelta + pitchDelta * pitchDelta);
      if (distance < 0.01) {
         return new Vector2f(currentYaw, currentPitch);
      }

      // ease-out: чим далі ціль, тим швидший рух, наближаючись - гальмуємо
      float gain = (0.30F + 0.15F * (float)Math.min(distance / 30.0, 1.0)) * this.speedNoise;
      float yawStep = (float)yawDelta * gain;
      float pitchStep = (float)pitchDelta * gain * 0.7F; // по вертикалі рука повільніша

      // обмеження швидкості зі збереженням напрямку руху
      float maxStep = (float)Math.clamp(distance * 0.5, 1.5, 45.0) * (0.85F + (float)rnd() * 0.3F);
      float stepLen = (float)Math.sqrt(yawStep * yawStep + pitchStep * pitchStep);
      if (stepLen > maxStep) {
         float k = maxStep / stepLen;
         yawStep *= k;
         pitchStep *= k;
      }

      // інерція
      this.yawVelocity = this.yawVelocity * 0.45F + yawStep * 0.55F;
      this.pitchVelocity = this.pitchVelocity * 0.45F + pitchStep * 0.55F;

      float maxYawMomentum = Math.abs((float)yawDelta) * 1.05F;
      float maxPitchMomentum = Math.abs((float)pitchDelta) * 1.05F;
      this.yawVelocity = Math.clamp(this.yawVelocity, -maxYawMomentum, maxYawMomentum);
      this.pitchVelocity = Math.clamp(this.pitchVelocity, -maxPitchMomentum, maxPitchMomentum);

      float yaw = currentYaw + this.yawVelocity + this.tremorYaw;
      float pitch = currentPitch + this.pitchVelocity + this.tremorPitch;

      pitch = Math.max(-90.0F, Math.min(90.0F, pitch));
      return new Vector2f(RotationSensitivity.quantizeDelta(yaw), RotationSensitivity.quantizeDelta(pitch));
   }

   public FuntimeRotation(Vec3 var1) {
      super(var1);
      this.f_11050 = new RgExploitComponent(1.0F, f_11059, 1.0F);
      this.f_11051 = new AutoTotemComponent();
      this.yawVelocity = 0.0F;
      this.pitchVelocity = 0.0F;
      this.retargetTicks = 0;
   }

   @Override
   public void m_3874() {
      this.f_11050.m_7967();
   }

   @Override
   public boolean m_2678() {
      return false;
   }
}