package dev.dimasik.client.system.rotation;

import dev.dimasik.client.system.animation.EaseInQuartComponent;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.util.Mth;
import org.joml.Vector2f;

/** A turn is one continuous interpolation. Each segment draws two curves from a shuffled deck. */
final class FtTestTurn {
   private static final EaseInQuartComponent EASE = new EaseInQuartComponent();
   private static final DoubleUnaryOperator[] CURVES = {
      EASE::m_6265, EASE::m_6270, EASE::m_6274, // Sine: in, out, in-out
      EASE::m_6281, EASE::m_6280, EASE::m_6273, // Quad
      EASE::m_6279, EASE::m_6259, EASE::m_6282, // Cubic
      EASE::m_6258, EASE::m_6267, EASE::m_6286, // Quart
      EASE::m_6261, EASE::m_6287, EASE::m_6264, // Quint
      EASE::m_6262, EASE::m_6275, EASE::m_6288, // Expo
      EASE::m_6260, EASE::m_6283, EASE::m_6276, // Circ
      EASE::m_6277, EASE::m_6269, EASE::m_6263, // Back
      EASE::m_6271, EASE::m_6284, EASE::m_6272, // Elastic
      EASE::m_6285, EASE::m_6278, EASE::m_6266  // Bounce
   };

   private final Random random;
   private final int[] deck = new int[CURVES.length];
   private int nextCurve = CURVES.length;
   private double progress = 1.0;
   private double duration;
   private double blend;
   private DoubleUnaryOperator first;
   private DoubleUnaryOperator second;
   private double yawSpan;
   private double pitchSpan;
   private double overshoot;
   private double phase;
   private double twitch;

   FtTestTurn(Random random) {
      this.random = random;
      for (int i = 0; i < deck.length; i++) deck[i] = i;
   }

   void reset() {
      progress = 1.0;
      twitch = 0.0;
      phase = random.nextDouble() * Math.TAU;
   }

   // Peak turn rate near 80% of configured reach, tapering at both ends.
   static double tempo(double distance, double reach, double horizontalSpeed, double fall, double swing) {
      double offset = (distance / Math.max(0.1, reach) - 0.8) / 0.55;
      double rangeFactor = 0.77 + 0.36 * Math.exp(-offset * offset);
      return rangeFactor * (1.0 + Math.clamp(horizontalSpeed, 0.0, 0.55) * 0.38
            + Math.clamp(fall, 0.0, 3.0) * 0.035 + Math.sin(Math.PI * Math.clamp(swing, 0.0, 1.0)) * 0.065);
   }

   /** Returns requested deltas, relative to the last applied (mouse-quantized) angles. */
   Vector2f step(Vector2f current, Vector2f target, double tempo, double mouseStep) {
      double yawError = Mth.wrapDegrees(target.x - current.x);
      double pitchError = target.y - current.y;
      if (progress >= 1.0) {
         yawSpan = yawError;
         pitchSpan = pitchError;
         first = drawCurve();
         second = drawCurve();
         blend = random.nextDouble(0.12, 0.42);
         duration = Math.clamp((4.0 + Math.max(Math.abs(yawSpan) / 16.0, Math.abs(pitchSpan) / 9.0))
               * random.nextDouble(0.85, 1.18), 4.0, 18.0);
         overshoot = Math.abs(yawSpan) > 3.0 && random.nextInt(9) == 0
               ? Math.copySign(random.nextDouble(0.4, 1.3), yawSpan) : 0.0;
         progress = 0.0;
      }
      progress = Math.min(1.0, progress + tempo / duration);
      phase = (phase + 0.73 * tempo) % Math.TAU;
      twitch *= 0.42;
      if (random.nextInt(72) == 0) twitch += random.nextDouble(-0.32, 0.32);
      double noise = 0.065 * Math.sin(phase) + random.nextDouble(-0.025, 0.025) + twitch;
      double pitchNoise = 0.033 * Math.sin(2.0 * phase) + twitch * 0.35;
      double yawWeight = weight(progress, first, second);
      double pitchWeight = weight(Math.pow(progress, 1.25), second, first);
      // Briefly pass the goal near the end of some turns and settle exactly at the endpoint.
      double tail = Math.clamp((progress - 0.6) / 0.4, 0.0, 1.0);
      double yawOffset = overshoot * Math.sin(Math.PI * tail);
      if (overshoot != 0.0) yawWeight = Math.max(yawWeight, 1.0 - Math.pow(1.0 - progress, 3));
      double deadZone = Math.max(0.12, mouseStep * 0.55);
      double yawDelta = Mth.wrapDegrees(yawError - remainingAngle(yawSpan, yawWeight) + noise + yawOffset);
      double pitchDelta = pitchError - remainingAngle(pitchSpan, pitchWeight) + pitchNoise;
      return new Vector2f(axisStep(yawError, yawDelta, tempo, 1.0, deadZone),
            axisStep(pitchError, pitchDelta, tempo, 0.58, deadZone));
   }

   private double weight(double t, DoubleUnaryOperator primary, DoubleUnaryOperator secondary) {
      // Keep a modest linear component even on the flat parts of Expo and Bounce.
      return 0.16 * t + 0.84 * ((1.0 - blend) * primary.applyAsDouble(t) + blend * secondary.applyAsDouble(t));
   }

   private static double remainingAngle(double span, double weight) {
      // Limit the real angular excursion of Back and Elastic regardless of turn size.
      double remaining = Math.clamp(1.0 - weight, -1.25 / Math.max(1.0, Math.abs(span)),
            1.0 + 1.25 / Math.max(1.0, Math.abs(span)));
      return span * remaining;
   }

   private static float axisStep(double error, double delta, double tempo, double axisRate, double deadZone) {
      if (Math.abs(error) <= deadZone) return 0.0F;
      double limit = (0.85 + 34.0 * (1.0 - Math.exp(-Math.abs(error) / 34.0))) * tempo * axisRate;
      return (float)Math.clamp(delta, -limit, limit);
   }

   private DoubleUnaryOperator drawCurve() {
      if (nextCurve == deck.length) {
         int previous = deck[deck.length - 1];
         for (int i = deck.length - 1; i > 0; i--) swap(i, random.nextInt(i + 1));
         if (deck[0] == previous) swap(0, 1 + random.nextInt(deck.length - 1));
         nextCurve = 0;
      }
      return CURVES[deck[nextCurve++]];
   }

   private void swap(int a, int b) {
      int saved = deck[a];
      deck[a] = deck[b];
      deck[b] = saved;
   }
}
