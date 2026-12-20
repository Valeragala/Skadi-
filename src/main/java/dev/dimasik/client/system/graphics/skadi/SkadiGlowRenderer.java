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
import java.nio.FloatBuffer;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * Soft-glow pass behind the "Осколки" target mode. Callers stream triangles into it between {@link #begin} and
 * {@link #flush}; everything lands in one vertex buffer and one draw call.
 *
 * <p>Each vertex carries its own tint plus a shape triple: {@code u} runs along the figure and drives the light
 * distortion, {@code v} runs across it, 0 in the middle and 1 at the rim, and {@code w} scales that vertex's share of
 * the glow. The soft body is shaped by the fragment shader out of {@code v}, so a shard is a flat fan of triangles
 * rather than a stack of faded quads.
 *
 * <p>The vertex array and the staging buffer are allocated once and refilled in place, so a frame of effects allocates
 * nothing but the GPU handles the graphics API hands out.
 */
public final class SkadiGlowRenderer {
   private static final SkadiGlowRenderer INSTANCE = new SkadiGlowRenderer();

   public static SkadiGlowRenderer getInstance() {
      return INSTANCE;
   }

   private static final int MAX_VERTS = 4096;
   private static final int FLOATS_PER_VERT = 10;
   private static final Identifier GLOW = Identifier.parse("dimasik:skadi/textures/targetesp/glow.png");

   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Tint", GpuFormat.RGBA32_FLOAT)
      .addAttribute("Shape", GpuFormat.RGB32_FLOAT).build();
   private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
      .withSampler("Tex0").withUniform("GlowUniforms", UniformType.UNIFORM_BUFFER).build();
   private static final RenderPipeline DEPTH = pipeline(true);
   private static final RenderPipeline NO_DEPTH = pipeline(false);

   private final float[] data = new float[MAX_VERTS * FLOATS_PER_VERT];
   private final Matrix4f modelView = new Matrix4f();
   private ByteBuffer staging;
   private FloatBuffer stagingFloats;
   private GpuBufferSlice projection;
   private int verts;
   private boolean building;
   private boolean depth;
   private float opacity;
   private float glow;
   private float time;
   private SkadiOccluder occluder;

   private SkadiGlowRenderer() {
   }

   private static RenderPipeline pipeline(boolean depth) {
      return RenderPipeline.builder()
         .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/glow_" + depth))
         .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/aurora_glow"))
         .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/aurora_glow"))
         .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
         // Additive, weighted by the vertex alpha: light is added to the scene, never painted over the model.
         .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
         .withDepthStencilState(new DepthStencilState(depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
         .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
   }

   /**
    * Opens a batch. {@code modelView} is copied, so the caller may keep reusing its own matrix.
    *
    * @param opacity overall transparency, 0..1
    * @param glow    glow strength from the module's slider
    */
   public boolean begin(GpuBufferSlice projection, Matrix4f modelView, boolean depth, float opacity, float glow,
                        float time, SkadiOccluder occluder) {
      if (building) flush();
      if (projection == null || opacity <= 0.002F) return false;
      this.projection = projection;
      this.modelView.set(modelView);
      this.depth = depth;
      this.opacity = Math.min(1.0F, opacity);
      this.glow = Math.max(0.0F, glow);
      this.time = time;
      this.occluder = occluder;
      this.verts = 0;
      return this.building = true;
   }

   /** One vertex of a triangle: position in the batch's space, shape triple, packed ARGB tint. */
   public void vertex(float x, float y, float z, float u, float v, float w, int argb) {
      if (!building || verts >= MAX_VERTS) return;
      int idx = verts * FLOATS_PER_VERT;
      data[idx] = x;
      data[idx + 1] = y;
      data[idx + 2] = z;
      data[idx + 3] = (argb >> 16 & 0xFF) / 255.0F;
      data[idx + 4] = (argb >> 8 & 0xFF) / 255.0F;
      data[idx + 5] = (argb & 0xFF) / 255.0F;
      data[idx + 6] = (argb >>> 24) / 255.0F;
      data[idx + 7] = u;
      data[idx + 8] = v;
      data[idx + 9] = w;
      verts++;
   }

   public boolean hasRoom(int wanted) {
      return building && verts + wanted <= MAX_VERTS;
   }

   /** Uploads what was streamed in and draws it, then closes the batch. */
   public void flush() {
      if (!building) return;
      building = false;
      int count = verts;
      verts = 0;
      if (count < 3) return;
      if (!SkadiSurface.ready()) return;
      var texture = Minecraft.getInstance().getTextureManager().getTexture(GLOW);
      if (texture == null || texture.getTextureView() == null) return;

      int floats = count * FLOATS_PER_VERT;
      if (staging == null) {
         staging = MemoryUtil.memAlloc(MAX_VERTS * FLOATS_PER_VERT * Float.BYTES);
         stagingFloats = staging.asFloatBuffer();
      }
      stagingFloats.clear();
      stagingFloats.put(data, 0, floats);
      staging.clear();
      staging.limit(floats * Float.BYTES);

      var device = RenderSystem.getDevice();
      try (MemoryStack stack = MemoryStack.stackPush()) {
         var uniformData = Std140Builder.onStack(stack, 112)
            .putMat4f(modelView)
            .putVec4(opacity, glow, time, 0.0F)
            .putVec4(occluder.localX(), occluder.localY(), occluder.localZ(), occluder.flag())
            .putVec4(occluder.radiusXZ(), occluder.radiusY(), occluder.radiusXZ(), 0.0F).get();
         try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP glow vertices", GpuBuffer.USAGE_VERTEX, staging);
              VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP glow uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
            var encoder = device.createCommandEncoder();
            try (var pass = SkadiSurface.depthView() == null
                    ? encoder.createRenderPass(() -> "TargetESP glow", SkadiSurface.colorView(), Optional.empty())
                    : encoder.createRenderPass(() -> "TargetESP glow", SkadiSurface.colorView(), Optional.empty(),
                       SkadiSurface.depthView(), OptionalDouble.empty())) {
               pass.setPipeline(depth ? DEPTH : NO_DEPTH);
               pass.setUniform("Projection", projection);
               pass.setUniform("GlowUniforms", uniforms.buffer());
               pass.bindTexture("Tex0", texture.getTextureView(), texture.getSampler());
               pass.setVertexBuffer(0, vertices.slice());
               pass.draw(count, 1, 0, 0);
            }
         }
      }
   }
}
