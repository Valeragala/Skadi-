package dev.dimasik.client.module.render;

import dev.dimasik.client.system.render.VisualUpload;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceComponent;
import dev.dimasik.client.system.visual.AmbienceSession3;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Glowing, camera-facing projectile trails. Positions are supplied by Prediction's simulator. */
final class PredictionGlowRenderer {
   private static RenderPipeline pipeline;
   private static GpuTextureView glow;

   static void render(AimAssistEvent3 event, List<List<Vec3>> paths) {
      if (paths.isEmpty()) return;
      Minecraft mc = Minecraft.getInstance();
      if (pipeline == null) {
         pipeline = AmbienceComponent.m_2718(AmbienceComponent.f_7671)
            .m_2726("dimasik/prediction_glow")
            .m_2734(Identifier.fromNamespaceAndPath("dimasik", "core/spirits"))
            .m_2740(Identifier.fromNamespaceAndPath("dimasik", "core/spirits"))
            .m_2741("Sampler0").m_2719(CompareOp.ALWAYS_PASS).m_2737(false).m_2725(false)
            .m_2732(BlendFunction.ADDITIVE).m_2739(DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS).m_2722();
      }
      if (glow == null) {
         NativeImage img = new NativeImage(64, 64, false);
         for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
            float dx = (x + 0.5F) / 32F - 1F, dy = (y + 0.5F) / 32F - 1F;
            float r2 = dx * dx + dy * dy;
            int alpha = Math.round(255F * Math.max(0F, (float)((Math.exp(-r2 * 5) - Math.exp(-5)) / (1 - Math.exp(-5)))));
            img.setPixel(x, y, alpha << 24 | 0xFFFFFF);
         }
         DynamicTexture texture = new DynamicTexture(() -> "prediction glow", img);
         texture.upload();
         mc.getTextureManager().register(Identifier.fromNamespaceAndPath("dimasik", "dynamic/prediction_glow"), texture);
         glow = texture.getTextureView();
      }
      Matrix4f matrix = event.m_5006().last().pose();
      Vec3 camera = mc.gameRenderer.mainCamera().position();
      Vector3f right = new Vector3f(1, 0, 0).rotate(mc.gameRenderer.mainCamera().rotation());
      Vector3f up = new Vector3f(0, 1, 0).rotate(mc.gameRenderer.mainCamera().rotation());
      int rgb = ThemeEditor.m_3820(ThemeColorRole.MAIN) & 0xffffff;
      BufferBuilder buffer = AmbienceSession3.m_4161().m_4162(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      int quads = 0;
      Vec3 eye = mc.player.getEyePosition();
      for (List<Vec3> path : paths) {
         for (int i = 1; i < Math.min(path.size(), 151); i++) {
            Vec3 a = path.get(i - 1), b = path.get(i);
            float length = (float)a.distanceTo(b);
            if (length < 0.0001F) continue;
            for (int j = 0; j < 10; j++) {
               Vec3 p = a.lerp(b, j / 10.0);
               if (p.distanceToSqr(eye) <= 4.0) continue;
               quad(buffer, matrix, p.subtract(camera), right, up, Math.max(0.012F, length / 5.5F), 255 << 24 | rgb);
               quad(buffer, matrix, p.subtract(camera), right, up, Math.max(0.025F, length * 0.75F), 20 << 24 | rgb);
               quads += 2;
            }
         }
      }
      MeshData mesh = buffer.build();
      if (mesh == null) return;
      try (mesh) {
         if (quads == 0) return;
         int count = mesh.drawState().indexCount();
         var indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
         try (VisualUpload vertices = VisualUpload.upload(() -> "prediction glow vertices", 32, mesh.vertexBuffer())) {
            RenderTarget target = mc.gameRenderer.mainRenderTarget();
            try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "prediction glow", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
               RenderSystem.bindDefaultUniforms(pass);
               pass.setPipeline(pipeline);
               pass.setVertexBuffer(0, vertices.slice());
               pass.setIndexBuffer(indices.getBuffer(count), indices.type());
               pass.bindTexture("Sampler0", glow, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               pass.drawIndexed(count, 1, 0, 0, 0);
            }
         }
      }
   }

   private static void quad(BufferBuilder b, Matrix4f m, Vec3 p, Vector3f right, Vector3f up, float size, int color) {
      float h = size * 0.5F;
      for (int i = 0; i < 4; i++) {
         float sx = (i == 0 || i == 3) ? -h : h, sy = i < 2 ? h : -h;
         b.addVertex(m, (float)p.x + right.x * sx + up.x * sy, (float)p.y + right.y * sx + up.y * sy, (float)p.z + right.z * sx + up.z * sy)
            .setUv(i == 0 || i == 3 ? 0F : 1F, i < 2 ? 0F : 1F).setColor(color);
      }
   }
}
