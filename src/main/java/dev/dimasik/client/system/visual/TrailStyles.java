package dev.dimasik.client.system.visual;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Particle simulation and geometry for the Trails styles "Сакура", "Созвездие" and "Вихрь".
 * Every position is a pure function of the particle's age, so the animation does not depend on the frame rate.
 * One instance holds the trail of one player.
 * All build methods emit QUADS in POSITION_TEX_COLOR and return the number of vertices written.
 */
public final class TrailStyles {
   public enum Style {
      SAKURA(0.13, 2.0),
      CONSTELLATION(0.3, 1.8),
      VORTEX(0.17, 1.1);

      /** Distance between spawns, in blocks, at the default density. */
      private final double spacing;
      private final double lifeScale;

      Style(double spacing, double lifeScale) {
         this.spacing = spacing;
         this.lifeScale = lifeScale;
      }
   }

   private static final int MAX_PARTICLES = 320;
   private static final int MAX_SPAWNS_PER_FRAME = 24;
   private static final double DEFAULT_DENSITY = 12.0;
   private static final double TELEPORT_DISTANCE_SQR = 64.0;
   private static final double LINK_DISTANCE = 1.25;
   private static final int LINK_LOOKBACK = 7;
   private static final int VORTEX_TAIL = 12;
   private static final double VORTEX_TAIL_STEP = 0.024;
   private static final double GOLDEN_ANGLE = 2.399963;
   /** Covers the spread of every style, so that nothing appears in front of the camera. */
   private static final double BEHIND_DISTANCE = 1.0;

   private final List<Particle> particles = new ArrayList<>();
   private Style style;
   private Vec3 lastPosition;
   private double lastTime;
   private double travelled;
   private int spawned;

   public void clear() {
      this.particles.clear();
      this.style = null;
      this.lastPosition = null;
      this.travelled = 0.0;
   }

   public boolean isEmpty() {
      return this.particles.isEmpty();
   }

   /** Lets the existing particles finish without spawning new ones, for a player that is no longer tracked. */
   public void fadeOut(double now) {
      this.lastPosition = null;
      this.expire(now);
   }

   private void expire(double now) {
      for (Iterator<Particle> iterator = this.particles.iterator(); iterator.hasNext();) {
         Particle particle = iterator.next();
         if (now - particle.birth >= particle.life) {
            particle.links = null;
            iterator.remove();
         }
      }
   }

   /**
    * Expires old particles and spawns new ones along the path walked since the previous frame.
    *
    * @param behind keeps the particles behind the player, for the own trail in first person: they spawn a bit back and
    *               do not drift after the movement, so they never overtake the camera.
    */
   public void update(
      Style style, Vec3 position, boolean emit, boolean onGround, float height, boolean behind, double now, double life, double density
   ) {
      if (this.style != style) {
         this.clear();
         this.style = style;
      }

      this.expire(now);
      if (this.lastPosition == null || !emit || this.lastPosition.distanceToSqr(position) > TELEPORT_DISTANCE_SQR) {
         this.lastPosition = position;
         this.lastTime = now;
         this.travelled = 0.0;
         return;
      }

      Vec3 step = position.subtract(this.lastPosition);
      double distance = step.length();
      if (distance > 1.0E-5) {
         double spacing = style.spacing * DEFAULT_DENSITY / Math.max(1.0, density);
         // Fast flight would exceed the per-frame budget, so spread the same budget over the whole step.
         spacing = Math.max(spacing, distance / MAX_SPAWNS_PER_FRAME);
         Vec3 direction = step.scale(1.0 / distance);
         double next = Math.max(0.0, spacing - this.travelled);

         while (next <= distance) {
            double progress = next / distance;
            Vec3 point = this.lastPosition.add(step.scale(progress));
            Vec3 drift = direction;
            if (behind) {
               point = point.subtract(direction.scale(BEHIND_DISTANCE));
               drift = Vec3.ZERO;
            }

            this.spawn(style, point, drift, onGround, height, Mth.lerp(progress, this.lastTime, now), life * style.lifeScale);
            next += spacing;
         }

         this.travelled = distance - (next - spacing);
      }

      this.lastPosition = position;
      this.lastTime = now;
   }

   private void spawn(Style style, Vec3 feet, Vec3 direction, boolean onGround, float height, double birth, double life) {
      while (this.particles.size() >= MAX_PARTICLES) {
         this.particles.removeFirst().links = null;
      }

      ThreadLocalRandom random = ThreadLocalRandom.current();
      Particle particle = new Particle();
      particle.index = this.spawned++;
      particle.birth = birth;
      particle.life = life * (0.8 + random.nextDouble() * 0.4);
      particle.seed = random.nextFloat();
      particle.phase = random.nextDouble() * Math.PI * 2.0;
      double angle = random.nextDouble() * Math.PI * 2.0;
      double spread = Math.sqrt(random.nextDouble());
      switch (style) {
         case SAKURA -> {
            particle.origin = feet.add(Math.cos(angle) * spread * 0.4, height * (0.25 + random.nextDouble() * 0.75), Math.sin(angle) * spread * 0.4);
            particle.velocity = direction.scale(0.7 + random.nextDouble() * 0.5)
               .add(Math.cos(angle) * 0.5, 0.25 + random.nextDouble() * 0.35, Math.sin(angle) * 0.5);
            particle.axis = new Vector3f(random.nextFloat() - 0.5F, random.nextFloat() - 0.5F, random.nextFloat() - 0.5F);
            if (particle.axis.lengthSquared() < 1.0E-3F) {
               particle.axis.set(1.0F, 0.0F, 0.0F);
            }

            particle.axis.normalize();
            particle.spin = (2.2 + random.nextDouble() * 2.6) * (random.nextBoolean() ? 1.0 : -1.0);
            particle.landing = onGround ? landingAge(particle, feet.y + 0.02) : Double.MAX_VALUE;
         }
         case CONSTELLATION -> {
            particle.origin = feet.add(Math.cos(angle) * spread * 0.55, height * (0.1 + random.nextDouble() * 0.95), Math.sin(angle) * spread * 0.55);
            particle.velocity = direction.scale(0.25).add(Math.cos(angle) * 0.2, 0.18 + random.nextDouble() * 0.12, Math.sin(angle) * 0.2);
            particle.spin = (random.nextDouble() - 0.5) * 1.2;
            particle.links = this.findLinks(particle.origin);
         }
         case VORTEX -> {
            particle.origin = feet.add(0.0, 0.05, 0.0);
            particle.velocity = direction.scale(0.6);
            // The golden angle keeps neighbouring sparks apart while the arms still read as one helix.
            particle.phase = particle.index * GOLDEN_ANGLE;
            particle.spin = 8.5;
         }
      }

      this.particles.add(particle);
   }

   /** The two closest recent stars within reach. */
   private Particle[] findLinks(Vec3 origin) {
      Particle first = null;
      Particle second = null;
      double firstDistance = LINK_DISTANCE * LINK_DISTANCE;
      double secondDistance = firstDistance;

      for (int i = this.particles.size() - 1; i >= Math.max(0, this.particles.size() - LINK_LOOKBACK); i--) {
         Particle other = this.particles.get(i);
         double distance = other.origin.distanceToSqr(origin);
         if (distance < firstDistance) {
            second = first;
            secondDistance = firstDistance;
            first = other;
            firstDistance = distance;
         } else if (distance < secondDistance) {
            second = other;
            secondDistance = distance;
         }
      }

      return new Particle[]{first, second};
   }

   // Сакура -----------------------------------------------------------------------------------------------------------

   private static Vec3 petalPosition(Particle particle, double age) {
      double drag = (1.0 - Math.exp(-2.4 * age)) / 2.4;
      double fall = 0.62 * (age - (1.0 - Math.exp(-2.0 * age)) / 2.0);
      double sway = Math.min(1.0, age * 1.6) * (0.1 + particle.seed * 0.12);
      double wave = age * (2.1 + particle.seed * 1.1) + particle.phase;
      return particle.origin
         .add(particle.velocity.scale(drag))
         .add(Math.cos(particle.phase) * Math.sin(wave) * sway, Math.cos(wave * 2.0) * sway * 0.3 - fall, Math.sin(particle.phase) * Math.sin(wave) * sway);
   }

   private static double landingAge(Particle particle, double floor) {
      for (double age = 0.0; age < particle.life; age += 0.04) {
         if (petalPosition(particle, age).y <= floor) {
            return age;
         }
      }

      return Double.MAX_VALUE;
   }

   public int buildPetals(BufferBuilder buffer, Matrix4f pose, Vec3 camera, double now, float scale, Palette palette) {
      int vertices = 0;
      Quaternionf rotation = new Quaternionf();
      Quaternionf flat = new Quaternionf();
      Vector3f normal = new Vector3f();

      for (Particle particle : this.particles) {
         double age = now - particle.birth;
         float alpha = fade(particle, age, 0.12, 0.35);
         if (alpha <= 0.01F) {
            continue;
         }

         // A landed petal stops moving and settles flat on the ground until it fades.
         double motion = Math.min(age, particle.landing);
         Vec3 center = petalPosition(particle, motion).subtract(camera);
         alpha *= nearFade(center);
         rotation.rotationAxis((float)(particle.phase + motion * particle.spin), particle.axis);
         float settle = smooth((float)(1.0 - (particle.landing - age) / 0.3));
         if (settle > 0.0F) {
            flat.rotationY((float)particle.phase).rotateX((float)(Math.PI / 2.0));
            rotation.slerp(flat, settle);
         }

         float size = scale * (0.09F + particle.seed * 0.05F) * popIn(age / 0.22);
         float fold = size * (0.38F - 0.25F * settle);
         normal.set(0.0F, 0.0F, 1.0F).rotate(rotation);
         float light = 0.88F + 0.12F * Math.abs(normal.y);
         int color = AmbienceUtils.m_2302(palette.color(particle.index), -1, 0.2F + particle.seed * 0.45F);
         Vector3f spineTop = new Vector3f(0.0F, size, 0.0F).rotate(rotation);
         Vector3f spineBottom = new Vector3f(0.0F, -size, 0.0F).rotate(rotation);

         for (int side = -1; side <= 1; side += 2) {
            // Folding the petal along its spine gives it volume while it tumbles.
            Vector3f top = new Vector3f(side * size, size, fold).rotate(rotation);
            Vector3f bottom = new Vector3f(side * size, -size, fold).rotate(rotation);
            float u = 0.5F + side * 0.5F;
            float shade = side < 0 ? light : light * 0.88F;
            vertex(buffer, pose, center, spineTop, 0.5F, 0.0F, color, shade, alpha);
            vertex(buffer, pose, center, top, u, 0.0F, color, shade, alpha);
            vertex(buffer, pose, center, bottom, u, 1.0F, color, shade, alpha);
            vertex(buffer, pose, center, spineBottom, 0.5F, 1.0F, color, shade, alpha);
            vertices += 4;
         }
      }

      return vertices;
   }

   public int buildPetalGlow(BufferBuilder buffer, Matrix4f pose, Vec3 camera, Vec3 right, Vec3 up, double now, float scale, Palette palette) {
      int vertices = 0;

      for (Particle particle : this.particles) {
         double age = now - particle.birth;
         float alpha = fade(particle, age, 0.12, 0.35) * 0.2F;
         if (alpha > 0.01F) {
            Vec3 center = petalPosition(particle, Math.min(age, particle.landing)).subtract(camera);
            vertices += billboard(buffer, pose, center, right, up, scale * 0.24F, 0.0, palette.color(particle.index), alpha * nearFade(center));
         }
      }

      return vertices;
   }

   // Созвездие --------------------------------------------------------------------------------------------------------

   private static Vec3 starPosition(Particle particle, double age) {
      return particle.origin.add(particle.velocity.scale((1.0 - Math.exp(-1.3 * age)) / 1.3));
   }

   public int buildStars(BufferBuilder buffer, Matrix4f pose, Vec3 camera, Vec3 right, Vec3 up, double now, float scale, Palette palette) {
      int vertices = 0;

      for (Particle particle : this.particles) {
         double age = now - particle.birth;
         float alpha = fade(particle, age, 0.1, 0.4);
         if (alpha > 0.01F) {
            Vec3 center = starPosition(particle, age).subtract(camera);
            alpha *= nearFade(center);
            double wave = Math.sin(age * (3.2 + particle.seed * 3.0) + particle.phase);
            // Raising the wave to a high power turns the even pulse into short flashes.
            float flash = (float)Math.pow(0.5 + 0.5 * wave, 6.0);
            float size = scale * (0.13F + particle.seed * 0.09F) * popIn(age / 0.3) * (0.8F + 0.55F * flash);
            double angle = particle.spin * age;
            int color = palette.color(particle.index);
            vertices += billboard(buffer, pose, center, right, up, size, angle, color, alpha * (0.7F + 0.3F * flash));
            vertices += billboard(buffer, pose, center, right, up, size * 0.6F, angle, -1, alpha * (0.45F + 0.55F * flash));
         }
      }

      return vertices;
   }

   public int buildLinks(BufferBuilder buffer, Matrix4f pose, Vec3 camera, Vec3 right, Vec3 up, double now, float scale, Palette palette) {
      int vertices = 0;

      for (Particle particle : this.particles) {
         double age = now - particle.birth;
         float alpha = fade(particle, age, 0.1, 0.4);
         Vec3 start = starPosition(particle, age).subtract(camera);
         int color = palette.color(particle.index);
         vertices += billboard(buffer, pose, start, right, up, scale * 0.3F, 0.0, color, alpha * 0.22F * nearFade(start));

         for (Particle other : particle.links) {
            if (other == null) {
               continue;
            }

            double otherAge = now - other.birth;
            float strength = Math.min(alpha, fade(other, otherAge, 0.1, 0.4));
            if (strength <= 0.01F) {
               continue;
            }

            // The line grows from the older star, then a pulse keeps running along it.
            Vec3 from = starPosition(other, otherAge).subtract(camera);
            Vec3 span = start.subtract(from);
            Vec3 end = from.add(span.scale(smooth((float)(age / 0.35))));
            Vec3 side = ribbonSide(span, from, scale * 0.014);
            // The ends can be far away while the middle of the line passes right by the camera.
            double closest = Mth.clamp(-from.dot(span) / Math.max(1.0E-6, span.lengthSqr()), 0.0, 1.0);
            strength *= nearFade(from.add(span.scale(closest)));
            int otherColor = palette.color(other.index);
            vertices += ribbonQuad(buffer, pose, from, side, otherColor, strength * 0.75F, end, side, color, strength * 0.75F);
            if (age > 0.35) {
               double pulse = Mth.frac(now * 0.9 + particle.seed);
               float pulseAlpha = strength * (float)Math.sin(pulse * Math.PI);
               vertices += billboard(buffer, pose, from.add(span.scale(pulse)), right, up, scale * 0.05F, 0.0, -1, pulseAlpha * 0.8F);
            }
         }
      }

      return vertices;
   }

   // Вихрь ------------------------------------------------------------------------------------------------------------

   private static Vec3 vortexPosition(Particle particle, double age) {
      double progress = Mth.clamp(age / particle.life, 0.0, 1.0);
      double rise = 1.0 - (1.0 - progress) * (1.0 - progress);
      double radius = 0.16 + 0.62 * Math.pow(rise, 1.25) + 0.05 * Math.sin(age * 5.0 + particle.seed * 6.0);
      double angle = particle.phase + particle.spin * age * (1.0 - 0.35 * progress);
      double drag = (1.0 - Math.exp(-3.0 * age)) / 3.0;
      return particle.origin.add(particle.velocity.scale(drag)).add(Math.cos(angle) * radius, rise * (1.7 + particle.seed * 0.5), Math.sin(angle) * radius);
   }

   public int buildVortex(BufferBuilder buffer, Matrix4f pose, Vec3 camera, Vec3 right, Vec3 up, double now, float scale, Palette palette) {
      int vertices = 0;

      for (Particle particle : this.particles) {
         double age = now - particle.birth;
         float alpha = fade(particle, age, 0.1, 0.45);
         if (alpha <= 0.01F) {
            continue;
         }

         int color = palette.color(particle.index);
         int hot = AmbienceUtils.m_2302(color, -1, 0.55F);
         Vec3 head = vortexPosition(particle, age).subtract(camera);
         Vec3 previous = head;
         Vec3 previousSide = null;
         float headFade = nearFade(head);
         float previousAlpha = alpha * 0.85F * headFade;
         int previousColor = hot;

         for (int i = 1; i <= VORTEX_TAIL; i++) {
            double tailAge = age - i * VORTEX_TAIL_STEP;
            if (tailAge <= 0.0) {
               break;
            }

            float rest = 1.0F - (float)i / VORTEX_TAIL;
            Vec3 point = vortexPosition(particle, tailAge).subtract(camera);
            Vec3 direction = previous.subtract(point);
            Vec3 side = ribbonSide(direction, point, scale * 0.035 * rest);
            if (previousSide == null) {
               previousSide = ribbonSide(direction, head, scale * 0.035);
            }

            float tailAlpha = alpha * 0.85F * rest * nearFade(point);
            int tailColor = AmbienceUtils.m_2302(color, hot, rest * rest);
            vertices += ribbonQuad(buffer, pose, previous, previousSide, previousColor, previousAlpha, point, side, tailColor, tailAlpha);
            previous = point;
            previousSide = side;
            previousAlpha = tailAlpha;
            previousColor = tailColor;
         }

         float flicker = 0.85F + 0.15F * (float)Math.sin(age * 23.0 + particle.seed * 40.0);
         vertices += billboard(buffer, pose, head, right, up, scale * 0.17F * flicker, 0.0, color, alpha * 0.6F * headFade);
         vertices += billboard(buffer, pose, head, right, up, scale * 0.06F * flicker, 0.0, -1, alpha * headFade);
      }

      return vertices;
   }

   // Geometry ---------------------------------------------------------------------------------------------------------

   private static float fade(Particle particle, double age, double in, double outFraction) {
      double out = (particle.life - age) / (particle.life * outFraction);
      return smooth((float)Math.min(age / in, out));
   }

   /** Hides whatever comes too close to the camera, so that it does not cover the screen. */
   private static float nearFade(Vec3 point) {
      return smooth((float)((point.length() - 0.45) / 0.75));
   }

   private static float smooth(float value) {
      value = Mth.clamp(value, 0.0F, 1.0F);
      return value * value * (3.0F - 2.0F * value);
   }

   /** Ease-out with a slight overshoot. */
   private static float popIn(double progress) {
      float value = (float)Mth.clamp(progress, 0.0, 1.0) - 1.0F;
      return 1.0F + 2.7F * value * value * value + 1.7F * value * value;
   }

   /** Half-width vector of a ribbon that faces the camera, which sits at the origin. */
   private static Vec3 ribbonSide(Vec3 direction, Vec3 point, double halfWidth) {
      Vec3 side = direction.cross(point);
      double length = side.length();
      return length < 1.0E-7 ? Vec3.ZERO : side.scale(halfWidth / length);
   }

   /** Samples only the vertical centre line of the bloom texture, which gives the ribbon soft edges. */
   private static int ribbonQuad(
      BufferBuilder buffer, Matrix4f pose, Vec3 a, Vec3 sideA, int colorA, float alphaA, Vec3 b, Vec3 sideB, int colorB, float alphaB
   ) {
      vertex(buffer, pose, a.add(sideA), 0.5F, 0.0F, colorA, 1.0F, alphaA);
      vertex(buffer, pose, a.subtract(sideA), 0.5F, 1.0F, colorA, 1.0F, alphaA);
      vertex(buffer, pose, b.subtract(sideB), 0.5F, 1.0F, colorB, 1.0F, alphaB);
      vertex(buffer, pose, b.add(sideB), 0.5F, 0.0F, colorB, 1.0F, alphaB);
      return 4;
   }

   private static int billboard(
      BufferBuilder buffer, Matrix4f pose, Vec3 center, Vec3 right, Vec3 up, float halfSize, double angle, int color, float alpha
   ) {
      double cos = Math.cos(angle) * halfSize;
      double sin = Math.sin(angle) * halfSize;
      Vec3 x = right.scale(cos).add(up.scale(sin));
      Vec3 y = up.scale(cos).subtract(right.scale(sin));
      vertex(buffer, pose, center.subtract(x).add(y), 0.0F, 0.0F, color, 1.0F, alpha);
      vertex(buffer, pose, center.add(x).add(y), 1.0F, 0.0F, color, 1.0F, alpha);
      vertex(buffer, pose, center.add(x).subtract(y), 1.0F, 1.0F, color, 1.0F, alpha);
      vertex(buffer, pose, center.subtract(x).subtract(y), 0.0F, 1.0F, color, 1.0F, alpha);
      return 4;
   }

   private static void vertex(BufferBuilder buffer, Matrix4f pose, Vec3 center, Vector3f offset, float u, float v, int color, float shade, float alpha) {
      vertex(buffer, pose, center.add(offset.x, offset.y, offset.z), u, v, color, shade, alpha);
   }

   private static void vertex(BufferBuilder buffer, Matrix4f pose, Vec3 point, float u, float v, int color, float shade, float alpha) {
      buffer.addVertex(pose, (float)point.x, (float)point.y, (float)point.z)
         .setUv(u, v)
         .setColor(
            AmbienceUtils.m_2309(color) / 255.0F * shade,
            AmbienceUtils.m_2299(color) / 255.0F * shade,
            AmbienceUtils.m_2308(color) / 255.0F * shade,
            Mth.clamp(alpha, 0.0F, 1.0F)
         );
   }

   @FunctionalInterface
   public interface Palette {
      int color(int index);
   }

   private static final class Particle {
      private int index;
      private double birth;
      private double life;
      private float seed;
      private double phase;
      private double spin;
      private double landing = Double.MAX_VALUE;
      private Vec3 origin;
      private Vec3 velocity;
      private Vector3f axis;
      /** Constellation only; dropped on removal so that expired stars do not keep each other reachable. */
      private Particle[] links;
   }
}
