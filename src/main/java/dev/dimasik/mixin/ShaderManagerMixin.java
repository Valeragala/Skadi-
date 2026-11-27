package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.GpuDevice;
import dev.dimasik.client.system.render.FontComponent;
import dev.dimasik.client.system.render.RenderTypeMixinUtils;
import dev.dimasik.client.system.graphics.ShaderManager;
import dev.dimasik.client.system.graphics.TextureSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(net.minecraft.client.renderer.ShaderManager.class)
public abstract class ShaderManagerMixin {
   private static final String f_36637 = "Vulkan";

   @WrapOperation(
      method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
      at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/GpuDevice;clearPipelineCache()V")
   )
   private void dimasik$submitBeforeShaderReload(GpuDevice var1, Operation<Void> var2) {
      if (f_36637.equals(var1.getDeviceInfo().backendName())) {
         var1.createCommandEncoder().submit();
      }

      var2.call(new Object[]{var1});
      TextureSession.m_5061();
      ShaderManager.m_4078();
      RenderTypeMixinUtils.m_2065();
      FontComponent.m_1317();
   }
}
