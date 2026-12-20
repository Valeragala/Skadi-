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
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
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
 * A swarm of small shader bodies orbiting the target, rather than one shell wrapped round it: the target itself stays
 * uncovered and what you see moving is the swarm. Each {@link Shell} names its own pair of shaders and says how it
 * blends and whether it needs a copy of the frame to look through, which is what lets "Жидкое стекло" refract the
 * world while "Плазма" only adds light.
 *
 * <p>Every body is an unrotated, uniformly scaled sphere, so a body's own space is the batch's space scaled and
 * shifted. That is why the shaders can take {@code Local} straight from the vertex and still march a ray or wrap a hex
 * grid per body without any extra matrices.
 *
 * <p>The sphere template, the vertex array and the staging buffer are allocated once and refilled in place, so a frame
 * of the swarm allocates nothing of its own.
 */
public final class SkadiShellRenderer {
   private static final SkadiShellRenderer INSTANCE = new SkadiShellRenderer();

   public static SkadiShellRenderer getInstance() {
      return INSTANCE;
   }

   /** A shell kind: its shaders, its blending, and whether it reads the frame behind it. */
   public static final class Shell {
      private final String shader;
      private final boolean additive;
      private final boolean needsScene;
      private RenderPipeline withDepth;
      private RenderPipeline withoutDepth;

      private Shell(String shader, boolean additive, boolean needsScene) {
         this.shader = shader;
         this.additive = additive;
         this.needsScene = needsScene;
      }

      private RenderPipeline pipeline(boolean depth) {
         RenderPipeline cached = depth ? withDepth : withoutDepth;
         if (cached != null) return cached;
         RenderPipeline built = RenderPipeline.builder()
            .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/" + shader + (depth ? "_d" : "_n")))
            .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/" + shader))
            .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/" + shader))
            .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
            .withColorTargetState(new ColorTargetState(additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(
               depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
            .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
         if (depth) withDepth = built;
         else withoutDepth = built;
         return built;
      }
   }

   /** Flowing glass lenses: the world behind each one is refracted, so they read as drops of liquid glass. */
   public static final Shell LIQUID_GLASS = new Shell("liquid_glass", false, true);
   /** Plasma orbs, ray-marched through each body so they have real depth. */
   public static final Shell PLASMA = new Shell("plasma_core", true, false);
   /** Hexagonal field bubbles that only show at their silhouette, and ripple where they are struck. */

   private static final float TAU = (float) (Math.PI * 2.0);
   private static final int MAX_BODIES = 6;
   private static final int STACKS = 12;
   private static final int SLICES = 20;
   private static final int BODY_VERTS = STACKS * SLICES * 6;
   private static final int FLOATS_PER_VERT = 9;
   /** Unit sphere directions, one per template vertex; a body is this scaled and moved into place. */
   private static final float[] TEMPLATE = new float[BODY_VERTS * 3];
   private static final Identifier NOISE = Identifier.parse("dimasik:skadi/textures/targetesp/glow.png");

   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Local", GpuFormat.RGB32_FLOAT)
      .addAttribute("Info", GpuFormat.RGB32_FLOAT).build();
   private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
      .withSampler("Tex0").withUniform("ShellUniforms", UniformType.UNIFORM_BUFFER).build();

   private final float[] data = new float[MAX_BODIES * BODY_VERTS * FLOATS_PER_VERT];
   private ByteBuffer staging;
   private FloatBuffer stagingFloats;
   private GpuTexture sceneCopy;
   private GpuTextureView sceneView;

   static {
      buildTemplate();
   }

   private SkadiShellRenderer() {
   }

   /**
    * Draws one swarm.
    *
    * @param modelView   camera rotation and the body's centre; the swarm is laid out in this space, in blocks
    * @param env         presence envelope, 0..1
    * @param spin        integrated orbit angle, so a hit can speed the swarm up without the motion jumping
    * @param extra       per-shell channel; the shield uses it for the expanding hit ripple
    * @param bodies      how many bodies to fly, up to {@value #MAX_BODIES}
    * @param orbit       radius of the swarm, in blocks
    * @param bodyRadius  radius of one body, in blocks
    * @param spread      how far above and below the centre the bodies sit
    */
   public void render(Shell shell, GpuBufferSlice projection, Matrix4f modelView, boolean depth, int colorA,
                      int colorB, float opacity, float env, boolean fading, float hurt, float spin, float time,
                      float extra, int bodies, float orbit, float bodyRadius, float spread,
                      SkadiOccluder occluder) {
      if (projection == null || opacity <= 0.002F || env <= 0.002F) return;
      int count = Math.max(1, Math.min(MAX_BODIES, bodies));
      if (!SkadiSurface.ready()) return;

      GpuTextureView source;
      var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
      if (shell.needsScene) {
         source = captureScene();
         if (source == null) return;
      } else {
         var texture = Minecraft.getInstance().getTextureManager().getTexture(NOISE);
         if (texture == null || texture.getTextureView() == null) return;
         source = texture.getTextureView();
         sampler = texture.getSampler();
      }

      buildSwarm(count, env, fading, hurt, spin, time, orbit, bodyRadius, spread);
      int floats = count * BODY_VERTS * FLOATS_PER_VERT;
      if (staging == null) {
         staging = MemoryUtil.memAlloc(data.length * Float.BYTES);
         stagingFloats = staging.asFloatBuffer();
      }
      stagingFloats.clear();
      stagingFloats.put(data, 0, floats);
      staging.clear();
      staging.limit(floats * Float.BYTES);

      var device = RenderSystem.getDevice();
      try (MemoryStack stack = MemoryStack.stackPush()) {
         var uniformData = Std140Builder.onStack(stack, 144)
            .putMat4f(modelView)
            .putVec4((colorA >> 16 & 0xFF) / 255.0F, (colorA >> 8 & 0xFF) / 255.0F, (colorA & 0xFF) / 255.0F, opacity)
            .putVec4((colorB >> 16 & 0xFF) / 255.0F, (colorB >> 8 & 0xFF) / 255.0F, (colorB & 0xFF) / 255.0F, time)
            .putVec4(env, hurt, fading ? -1.0F : 1.0F, extra)
            .putVec4(occluder.localX(), occluder.localY(), occluder.localZ(), occluder.flag())
            .putVec4(occluder.radiusXZ(), occluder.radiusY(), occluder.radiusXZ(), 0.0F).get();
         try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP shell vertices", GpuBuffer.USAGE_VERTEX, staging);
              VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP shell uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
            var encoder = device.createCommandEncoder();
            try (var pass = SkadiSurface.depthView() == null
                    ? encoder.createRenderPass(() -> "TargetESP shell", SkadiSurface.colorView(), Optional.empty())
                    : encoder.createRenderPass(() -> "TargetESP shell", SkadiSurface.colorView(), Optional.empty(),
                       SkadiSurface.depthView(), OptionalDouble.empty())) {
               pass.setPipeline(shell.pipeline(depth));
               pass.setUniform("Projection", projection);
               pass.setUniform("ShellUniforms", uniforms.buffer());
               pass.bindTexture("Tex0", source, sampler);
               pass.setVertexBuffer(0, vertices.slice());
               pass.draw(count * BODY_VERTS, 1, 0, 0);
            }
         }
      }
   }

   // ───────────────────────── per-frame swarm ─────────────────────────

   /**
    * Lays the bodies out on drifting orbits: each joins a little after the one before it, they breathe as they go, and
    * a hit pushes them outwards and lets them slide back in as the impulse decays.
    */
   private void buildSwarm(int count, float env, boolean fading, float hurt, float spin, float time, float orbit,
                           float bodyRadius, float spread) {
      int idx = 0;
      for (int i = 0; i < count; i++) {
         float seed = hash(i * 1.73F);
         float seed2 = hash(i * 4.31F + 2.1F);
         float dir = i % 2 == 0 ? 1.0F : -0.85F;
         float angle = spin * (0.60F + seed * 0.50F) * dir + i * TAU / count;
         // The orbit itself drifts, so no body ever retraces the same path.
         float drift = 0.26F * (float) Math.sin(time * 0.50F + i * 1.7F);

         float local = clamp01((env - seed * 0.40F) / 0.52F);
         float settle = (float) Easings.BACK_OUT.ease(local);
         float eased = clamp01(settle);
         // Gathering from far out, flung outwards again when the target is let go.
         float push = fading ? 1.0F + (1.0F - env) * 1.75F : 1.0F + (1.0F - eased) * 1.45F;
         float radius = orbit * (0.90F + 0.24F * seed) * push
            * (1.0F + 0.10F * (float) Math.sin(time * 0.75F + i * 1.3F) + hurt * 0.38F);
         float y = spread * (seed2 - 0.5F) * 2.0F
            + spread * 0.35F * (float) Math.sin(time * 0.9F + i * 2.3F);

         float cx = (float) Math.cos(angle + drift) * radius;
         float cz = (float) Math.sin(angle + drift) * radius;
         float breathe = 1.0F + 0.12F * (float) Math.sin(time * 1.9F + i * 2.1F);
         float size = bodyRadius * (0.80F + 0.45F * seed2) * breathe * Math.max(0.0F, settle)
            * (1.0F + hurt * 0.18F);

         if (size <= 1.0E-4F) {
            idx = collapse(idx, cx, y, cz, seed, eased);
            continue;
         }
         for (int v = 0; v < BODY_VERTS; v++) {
            int t = v * 3;
            float lx = TEMPLATE[t];
            float ly = TEMPLATE[t + 1];
            float lz = TEMPLATE[t + 2];
            data[idx++] = cx + lx * size;
            data[idx++] = y + ly * size;
            data[idx++] = cz + lz * size;
            data[idx++] = lx;
            data[idx++] = ly;
            data[idx++] = lz;
            data[idx++] = seed;
            data[idx++] = eased;
            data[idx++] = size;
         }
      }
   }

   /** Writes a body's worth of degenerate vertices, so the vertex count never depends on the animation. */
   private int collapse(int idx, float cx, float cy, float cz, float seed, float appear) {
      for (int v = 0; v < BODY_VERTS; v++) {
         data[idx++] = cx;
         data[idx++] = cy;
         data[idx++] = cz;
         data[idx++] = 0.0F;
         data[idx++] = 1.0F;
         data[idx++] = 0.0F;
         data[idx++] = seed;
         data[idx++] = appear;
         data[idx++] = 0.0F;
      }
      return idx;
   }

   /** Copies the frame as it stands, so a body can look through it without reading the target it draws into. */
   private GpuTextureView captureScene() {
      var source = SkadiSurface.colorTexture();
      if (source == null || SkadiSurface.width() <= 0 || SkadiSurface.height() <= 0) return null;
      var device = RenderSystem.getDevice();
      if (sceneCopy == null || sceneCopy.getWidth(0) != SkadiSurface.width() || sceneCopy.getHeight(0) != SkadiSurface.height()
         || sceneCopy.getFormat() != source.getFormat()) {
         release();
         sceneCopy = device.createTexture(() -> "TargetESP shell scene",
            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
            source.getFormat(), SkadiSurface.width(), SkadiSurface.height(), 1, 1);
         sceneView = device.createTextureView(sceneCopy);
      }
      device.createCommandEncoder().copyTextureToTexture(source, sceneCopy, 0, 0, 0, 0, 0, SkadiSurface.width(), SkadiSurface.height());
      return sceneView;
   }

   public void release() {
      if (sceneView != null) {
         sceneView.close();
         sceneView = null;
      }
      if (sceneCopy != null) {
         sceneCopy.close();
         sceneCopy = null;
      }
   }

   /** Unit sphere directions, built once; a body's radius is applied when the swarm is laid out. */
   private static void buildTemplate() {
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
      TEMPLATE[idx++] = (float) (Math.sin(phi) * Math.cos(theta));
      TEMPLATE[idx++] = (float) Math.cos(phi);
      TEMPLATE[idx++] = (float) (Math.sin(phi) * Math.sin(theta));
      return idx;
   }

   private static float clamp01(float value) {
      return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
   }

   private static float hash(float value) {
      float s = (float) Math.sin(value * 12.9898F) * 43758.5453F;
      return s - (float) Math.floor(s);
   }
}
