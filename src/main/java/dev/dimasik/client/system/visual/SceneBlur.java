package dev.dimasik.client.system.visual;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.Optional;

/** Quarter-size averaged copy of the scene for panel blur: a sixteenth of the pixels of a full copy. */
public final class SceneBlur {
   private static final int DIVISOR = 4;
   private static final RenderPipeline PIPELINE = AmbienceComponent.m_2718()
      .m_2726("dimasik/scene_quarter")
      .m_2734(AmbienceUtils2.m_9312("scene_quarter"))
      .m_2740(AmbienceUtils2.m_9312("scene_quarter"))
      .m_2719(CompareOp.ALWAYS_PASS)
      .m_2737(false)
      .m_2725(false)
      .m_2727()
      .m_2739(AmbienceComponent.f_7670, PrimitiveTopology.TRIANGLES)
      .m_2741("Sampler0")
      .m_2722();
   private static TextureTarget quarter;

   private SceneBlur() {
   }

   /** Draws the current scene into the small copy and returns it. */
   public static GpuTextureView capture(CommandEncoder encoder, RenderTarget scene) {
      int width = Math.max(1, (scene.width + DIVISOR - 1) / DIVISOR);
      int height = Math.max(1, (scene.height + DIVISOR - 1) / DIVISOR);
      if (quarter == null) {
         quarter = new TextureTarget("dimasik scene quarter", width, height, false, GpuFormat.RGBA8_UNORM);
      } else if (quarter.width != width || quarter.height != height) {
         quarter.resize(width, height);
      }

      try (RenderPass pass = encoder.createRenderPass(() -> "scene quarter", quarter.getColorTextureView(), Optional.empty())) {
         pass.setPipeline(PIPELINE);
         pass.bindTexture("Sampler0", scene.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         pass.draw(3, 1, 0, 0);
      }

      return quarter.getColorTextureView();
   }

   /** The last captured copy; only valid after {@link #capture}. */
   public static GpuTextureView view() {
      return quarter.getColorTextureView();
   }
}
