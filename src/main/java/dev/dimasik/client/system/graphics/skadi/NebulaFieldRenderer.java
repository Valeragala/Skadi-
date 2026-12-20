package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import dev.dimasik.client.system.render.VisualUpload;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * "Небула" target shell: an ellipsoid of aurora clouds drawn with the Nebula HUD's own fbm, materialising as a wavefront
 * that climbs the body and eroding away cloud by cloud when the target is dropped.
 */
public final class NebulaFieldRenderer {
   private static final NebulaFieldRenderer INSTANCE = new NebulaFieldRenderer();

   public static NebulaFieldRenderer getInstance() {
      return INSTANCE;
   }

   private static final int STACKS = 16;
   private static final int SLICES = 32;
   private static final int VERTS = STACKS * SLICES * 6;
   private static final int FLOATS_PER_VERT = 6;
   private static final float[] GEOMETRY = new float[VERTS * FLOATS_PER_VERT];
   private static final Identifier DUST = Identifier.parse("dimasik:skadi/textures/targetesp/glow.png");

   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Normal", GpuFormat.RGB32_FLOAT).build();
   private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
      .withSampler("Tex0").withUniform("NebulaUniforms", UniformType.UNIFORM_BUFFER).build();
   private static final RenderPipeline DEPTH = pipeline(true);
   private static final RenderPipeline NO_DEPTH = pipeline(false);

   static {
      buildSphere();
   }

   private NebulaFieldRenderer() {
   }

   private static RenderPipeline pipeline(boolean depth) {
      return RenderPipeline.builder()
         .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/nebula_" + depth))
         .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/nebula_field"))
         .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/nebula_field"))
         .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
         // Additive, so the clouds add light to the scene instead of hiding the target behind them.
         .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
         .withDepthStencilState(new DepthStencilState(depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
         .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
   }

   /**
    * Draws the shell. {@code modelView} carries the camera rotation, the shell's position and its radii; {@code appear}
    * runs 0..1 and {@code direction} says whether it is materialising (+1) or dissolving (-1).
    */
   public void render(GpuBufferSlice projection, Matrix4f modelView, boolean depth, int colorA, int colorB,
                      float opacity, float appear, float hurt, float direction, float time, float seed,
                      SkadiOccluder occluder) {
      if (projection == null || opacity <= 0.002F) return;
      if (!SkadiSurface.ready()) return;
      var dust = Minecraft.getInstance().getTextureManager().getTexture(DUST);
      if (dust == null || dust.getTextureView() == null) return;

      var device = RenderSystem.getDevice();
      ByteBuffer vertexData = MemoryUtil.memAlloc(GEOMETRY.length * Float.BYTES);
      try (MemoryStack stack = MemoryStack.stackPush()) {
         vertexData.asFloatBuffer().put(GEOMETRY);
         var uniformData = Std140Builder.onStack(stack, 144)
            .putMat4f(modelView)
            .putVec4((colorA >> 16 & 0xFF) / 255.0F, (colorA >> 8 & 0xFF) / 255.0F, (colorA & 0xFF) / 255.0F, opacity)
            .putVec4((colorB >> 16 & 0xFF) / 255.0F, (colorB >> 8 & 0xFF) / 255.0F, (colorB & 0xFF) / 255.0F, time)
            .putVec4(appear, hurt, direction, seed)
            .putVec4(occluder.localX(), occluder.localY(), occluder.localZ(), occluder.flag())
            .putVec4(occluder.radiusXZ(), occluder.radiusY(), occluder.radiusXZ(), 0.0F).get();
         try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP nebula vertices", GpuBuffer.USAGE_VERTEX, vertexData);
              VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP nebula uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
            var encoder = device.createCommandEncoder();
            try (var pass = SkadiSurface.depthView() == null
                    ? encoder.createRenderPass(() -> "TargetESP nebula", SkadiSurface.colorView(), Optional.empty())
                    : encoder.createRenderPass(() -> "TargetESP nebula", SkadiSurface.colorView(), Optional.empty(),
                       SkadiSurface.depthView(), OptionalDouble.empty())) {
               pass.setPipeline(depth ? DEPTH : NO_DEPTH);
               pass.setUniform("Projection", projection);
               pass.setUniform("NebulaUniforms", uniforms.buffer());
               pass.bindTexture("Tex0", dust.getTextureView(), dust.getSampler());
               pass.setVertexBuffer(0, vertices.slice());
               pass.draw(VERTS, 1, 0, 0);
            }
         }
      } finally {
         MemoryUtil.memFree(vertexData);
      }
   }

   /** Unit sphere; every radius change goes through the model-view matrix, so the mesh is built once. */
   private static void buildSphere() {
      int idx = 0;
      for (int i = 0; i < STACKS; i++) {
         double phi0 = Math.PI * i / STACKS;
         double phi1 = Math.PI * (i + 1) / STACKS;
         for (int j = 0; j < SLICES; j++) {
            double th0 = 2 * Math.PI * j / SLICES;
            double th1 = 2 * Math.PI * (j + 1) / SLICES;
            idx = putVert(idx, phi0, th0);
            idx = putVert(idx, phi1, th0);
            idx = putVert(idx, phi1, th1);
            idx = putVert(idx, phi0, th0);
            idx = putVert(idx, phi1, th1);
            idx = putVert(idx, phi0, th1);
         }
      }
   }

   private static int putVert(int idx, double phi, double theta) {
      float x = (float) (Math.sin(phi) * Math.cos(theta));
      float y = (float) Math.cos(phi);
      float z = (float) (Math.sin(phi) * Math.sin(theta));
      GEOMETRY[idx++] = x;
      GEOMETRY[idx++] = y;
      GEOMETRY[idx++] = z;
      GEOMETRY[idx++] = x;
      GEOMETRY[idx++] = y;
      GEOMETRY[idx++] = z;
      return idx;
   }
}
