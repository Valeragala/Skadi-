package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.dimasik.client.module.misc.Optimization;
import dev.dimasik.client.module.misc.FonOptimaizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.GameRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GameRenderState.class)
public abstract class GameRenderStateMixin {
   @ModifyReturnValue(method = "useShaderTransparency", at = @At("RETURN"), require = 0)
   private boolean forceFastTransparency(boolean var1) {
      return !FonOptimaizer.isBackgroundOptimized(Minecraft.getInstance()) && Optimization.m_5854(var1);
   }
}
