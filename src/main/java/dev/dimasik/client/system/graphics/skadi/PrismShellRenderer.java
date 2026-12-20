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
 * "Призма": a crystal cage of flat facets around the target. Every facet carries its own centroid, so the whole
 * animation lives in the vertex shader — the shards fly in from outside, spinning, and lock into the shell bottom-first,
 * then peel off top-first and spin away when the target is let go. The fragment shader gives them a thin-film sheen
 * whose hue follows the viewing angle, with the facet edges burning white.
 */
public final class PrismShellRenderer {
   private static final PrismShellRenderer INSTANCE = new PrismShellRenderer();

   public static PrismShellRenderer getInstance() {
      return INSTANCE;
   }

   /** Two subdivisions of an icosahedron: 320 facets, dense enough to read as a sphere and coarse enough to look cut. */
   private static final int SUBDIVISIONS = 2;
   private static final int FACES = 20 * (1 << (2 * SUBDIVISIONS));
   private static final int VERTS = FACES * 3;
   /** Position, face normal, facet centroid, barycentric corner. */
   private static final int FLOATS_PER_VERT = 12;
   private static final float[] GEOMETRY = new float[VERTS * FLOATS_PER_VERT];
   private static final Identifier SPARKLE = Identifier.parse("dimasik:skadi/textures/targetesp/glow.png");

   private static final VertexFormat FORMAT = VertexFormat.builder(0)
      .addAttribute("Position", GpuFormat.RGB32_FLOAT)
      .addAttribute("Normal", GpuFormat.RGB32_FLOAT)
      .addAttribute("Facet", GpuFormat.RGB32_FLOAT)
      .addAttribute("Bary", GpuFormat.RGB32_FLOAT).build();
   private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
      .withSampler("Tex0").withUniform("PrismUniforms", UniformType.UNIFORM_BUFFER).build();
   private static final RenderPipeline DEPTH = pipeline(true);
   private static final RenderPipeline NO_DEPTH = pipeline(false);

   static {
      buildShell();
   }

   private PrismShellRenderer() {
   }

   private static RenderPipeline pipeline(boolean depth) {
      return RenderPipeline.builder()
         .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/prism_" + depth))
         .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/prism_shell"))
         .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/prism_shell"))
         .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
         // Additive: the facets are light, and it keeps the two layers of the cage from fighting over draw order.
         .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
         .withDepthStencilState(new DepthStencilState(depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
         .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
   }

   public void render(GpuBufferSlice projection, Matrix4f modelView, boolean depth, int colorA, int colorB,
                      float opacity, float env, float hurt, float direction, float time, SkadiOccluder occluder) {
      if (projection == null || opacity <= 0.002F || env <= 0.002F) return;
      if (!SkadiSurface.ready()) return;
      var sparkle = Minecraft.getInstance().getTextureManager().getTexture(SPARKLE);
      if (sparkle == null || sparkle.getTextureView() == null) return;

      var device = RenderSystem.getDevice();
      ByteBuffer vertexData = MemoryUtil.memAlloc(GEOMETRY.length * Float.BYTES);
      try (MemoryStack stack = MemoryStack.stackPush()) {
         vertexData.asFloatBuffer().put(GEOMETRY);
         var uniformData = Std140Builder.onStack(stack, 144)
            .putMat4f(modelView)
            .putVec4((colorA >> 16 & 0xFF) / 255.0F, (colorA >> 8 & 0xFF) / 255.0F, (colorA & 0xFF) / 255.0F, opacity)
            .putVec4((colorB >> 16 & 0xFF) / 255.0F, (colorB >> 8 & 0xFF) / 255.0F, (colorB & 0xFF) / 255.0F, time)
            .putVec4(env, hurt, direction, 0.0F)
            .putVec4(occluder.localX(), occluder.localY(), occluder.localZ(), occluder.flag())
            .putVec4(occluder.radiusXZ(), occluder.radiusY(), occluder.radiusXZ(), 0.0F).get();
         try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP prism vertices", GpuBuffer.USAGE_VERTEX, vertexData);
              VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP prism uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
            var encoder = device.createCommandEncoder();
            try (var pass = SkadiSurface.depthView() == null
                    ? encoder.createRenderPass(() -> "TargetESP prism", SkadiSurface.colorView(), Optional.empty())
                    : encoder.createRenderPass(() -> "TargetESP prism", SkadiSurface.colorView(), Optional.empty(),
                       SkadiSurface.depthView(), OptionalDouble.empty())) {
               pass.setPipeline(depth ? DEPTH : NO_DEPTH);
               pass.setUniform("Projection", projection);
               pass.setUniform("PrismUniforms", uniforms.buffer());
               pass.bindTexture("Tex0", sparkle.getTextureView(), sparkle.getSampler());
               pass.setVertexBuffer(0, vertices.slice());
               pass.draw(VERTS, 1, 0, 0);
            }
         }
      } finally {
         MemoryUtil.memFree(vertexData);
      }
   }

   // ───────────────────────── geometry ─────────────────────────

   private static void buildShell() {
      float t = (float) ((1.0 + Math.sqrt(5.0)) / 2.0);
      float[][] base = {
         {-1, t, 0}, {1, t, 0}, {-1, -t, 0}, {1, -t, 0},
         {0, -1, t}, {0, 1, t}, {0, -1, -t}, {0, 1, -t},
         {t, 0, -1}, {t, 0, 1}, {-t, 0, -1}, {-t, 0, 1}
      };
      for (float[] v : base) normalize(v);
      int[][] faces = {
         {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
         {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
         {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
         {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
      };
      int[] cursor = {0};
      for (int[] face : faces) {
         subdivide(cursor, base[face[0]], base[face[1]], base[face[2]], SUBDIVISIONS);
      }
   }

   private static void subdivide(int[] cursor, float[] a, float[] b, float[] c, int depth) {
      if (depth == 0) {
         putFace(cursor, a, b, c);
         return;
      }
      float[] ab = midpoint(a, b);
      float[] bc = midpoint(b, c);
      float[] ca = midpoint(c, a);
      subdivide(cursor, a, ab, ca, depth - 1);
      subdivide(cursor, ab, b, bc, depth - 1);
      subdivide(cursor, ca, bc, c, depth - 1);
      subdivide(cursor, ab, bc, ca, depth - 1);
   }

   private static void putFace(int[] cursor, float[] a, float[] b, float[] c) {
      float[] centroid = {(a[0] + b[0] + c[0]) / 3.0F, (a[1] + b[1] + c[1]) / 3.0F, (a[2] + b[2] + c[2]) / 3.0F};
      normalize(centroid);
      float[] normal = {
         (b[1] - a[1]) * (c[2] - a[2]) - (b[2] - a[2]) * (c[1] - a[1]),
         (b[2] - a[2]) * (c[0] - a[0]) - (b[0] - a[0]) * (c[2] - a[2]),
         (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
      };
      normalize(normal);
      // Flat shading, and the normal must point out of the shell.
      if (normal[0] * centroid[0] + normal[1] * centroid[1] + normal[2] * centroid[2] < 0.0F) {
         normal[0] = -normal[0];
         normal[1] = -normal[1];
         normal[2] = -normal[2];
      }
      putVert(cursor, a, normal, centroid, 0);
      putVert(cursor, b, normal, centroid, 1);
      putVert(cursor, c, normal, centroid, 2);
   }

   private static void putVert(int[] cursor, float[] position, float[] normal, float[] centroid, int corner) {
      int idx = cursor[0];
      GEOMETRY[idx++] = position[0];
      GEOMETRY[idx++] = position[1];
      GEOMETRY[idx++] = position[2];
      GEOMETRY[idx++] = normal[0];
      GEOMETRY[idx++] = normal[1];
      GEOMETRY[idx++] = normal[2];
      GEOMETRY[idx++] = centroid[0];
      GEOMETRY[idx++] = centroid[1];
      GEOMETRY[idx++] = centroid[2];
      GEOMETRY[idx++] = corner == 0 ? 1.0F : 0.0F;
      GEOMETRY[idx++] = corner == 1 ? 1.0F : 0.0F;
      GEOMETRY[idx++] = corner == 2 ? 1.0F : 0.0F;
      cursor[0] = idx;
   }

   private static float[] midpoint(float[] a, float[] b) {
      float[] m = {(a[0] + b[0]) * 0.5F, (a[1] + b[1]) * 0.5F, (a[2] + b[2]) * 0.5F};
      normalize(m);
      return m;
   }

   private static void normalize(float[] v) {
      float len = (float) Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
      if (len < 1.0E-6F) return;
      v[0] /= len;
      v[1] /= len;
      v[2] /= len;
   }
}
