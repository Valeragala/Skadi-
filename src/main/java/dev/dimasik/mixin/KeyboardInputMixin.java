package dev.dimasik.mixin;

import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.bot.gui.BotControlScreen;
import dev.dimasik.client.system.aura.AuraUtils5;
import dev.dimasik.client.system.world.LivingEntityMixinUtils;
import dev.dimasik.client.system.rotation.RotationStrategy;
import dev.dimasik.client.system.aura.AuraEvent2;
import net.minecraft.client.Options;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class KeyboardInputMixin {
   @Final
   @Shadow
   private Options options;

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   public void tick(CallbackInfo var1) {
      var1.cancel();
      if (BotControlScreen.isControlContextActive()) {
         KeyboardInput keyboard = (KeyboardInput)(Object)this;
         keyboard.keyPresses = Input.EMPTY;
         keyboard.moveVector = Vec2.ZERO;
         return;
      }
      AuraEvent2 var2 = new AuraEvent2(
         KeyboardInput.calculateImpulse(this.options.keyUp.isDown(), this.options.keyDown.isDown()),
         KeyboardInput.calculateImpulse(this.options.keyLeft.isDown(), this.options.keyRight.isDown()),
         this.options.keyUp.isDown(),
         this.options.keyDown.isDown(),
         this.options.keyLeft.isDown(),
         this.options.keyRight.isDown(),
         this.options.keyJump.isDown(),
         this.options.keyShift.isDown(),
         this.options.keySprint.isDown()
      );
      DimasikClient.m_9057().m_9051().m_9708(var2);
      if (!var2.m_1581()) {
         RotationStrategy var3 = DimasikClient.m_9057().m_9049().m_2813().getActiveRotation();
         boolean targetCorrection = DimasikClient.m_9057().m_9049().m_2801().m_3576().isTargetMovementCorrectionActive();
         if (!targetCorrection && var3 != null && var3.m_7468()) {
            AuraUtils5.m_4255(var2);
         }

         DimasikClient.m_9057().m_9049().m_2801().m_3576().applyLegitSprintInput(var2);
         if (dev.dimasik.client.module.combat.Criticals.shouldSuppressSprint()) var2.m_7593(false);
         ((KeyboardInput)(Object)this).keyPresses = new Input(var2.m_7595(), var2.m_7589(), var2.m_7602(), var2.m_7600(), var2.m_7598(), var2.m_7601(), var2.m_7591());
         if (!targetCorrection && var3 instanceof dev.dimasik.client.system.rotation.zenith.ZenithRotation zenith) {
            var keyboard = (KeyboardInput)(Object)this;
            Input before = keyboard.keyPresses;
            Input after = zenith.correctInput(before);
            if (after != before) {
               keyboard.keyPresses = after;
               var vector = new Vec2(KeyboardInput.calculateImpulse(after.left(), after.right()),
                     KeyboardInput.calculateImpulse(after.forward(), after.backward()));
               keyboard.moveVector = LivingEntityMixinUtils.m_5424() != null
                     && LivingEntityMixinUtils.m_5424().olderThanOrEqualTo(ProtocolVersion.v1_21_4) ? vector : vector.normalized();
               return;
            }
         }
         if (LivingEntityMixinUtils.m_5424() != null && LivingEntityMixinUtils.m_5424().olderThanOrEqualTo(ProtocolVersion.v1_21_4)) {
            ((KeyboardInput)(Object)this).moveVector = new Vec2(var2.m_7603(), var2.m_7588());
         } else {
            ((KeyboardInput)(Object)this).moveVector = new Vec2(var2.m_7603(), var2.m_7588()).normalized();
         }
      }
   }
}
