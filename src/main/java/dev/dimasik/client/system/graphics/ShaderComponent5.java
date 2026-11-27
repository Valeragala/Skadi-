package dev.dimasik.client.system.graphics;

import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceComponent;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.visual.AmbienceUtils2;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Optional;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class ShaderComponent5 implements MinecraftContext {
   public static final ShaderComponent5 f_25551 = new ShaderComponent5();

   private static final String UNIFORM_BLOCK = "GravityGrid";
   private static final int UNIFORM_SIZE = 64;
   private final RenderPipeline pipeline;

   public void renderGrid(float width, float height, float opacity, float spacing, float verticalGuide, float horizontalGuide) {
      RenderTarget target = f_11537.gameRenderer.mainRenderTarget();
      if (target == null || target.getColorTextureView() == null || width <= 0.0F || height <= 0.0F) {
         return;
      }

      Vector4f top = AmbienceUtils.m_2298(ThemeEditor.m_3820(ThemeColorRole.MAIN));
      Vector4f bottom = AmbienceUtils.m_2298(ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO));
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      try (MemoryStack stack = MemoryStack.stackPush()) {
         var data = Std140Builder.onStack(stack, UNIFORM_SIZE)
            .putVec4(width, height, opacity, spacing)
            .putVec4(top.x, top.y, top.z, 1.0F)
            .putVec4(bottom.x, bottom.y, bottom.z, 1.0F)
            .putVec4(verticalGuide, horizontalGuide, 0.0F, 0.0F)
            .get();

         try (GpuBuffer uniforms = RenderSystem.getDevice().createBuffer(() -> "gravityGridUniforms", GpuBuffer.USAGE_UNIFORM, data);
              RenderPass pass = encoder.createRenderPass(() -> "gravityGrid", target.getColorTextureView(), Optional.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            pass.setPipeline(this.pipeline);
            pass.setUniform(UNIFORM_BLOCK, uniforms);
            pass.draw(3, 1, 0, 0);
         }
      }
   }

   private ShaderComponent5() {
      this.pipeline = AmbienceComponent.m_2718()
         .m_2726("dimasik/gravity_grid")
         .m_2734(AmbienceUtils2.m_9312("hands_fullscreen"))
         .m_2740(AmbienceUtils2.m_9312("gravity_grid"))
         .m_2719(CompareOp.ALWAYS_PASS)
         .m_2737(false)
         .m_2725(false)
         .m_2720(true, true)
         .m_2732(BlendFunction.TRANSLUCENT)
         .m_2739(AmbienceComponent.f_7670, PrimitiveTopology.TRIANGLES)
         .m_2729(UNIFORM_BLOCK, UniformType.UNIFORM_BUFFER)
         .m_2722();
   }
}
