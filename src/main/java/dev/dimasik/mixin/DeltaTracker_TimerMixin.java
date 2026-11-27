package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.dimasik.client.system.combat.CriticalsUtils;
import net.minecraft.client.DeltaTracker.Timer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Timer.class)
public class DeltaTracker_TimerMixin {
   @ModifyExpressionValue(method = "advanceGameTime(J)I", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/floats/FloatUnaryOperator;apply(F)F"))
   private float tickCounter(float var1) {
      return var1 / CriticalsUtils.m_5822();
   }
}
