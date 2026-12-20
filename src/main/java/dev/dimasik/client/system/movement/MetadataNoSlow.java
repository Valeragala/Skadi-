package dev.dimasik.client.system.movement;

/**
 * Pure math behind the NoSlow "Metadata" mode.
 *
 * <p>The use slowdown is item metadata: {@code minecraft:use_effects} carries a
 * {@code speedMultiplier} (0.2 by default) that vanilla applies to the movement input
 * while an item is in use. The mode interpolates between the metadata value and a
 * configurable ceiling, so a strength below 1.0 keeps part of the slowdown.
 *
 * <p>Kept free of Minecraft types on purpose, so the behaviour is verifiable without a client.
 */
public final class MetadataNoSlow {
   /** Returned when the multiplier must stay untouched. */
   public static final float NO_CHANGE = Float.NaN;

   private MetadataNoSlow() {
   }

   public static boolean changes(float multiplier) {
      return !Float.isNaN(multiplier);
   }

   public static float multiplier(float vanillaMultiplier, float strength) {
      return multiplier(vanillaMultiplier, strength, 1.0F);
   }

   /** The food limit is relative to the used item's speed, before strength is applied. */
   public static float foodCeiling(float vanillaMultiplier, float ceiling, float extraPercent) {
      if (!Float.isFinite(ceiling) || !Float.isFinite(extraPercent)) {
         return vanillaMultiplier;
      }
      float relative = vanillaMultiplier * (1.0F + Math.clamp(extraPercent, 0.0F, 100.0F) / 100.0F);
      return Math.min(ceiling, relative);
   }

   /**
    * @param vanillaMultiplier the metadata multiplier vanilla is about to apply
    * @param strength          how much of the slowdown to remove, 0..1
    * @param ceiling           the multiplier the interpolation aims at, vanilla..1
    * @return the multiplier to use, or {@link #NO_CHANGE} when there is nothing to remove
    */
   public static float multiplier(float vanillaMultiplier, float strength, float ceiling) {
      if (Float.isNaN(vanillaMultiplier) || vanillaMultiplier <= 0.0F || vanillaMultiplier >= 1.0F) {
         return NO_CHANGE;
      }
      float clamped = Float.isNaN(strength) ? 0.0F : Math.clamp(strength, 0.0F, 1.0F);
      if (clamped <= 0.0F) {
         return NO_CHANGE;
      }
      float cap = Float.isNaN(ceiling) ? 1.0F : Math.clamp(ceiling, vanillaMultiplier, 1.0F);
      if (cap <= vanillaMultiplier) {
         return NO_CHANGE;
      }
      float resolved = vanillaMultiplier + (cap - vanillaMultiplier) * clamped;
      return Math.clamp(resolved, vanillaMultiplier, cap);
   }

   /** Smoothstep: zero slope at both ends, so strength eases in and out instead of stepping. */
   public static float ease(float progress) {
      float p = Float.isNaN(progress) ? 0.0F : Math.clamp(progress, 0.0F, 1.0F);
      return p * p * (3.0F - 2.0F * p);
   }
}
