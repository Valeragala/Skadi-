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

    public static float[] sample(double[] prediction, Random random) {
        if (!valid(prediction)) throw new IllegalArgumentException("Invalid Neuro prediction");
        return new float[]{step(prediction[0], prediction[2], 30.0, 40.0, random),
            step(prediction[1], prediction[3], 20.0, 25.0, random)};
    }

    private static float step(double mean, double logSigma, double scale, double limit, Random random) {
        double degrees = (mean + NeuroGRU.sigma(logSigma) * random.nextGaussian()) * scale;
        return (float)Math.max(-limit, Math.min(limit, degrees));
    }
}
