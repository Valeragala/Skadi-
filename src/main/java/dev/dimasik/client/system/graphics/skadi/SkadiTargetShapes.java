package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.dimasik.client.system.graphics.skadi.ToshibaRender.Immediate;
import dev.dimasik.client.system.graphics.skadi.ToshibaRender.RenderFrame;
import dev.dimasik.client.system.graphics.skadi.ToshibaRender.RenderLayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Geometry and timing for the target shapes that have no counterpart in the older ESP set: a honeycomb shell that builds
 * itself cell by cell, a vortex ribbon that draws and unwinds itself, and the mote swarm that orbits inside the nebula
 * field. Each shape owns its appear and disappear animation; {@link #update} drives all of them.
 */
public final class SkadiTargetShapes {
   private static final float TAU = (float) (Math.PI * 2.0);
   private static final int RED = 0xFFFF2828;

   private static final RenderLayer TRI_LAYER = new RenderLayer("skadi_shape_tri", PrimitiveTopology.TRIANGLES,
      null, true, true, 1 << 18);
   private static final RenderLayer QUAD_LAYER = new RenderLayer("skadi_shape_quad", PrimitiveTopology.QUADS,
      null, true, true, 1 << 17);
   private static final RenderLayer SPARK_LAYER = new RenderLayer("skadi_shape_spark", PrimitiveTopology.QUADS,
      Identifier.parse("dimasik:skadi/textures/targetesp/glow.png"), true, true, 1 << 16);

   private final Minecraft mc = Minecraft.getInstance();
   private float time;
   private long lastNano;
   private float env;
   private boolean fading;
   private float hitWave = NO_WAVE;
   private float lastHurt;
   private float spin;
   private float lastDt = 1.0F / 60.0F;

   /** A hit ripple at or past this point has died out; the shaders treat anything this large as "no ripple". */
   private static final float NO_WAVE = 2.0F;

   public void reset() {
      time = 0.0F;
      lastNano = 0L;
      env = 0.0F;
      fading = false;
      hitWave = NO_WAVE;
      lastHurt = 0.0F;
      spin = 0.0F;
      lastDt = 1.0F / 60.0F;
   }

   /** Advances the shared clock and the presence envelope; {@code attack} and {@code release} are in seconds. */
   public void update(boolean live, float speed, float attack, float release) {
      long now = System.nanoTime();
      float dt = lastNano == 0L ? 1.0F / 60.0F : Math.min((now - lastNano) / 1.0E9F, 0.1F);
      lastNano = now;
      lastDt = dt;
      time += dt * Math.max(0.05F, speed);
      fading = !live;
      float rate = dt / Math.max(0.05F, live ? attack : release);
      env = live ? Math.min(1.0F, env + rate) : Math.max(0.0F, env - rate);
      if (hitWave < NO_WAVE) hitWave = Math.min(NO_WAVE, hitWave + dt * 1.9F);
   }

   /**
    * Starts a ripple the moment the target takes a hit and reports how far it has spread. Driven by the raw hit
    * impulse, not by the red-tint setting, so the reaction is there whatever the colour options say.
    */
   /**
    * Integrated orbit angle for the swarms: a hit speeds them up and they coast back down as the impulse fades, so the
    * motion never jumps the way a wall-clock angle would. Call it once per frame.
    */
   public float spin(float hurt, float speed) {
      spin += lastDt * Math.max(0.05F, speed) * (0.80F + Math.min(1.0F, Math.max(0.0F, hurt)) * 2.4F);
      return spin;
   }

   public float hitWave(float hurt) {
      if (hurt > 0.60F && lastHurt <= 0.60F) hitWave = 0.0F;
      lastHurt = hurt;
      return hitWave;
   }

   public float env() {
      return env;
   }

   public boolean fading() {
      return fading;
   }

   public float time() {
      return time;
   }

   // ───────────────────────────── Соты ─────────────────────────────
   // Hex plates pinned to an ellipsoid around the body. They fly in from outside in a wave that climbs from the feet,
   // breathe while the target is held, and shatter outward top-first when it is dropped.

   private static final int CELLS = 46;
   private static final float STAGGER = 0.55F;
   private final float[] hexOuterX = new float[7];
   private final float[] hexOuterY = new float[7];
   private final float[] hexOuterZ = new float[7];
   private final float[] hexInnerX = new float[7];
   private final float[] hexInnerY = new float[7];
   private final float[] hexInnerZ = new float[7];

   public void drawHoneycomb(RenderFrame frame, Immediate immediate, LivingEntity target, Vec3 position,
                             int colorA, int colorB, float hurt, SkadiOccluder occluder) {
      if (env <= 0.001F) return;
      Vec3 cam = mc.gameRenderer.mainCamera().position();
      float bodyHeight = target.getBbHeight();
      float radiusXZ = Math.max(0.42F, target.getBbWidth() * 0.78F);
      float radiusY = Math.max(0.55F, bodyHeight * 0.56F);

      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(position.x - cam.x, position.y - cam.y + bodyHeight * 0.5F, position.z - cam.z);
      matrices.mulPose(Axis.YP.rotationDegrees(time * 16.0F));
      Matrix4f matrix = matrices.last().pose();
      // The pose is already centred on the body, and the spin about Y cannot tilt a shape that is round in XZ.
      occluder.space(0.0F, 0.0F, 0.0F);
      occluder.beginFrame(matrix);
      VertexConsumer buffer = immediate.getBuffer(TRI_LAYER);

      float[] ox = hexOuterX;
      float[] oy = hexOuterY;
      float[] oz = hexOuterZ;
      float[] ix = hexInnerX;
      float[] iy = hexInnerY;
      float[] iz = hexInnerZ;
      float breathe = 1.0F + 0.035F * (float) Math.sin(time * 1.7F) + hurt * 0.16F;
      float area = (float) (4.0 * Math.PI * radiusXZ * radiusY) / CELLS;
      float hexRadius = (float) Math.sqrt(Math.max(area, 1.0E-4F) / 2.598F) * 1.04F;

      for (int i = 0; i < CELLS; i++) {
         float dy = 1.0F - 2.0F * (i + 0.5F) / CELLS;
         float ring = (float) Math.sqrt(Math.max(0.0F, 1.0F - dy * dy));
         float phi = i * 2.39996323F;
         float dx = (float) Math.cos(phi) * ring;
         float dz = (float) Math.sin(phi) * ring;
         float height = (dy + 1.0F) * 0.5F;

         float scale;
         float push;
         float twist;
         float fade;
         if (!fading) {
            // Bottom cells land first: the shell knits itself upwards.
            float p = clamp01(env * (1.0F + STAGGER) - (1.0F - height) * STAGGER);
            scale = (float) Easings.BACK_OUT.ease(p);
            push = (1.0F - (float) Easings.EXPO_OUT.ease(p)) * 1.8F;
            twist = (1.0F - p) * 170.0F;
            fade = (float) Easings.QUAD_OUT.ease(p);
         } else {
            // Crown cells leave first, spinning away from the body.
            float o = clamp01((1.0F - env) * (1.0F + STAGGER) - height * STAGGER);
            scale = 1.0F - o * 0.8F;
            push = o * o * 2.6F;
            twist = o * 260.0F;
            fade = 1.0F - o;
         }
         if (fade <= 0.004F || scale <= 0.004F) continue;

         float mul = (1.0F + push) * breathe;
         float cx = dx * radiusXZ * mul;
         float cy = dy * radiusY * mul;
         float cz = dz * radiusXZ * mul;
         // "Сквозь таргета" off: a plate that has turned to the far side is behind the body, so it goes.
         if (occluder.hidden(cx, cy, cz)) continue;

         // Tangent frame of the plate, so every hex lies flat on the shell.
         float ux = Math.abs(dy) > 0.985F ? 1.0F : 0.0F;
         float uy = Math.abs(dy) > 0.985F ? 0.0F : 1.0F;
         float t1x = uy * dz - 0.0F * dy;
         float t1y = 0.0F * dx - ux * dz;
         float t1z = ux * dy - uy * dx;
         float t1len = (float) Math.sqrt(t1x * t1x + t1y * t1y + t1z * t1z);
         if (t1len < 1.0E-5F) continue;
         t1x /= t1len;
         t1y /= t1len;
         t1z /= t1len;
         float t2x = dy * t1z - dz * t1y;
         float t2y = dz * t1x - dx * t1z;
         float t2z = dx * t1y - dy * t1x;

         int base = lerpRgb(colorA, colorB, clamp01(height * 0.75F + 0.18F * (float) Math.sin(time * 1.4F + i * 0.6F)));
         base = lerpRgb(base, RED, hurt * 0.85F);
         float flicker = 0.82F + 0.18F * (float) Math.sin(time * 5.1F + i * 2.3F);
         int edge = withAlpha(base, (int) (225.0F * fade * flicker));
         int fill = withAlpha(base, (int) (40.0F * fade));

         float outer = hexRadius * scale;
         float inner = outer * 0.60F;
         for (int k = 0; k <= 6; k++) {
            double a = Math.toRadians(twist + k * 60.0F);
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            ox[k] = cx + (t1x * ca + t2x * sa) * outer;
            oy[k] = cy + (t1y * ca + t2y * sa) * outer;
            oz[k] = cz + (t1z * ca + t2z * sa) * outer;
            ix[k] = cx + (t1x * ca + t2x * sa) * inner;
            iy[k] = cy + (t1y * ca + t2y * sa) * inner;
            iz[k] = cz + (t1z * ca + t2z * sa) * inner;
         }
         for (int k = 0; k < 6; k++) {
            // Border band of the cell.
            tri(buffer, matrix, ox[k], oy[k], oz[k], ox[k + 1], oy[k + 1], oz[k + 1], ix[k + 1], iy[k + 1], iz[k + 1], edge);
            tri(buffer, matrix, ox[k], oy[k], oz[k], ix[k + 1], iy[k + 1], iz[k + 1], ix[k], iy[k], iz[k], edge);
            // Faint pane inside it, so the body stays readable.
            tri(buffer, matrix, cx, cy, cz, ix[k], iy[k], iz[k], ix[k + 1], iy[k + 1], iz[k + 1], fill);
         }
      }
      matrices.popPose();
   }

   // ───────────────────────────── Вихрь ─────────────────────────────
   // A double helix ribbon that draws itself from the feet up on appear and unwinds upwards on exit, with a light pulse
   // running along it and sparks riding the strands.

   private static final int VORTEX_SEGMENTS = 64;
   private static final int SPARKS = 10;
   private static final float VORTEX_TURNS = 2.6F;
   private final float[] vortexSide0 = new float[3];
   private final float[] vortexSide1 = new float[3];
   private final float[] vortexX = new float[VORTEX_SEGMENTS + 1];
   private final float[] vortexY = new float[VORTEX_SEGMENTS + 1];
   private final float[] vortexZ = new float[VORTEX_SEGMENTS + 1];

   public void drawVortex(RenderFrame frame, Immediate immediate, LivingEntity target, Vec3 position,
                          int colorA, int colorB, float hurt, SkadiOccluder occluder) {
      if (env <= 0.001F) return;
      Vec3 cam = mc.gameRenderer.mainCamera().position();
      float bodyHeight = Math.max(0.8F, target.getBbHeight() * 1.08F);
      float baseRadius = Math.max(0.42F, target.getBbWidth() * 0.86F);

      double bx = position.x - cam.x;
      double by = position.y - cam.y;
      double bz = position.z - cam.z;

      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(bx, by, bz);
      Matrix4f matrix = matrices.last().pose();
      // The pose sits at the target's feet, so the body's centre is half its height above it.
      occluder.space(0.0F, target.getBbHeight() * 0.5F, 0.0F);
      occluder.beginFrame(matrix);
      VertexConsumer buffer = immediate.getBuffer(TRI_LAYER);

      // Drawn arc of the helix: it grows from the feet while appearing and its tail chases the head while leaving.
      float grow = (float) Easings.CUBIC_OUT.ease(clamp01(env));
      float s0 = fading ? 1.0F - env : 0.0F;
      float s1 = fading ? 1.0F : grow;
      if (s1 - s0 <= 0.01F) {
         matrices.popPose();
         return;
      }
      float radialMul = 1.0F + (fading ? (1.0F - env) * 0.55F : (1.0F - env) * 0.85F) + hurt * 0.12F;
      float head = fract(time * 0.30F);

      float[] side0 = vortexSide0;
      float[] side1 = vortexSide1;
      float[] px = vortexX;
      float[] py = vortexY;
      float[] pz = vortexZ;

      for (int strand = 0; strand < 2; strand++) {
         float phase = time * 1.9F + strand * (float) Math.PI;
         for (int j = 0; j <= VORTEX_SEGMENTS; j++) {
            float s = s0 + (s1 - s0) * j / VORTEX_SEGMENTS;
            float angle = s * VORTEX_TURNS * TAU + phase;
            float radius = baseRadius * (0.40F + 0.62F * s) * radialMul;
            px[j] = (float) Math.cos(angle) * radius;
            py[j] = bodyHeight * s;
            pz[j] = (float) Math.sin(angle) * radius;
         }
         float width = 0.085F * (0.55F + 0.45F * env) * (1.0F + hurt * 0.4F);
         for (int j = 0; j < VORTEX_SEGMENTS; j++) {
            float u0 = (float) j / VORTEX_SEGMENTS;
            float u1 = (float) (j + 1) / VORTEX_SEGMENTS;
            // Segments that pass round the back of the body drop out, leaving the strand cut by the target.
            if (occluder.hidden((px[j] + px[j + 1]) * 0.5F, (py[j] + py[j + 1]) * 0.5F, (pz[j] + pz[j + 1]) * 0.5F)) {
               continue;
            }
            float s = s0 + (s1 - s0) * u0;
            float w0 = width * (float) Math.pow(Math.sin(Math.PI * u0), 0.55);
            float w1 = width * (float) Math.pow(Math.sin(Math.PI * u1), 0.55);
            // Ribbon width turned towards the camera, so the strand always reads as a flat glowing band.
            sideVector(side0, px[j], py[j], pz[j], px[j + 1] - px[j], py[j + 1] - py[j], pz[j + 1] - pz[j], bx, by, bz);
            sideVector(side1, px[j + 1], py[j + 1], pz[j + 1], px[j + 1] - px[j], py[j + 1] - py[j], pz[j + 1] - pz[j], bx, by, bz);

            float ringDist = Math.abs(s - head);
            ringDist = Math.min(ringDist, 1.0F - ringDist);
            float pulse = (float) Math.exp(-Math.pow(ringDist / 0.10F, 2.0));
            int col = lerpRgb(colorA, colorB, clamp01(s * 0.85F + 0.15F * strand));
            col = lerpRgb(col, 0xFFFFFFFF, pulse * 0.6F);
            col = lerpRgb(col, RED, hurt * 0.8F);
            int alpha = (int) (Math.min(255.0F, (120.0F + 135.0F * pulse) * (fading ? env : (float) Easings.QUAD_OUT.ease(env))));
            int colorStart = withAlpha(col, alpha);
            int colorEnd = withAlpha(col, (int) (alpha * 0.92F));

            tri(buffer, matrix,
               px[j] + side0[0] * w0, py[j] + side0[1] * w0, pz[j] + side0[2] * w0,
               px[j] - side0[0] * w0, py[j] - side0[1] * w0, pz[j] - side0[2] * w0,
               px[j + 1] - side1[0] * w1, py[j + 1] - side1[1] * w1, pz[j + 1] - side1[2] * w1, colorStart);
            tri(buffer, matrix,
               px[j] + side0[0] * w0, py[j] + side0[1] * w0, pz[j] + side0[2] * w0,
               px[j + 1] - side1[0] * w1, py[j + 1] - side1[1] * w1, pz[j + 1] - side1[2] * w1,
               px[j + 1] + side1[0] * w1, py[j + 1] + side1[1] * w1, pz[j + 1] + side1[2] * w1, colorEnd);
         }
      }

      // Sparks shaken off the strands; on the way out they are flung up and over the head.
      VertexConsumer sparks = immediate.getBuffer(SPARK_LAYER);
      for (int i = 0; i < SPARKS; i++) {
         float s = fract(0.137F * i + time * 0.26F);
         if (s < s0 || s > s1) continue;
         float angle = s * VORTEX_TURNS * TAU + time * 1.9F + (i % 2) * (float) Math.PI + 0.45F;
         float radius = baseRadius * (0.40F + 0.62F * s) * radialMul * (1.08F + 0.12F * (float) Math.sin(time * 3.0F + i));
         float lift = fading ? (1.0F - env) * 1.5F : 0.0F;
         float life = (float) Math.sin(Math.PI * clamp01((s - s0) / Math.max(0.05F, s1 - s0)));
         int col = lerpRgb(lerpRgb(colorA, colorB, s), 0xFFFFFFFF, 0.35F);
         col = lerpRgb(col, RED, hurt * 0.8F);
         int alpha = (int) (200.0F * life * (fading ? env : env * env));
         if (alpha <= 3) continue;
         float size = (0.10F + 0.05F * life) * (1.0F + lift * 0.4F);
         float sx = (float) Math.cos(angle) * radius;
         float sy = bodyHeight * s + lift;
         float sz = (float) Math.sin(angle) * radius;
         if (occluder.hidden(sx, sy, sz)) continue;
         glow(sparks, matrices, sx, sy, sz, size, withAlpha(col, alpha));
      }
      matrices.popPose();
   }

   // ───────────────────────────── Небула: мотес ─────────────────────────────
   // Bright motes carried by the nebula's filaments. They spiral in from far out while the field knits itself together and
   // are flung outwards when the target is dropped, so the sparse cloud always has something moving in it.

   private static final int MOTES = 22;

   public void drawNebulaMotes(RenderFrame frame, Immediate immediate, LivingEntity target, Vec3 position,
                               int colorA, int colorB, float hurt, SkadiOccluder occluder) {
      if (env <= 0.001F) return;
      Vec3 cam = mc.gameRenderer.mainCamera().position();
      float bodyHeight = target.getBbHeight();
      float radiusXZ = Math.max(0.50F, target.getBbWidth() * 1.05F);
      float radiusY = Math.max(0.62F, bodyHeight * 0.66F);

      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(position.x - cam.x, position.y - cam.y + bodyHeight * 0.5F, position.z - cam.z);
      occluder.space(0.0F, 0.0F, 0.0F);
      occluder.beginFrame(matrices.last().pose());
      VertexConsumer sparks = immediate.getBuffer(SPARK_LAYER);

      for (int i = 0; i < MOTES; i++) {
         float seed = hash(i * 1.37F);
         float seed2 = hash(i * 4.11F + 2.3F);
         // Each mote rides one of the three filaments; the spiral is the same one the shader paints.
         float arm = (i % 3) * (TAU / 3.0F);
         float climb = fract(seed + time * (0.085F + seed2 * 0.07F));
         float dy = climb * 2.0F - 1.0F;
         float ring = (float) Math.sqrt(Math.max(0.0F, 1.0F - dy * dy));
         float angle = arm + dy * 2.6F + time * 1.15F;

         float delay = seed * 0.55F;
         float local = clamp01((env - delay) / 0.45F);
         if (local <= 0.002F) continue;
         float settle = (float) Easings.EXPO_OUT.ease(local);
         // Far out and faint on the way in, flung outwards on the way out.
         float spread = fading ? 1.0F + (1.0F - env) * 2.1F : 1.0F + (1.0F - settle) * 2.4F;

         float r = radiusXZ * (0.80F + 0.28F * seed2) * ring * spread;
         float x = (float) Math.cos(angle) * r;
         float z = (float) Math.sin(angle) * r;
         float y = dy * radiusY * (0.94F + 0.1F * (float) Math.sin(time * 1.7F + seed * 9.0F));

         if (occluder.hidden(x, y, z)) continue;

         float twinkle = 0.45F + 0.55F * (float) Math.sin(time * (2.1F + seed2 * 3.4F) + seed * 21.0F);
         int col = lerpRgb(colorA, colorB, climb);
         col = lerpRgb(col, 0xFFFFFFFF, 0.25F + twinkle * 0.35F);
         col = lerpRgb(col, RED, hurt * 0.8F);
         int alpha = (int) (205.0F * settle * twinkle * (fading ? env * env : 1.0F));
         if (alpha <= 3) continue;
         float size = (0.030F + 0.030F * seed2 + 0.016F * twinkle) * (0.5F + 0.5F * settle) * (1.0F + hurt * 0.4F);
         glow(sparks, matrices, x, y, z, size, withAlpha(col, alpha));
      }
      matrices.popPose();
   }

   // ───────────────────────────── helpers ─────────────────────────────

   /** Unit vector perpendicular to the curve and to the view ray, i.e. the ribbon's width direction. */
   private static void sideVector(float[] out, float px, float py, float pz, float tx, float ty, float tz,
                                  double bx, double by, double bz) {
      float vx = (float) (bx + px);
      float vy = (float) (by + py);
      float vz = (float) (bz + pz);
      float sx = ty * vz - tz * vy;
      float sy = tz * vx - tx * vz;
      float sz = tx * vy - ty * vx;
      float len = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (len < 1.0E-6F) {
         out[0] = 0.0F;
         out[1] = 1.0F;
         out[2] = 0.0F;
         return;
      }
      out[0] = sx / len;
      out[1] = sy / len;
      out[2] = sz / len;
   }

   private static void tri(VertexConsumer buffer, Matrix4f matrix, float x1, float y1, float z1,
                           float x2, float y2, float z2, float x3, float y3, float z3, int color) {
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >>> 24;
      if (a <= 0) return;
      buffer.addVertex(matrix, x1, y1, z1).setColor(r, g, b, a);
      buffer.addVertex(matrix, x2, y2, z2).setColor(r, g, b, a);
      buffer.addVertex(matrix, x3, y3, z3).setColor(r, g, b, a);
   }

   private void glow(VertexConsumer buffer, PoseStack matrices, float x, float y, float z, float size, int color) {
      int r = color >> 16 & 0xFF;
      int g = color >> 8 & 0xFF;
      int b = color & 0xFF;
      int a = color >>> 24;
      if (a <= 0 || size <= 0.0F) return;
      matrices.pushPose();
      matrices.translate(x, y, z);
      matrices.mulPose(Axis.YP.rotationDegrees(-mc.gameRenderer.mainCamera().yRot()));
      matrices.mulPose(Axis.XP.rotationDegrees(mc.gameRenderer.mainCamera().xRot()));
      Matrix4f matrix = matrices.last().pose();
      texVertex(buffer, matrix, -size, -size, 0.0F, 1.0F, r, g, b, a);
      texVertex(buffer, matrix, size, -size, 1.0F, 1.0F, r, g, b, a);
      texVertex(buffer, matrix, size, size, 1.0F, 0.0F, r, g, b, a);
      texVertex(buffer, matrix, -size, size, 0.0F, 0.0F, r, g, b, a);
      matrices.popPose();
   }

   private static void texVertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float u, float v,
                                 int r, int g, int b, int a) {
      buffer.addVertex(matrix, x, y, 0.0F)
         .setColor(r, g, b, a)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 0.0F, 1.0F);
   }

   private static int lerpRgb(int from, int to, float fraction) {
      float f = clamp01(fraction);
      int r = (int) ((from >> 16 & 0xFF) + ((to >> 16 & 0xFF) - (from >> 16 & 0xFF)) * f);
      int g = (int) ((from >> 8 & 0xFF) + ((to >> 8 & 0xFF) - (from >> 8 & 0xFF)) * f);
      int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * f);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int withAlpha(int color, int alpha) {
      return Math.max(0, Math.min(255, alpha)) << 24 | color & 0xFFFFFF;
   }

   private static float clamp01(float value) {
      return value < 0.0F ? 0.0F : Math.min(value, 1.0F);
   }

   private static float fract(float value) {
      return value - (float) Math.floor(value);
   }

   private static float hash(float value) {
      float s = (float) Math.sin(value * 12.9898F) * 43758.5453F;
      return s - (float) Math.floor(s);
   }
}
