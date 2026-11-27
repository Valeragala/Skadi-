package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.FramerateLimitTracker;
import dev.dimasik.client.module.misc.FonOptimaizer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FramerateLimitTracker.class)
public abstract class BackgroundFramerateMixin {
   @ModifyReturnValue(method = "getFramerateLimit", at = @At("RETURN"))
   private int dimasik$capBackgroundFps(int original) {
      return FonOptimaizer.limitBackgroundFps(original);
   }
}
