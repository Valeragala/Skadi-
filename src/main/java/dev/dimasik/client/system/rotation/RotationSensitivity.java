package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.core.MinecraftContext;

/** Converts rotation angles to the steps allowed by the current mouse sensitivity. */
public final class RotationSensitivity implements MinecraftContext {
   private static final double SENSITIVITY_SCALE = 0.6F;
   private static final double SENSITIVITY_OFFSET = 0.2F;
   private static final double SCOPED_MULTIPLIER = 8.0;
   private static final float DEGREES_PER_STEP = 0.15F;

   private RotationSensitivity() {
   }

   public static float quantizeDelta(float degrees) {
      return quantize(degrees);
   }

   public static float mouseStepsToDegrees(long steps, double gain) {
      return (float)(steps * gain) * DEGREES_PER_STEP;
   }

   public static float degreesToMouseSteps(float degrees) {
      return mouseSteps(degrees);
   }

   public static double sensitivityGain(double sensitivity, boolean scoped) {
      if (!Double.isFinite(sensitivity) || sensitivity < 0.0 || sensitivity > 1.0) {
         throw new IllegalArgumentException("Sensitivity must be within 0..1");
      }
      double adjusted = sensitivity * SENSITIVITY_SCALE + SENSITIVITY_OFFSET;
      return adjusted * adjusted * adjusted * (scoped ? 1.0 : SCOPED_MULTIPLIER);
   }

   public static float quantizeWithGain(float degrees, double gain) {
      if (!Float.isFinite(degrees) || !Double.isFinite(gain) || gain <= 0.0) {
         throw new IllegalArgumentException("Invalid mouse delta or gain");
      }
      double step = gain * DEGREES_PER_STEP;
      return mouseStepsToDegrees(Math.round(degrees / step), gain);
   }

   public static float quantize(float degrees) {
      return quantizeWithGain(degrees, currentSensitivityGain());
   }

   public static float mouseSteps(float degrees) {
      return (float)Math.round(degrees / (currentSensitivityGain() * DEGREES_PER_STEP));
   }

   public static double currentSensitivityGain() {
      boolean scoped = f_11537.player != null
         && !f_11537.options.smoothCamera
         && f_11537.options.getCameraType().isFirstPerson()
         && f_11537.player.isScoping();
      return sensitivityGain((Double)f_11537.options.sensitivity().get(), scoped);
   }

   public static float currentSensitivityGainFloat() {
      return sensitivityGainFloat();
   }

   public static float sensitivityGainFloat() {
      return (float)currentSensitivityGain();
   }

   public static float minimumStep() {
      return currentMinimumStep();
   }

   public static float currentMinimumStep() {
      return mouseStepsToDegrees(1L, currentSensitivityGain());
   }
}
