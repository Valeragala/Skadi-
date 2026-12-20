package dev.dimasik.client.system.neuralpath;

import java.io.*;
import java.util.*;

/** Small goal-conditioned network. The samples and model belong only to NeuroPath. */
public final class MovementModel {
    public static final int INPUTS = 30, HIDDEN = 32, OUTPUTS = 4;
    private static final int MAGIC = 0x4e505431;
    private final float[][] first = new float[HIDDEN][INPUTS + 1];
    private final float[][] second = new float[OUTPUTS][HIDDEN + 1];
    public record Sample(float[] input, float[] target) {}

    public MovementModel() {
        Random random = new Random(12345);
        for (float[] row : first) for (int i = 0; i < INPUTS; i++) row[i] = (float)(random.nextGaussian() * 0.12);
        for (float[] row : second) for (int i = 0; i < HIDDEN; i++) row[i] = (float)(random.nextGaussian() * 0.12);
    }

    public float[] predict(float[] input) {
        float[] hidden = hidden(input), output = new float[OUTPUTS];
        for (int k = 0; k < OUTPUTS; k++) {
            double value = second[k][HIDDEN];
            for (int j = 0; j < HIDDEN; j++) value += second[k][j] * hidden[j];
            output[k] = (float)Math.tanh(value);
        }
        return output;
    }

    private float[] hidden(float[] input) {
        float[] result = new float[HIDDEN];
        for (int j = 0; j < HIDDEN; j++) {
            double value = first[j][INPUTS];
            for (int i = 0; i < INPUTS; i++) value += first[j][i] * input[i];
            result[j] = (float)Math.tanh(value);
        }
        return result;
    }

    public void train(List<Sample> samples, int epochs) {
        Random random = new Random(4321);
        List<Sample> shuffled = new ArrayList<>(samples);
        for (int epoch = 0; epoch < epochs; epoch++) {
            Collections.shuffle(shuffled, random);
            float rate = 0.012f / (1f + epoch * 0.025f);
            for (Sample sample : shuffled) {
                float[] h = hidden(sample.input), out = predict(sample.input), delta = new float[OUTPUTS];
                for (int k = 0; k < OUTPUTS; k++) delta[k] = (out[k] - sample.target[k]) * (1 - out[k] * out[k]);
                float[] hiddenDelta = new float[HIDDEN];
                for (int j = 0; j < HIDDEN; j++) {
                    for (int k = 0; k < OUTPUTS; k++) hiddenDelta[j] += delta[k] * second[k][j];
                    hiddenDelta[j] *= 1 - h[j] * h[j];
                }
                for (int k = 0; k < OUTPUTS; k++) {
                    for (int j = 0; j < HIDDEN; j++) second[k][j] -= rate * delta[k] * h[j];
                    second[k][HIDDEN] -= rate * delta[k];
                }
                for (int j = 0; j < HIDDEN; j++) {
                    for (int i = 0; i < INPUTS; i++) first[j][i] -= rate * hiddenDelta[j] * sample.input[i];
                    first[j][INPUTS] -= rate * hiddenDelta[j];
                }
            }
        }
    }

    public void write(DataOutput out) throws IOException {
        out.writeInt(MAGIC); out.writeInt(INPUTS); out.writeInt(HIDDEN); out.writeInt(OUTPUTS);
        for (float[] row : first) for (float v : row) out.writeFloat(v);
        for (float[] row : second) for (float v : row) out.writeFloat(v);
    }
    public static MovementModel read(DataInput in) throws IOException {
        if (in.readInt() != MAGIC || in.readInt() != INPUTS || in.readInt() != HIDDEN || in.readInt() != OUTPUTS)
            throw new IOException("Несовместимая модель NeuroPath");
        MovementModel model = new MovementModel();
        for (float[] row : model.first) for (int i = 0; i < row.length; i++) row[i] = finite(in.readFloat());
        for (float[] row : model.second) for (int i = 0; i < row.length; i++) row[i] = finite(in.readFloat());
        return model;
    }
    private static float finite(float v) throws IOException {
        if (!Float.isFinite(v)) throw new IOException("Поврежденная модель");
        return v;
    }
}
