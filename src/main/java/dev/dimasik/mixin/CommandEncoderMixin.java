package dev.dimasik.mixin;

import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderPassDescriptor;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.dimasik.client.system.visual.HudBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Keeps the draw order: collected HUD draws reach the screen before anything that comes after them. */
@Mixin(CommandEncoder.class)
public class CommandEncoderMixin {
   @Inject(
      method = "createRenderPass(Lcom/mojang/blaze3d/systems/RenderPassDescriptor;)Lcom/mojang/blaze3d/systems/RenderPass;",
      at = @At("HEAD")
   )
   private void dimasik$flushHudBeforePass(RenderPassDescriptor descriptor, CallbackInfoReturnable<RenderPass> info) {
      HudBatch.flush();
   }

   @Inject(method = "copyTextureToTexture", at = @At("HEAD"))
   private void dimasik$flushHudBeforeCopy(
      GpuTexture source, GpuTexture target, int level, int targetX, int targetY, int sourceX, int sourceY, int width, int height, CallbackInfo info
   ) {
      HudBatch.flush();
   }
}
