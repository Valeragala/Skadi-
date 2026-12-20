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
 * "Ртуть": a handful of polished liquid-metal teardrops orbiting the target. The drops are solid chrome — the shader
 * reflects a procedural studio environment off them — and they trail their tips behind their own flight direction, so
 * the swarm reads as mercury flung round the body. They spiral in head-first when a target is picked and are flicked
 * outwards, stretching as they go, when it is dropped.
 */
public final class MercuryDropsRenderer {
   private static final MercuryDropsRenderer INSTANCE = new MercuryDropsRenderer();

   public static MercuryDropsRenderer getInstance() {
      return INSTANCE;
   }

   private static final float TAU = (float) (Math.PI * 2.0);
   private static final int DROPS = 9;
   /** Rings along the drop's axis and segments round it; one quad per cell, two triangles per quad. */
   private static final int RINGS = 14;
   private static final int SEGMENTS = 16;
   private static final int GRID = (RINGS + 1) * (SEGMENTS + 1);
   private static final int DROP_VERTS = RINGS * SEGMENTS * 6;
   private static final int VERTS = DROPS * DROP_VERTS;
   private static final int FLOATS_PER_VERT = 6;
   /** How far the tip is swept sideways, which is what turns the teardrop into a comma. */
   private static final float BEND = 0.30F;
   private static final Identifier SHEEN = Identifier.parse("dimasik:skadi/textures/targetesp/glow.png");

   /** Unit teardrop, tip at +Y, widest just below the middle; built once. */
   private static final float[] SHAPE = new float[GRID * 3];
   private static final float[] SHAPE_NORMAL = new float[GRID * 3];
   private final float[] geometry = new float[VERTS * FLOATS_PER_VERT];

   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Normal", GpuFormat.RGB32_FLOAT).build();
   private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
      .withSampler("Tex0").withUniform("MercuryUniforms", UniformType.UNIFORM_BUFFER).build();
   private static final RenderPipeline DEPTH = pipeline(true);
   private static final RenderPipeline NO_DEPTH = pipeline(false);

   static {
      buildShape();
   }

   private MercuryDropsRenderer() {
   }

   private static RenderPipeline pipeline(boolean depth) {
      return RenderPipeline.builder()
         .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/mercury_" + depth))
         .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/mercury_drop"))
         .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/mercury_drop"))
         .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
         // Chrome has to look solid, so this one blends normally instead of adding light.
         .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
         .withDepthStencilState(new DepthStencilState(depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
         .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
   }

   /**
    * @param modelView camera rotation and the body's centre; the drops are placed in this space, in blocks
    * @param orbit     radius of the swarm
    * @param env       presence envelope, 0..1
    * @param fading    true while the target is being let go
    */
   public void render(GpuBufferSlice projection, Matrix4f modelView, boolean depth, int colorA, int colorB,
                      float opacity, float env, float hurt, boolean fading, float time, float orbit, float bodyHeight,
                      SkadiOccluder occluder, float size, float glow, boolean hurtColor) {
      if (projection == null || opacity <= 0.002F || env <= 0.002F) return;
      if (!SkadiSurface.ready()) return;
      var sheen = Minecraft.getInstance().getTextureManager().getTexture(SHEEN);
      if (sheen == null || sheen.getTextureView() == null) return;

      buildSwarm(env, fading, hurt, time, orbit, bodyHeight, size);

      var device = RenderSystem.getDevice();
      ByteBuffer vertexData = MemoryUtil.memAlloc(geometry.length * Float.BYTES);
      try (MemoryStack stack = MemoryStack.stackPush()) {
         vertexData.asFloatBuffer().put(geometry);
         var uniformData = Std140Builder.onStack(stack, 144)
            .putMat4f(modelView)
            .putVec4((colorA >> 16 & 0xFF) / 255.0F, (colorA >> 8 & 0xFF) / 255.0F, (colorA & 0xFF) / 255.0F, opacity)
            .putVec4((colorB >> 16 & 0xFF) / 255.0F, (colorB >> 8 & 0xFF) / 255.0F, (colorB & 0xFF) / 255.0F, time)
            .putVec4(env, hurtColor ? hurt : 0.0F, glow, SkadiSurface.preview() ? 1.0F : 0.0F)
            .putVec4(occluder.localX(), occluder.localY(), occluder.localZ(), occluder.flag())
            .putVec4(occluder.radiusXZ(), occluder.radiusY(), occluder.radiusXZ(), 0.0F).get();
         try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP mercury vertices", GpuBuffer.USAGE_VERTEX, vertexData);
              VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP mercury uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
            var encoder = device.createCommandEncoder();
            try (var pass = SkadiSurface.depthView() == null
                    ? encoder.createRenderPass(() -> "TargetESP mercury", SkadiSurface.colorView(), Optional.empty())
                    : encoder.createRenderPass(() -> "TargetESP mercury", SkadiSurface.colorView(), Optional.empty(),
                       SkadiSurface.depthView(), OptionalDouble.empty())) {
               pass.setPipeline(depth ? DEPTH : NO_DEPTH);
               pass.setUniform("Projection", projection);
               pass.setUniform("MercuryUniforms", uniforms.buffer());
               pass.bindTexture("Tex0", sheen.getTextureView(), sheen.getSampler());
               pass.setVertexBuffer(0, vertices.slice());
               pass.draw(VERTS, 1, 0, 0);
            }
         }
      } finally {
         MemoryUtil.memFree(vertexData);
      }
   }

   // ───────────────────────── per-frame swarm ─────────────────────────

   private final float[] axis = new float[3];
   private final float[] side = new float[3];
   private final float[] up = new float[3];
   private final float[] here = new float[3];
   private final float[] ahead = new float[3];

   private void buildSwarm(float env, boolean fading, float hurt, float time, float orbit, float bodyHeight, float size) {
      int idx = 0;
      float planeSpin = time * 0.21F;
      float tilt = 0.26F + 0.10F * (float) Math.sin(time * 0.37F);
      for (int d = 0; d < DROPS; d++) {
         int group = d / 3;
         int bead = d % 3;
         float seed = d / 12.0F;
         float phase = time * 1.28F + group * TAU / 3.0F
            - bead * (0.34F + 0.045F * (float) Math.sin(time * 2.3F + group) + hurt * 0.11F);

         // Each drop joins the swarm a little later than the one before it.
         float local = clamp01((env - seed * 0.42F) / 0.52F);
         float settle = (float) Easings.BACK_OUT.ease(local);
         float spread = fading ? 1.0F + (1.0F - env) * 1.9F : 1.0F + (1.0F - clamp01(settle)) * 1.6F;
         float radius = orbit * (0.94F + 0.07F * (float)Math.sin(phase * 2) + hurt * 0.18F) * spread;
         float lift = bodyHeight * (0.16F * (group - 1) + 0.085F * (float)Math.sin(phase * 2 + time));

         orbitPoint(here, phase, radius, lift, tilt, planeSpin);
         orbitPoint(ahead, phase + 0.02F, radius, lift, tilt, planeSpin);

         // The tail trails the flight direction, the bend curls away from the body.
         axis[0] = here[0] - ahead[0];
         axis[1] = here[1] - ahead[1];
         axis[2] = here[2] - ahead[2];
         normalize(axis);
         side[0] = here[0];
         side[1] = here[1] * 0.4F;
         side[2] = here[2];
         orthogonalize(side, axis);
         cross(up, axis, side);

         float scale = size * (bead == 0 ? 0.174F : bead == 1 ? 0.091F : 0.054F) * Math.max(0.0F, settle) * (1.0F + hurt * 0.22F);
         // On the way out the drop is flicked away and smears along its own axis.
         float stretch = fading ? 1.0F + (1.0F - env) * 1.5F : 1.0F + (1.0F - clamp01(settle)) * 0.5F;
         if (scale <= 1.0E-4F) {
            idx = collapse(idx, here);
            continue;
         }
         idx = emitDrop(idx, scale, stretch * (bead == 0 ? 0.91F : 0.62F));
      }
   }

   /** Circle of the given radius, tilted about X and then spun about Y, so the swarm's plane drifts. */
   private static void orbitPoint(float[] out, float phase, float radius, float lift, float tilt, float spin) {
      float x = (float) Math.cos(phase) * radius;
      float z = (float) Math.sin(phase) * radius;
      float ct = (float) Math.cos(tilt);
      float st = (float) Math.sin(tilt);
      float y = lift + z * st;
      z = z * ct;
      float cs = (float) Math.cos(spin);
      float ss = (float) Math.sin(spin);
      out[0] = x * cs - z * ss;
      out[1] = y;
      out[2] = x * ss + z * cs;
   }

   private int emitDrop(int idx, float scale, float stretch) {
      for (int ring = 0; ring < RINGS; ring++) {
         for (int seg = 0; seg < SEGMENTS; seg++) {
            int a = ring * (SEGMENTS + 1) + seg;
            int b = (ring + 1) * (SEGMENTS + 1) + seg;
            int c = (ring + 1) * (SEGMENTS + 1) + seg + 1;
            int e = ring * (SEGMENTS + 1) + seg + 1;
            idx = putVert(idx, a, scale, stretch);
            idx = putVert(idx, b, scale, stretch);
            idx = putVert(idx, c, scale, stretch);
            idx = putVert(idx, a, scale, stretch);
            idx = putVert(idx, c, scale, stretch);
            idx = putVert(idx, e, scale, stretch);
         }
      }
      return idx;
   }

   /** Writes a drop's worth of degenerate vertices, so the vertex count never changes. */
   private int collapse(int idx, float[] center) {
      for (int i = 0; i < DROP_VERTS; i++) {
         geometry[idx++] = center[0];
         geometry[idx++] = center[1];
         geometry[idx++] = center[2];
         geometry[idx++] = 0.0F;
         geometry[idx++] = 1.0F;
         geometry[idx++] = 0.0F;
      }
      return idx;
   }

   private int putVert(int idx, int gridIndex, float scale, float stretch) {
      int g = gridIndex * 3;
      float lx = SHAPE[g] * scale;
      float ly = SHAPE[g + 1] * scale * stretch;
      float lz = SHAPE[g + 2] * scale;
      geometry[idx++] = here[0] + lx * side[0] + ly * axis[0] + lz * up[0];
      geometry[idx++] = here[1] + lx * side[1] + ly * axis[1] + lz * up[1];
      geometry[idx++] = here[2] + lx * side[2] + ly * axis[2] + lz * up[2];
      float nx = SHAPE_NORMAL[g];
      float ny = SHAPE_NORMAL[g + 1] / stretch;
      float nz = SHAPE_NORMAL[g + 2];
      float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
      if (len < 1.0E-6F) {
         nx = 0.0F;
         ny = 1.0F;
         nz = 0.0F;
         len = 1.0F;
      }
      nx /= len;
      ny /= len;
      nz /= len;
      geometry[idx++] = nx * side[0] + ny * axis[0] + nz * up[0];
      geometry[idx++] = nx * side[1] + ny * axis[1] + nz * up[1];
      geometry[idx++] = nx * side[2] + ny * axis[2] + nz * up[2];
      return idx;
   }

   // ───────────────────────── the teardrop itself ─────────────────────────

   private static void buildShape() {
      float[] p = new float[3];
      float[] dt = new float[3];
      float[] dp = new float[3];
      float[] n = new float[3];
      float h = 1.0E-3F;
      for (int ring = 0; ring <= RINGS; ring++) {
         float t = (float) Math.PI * ring / RINGS;
         for (int seg = 0; seg <= SEGMENTS; seg++) {
            float phi = TAU * seg / SEGMENTS;
            surface(p, t, phi);
            int g = (ring * (SEGMENTS + 1) + seg) * 3;
            SHAPE[g] = p[0];
            SHAPE[g + 1] = p[1];
            SHAPE[g + 2] = p[2];

            // Normal from the two surface tangents; the profile is bent, so an analytic normal is not worth it.
            surface(dt, Math.min((float) Math.PI, t + h), phi);
            surface(dp, t, phi + h);
            dt[0] -= p[0];
            dt[1] -= p[1];
            dt[2] -= p[2];
            dp[0] -= p[0];
            dp[1] -= p[1];
            dp[2] -= p[2];
            // Both finite differences are O(h). Their unscaled cross product falls below
            // normalize's epsilon, replacing almost every normal with the same axis.
            normalize(dt);
            normalize(dp);
            cross(n, dt, dp);
            normalize(n);
            // Point it away from the axis; at the poles fall back to the axis direction.
            float rx = p[0] - BEND * Math.max(0.0F, p[1]) * Math.max(0.0F, p[1]);
            float rz = p[2];
            float radial = (float) Math.sqrt(rx * rx + rz * rz);
            if (radial < 1.0E-4F) {
               n[0] = 0.0F;
               n[1] = p[1] >= 0.0F ? 1.0F : -1.0F;
               n[2] = 0.0F;
            } else if (n[0] * rx + n[2] * rz < 0.0F) {
               n[0] = -n[0];
               n[1] = -n[1];
               n[2] = -n[2];
            }
            SHAPE_NORMAL[g] = n[0];
            SHAPE_NORMAL[g + 1] = n[1];
            SHAPE_NORMAL[g + 2] = n[2];
         }
      }
   }

   /**
    * Teardrop of revolution: {@code r = sin(t) * sin(t/2)^1.6} gives a round cap at {@code t = PI} and a sharp point at
    * {@code t = 0}, and the tip is swept sideways to make the drop a comma.
    */
   private static void surface(float[] out, float t, float phi) {
      float y = (float) Math.cos(t);
      float r = (float) (Math.sin(t) * Math.pow(Math.sin(t * 0.5F), 1.6));
      float tip = Math.max(0.0F, y);
      out[0] = r * (float) Math.cos(phi) + BEND * tip * tip;
      out[1] = y;
      out[2] = r * (float) Math.sin(phi);
   }

   // ───────────────────────── vector helpers ─────────────────────────

   private static void cross(float[] out, float[] a, float[] b) {
      float x = a[1] * b[2] - a[2] * b[1];
      float y = a[2] * b[0] - a[0] * b[2];
      float z = a[0] * b[1] - a[1] * b[0];
      out[0] = x;
      out[1] = y;
      out[2] = z;
   }

   private static void normalize(float[] v) {
      float len = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
      if (len < 1.0E-6F) {
         v[0] = 0.0F;
         v[1] = 1.0F;
         v[2] = 0.0F;
         return;
      }
      v[0] /= len;
      v[1] /= len;
      v[2] /= len;
   }

   /** Makes {@code v} perpendicular to the unit vector {@code axis} and unit length. */
   private static void orthogonalize(float[] v, float[] unitAxis) {
      float dot = v[0] * unitAxis[0] + v[1] * unitAxis[1] + v[2] * unitAxis[2];
      v[0] -= unitAxis[0] * dot;
      v[1] -= unitAxis[1] * dot;
      v[2] -= unitAxis[2] * dot;
      if (v[0] * v[0] + v[1] * v[1] + v[2] * v[2] < 1.0E-8F) {
         v[0] = unitAxis[1];
         v[1] = unitAxis[2];
         v[2] = unitAxis[0];
         float dot2 = v[0] * unitAxis[0] + v[1] * unitAxis[1] + v[2] * unitAxis[2];
         v[0] -= unitAxis[0] * dot2;
         v[1] -= unitAxis[1] * dot2;
         v[2] -= unitAxis[2] * dot2;
      }
      normalize(v);
   }

   private static float clamp01(float value) {
      return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
   }
}
