package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.dimasik.client.system.render.VisualUpload;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.util.Optional;

/**
 * "Черная дыра": a black hole sitting in the target, ray-traced in {@code black_hole.fsh}. The shader bends the view
 * rays, so it needs a copy of the frame to show the warped world; {@link BlackHoleMotion} decides what state the hole is in.
 */
public final class BlackHoleRenderer {
   public static final String MODE = "Черная дыра";

   private static final float[] QUAD = {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1};
   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RG32_FLOAT).build();
   private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
      .withSampler("Tex0").withSampler("SceneDepth").withUniform("HoleUniforms", UniformType.UNIFORM_BUFFER).build();
   private static final RenderPipeline PIPELINE = RenderPipeline.builder()
      .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/black_hole"))
      .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/black_hole"))
      .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/black_hole"))
      .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
      // Premultiplied: the shadow hides the world while the disk's glow only adds to it.
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA))
      .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();

   private final BlackHoleMotion motion = new BlackHoleMotion();
   private GpuTexture sceneCopy;
   private GpuTextureView sceneView;

   public BlackHoleMotion motion() {
      return motion;
   }

   /** Blocks in one horizon radius; the shadow comes out about 2.6 times as wide, the disk about 7 times. */
   private static float unit(float height, float width, float size) {
      return Math.max(0.05F, (height * 0.5F + width) * 0.115F * size);
   }

   public void draw(GpuBufferSlice projection, Matrix4f model, boolean hiddenByWalls, boolean throughTarget,
                    int a, int b, float hit, boolean red, float height, float width, float size, float opacity,
                    float glow) {
      GpuTexture source = SkadiSurface.colorTexture();
      int surfaceWidth = SkadiSurface.width();
      int surfaceHeight = SkadiSurface.height();
      if (source == null || !SkadiSurface.ready() || projection == null || opacity <= 0.001F
         || surfaceWidth <= 0 || surfaceHeight <= 0) return;
      snapshot(source, surfaceWidth, surfaceHeight);
      // Read depth without attaching it as a writable target in this pass.
      GpuTextureView sceneDepth = SkadiSurface.depthView();
      var device = RenderSystem.getDevice();
      BlackHoleMotion m = motion;
      try (MemoryStack stack = MemoryStack.stackPush()) {
         var vertexData = stack.malloc(QUAD.length * Float.BYTES);
         vertexData.asFloatBuffer().put(QUAD);
         var uniformData = Std140Builder.onStack(stack, 192).putMat4f(model)
            .putVec4((a >> 16 & 255) / 255F, (a >> 8 & 255) / 255F, (a & 255) / 255F, opacity)
            .putVec4((b >> 16 & 255) / 255F, (b >> 8 & 255) / 255F, (b & 255) / 255F, m.time())
            .putVec4(hit, red ? hit : 0, glow, throughTarget ? 1 : 0)
            .putVec4(unit(height, width, size), height, width, m.mass)
            .putVec4(m.diskIn, m.diskOut, m.diskAlpha, m.twist)
            .putVec4(m.sweep, m.erode, m.tilt, m.lens)
            .putVec4(m.flash, m.shockRadius, m.shockPower, m.jets)
            .putVec4(m.infall, hiddenByWalls ? 1 : 0,
               (sceneDepth == null ? 0 : 1) + (SkadiSurface.preview() ? 2 : 0),
               device.getDeviceInfo().isZZeroToOne() ? 1 : 0).get();
         try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP black hole vertices", GpuBuffer.USAGE_VERTEX, vertexData);
              VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP black hole uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
            var encoder = device.createCommandEncoder();
            try (var pass = encoder.createRenderPass(() -> "TargetESP black hole", SkadiSurface.colorView(), Optional.empty())) {
               pass.setPipeline(PIPELINE);
               pass.setUniform("Projection", projection);
               pass.setUniform("HoleUniforms", uniforms.buffer());
               pass.bindTexture("Tex0", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
               pass.bindTexture("SceneDepth", sceneDepth == null ? sceneView : sceneDepth,
                  RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
               pass.setVertexBuffer(0, vertices.slice());
               pass.draw(6, 1, 0, 0);
            }
         }
      }
   }

   public void release() {
      motion.reset();
      closeScene();
   }

   private void snapshot(GpuTexture source, int width, int height) {
      var device = RenderSystem.getDevice();
      if (sceneCopy == null || sceneCopy.getWidth(0) != width || sceneCopy.getHeight(0) != height
         || sceneCopy.getFormat() != source.getFormat()) {
         closeScene();
         sceneCopy = device.createTexture(() -> "TargetESP black hole scene",
            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, source.getFormat(), width, height, 1, 1);
         sceneView = device.createTextureView(sceneCopy);
      }
      device.createCommandEncoder().copyTextureToTexture(source, sceneCopy, 0, 0, 0, 0, 0, width, height);
   }

   private void closeScene() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }
      if (sceneCopy != null) {
         sceneCopy.close();
         sceneCopy = null;
      }
   }
}
