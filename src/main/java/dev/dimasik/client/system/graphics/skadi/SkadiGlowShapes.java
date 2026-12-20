package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.dimasik.client.system.graphics.skadi.ToshibaRender.RenderFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * "Осколки": small translucent shards drifting round the target on their own inclined orbits, each with a bright core
 * so it stays readable against the world. They keep clear of the body, so the model is never covered.
 *
 * <p>One clock drives everything. {@code spin} is integrated rather than derived from the wall clock, so a hit can
 * throw the shards outwards and let them coast back in without the animation ever jumping. The presence envelope grows
 * them in with a slight overshoot and shrinks them out again, and a target change only dips the effect for a moment
 * instead of restarting it, which is what makes the handover look continuous.
 *
 * <p>Every buffer here is allocated once; a frame of geometry allocates nothing.
 */
public final class SkadiGlowShapes {
   public static final String MODE_SHARDS = "Осколки";

   public static boolean isGlowMode(String mode) {
      return MODE_SHARDS.equals(mode);
   }

   private static final float TAU = (float) (Math.PI * 2.0);
   private static final int RED = 0xFFFF2828;
   private static final int SHARDS = 14;

   private final Minecraft mc = Minecraft.getInstance();
   private final Matrix4f modelView = new Matrix4f();

   private float time;
   private float spin;
   private float env;
   private float hurtKick;
   private float relock;
   private long lastNano;
   private boolean fading;

   private float baseX;
   private float baseY;
   private float baseZ;
   private final float[] axisRight = new float[3];
   private final float[] axisUp = new float[3];

   public void reset() {
      time = 0.0F;
      spin = 0.0F;
      env = 0.0F;
      hurtKick = 0.0F;
      relock = 0.0F;
      lastNano = 0L;
      fading = false;
   }

   /** The target changed while the mode stayed: keep the clock, just dip the effect so it re-locks instead of popping. */
   public void handover() {
      relock = 1.0F;
   }

   public float env() {
      return env;
   }

   public boolean fading() {
      return fading;
   }

   /** Advances the shared clock, the presence envelope and the hit impulse. */
   public void update(boolean live, float speed, float hurt) {
      long now = System.nanoTime();
      float dt = lastNano == 0L ? 1.0F / 60.0F : Math.min((now - lastNano) / 1.0E9F, 0.1F);
      lastNano = now;
      float rate = Math.max(0.05F, speed);
      fading = !live;

      time += dt * rate;
      // Instant attack, slow release: that is what reads as a reaction to being hit rather than a speed setting.
      hurtKick = Math.max(clamp01(hurt), hurtKick - dt * 1.7F);
      spin += dt * rate * (0.80F + hurtKick * 2.6F);

      float step = dt / (live ? 0.45F : 0.40F);
      env = live ? Math.min(1.0F, env + step) : Math.max(0.0F, env - step);
      relock = Math.max(0.0F, relock - dt * 2.4F);
   }

   /** Size envelope: grows in with a small overshoot, swells slightly as it leaves, dips briefly on a handover. */
   private float scaleEnvelope() {
      float grow = fading
         ? 1.0F + (1.0F - env) * 0.22F
         : 0.44F + 0.56F * (float) Easings.BACK_OUT.ease(clamp01(env));
      return Math.max(0.0F, grow * (1.0F - relock * 0.20F));
   }

   /** Alpha envelope: eased in, squared out so the tail of the fade is gentle. */
   private float fadeEnvelope() {
      float fade = fading ? env * env : (float) Easings.QUART_OUT.ease(clamp01(env));
      return fade * (1.0F - relock * 0.30F);
   }

   public void draw(RenderFrame frame, LivingEntity target, Vec3 position, String mode, int colorA, int colorB,
                    float hurt, float size, float opacity, float glowPower, boolean throughWalls,
                    SkadiOccluder occluder) {
      if (env <= 0.002F || position == null || !isGlowMode(mode)) return;
      Vec3 cam = mc.gameRenderer.mainCamera().position();
      baseX = (float) (position.x - cam.x);
      baseY = (float) (position.y - cam.y);
      baseZ = (float) (position.z - cam.z);
      float bodyHeight = Math.max(0.5F, target.getBbHeight());
      float bodyWidth = Math.max(0.3F, target.getBbWidth());

      // The batch works in the target's own space: origin at its feet, world axes, camera rotation from the frame.
      PoseStack matrices = frame.getPoseStack();
      matrices.pushPose();
      matrices.translate(baseX, baseY, baseZ);
      modelView.set(matrices.last().pose());
      matrices.popPose();

      // The batch sits at the target's feet, so the body's centre is half its height above it.
      occluder.space(0.0F, bodyHeight * 0.5F, 0.0F);
      SkadiGlowRenderer renderer = SkadiGlowRenderer.getInstance();
      if (!renderer.begin(frame.getProjectionMatrix(), modelView, !throughWalls, opacity, glowPower, time, occluder)) {
         return;
      }
      float fade = fadeEnvelope();
      if (fade > 0.002F) drawShards(renderer, bodyHeight, bodyWidth, size, colorA, colorB, hurt, fade);
      renderer.flush();
   }

   // ───────────────────────────── Осколки ─────────────────────────────
   // Translucent lozenges drifting round the body on their own inclined orbits, breathing as they go. Each one is drawn
   // twice: the wide soft body, and a small solid nucleus on top of it that is what you actually pick out in a fight.
   // A hit throws them outwards; as the impulse decays they slide back in on their own.

   private void drawShards(SkadiGlowRenderer r, float bodyHeight, float bodyWidth, float size, int colorA, int colorB,
                           float hurt, float fade) {
      float grow = scaleEnvelope();
      for (int i = 0; i < SHARDS; i++) {
         float seed = hash(i * 1.73F);
         float seed2 = hash(i * 4.31F + 2.1F);
         float dir = i % 2 == 0 ? 1.0F : -0.82F;
         float angle = spin * (0.55F + seed * 0.55F) * dir + i * TAU / SHARDS;
         // The orbit itself drifts, so no shard ever retraces the same path.
         float drift = 0.30F * (float) Math.sin(time * 0.52F + i * 1.7F);
         float radius = bodyWidth * (1.12F + 0.42F * seed) * (1.0F + 0.13F * (float) Math.sin(time * 0.8F + i * 1.3F))
            * size * grow * (1.0F + hurtKick * 0.60F);
         float y = bodyHeight * (0.16F + 0.70F * seed2) + bodyHeight * 0.07F * (float) Math.sin(time * 0.9F + i * 2.3F);

         float px = (float) Math.cos(angle + drift) * radius;
         float pz = (float) Math.sin(angle + drift) * radius;
         float pulse = 1.0F + 0.20F * (float) Math.sin(time * 2.3F + i * 2.2F);
         float half = bodyWidth * (0.125F + 0.075F * seed2) * size * pulse * grow;
         float roll = time * (0.5F + seed) * dir + i;

         int rgb = lerpRgb(colorA, colorB, seed2);
         rgb = lerpRgb(rgb, RED, hurt * 0.8F);

         // Soft body: still translucent, so the shards read as glass chips rather than lamps.
         int bodyAlpha = (int) (255.0F * fade * (0.40F + 0.28F * pulse) * (1.0F + hurtKick * 0.35F));
         diamond(r, px, y, pz, half * 1.50F, half * 0.62F, roll, seed,
            0.85F + hurtKick * 0.40F, withAlpha(rgb, Math.min(bodyAlpha, 205)));

         // Nucleus: a small hot core, whitened and nearly opaque, sitting inside the body.
         int coreRgb = lerpRgb(rgb, 0xFFFFFFFF, 0.42F);
         int coreAlpha = (int) (255.0F * fade * (0.80F + 0.18F * pulse) * (1.0F + hurtKick * 0.25F));
         diamond(r, px, y, pz, half * 0.72F, half * 0.40F, roll, seed + 0.5F,
            1.55F + hurtKick * 0.45F, withAlpha(coreRgb, Math.min(coreAlpha, 250)));
      }
   }

   // ───────────────────────────── helpers ─────────────────────────────

   /** Camera-facing lozenge: a fan from its centre out to four rim points, soft at the rim and bright in the middle. */
   private void diamond(SkadiGlowRenderer r, float px, float py, float pz, float halfLong, float halfShort,
                        float roll, float along, float weight, int color) {
      if ((color >>> 24) <= 2 || halfLong <= 0.0F || !r.hasRoom(12)) return;
      billboardAxes(px, py, pz, roll);
      float lx = axisUp[0] * halfLong;
      float ly = axisUp[1] * halfLong;
      float lz = axisUp[2] * halfLong;
      float sx = axisRight[0] * halfShort;
      float sy = axisRight[1] * halfShort;
      float sz = axisRight[2] * halfShort;
      for (int k = 0; k < 4; k++) {
         float aX;
         float aY;
         float aZ;
         float bX;
         float bY;
         float bZ;
         switch (k) {
            case 0 -> {
               aX = lx;
               aY = ly;
               aZ = lz;
               bX = sx;
               bY = sy;
               bZ = sz;
            }
            case 1 -> {
               aX = sx;
               aY = sy;
               aZ = sz;
               bX = -lx;
               bY = -ly;
               bZ = -lz;
            }
            case 2 -> {
               aX = -lx;
               aY = -ly;
               aZ = -lz;
               bX = -sx;
               bY = -sy;
               bZ = -sz;
            }
            default -> {
               aX = -sx;
               aY = -sy;
               aZ = -sz;
               bX = lx;
               bY = ly;
               bZ = lz;
            }
         }
         r.vertex(px, py, pz, along, 0.0F, weight, color);
         r.vertex(px + aX, py + aY, pz + aZ, along + 0.25F * k, 1.0F, weight, color);
         r.vertex(px + bX, py + bY, pz + bZ, along + 0.25F * (k + 1), 1.0F, weight, color);
      }
   }

   /** Screen-aligned axes at a point, rolled by {@code roll} so each shard sits at its own angle. */
   private void billboardAxes(float px, float py, float pz, float roll) {
      float vx = baseX + px;
      float vy = baseY + py;
      float vz = baseZ + pz;
      float len = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
      if (len < 1.0E-5F) {
         vx = 0.0F;
         vy = 0.0F;
         vz = 1.0F;
      } else {
         vx /= len;
         vy /= len;
         vz /= len;
      }
      // right = up x view, with a fallback for the degenerate top-down case.
      float rx = vz;
      float rz = -vx;
      float rlen = (float) Math.sqrt(rx * rx + rz * rz);
      if (rlen < 1.0E-5F) {
         rx = 1.0F;
         rz = 0.0F;
         rlen = 1.0F;
      }
      rx /= rlen;
      rz /= rlen;
      float ux = vy * rz;
      float uy = vz * rx - vx * rz;
      float uz = -vy * rx;
      float cos = (float) Math.cos(roll);
      float sin = (float) Math.sin(roll);
      axisRight[0] = rx * cos + ux * sin;
      axisRight[1] = uy * sin;
      axisRight[2] = rz * cos + uz * sin;
      axisUp[0] = ux * cos - rx * sin;
      axisUp[1] = uy * cos;
      axisUp[2] = uz * cos - rz * sin;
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

   private static float hash(float value) {
      float s = (float) Math.sin(value * 12.9898F) * 43758.5453F;
      return s - (float) Math.floor(s);
   }
}
