package dev.dimasik.client.system.graphics.skadi;

/**
 * Clock of the "Черная дыра" target effect: two ways to be born and two ways to die.
 *
 * <p>Birth and death run on separate clocks. Losing the target freezes the birth where it is and lets the death play
 * over it, so a target dropped half way through never makes the picture jump; getting the same target back rewinds the
 * death. All lengths are in horizon radii of the settled hole. Plain Java on purpose: no game classes are needed here.
 */
public final class BlackHoleMotion {
   public static final String BIRTH_SINGULARITY = "Сингулярность";
   public static final String BIRTH_SPIRAL = "Спираль";
   public static final String DEATH_IMPLODE = "Схлопывание";
   public static final String DEATH_DECAY = "Распад";

   /** Settled size of the accretion disk. */
   public static final float DISK_IN = 2.7F;
   public static final float DISK_OUT = 7.0F;
   private static final float CALM_JETS = 0.35F;
   private static final float BIRTH_SECONDS = 1.25F;
   private static final float DEATH_SECONDS = 0.95F;
   private static final float REWIND_SECONDS = 0.35F;

   /** Horizon radius; 0 means there is no hole yet. */
   public float mass;
   public float diskIn;
   public float diskOut;
   public float diskAlpha;
   /** How much of the disk's spiral has been wound up, 0..1. */
   public float sweep;
   /** How much of the disk has crumbled away, 0..1. */
   public float erode;
   /** Extra turn of the disk in radians, on top of its steady rotation. */
   public float twist;
   /** How far the disk is turned to face the viewer, on top of its usual lean. */
   public float tilt;
   public float lens;
   public float jets;
   /** Brightness of the point of light in the middle. */
   public float flash;
   public float shockRadius;
   public float shockPower;
   /** Brightness of the matter falling in; negative while it is being thrown out instead. */
   public float infall;

   private float birth;
   private float death;
   private float time;
   private long lastNano;
   private boolean dying;

   public void reset() {
      birth = death = time = 0.0F;
      lastNano = 0L;
      dying = false;
   }

   public void update(boolean live, float speed, String birthStyle, String deathStyle) {
      long now = System.nanoTime();
      float dt = lastNano == 0L ? 1.0F / 60.0F : Math.min((now - lastNano) / 1.0E9F, 0.1F);
      lastNano = now;
      advance(live, dt, speed, birthStyle, deathStyle);
   }

   void advance(boolean live, float dt, float speed, String birthStyle, String deathStyle) {
      time += dt * Math.max(0.05F, speed);
      dying = !live;
      if (live) {
         death = Math.max(0.0F, death - dt / REWIND_SECONDS);
         if (death <= 0.0F) birth = Math.min(1.0F, birth + dt / BIRTH_SECONDS);
      } else {
         death = Math.min(1.0F, death + dt / DEATH_SECONDS);
      }

      if (BIRTH_SPIRAL.equals(birthStyle)) bornFromSpiral(birth);
      else bornFromSingularity(birth);
      if (death > 0.0F) {
         if (DEATH_DECAY.equals(deathStyle)) decay(death);
         else implode(death);
      }
   }

   /** True once the death has played out and there is nothing left to draw. */
   public boolean finished() {
      return dying && death >= 1.0F;
   }

   public float time() {
      return time;
   }

   /** Space caves in to a point, the point flashes, and the hole bursts out of it with a shock wave. */
   private void bornFromSingularity(float t) {
      float cave = span(t, 0.0F, 0.30F);
      float burst = span(t, 0.28F, 1.0F);
      float open = span(t, 0.30F, 0.66F);
      mass = open <= 0.0F ? 0.0F : Math.max(0.0F, (float) Easings.BACK_OUT.ease(open));
      float spread = (float) Easings.CUBIC_OUT.ease(span(t, 0.34F, 0.92F));
      diskIn = lerp(0.9F, DISK_IN, spread);
      diskOut = lerp(1.0F, DISK_OUT, spread);
      diskAlpha = smooth(span(t, 0.34F, 0.56F));
      sweep = 1.0F;
      erode = 0.0F;
      twist = -7.0F * (float) Math.pow(1.0F - span(t, 0.30F, 1.0F), 3.0);
      tilt = 0.0F;
      lens = t < 0.30F ? 0.75F * cave * cave : 0.75F + 0.25F * smooth(open);
      jets = 2.4F * bump(t, 0.34F, 0.46F, 1.0F) + CALM_JETS * smooth(span(t, 0.5F, 1.0F));
      flash = 1.5F * bump(t, 0.06F, 0.31F, 0.62F);
      if (t < 0.30F) {
         shockRadius = 8.4F * (1.0F - cave * cave);
         shockPower = 0.9F * smooth(span(t, 0.0F, 0.10F));
      } else {
         shockRadius = 8.8F * (float) Easings.CUBIC_OUT.ease(burst);
         shockPower = 1.25F * (1.0F - burst) * (1.0F - burst);
      }
      infall = smooth(span(t, 0.45F, 0.95F));
   }

   /** Matter arrives first: it winds into a disk from the outer edge in, the disk tips over, the hole opens inside. */
   private void bornFromSpiral(float t) {
      float wind = span(t, 0.0F, 0.78F);
      float gather = (float) Easings.CUBIC_BOTH.ease(wind);
      mass = (float) Easings.QUART_OUT.ease(span(t, 0.46F, 0.92F));
      diskIn = lerp(6.2F, DISK_IN, gather);
      diskOut = lerp(8.4F, DISK_OUT, gather);
      diskAlpha = smooth(span(t, 0.0F, 0.22F));
      sweep = (float) Easings.SINE_BOTH.ease(wind);
      erode = 0.0F;
      twist = -4.5F * (1.0F - gather);
      tilt = 1.05F * (1.0F - (float) Easings.CUBIC_OUT.ease(span(t, 0.0F, 1.0F)));
      lens = smooth(span(t, 0.36F, 0.90F));
      jets = 1.5F * bump(t, 0.70F, 0.80F, 1.0F) + CALM_JETS * smooth(span(t, 0.75F, 1.0F));
      flash = 0.75F * bump(t, 0.40F, 0.60F, 0.86F);
      shockRadius = 8.0F * (float) Easings.QUAD_OUT.ease(span(t, 0.72F, 1.0F));
      shockPower = t < 0.72F ? 0.0F : 0.55F * (1.0F - span(t, 0.72F, 1.0F));
      infall = 0.4F + 0.6F * smooth(span(t, 0.1F, 0.4F)) + 0.9F * bump(t, 0.05F, 0.45F, 0.9F);
   }

   /** The hole swallows its own disk, swells, snaps shut and leaves a flash with a shock wave. */
   private void implode(float t) {
      float eat = (float) Easings.CUBIC_IN.ease(span(t, 0.0F, 0.58F));
      float shut = (float) Easings.CUBIC_IN.ease(span(t, 0.42F, 0.66F));
      float after = span(t, 0.64F, 1.0F);
      // What the birth never got to show must not flash on the way out either.
      float weight = Math.min(1.0F, 0.25F + mass);
      mass *= (1.0F + 0.28F * smooth(span(t, 0.10F, 0.42F))) * (1.0F - shut);
      diskOut = lerp(diskOut, 1.1F, eat);
      diskIn = lerp(diskIn, 0.9F, eat);
      diskAlpha *= 1.0F - smooth(span(t, 0.48F, 0.64F));
      twist += 9.0F * eat;
      lens *= (1.0F + 0.35F * smooth(span(t, 0.0F, 0.5F))) * (1.0F - smooth(span(t, 0.62F, 0.95F)));
      jets = jets * (1.0F - t) + 2.4F * weight * bump(t, 0.50F, 0.66F, 0.92F);
      flash = flash * (1.0F - t) + 1.7F * weight * bump(t, 0.46F, 0.66F, 1.0F);
      if (after > 0.0F) {
         shockRadius = 8.8F * (float) Easings.CUBIC_OUT.ease(after);
         shockPower = 1.2F * weight * (1.0F - after) * (1.0F - after);
      } else {
         shockPower *= 1.0F - smooth(span(t, 0.0F, 0.2F));
      }
      infall *= 1.0F - smooth(span(t, 0.30F, 0.60F));
   }

   /** The hole loses its grip: the disk crumbles, drifts outwards as embers, the horizon melts away. No flash. */
   private void decay(float t) {
      float drift = (float) Easings.QUAD_OUT.ease(t);
      mass *= 1.0F - (float) Easings.SINE_BOTH.ease(span(t, 0.12F, 0.86F));
      diskIn += 0.9F * drift;
      diskOut += 1.6F * drift;
      erode = Math.max(erode, span(t, 0.0F, 0.94F));
      diskAlpha *= 1.0F - smooth(span(t, 0.80F, 1.0F));
      twist -= 0.9F * drift;
      tilt += 0.30F * drift;
      lens *= 1.0F - smooth(span(t, 0.10F, 0.90F));
      jets *= 1.0F - t;
      flash *= 1.0F - t;
      shockPower *= 1.0F - smooth(span(t, 0.0F, 0.2F));
      infall = lerp(infall, -1.5F, smooth(span(t, 0.0F, 0.18F))) * (1.0F - smooth(span(t, 0.60F, 1.0F)));
   }

   private static float span(float value, float from, float to) {
      return Math.max(0.0F, Math.min(1.0F, (value - from) / (to - from)));
   }

   private static float smooth(float value) {
      return value * value * (3.0F - 2.0F * value);
   }

   /** Rises from {@code from} to {@code peak} and falls back to zero by {@code to}. */
   private static float bump(float value, float from, float peak, float to) {
      return smooth(value < peak ? span(value, from, peak) : 1.0F - span(value, peak, to));
   }

   private static float lerp(float from, float to, float amount) {
      return from + (to - from) * amount;
   }
}
