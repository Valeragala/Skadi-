package dev.dimasik.client.system.neural;

import java.util.Random;

/**
 * A trained model plus everything needed to feed it: the input/output normalisation measured on
 * the recording, the clamp that keeps a freak error value from saturating the network, the reaction
 * delay it was trained with and the attack rhythm found in the recording.
 *
 * <p>Inference runs the very same forward pass as training, so what the simulation reported is
 * what the aim does in game.
 */
public final class NeuroModel {
    private final String name;
    private final NeuroGRU network;
    private final int reaction;
    private final boolean aimHead;
    private final float[] inputMean;
    private final float[] inputDeviation;
    private final float[] outputMean;
    private final float[] outputDeviation;
    private final float[] errorLimit;
    private final float logSigmaMin;
    private final float logSigmaMax;
    private final int[] attackIntervals;
    private final int samples;
    private final double validationNll;
    private final double yawError;
    private final double simulatedError;
    private final double simulatedHitRate;

    public NeuroModel(String name, NeuroGRU network, int reaction, boolean aimHead,
                      float[] inputMean, float[] inputDeviation,
                      float[] outputMean, float[] outputDeviation, float[] errorLimit,
                      float logSigmaMin, float logSigmaMax, int[] attackIntervals,
                      int samples, double validationNll, double yawError,
                      double simulatedError, double simulatedHitRate) {
        if (network.inputs != NeuroFeatures.COUNT)
            throw new IllegalArgumentException("Модель обучена под другой набор признаков: " + network.inputs);
        if (inputMean.length != network.inputs || inputDeviation.length != network.inputs)
            throw new IllegalArgumentException("В модели нет нормализации входа");
        if (outputMean.length != 2 || outputDeviation.length != 2)
            throw new IllegalArgumentException("В модели нет нормализации выхода");
        this.name = name;
        this.network = network;
        this.reaction = reaction;
        this.aimHead = aimHead;
        this.inputMean = inputMean.clone();
        this.inputDeviation = inputDeviation.clone();
        this.outputMean = outputMean.clone();
        this.outputDeviation = outputDeviation.clone();
        this.errorLimit = errorLimit == null ? null : errorLimit.clone();
        this.logSigmaMin = logSigmaMin;
        this.logSigmaMax = logSigmaMax;
        this.attackIntervals = attackIntervals == null ? new int[0] : attackIntervals.clone();
        this.samples = samples;
        this.validationNll = validationNll;
        this.yawError = yawError;
        this.simulatedError = simulatedError;
        this.simulatedHitRate = simulatedHitRate;
    }

    /** Hidden state and scratch for one aiming session; never share it between two rotations. */
    public final class Inference {
        final double[] state = new double[network.hidden];
        final double[] update = new double[network.hidden];
        final double[] reset = new double[network.hidden];
        final double[] candidate = new double[network.hidden];
        final double[] resetState = new double[network.hidden];
        final double[] next = new double[network.hidden];
        final double[] dense = new double[network.dense];
        final double[] out = new double[NeuroFeatures.OUTPUTS];
        final double[] normalised = new double[network.inputs];

        public void clear() { java.util.Arrays.fill(state, 0.0); }
        public NeuroModel model() { return NeuroModel.this; }
    }

    public Inference inference() { return new Inference(); }

    /** One tick of aiming: normalise, step the GRU, map the head back into degrees. */
    public NeuroPrediction predict(float[] features, Inference io) {
        if (features.length != network.inputs)
            throw new IllegalArgumentException("Неверное число признаков: " + features.length);
        for (int i = 0; i < features.length; i++) {
            float value = features[i];
            if (errorLimit != null && i < errorLimit.length)
                value = Math.max(-errorLimit[i], Math.min(errorLimit[i], value));
            float z = (value - inputMean[i]) / inputDeviation[i];
            io.normalised[i] = Math.max(-5.0F, Math.min(5.0F, z));
        }
        network.forward(io.normalised, io.state, io.update, io.reset, io.candidate,
            io.resetState, io.next, io.dense, io.out);
        System.arraycopy(io.next, 0, io.state, 0, network.hidden);
        return new NeuroPrediction(
            (float)(io.out[0] * outputDeviation[0] + outputMean[0]),
            (float)(io.out[1] * outputDeviation[1] + outputMean[1]),
            (float)(Math.exp(clampLogSigma(io.out[2])) * outputDeviation[0]),
            (float)(Math.exp(clampLogSigma(io.out[3])) * outputDeviation[1]));
    }

    private double clampLogSigma(double value) {
        return Math.max(logSigmaMin, Math.min(logSigmaMax, value));
    }

    /** A gap between hits drawn from the recorded rhythm, or -1 when the recording had no hits. */
    public int attackInterval(Random random) {
        return attackIntervals.length == 0 ? -1 : attackIntervals[random.nextInt(attackIntervals.length)];
    }

    public String name() { return name; }
    public NeuroGRU network() { return network; }
    public int reaction() { return reaction; }
    public boolean aimHead() { return aimHead; }
    public float[] inputMean() { return inputMean.clone(); }
    public float[] inputDeviation() { return inputDeviation.clone(); }
    public float[] outputMean() { return outputMean.clone(); }
    public float[] outputDeviation() { return outputDeviation.clone(); }
    public float[] errorLimit() { return errorLimit == null ? null : errorLimit.clone(); }
    public float logSigmaMin() { return logSigmaMin; }
    public float logSigmaMax() { return logSigmaMax; }
    public int[] attackIntervals() { return attackIntervals.clone(); }
    public int attackIntervalCount() { return attackIntervals.length; }
    public int samples() { return samples; }
    public double validationNll() { return validationNll; }
    public double yawError() { return yawError; }
    public double simulatedError() { return simulatedError; }
    public double simulatedHitRate() { return simulatedHitRate; }

    public NeuroModel renamed(String other) {
        return new NeuroModel(other, network, reaction, aimHead, inputMean, inputDeviation,
            outputMean, outputDeviation, errorLimit, logSigmaMin, logSigmaMax, attackIntervals,
            samples, validationNll, yawError, simulatedError, simulatedHitRate);
    }
}
