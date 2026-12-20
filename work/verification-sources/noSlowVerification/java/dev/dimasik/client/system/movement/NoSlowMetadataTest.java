package dev.dimasik.client.system.movement;

/**
 * Regressions for the NoSlow "Metadata" mode: the multiplier rebuilt from the item
 * use_effects metadata, and how the event hands it back to vanilla.
 */
public final class NoSlowMetadataTest {
   private static int checks;

   public static void main(String[] args) {
      multiplierMath();
      strengthClamping();
      foodLimits();
      walkingWhileEating();
      interruptedConsumption();
      eventResolution();
      System.out.println("NoSlow Metadata: " + checks + " checks passed.");
   }

   private static void multiplierMath() {
      // Food/potions: use_effects DEFAULT is 0.2F.
      assertEquals(1.0F, MetadataNoSlow.multiplier(0.2F, 1.0F), "full strength removes the slowdown");
      assertEquals(0.6F, MetadataNoSlow.multiplier(0.2F, 0.5F), "half strength keeps half of the slowdown");
      assertNoChange(MetadataNoSlow.multiplier(0.2F, 0.0F), "zero strength leaves vanilla alone");
      assertNoChange(MetadataNoSlow.multiplier(1.0F, 1.0F), "an item that does not slow needs no fix");
      assertNoChange(MetadataNoSlow.multiplier(1.5F, 1.0F), "a speed-up multiplier is never lowered");
      assertNoChange(MetadataNoSlow.multiplier(0.0F, 1.0F), "a zero multiplier is not a slowdown value we rebuild");
      assertNoChange(MetadataNoSlow.multiplier(Float.NaN, 1.0F), "a missing vanilla value is left alone");
      // Partial values stay monotone, so the slider never moves backwards.
      float previous = 0.2F;
      for (float strength = 0.05F; strength <= 1.0F; strength += 0.05F) {
         float value = MetadataNoSlow.multiplier(0.2F, strength);
         assertTrue(value > previous, "strength " + strength + " must be faster than " + previous);
         assertTrue(value <= 1.0F, "strength " + strength + " must never exceed 1.0");
         previous = value;
      }
   }

   private static void strengthClamping() {
      assertEquals(1.0F, MetadataNoSlow.multiplier(0.2F, 4.0F), "strength above the slider range is clamped");
      assertNoChange(MetadataNoSlow.multiplier(0.2F, -1.0F), "negative strength is treated as off");
      assertNoChange(MetadataNoSlow.multiplier(0.2F, Float.NaN), "a broken strength is treated as off");
   }

   private static void foodLimits() {
      assertEquals(0.21F, MetadataNoSlow.foodCeiling(0.2F, 1.0F, 5.0F), "food cap is relative to the item");
      assertEquals(0.42F, MetadataNoSlow.foodCeiling(0.4F, 1.0F, 5.0F), "custom item multiplier");
      assertEquals(0.41F, MetadataNoSlow.foodCeiling(0.4F, 0.41F, 5.0F), "lower global cap wins");
      for (float limit : new float[]{0.0F, -1.0F, Float.NaN, Float.POSITIVE_INFINITY}) {
         float cap = MetadataNoSlow.foodCeiling(0.2F, 1.0F, limit);
         assertNoChange(MetadataNoSlow.multiplier(0.2F, 0.6F, cap), "disabled or invalid limit");
      }
      assertNoChange(MetadataNoSlow.multiplier(0.4F, 1.0F, MetadataNoSlow.foodCeiling(0.4F, 0.3F, 5.0F)),
              "never slow a custom item down to the global cap");
   }

   private static void walkingWhileEating() {
      MetadataNoSlowEnvelope envelope = new MetadataNoSlowEnvelope();
      float cap = MetadataNoSlow.foodCeiling(0.2F, 1.0F, 5.0F);
      for (int elapsed = 0; elapsed <= 33; elapsed++) {
         int remaining = 32 - elapsed;
         float strength = envelope.updateFood(100 + elapsed, elapsed, remaining, 0.6F, 3, 3);
         assertEquals(strength, envelope.updateFood(100 + elapsed, elapsed, remaining, 0.6F, 3, 3),
                 "duplicate input in one tick");
         NoSlowEvent event = new NoSlowEvent(0.2F);
         float value = MetadataNoSlow.multiplier(event.getOriginal(), strength, cap);
         if (MetadataNoSlow.changes(value)) event.setMultiplier(value);
         float result = event.resolveMultiplier();
         assertTrue(result >= 0.2F && result <= 0.20601F, "bounded speed throughout consumption");
         if (elapsed <= 1 || remaining <= 1) {
            assertTrue(!event.m_1581(), "keep the start and end vanilla");
         } else if (elapsed >= 4 && remaining > 3) {
            assertEquals(0.206F, result, "steady walk at 60% strength");
         } else {
            assertTrue(result > 0.2F && result < 0.206F, "smooth transition");
         }
      }
   }

   private static void interruptedConsumption() {
      MetadataNoSlowEnvelope envelope = new MetadataNoSlowEnvelope();
      float first = envelope.updateFood(10, 3, 29, 1.0F, 3, 3);
      envelope.updateFood(11, 4, 28, 1.0F, 3, 3);
      assertEquals(1.0F, envelope.updateFood(12, 5, 27, 1.0F, 3, 3), "fully ramped");
      assertEquals(first, envelope.updateFood(16, 9, 23, 1.0F, 3, 3), "resume after standing still");
      assertEquals(0.0F, envelope.updateFood(17, 10, 22, 0.0F, 3, 3), "pause cuts the boost immediately");
      assertEquals(first, envelope.updateFood(18, 11, 21, 1.0F, 3, 3), "restart after pause");
      assertEquals(0.0F, envelope.updateFood(19, 1, 31, 1.0F, 0, 0), "new use has no carry-over");
      assertEquals(1.0F, envelope.updateFood(20, 2, 2, 1.0F, 0, 0), "instant ramp on a short use");
      assertEquals(0.0F, envelope.updateFood(21, 3, 1, 1.0F, 0, 0), "last tick with no fade");
   }

   private static void eventResolution() {
      NoSlowEvent untouched = new NoSlowEvent(0.2F);
      assertEquals(0.2F, untouched.resolveMultiplier(), "an ignored event keeps the vanilla slowdown");

      NoSlowEvent cancelled = new NoSlowEvent(0.2F);
      cancelled.m_1582(true);
      assertEquals(1.0F, cancelled.resolveMultiplier(), "the legacy modes still get full speed");

      NoSlowEvent partial = new NoSlowEvent(0.2F);
      partial.setMultiplier(0.6F);
      assertTrue(partial.m_1581(), "a replaced multiplier also cancels the vanilla value");
      assertEquals(0.6F, partial.resolveMultiplier(), "the replaced multiplier reaches vanilla");
      assertEquals(0.2F, partial.getOriginal(), "the metadata value stays readable");
   }

   private static void assertEquals(float expected, float actual, String message) {
      assertTrue(Math.abs(expected - actual) < 1.0E-5F, message + " (expected " + expected + ", got " + actual + ")");
   }

   private static void assertNoChange(float actual, String message) {
      assertTrue(!MetadataNoSlow.changes(actual), message + " (got " + actual + ")");
   }

   private static void assertTrue(boolean condition, String message) {
      if (!condition) {
         throw new AssertionError(message);
      }
      checks++;
   }
}
