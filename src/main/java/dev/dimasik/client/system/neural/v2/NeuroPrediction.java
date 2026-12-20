package dev.dimasik.client.system.neural.v2;

import java.util.Random;

/** Converts the learned distribution into bounded angular steps without a second aim controller. */
public final class NeuroPrediction {
    private NeuroPrediction() {}

    public static boolean valid(double[] prediction) {
        if (prediction == null || prediction.length != NeuroGRU.OUT) return false;
        for (double value : prediction) if (!Double.isFinite(value)) return false;
        return true;
    }

    public static float[] mean(double[] prediction) {
        if (!valid(prediction)) throw new IllegalArgumentException("Invalid Neuro prediction");
        double peak = Math.max(prediction[0], Math.max(prediction[5], prediction[10]));
        double total = 0, yaw = 0, pitch = 0;
        for (int i = 0; i < 15; i += 5) {
            double weight = Math.exp(prediction[i] - peak);
            total += weight;
            yaw += weight * prediction[i + 1];
            pitch += weight * prediction[i + 2];
        }
        return new float[]{(float)Math.clamp(yaw / total * 30, -40., 40.),
                           (float)Math.clamp(pitch / total * 20, -25., 25.)};
    }

    public static float[] sample(double[] prediction, Random random) {
        if (!valid(prediction)) throw new IllegalArgumentException("Invalid Neuro prediction");
        double max = Math.max(prediction[0], Math.max(prediction[5], prediction[10]));
        double a = Math.exp(prediction[0] - max), b = Math.exp(prediction[5] - max), c = Math.exp(prediction[10] - max);
        double draw = random.nextDouble() * (a + b + c);
        int component = draw < a ? 0 : draw < a + b ? 5 : 10;
        return new float[]{step(prediction[component + 1], prediction[component + 3], 30.0, 40.0, random),
            step(prediction[component + 2], prediction[component + 4], 20.0, 25.0, random)};
    }

    private static float step(double mean, double logSigma, double scale, double limit, Random random) {
        double degrees = (mean + NeuroGRU.sigma(logSigma) * random.nextGaussian()) * scale;
        return (float)Math.max(-limit, Math.min(limit, degrees));
    }
}
