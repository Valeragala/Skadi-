package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.combat.AimbotEvent;
import dev.dimasik.client.system.combat.AimAssistEvent2;
import dev.dimasik.client.system.combat.AimAssistEvent4;

import dev.dimasik.client.system.core.AutoJoinerProfile;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AiAimbotEvent;

import dev.dimasik.client.system.rotation.FuntimeSnapRotation;
import dev.dimasik.client.system.aura.AuraEvent;
import dev.dimasik.client.system.aura.AuraEvent3;
import dev.dimasik.client.system.rotation.RotationRegistry;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.Aura;
import lombok.Generated;
import net.minecraft.util.Mth;
import org.joml.Vector2f;
import net.minecraft.world.phys.Vec3;

public class RotationManager extends AutoJoinerProfile {
   private final Vector2f previousInterpolatedRotation = new Vector2f();
   private final Vector2f interpolatedRotation = new Vector2f();
   private final Vector2f requestedRotation = new Vector2f();
   private final Vector2f cameraRotation = new Vector2f();
   private final Vector2f calculatedRotation = new Vector2f();
   private final AhEvent2<AimbotEvent> aimbotListener = this::onAimbotEvent;
   private RotationStrategy activeStrategy = null;
   private final AhEvent2<AimAssistEvent2> inputRotationListener = this::onInputRotation;
   private final AhEvent2<AimAssistEvent4> rotationInputListener = this::onRotationInput;
   private final AhEvent2<AhEvent3> tickListener = new AhEvent2<AhEvent3>() {
      @Override
      public int m_1780() {
         return -1;
      }

      public void m_1781(AhEvent3 var1) {
         RotationManager.this.onTick(var1);
      }
   };
   private final AhEvent2<AiAimbotEvent> aiAimbotListener = new AhEvent2<AiAimbotEvent>() {
      public void m_1781(AiAimbotEvent var1) {
         RotationManager.this.onAiAimbotEvent(var1);
      }

      @Override
      public int m_1780() {
         return -1;
      }
   };
   private final AhEvent2<AuraEvent> auraListener = new AhEvent2<AuraEvent>() {
      public void m_1781(AuraEvent var1) {
         RotationManager.this.onAuraEvent(var1);
      }

      @Override
      public int m_1780() {
         return -1;
      }
   };
   private int f_7497 = -1;
   private int f_7498;
   private static final float f_7499 = 0.5F;
   private static final float f_7500 = 0.5F;
   private static final float f_7501 = 5.0F;
   private static final float f_7502 = 5.0F;
   private static final float f_7503 = 5.0F;
   private static final String f_7504 = "FuntimeSnap";
   private static final float f_7505 = 0.15F;
   private static final float f_7506 = 0.15F;
   private static final float f_7507 = -90.0F;
   private static final float f_7508 = 90.0F;
   private static final float f_7509 = 0.15F;
   private static final float f_7510 = 0.15F;
   private static final float f_7511 = -90.0F;
   private static final float f_7512 = 90.0F;

   @Generated
   public Vector2f getInterpolatedRotation() {
      return this.interpolatedRotation;
   }

   @Generated
   public Vector2f getPreviousInterpolatedRotation() {
      return this.previousInterpolatedRotation;
   }

   public void onTick(AhEvent3 var1) {
      var registry = DimasikClient.m_9057().m_9049().m_2813();
      var zenith = registry.getZenithRotation();
      var aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      if (aura != null && aura.m_776() && aura.usesZenithRotation() && f_11537.player != null && f_11537.level != null) {
         var angles = this.activeStrategy == null
               ? new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot()) : this.calculatedRotation;
         zenith.sample(angles, aura.m_1114(), aura.zenithHoldFraction());
      } else {
         zenith.resetContext();
      }
      this.previousInterpolatedRotation.set(this.interpolatedRotation);
      this.interpolatedRotation.x = this.interpolatedRotation.x + (this.requestedRotation.x - this.interpolatedRotation.x) * f_7499;
      this.interpolatedRotation.y = this.interpolatedRotation.y + (this.requestedRotation.y - this.interpolatedRotation.y) * f_7500;
      if (this.isFuntimeSnapActive()) {
         this.updateActiveRotation();
      } else {
         this.updateStrategy(RotationStrategy.Speed.SLOW, 2);
      }
   }

   public void onAimbotEvent(AimbotEvent event) {
      if (event.m_1581() || f_11537.player == null || f_11537.level == null) {
         return;
      }
      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      MainBLTestRotation mainBl = registry.getMainBLTestRotation();
      if (registry.getActiveRotation() == mainBl && mainBl.getTargetPosition() != null) {
         Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
         if (aura != null && aura.m_776() && aura.isMainBlAttackReady()) {
            Vec3 eye = event.m_7399().add(0.0, f_11537.player.getEyeHeight(), 0.0);
            Vector2f rotation = mainBl.attackRotation(new Vector2f(event.m_7396(), event.m_7397()), eye);
            this.applyMovementRotation(event, mainBl, rotation);
         }
         return;
      }
      FuntimeSnapRotation funtimeSnap = registry.getFuntimeSnapRotation();
      if (registry.getActiveRotation() != funtimeSnap || funtimeSnap.getTargetPosition() == null) {
         return;
      }

      // The player has moved since the early tick update. Aim from the position about to be sent.
      Vec3 sentEyePosition = event.m_7399().add(0.0, f_11537.player.getEyeHeight(), 0.0);
      Vector2f rotation = funtimeSnap.calculateRotation(
         new Vector2f(event.m_7396(), event.m_7397()), funtimeSnap.getTargetRotation(sentEyePosition)
      );
      this.applyMovementRotation(event, funtimeSnap, rotation);
   }

   private void applyMovementRotation(AimbotEvent event, RotationStrategy strategy, Vector2f rotation) {
      AuraEvent3 rotationEvent = new AuraEvent3(rotation);
      DimasikClient.m_9057().m_9051().m_9708(rotationEvent);
      this.activeStrategy = strategy;
      this.calculatedRotation.set(rotationEvent.m_5615());
      event.m_7395(this.calculatedRotation.x);
      event.m_7400(this.calculatedRotation.y);
      f_11537.player.setYRot(this.calculatedRotation.x);
      f_11537.player.setXRot(this.calculatedRotation.y);
   }

   private void updateStrategy(RotationStrategy.Speed var1, int var2) {
      RotationRegistry var3 = DimasikClient.m_9057().m_9049().m_2813();
      if (var1 == RotationStrategy.Speed.SLOW) {
         var3.tick();
      }

      RotationStrategy var4 = var3.getActiveRotation();
      if (this.getActiveStrategy() == null || this.getActiveStrategy().getRotationSpeed() == var1) {
         if (var4 == null && this.activeStrategy != null) {
            if (this.activeStrategy instanceof NeuroV2Rotation neuro && this.releaseNeuroV2View(neuro)) return;
            this.activeStrategy.m_7464(true);
            this.calculatedRotation.set(this.activeStrategy.calculateRotation(this.calculatedRotation, this.cameraRotation));
            f_11537.player.setYRot(this.calculatedRotation.x);
            f_11537.player.setXRot(this.calculatedRotation.y);
            if (var3.isCompletedRotation(this.activeStrategy)) {
               this.finishRotation();
            } else {
               Vector2f var7 = new Vector2f(Mth.wrapDegrees(this.cameraRotation.x), this.cameraRotation.y);
               Vector2f var6 = new Vector2f(Mth.wrapDegrees(this.calculatedRotation.x), this.calculatedRotation.y);
               if (var7.distance(var6) < f_7501) {
                  this.finishRotation();
               }
            }
         } else if (var4 != null && var4.getTargetPosition() != null) {
            if (this.activeStrategy != var4) {
               if (this.activeStrategy == null && (var4 instanceof FtTestRotation || var4 instanceof FtNewRotation
                     || var4 instanceof HolyWorldRotation || var4 instanceof SpookyTestRotation || var4 instanceof Sp2Rotation || var4 instanceof SpookyTimeRotation
                     || var4 instanceof NeuroV2Rotation || var4 == var3.getZenithRotation())) {
                  this.cameraRotation.set(f_11537.player.getYRot(), f_11537.player.getXRot());
                  this.calculatedRotation.set(this.cameraRotation);
               } else if (this.activeStrategy == null && var4.m_7468()) {
                  this.cameraRotation.set(f_11537.player.getYRot(), f_11537.player.getXRot());
               }

               this.activeStrategy = var4;
            }

            this.calculatedRotation.set(var4.calculateRotation(this.calculatedRotation, var4.getTargetRotation()));
            AuraEvent3 var5 = new AuraEvent3(this.calculatedRotation);
            DimasikClient.m_9057().m_9051().m_9708(var5);
            f_11537.player.setYRot(var5.m_5615().x);
            f_11537.player.setXRot(var5.m_5615().y);
         }
      }
   }

   @Generated
   public Vector2f getCalculatedRotation() {
      return this.calculatedRotation;
   }

   public void onAiAimbotEvent(AiAimbotEvent var1) {
      if (this.isFuntimeSnapActive()) {
         this.restoreRotation();
      } else {
         this.updateStrategy(RotationStrategy.Speed.MEDIUM, 6);
      }
   }

   public RotationStrategy getActiveStrategy() {
      RotationStrategy var1 = DimasikClient.m_9057().m_9049().m_2813().getActiveRotation();
      return var1 != null ? var1 : this.activeStrategy;
   }

   private void onInputRotation(AimAssistEvent2 var1) {
      Aura var2 = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      if (var2 != null && var2.m_1128()) {
         float var4 = f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true);
         var2.m_1058(var4);
         var1.m_6349(var2.m_1055());
         var1.m_6350(var2.m_1132());
      } else {
         RotationStrategy var3 = this.activeStrategy != null ? this.activeStrategy : DimasikClient.m_9057().m_9049().m_2813().getActiveRotation();
         if (var3 != null) {
            if (var3.m_2678()) {
               return;
            }

            var1.m_6349(this.cameraRotation.x);
            var1.m_6350(this.cameraRotation.y);
         }
      }
   }

   public void onAuraEvent(AuraEvent var1) {
      if (!this.isFuntimeSnapActive()) {
         this.updateStrategy(RotationStrategy.Speed.FAST, 24);
      }
   }

   private void updateActiveRotation() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      RotationStrategy var2 = var1.getActiveRotation();
      if (this.getActiveStrategy() == null || this.getActiveStrategy().getRotationSpeed() == RotationStrategy.Speed.SLOW) {
         var1.tick();
         if (var2 == null && this.activeStrategy != null) {
            this.activeStrategy.m_7464(true);
            this.calculatedRotation.set(this.activeStrategy.calculateRotation(this.calculatedRotation, this.cameraRotation));
            f_11537.player.setYRot(this.calculatedRotation.x);
            f_11537.player.setXRot(this.calculatedRotation.y);
            if (var1.isCompletedRotation(this.activeStrategy)) {
               this.finishRotation();
            } else {
               Vector2f var5 = new Vector2f(Mth.wrapDegrees(this.cameraRotation.x), this.cameraRotation.y);
               Vector2f var4 = new Vector2f(Mth.wrapDegrees(this.calculatedRotation.x), this.calculatedRotation.y);
               if (var5.distance(var4) < f_7502) {
                  this.finishRotation();
               }
            }
         } else if (var2 != null && var2.getTargetPosition() != null) {
            if (this.activeStrategy != var2) {
               if (this.activeStrategy == null && var2.m_7468()) {
                  this.cameraRotation.set(f_11537.player.getYRot(), f_11537.player.getXRot());
               }

               this.activeStrategy = var2;
            }

            this.calculatedRotation.set(var2.calculateRotation(this.calculatedRotation, var2.getTargetRotation()));
            AuraEvent3 var3 = new AuraEvent3(this.calculatedRotation);
            DimasikClient.m_9057().m_9051().m_9708(var3);
            f_11537.player.setYRot(var3.m_5615().x);
            f_11537.player.setXRot(var3.m_5615().y);
         }
      }
   }

   public void finishRotation() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      boolean var2 = this.activeStrategy == var1.getFuntimeSnapRotation();
      boolean restoreZeroYaw = this.activeStrategy == var1.getSpookyTestRotation();
      boolean restoreCamera = var1.clearCompletedRotation(this.activeStrategy) || this.activeStrategy == var1.getFtNewRotation();
      this.activeStrategy.m_1801();
      this.activeStrategy = null;
      if (restoreCamera) {
         f_11537.player.setYRot(this.cameraRotation.x);
         f_11537.player.setXRot(this.cameraRotation.y);
      } else {
         if (this.cameraRotation.x != 0.0F || restoreZeroYaw) {
            if (var2) {
               f_11537.player.setYRot(this.cameraRotation.x * (f_11537.player.getYRot() / this.cameraRotation.x));
            } else {
               f_11537.player.setYRot(f_11537.player.getYRot() + Mth.wrapDegrees(this.cameraRotation.x - f_11537.player.getYRot()));
            }
         }

         f_11537.player.setXRot(this.cameraRotation.y);
      }
   }

   private boolean isFuntimeSnapActive() {
      Aura var1 = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      RotationRegistry var2 = DimasikClient.m_9057().m_9049().m_2813();
      FuntimeSnapRotation var3 = var2.getFuntimeSnapRotation();
      return var1 != null && var1.m_776() && var1.m_1115().m_7568(f_7504) || this.activeStrategy == var3 || var2.getActiveRotation() == var3;
   }

   public void clearStrategy(RotationStrategy var1) {
      if (this.activeStrategy == var1) {
         if (var1 instanceof NeuroV2Rotation neuro && this.releaseNeuroV2View(neuro)) return;
         this.activeStrategy = null;
         this.calculatedRotation.set(this.cameraRotation);
         if (f_11537.player != null) {
            f_11537.player.setYRot(this.cameraRotation.x);
            f_11537.player.setXRot(this.cameraRotation.y);
         }
      }
   }

   /** Keep the exact active view when NeuroV2 is deselected, without interrupting another strategy. */
   public boolean releaseNeuroV2View(NeuroV2Rotation strategy) {
      if (this.activeStrategy != null && this.activeStrategy != strategy) return false;
      return this.releaseKeepingView(strategy);
   }

   /** Hands the last applied rotation to the camera without scheduling a return. */
   public boolean releaseKeepingView(RotationStrategy strategy) {
      if (strategy == null || this.getActiveStrategy() != strategy) {
         return false;
      }
      Vector2f view = new Vector2f(this.calculatedRotation);
      // A selected strategy may not have run yet; keep the actual view in that case.
      if (this.activeStrategy != strategy && f_11537.player != null) {
         view.set(f_11537.player.getYRot(), f_11537.player.getXRot());
      }
      DimasikClient.m_9057().m_9049().m_2813().clearRotation(strategy);
      this.activeStrategy = null;
      strategy.m_1801();
      this.cameraRotation.set(view);
      this.calculatedRotation.set(view);
      this.requestedRotation.set(view);
      this.interpolatedRotation.set(view);
      this.previousInterpolatedRotation.set(view);
      if (f_11537.player != null) {
         f_11537.player.setYRot(view.x);
         f_11537.player.setXRot(view.y);
         f_11537.player.yRotO = view.x;
         f_11537.player.xRotO = view.y;
      }
      return true;
   }

   /** Moves the camera to {@code aim} and ends the owner's rotation; another module's rotation is left alone. */
   public void snapView(RotationStrategy owner, Vector2f aim) {
      RotationStrategy active = this.getActiveStrategy();
      if (f_11537.player == null || active != null && active != owner) {
         return;
      }
      if (owner != null) {
         DimasikClient.m_9057().m_9049().m_2813().clearRotation(owner);
         owner.m_1801();
      }
      this.activeStrategy = null;
      // Keep yaw continuous so the camera does not spin through full turns.
      float yaw = f_11537.player.getYRot() + Mth.wrapDegrees(aim.x - f_11537.player.getYRot());
      Vector2f view = new Vector2f(yaw, Mth.clamp(aim.y, -90.0F, 90.0F));
      this.cameraRotation.set(view);
      this.calculatedRotation.set(view);
      this.requestedRotation.set(view);
      this.interpolatedRotation.set(view);
      this.previousInterpolatedRotation.set(view);
      f_11537.player.setYRot(view.x);
      f_11537.player.setXRot(view.y);
      f_11537.player.yRotO = view.x;
      f_11537.player.xRotO = view.y;
   }

   @Generated
   public Vector2f getCameraRotation() {
      return this.cameraRotation;
   }

   private void restoreRotation() {
      Aura var1 = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      RotationRegistry var2 = DimasikClient.m_9057().m_9049().m_2813();
      var2.tick();
      RotationStrategy var3 = var2.getActiveRotation();
      RotationStrategy var4 = this.activeStrategy != null ? this.activeStrategy : var2.getActiveRotation();
      if (var4 == null || var4.getRotationSpeed() == RotationStrategy.Speed.FAST || var4 == var2.getElytraRotation()) {
         if (var3 != null || this.activeStrategy != null) {
            if (var3 == null) {
               this.activeStrategy.m_7464(true);
               this.calculatedRotation.set(this.activeStrategy.calculateRotation(this.calculatedRotation, this.cameraRotation));
               f_11537.player.setYRot(this.calculatedRotation.x);
               f_11537.player.setXRot(this.calculatedRotation.y);
               if (var2.isCompletedRotation(this.activeStrategy)) {
                  this.finishRotation();
               } else {
                  Vector2f var7 = new Vector2f(Mth.wrapDegrees(this.cameraRotation.x), this.cameraRotation.y);
                  Vector2f var6 = new Vector2f(Mth.wrapDegrees(this.calculatedRotation.x), this.calculatedRotation.y);
                  if (var7.distance(var6) < f_7503) {
                     this.finishRotation();
                  }
               }
            } else if (var3.getTargetPosition() != null) {
               this.activeStrategy = var3;
               this.calculatedRotation.set(var3.calculateRotation(this.calculatedRotation, var3.getTargetRotation()));
               AuraEvent3 var5 = new AuraEvent3(this.calculatedRotation);
               DimasikClient.m_9057().m_9051().m_9708(var5);
               f_11537.player.setYRot(this.calculatedRotation.x);
               f_11537.player.setXRot(this.calculatedRotation.y);
            }
         }
      }
   }

   private void onRotationInput(AimAssistEvent4 var1) {
      Aura var2 = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      if (var2 != null && var2.m_1128()) {
         var1.m_1582(true);
      } else {
         RotationStrategy var3 = this.activeStrategy != null ? this.activeStrategy : DimasikClient.m_9057().m_9049().m_2813().getActiveRotation();
         if (var3 != null) {
            if (var3.m_2678()) {
               return;
            }

            this.cameraRotation.x = this.cameraRotation.x + var1.m_5479() * f_7505;
            this.cameraRotation.y = this.cameraRotation.y + var1.m_5476() * f_7506;
            this.cameraRotation.y = Math.clamp(this.cameraRotation.y, f_7507, f_7508);
            if (var3 instanceof SpookyRotation spooky && spooky.isManualAimOnTarget(this.cameraRotation)) {
               // Only a manually aligned crosshair takes over the silent rotation.
               this.calculatedRotation.set(this.cameraRotation);
               if (f_11537.player != null) {
                  f_11537.player.setYRot(this.cameraRotation.x);
                  f_11537.player.setXRot(this.cameraRotation.y);
               }
            }
            var1.m_1582(true);
         } else {
            this.cameraRotation.set(f_11537.player.getYRot(), f_11537.player.getXRot());
            this.calculatedRotation.set(f_11537.player.getYRot(), f_11537.player.getXRot());
         }

         this.requestedRotation.x = this.requestedRotation.x + var1.m_5479() * f_7509;
         this.requestedRotation.y = this.requestedRotation.y + var1.m_5476() * f_7510;
         this.requestedRotation.y = Math.clamp(this.cameraRotation.y, f_7511, f_7512);
      }
   }

   @Generated
   public Vector2f getRequestedRotation() {
      return this.requestedRotation;
   }
}
