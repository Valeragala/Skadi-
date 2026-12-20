package dev.dimasik.client.system.neural.v2;

import java.io.*;
import java.util.Random;

/** Native inference for the GRU with a three-component, two-axis mixture head. */
public final class NeuroGRU {
    public static final int OUT = 15;
    public static final int DEFAULT_HIDDEN = 32;
    private static final double LOG_SIGMA_MIN = -4.0;
    private static final double LOG_SIGMA_MAX = -0.5;

    private final int in;
    private final int hidden;

    private final double[] wz, uz, bz;
    private final double[] wr, ur, br;
    private final double[] wn, un, bn;
    private final double[] wo, bo;

    /** Value arrays, gradient arrays and Adam moments, all in the same order. */
    private final double[][] value;

    public NeuroGRU(int in, int hidden, Random random) {
        this.in = in;
        this.hidden = hidden;
        int hh = hidden * hidden;
        this.wz = new double[in * hidden];
        this.uz = new double[hh];
        this.bz = new double[hidden];
        this.wr = new double[in * hidden];
        this.ur = new double[hh];
        this.br = new double[hidden];
        this.wn = new double[in * hidden];
        this.un = new double[hh];
        this.bn = new double[hidden];
        this.wo = new double[hidden * OUT];
        this.bo = new double[OUT];

        double bound = Math.sqrt(6.0 / (in + hidden));
        for (double[] matrix : new double[][]{wz, wr, wn}) xavier(matrix, bound, random);
        bound = Math.sqrt(6.0 / (hidden + hidden));
        for (double[] matrix : new double[][]{uz, ur, un}) xavier(matrix, bound, random);
        xavier(wo, Math.sqrt(6.0 / (hidden + OUT)), random);

        this.value = new double[][]{wz, uz, bz, wr, ur, br, wn, un, bn, wo, bo};

    }

    private static void xavier(double[] matrix, double bound, Random random) {
        for (int i = 0; i < matrix.length; i++) matrix[i] = random.nextDouble(-bound, bound);
    }

    public int inputs() { return in; }
    public int hidden() { return hidden; }

    /** Independent weights for the best validation epoch; optimizer state is not needed at runtime. */
    public NeuroGRU copyForInference() {
        NeuroGRU copy = new NeuroGRU(in, hidden, new Random(0));
        for (int p = 0; p < value.length; p++)
            System.arraycopy(value[p], 0, copy.value[p], 0, value[p].length);
        return copy;
    }

    // ------------------------------------------------------------------ inference

    public static final class Workspace {
        private final double[] next, z, r, n, rh;
        public final double[] output = new double[OUT];
        public Workspace(int hidden) {
            next = new double[hidden]; z = new double[hidden]; r = new double[hidden];
            n = new double[hidden]; rh = new double[hidden];
        }
    }

    public double[] forward(float[] x, double[] state, Workspace workspace) {
        forwardStep(x, state, workspace.next, workspace.output, workspace.z, workspace.r, workspace.n, workspace.rh);
        System.arraycopy(workspace.next, 0, state, 0, hidden);
        return workspace.output;
    }

    /** Runs one tick. {@code state} is mutated in place and must be preserved across ticks. */
    public double[] forward(float[] x, double[] state) {
        int h = hidden;
        double[] out = new double[OUT];
        double[] hNext = new double[h];
        forwardStep(x, state, hNext, out, new double[h], new double[h], new double[h], new double[h]);
        System.arraycopy(hNext, 0, state, 0, h);
        return out;
    }

    /**
     * One GRU step. {@code hPrev} is read only, {@code hNext} receives the new state. The four gate
     * scratch arrays are optional caches for training.
     */
    private void forwardStep(float[] x, double[] hPrev, double[] hNext, double[] out,
                             double[] z, double[] r, double[] n, double[] rh) {
        int h = hidden;
        for (int j = 0; j < h; j++) {
            z[j] = sigmoid(dotInput(x, wz, j) + dotState(hPrev, uz, j) + bz[j]);
            r[j] = sigmoid(dotInput(x, wr, j) + dotState(hPrev, ur, j) + br[j]);
            rh[j] = r[j] * hPrev[j];
        }
        // All reset-gate products must exist before any candidate unit is computed.
        for (int j = 0; j < h; j++) {
            n[j] = Math.tanh(dotInput(x, wn, j) + dotState(rh, un, j) + bn[j]);
            hNext[j] = (1.0 - z[j]) * hPrev[j] + z[j] * n[j];
        }
        for (int o = 0; o < OUT; o++) {
            double sum = bo[o];
            for (int j = 0; j < h; j++) sum += hNext[j] * wo[j * OUT + o];
            out[o] = sum;
        }
    }

    private double dotInput(float[] x, double[] w, int j) {
        double sum = 0.0;
        int first = 0;
        if (in == NeuroData.MOTION_INPUTS) {
            sum = Math.clamp(x[0] * 6.0, -4., 4.) * w[j]
                + Math.clamp(x[1] * 4.5, -4., 4.) * w[hidden + j];
            first = 2;
        }
        for (int i = first; i < in; i++) sum += x[i] * w[i * hidden + j];
        return sum;
    }

    private double dotState(double[] s, double[] w, int j) {
        double sum = 0.0;
        for (int i = 0; i < hidden; i++) sum += s[i] * w[i * hidden + j];
        return sum;
    }

    private static double clamp(double logSigma) {
        return Math.max(LOG_SIGMA_MIN, Math.min(LOG_SIGMA_MAX, logSigma));
    }

    /** Standard deviation in normalised delta units, using the same clamp as training. */
    public static double sigma(double logSigma) {
        return Math.exp(clamp(logSigma));
    }

    // ------------------------------------------------------------------ persistence

    public void write(DataOutput out) throws IOException {
        out.writeInt(in);
        out.writeInt(hidden);
        for (double[] param : value) for (double v : param) writeFinite(out, v);
    }

    public static NeuroGRU read(DataInput in, int expectedInputs) throws IOException {
        int inputs = in.readInt();
        int hidden = in.readInt();
        if (inputs != expectedInputs || hidden < 4 || hidden > 256) {
            throw new IOException("Incompatible Neuro GRU dimensions");
        }
        NeuroGRU gru = new NeuroGRU(inputs, hidden, new Random(0));
        for (double[] param : gru.value) for (int i = 0; i < param.length; i++) param[i] = readFinite(in);
        return gru;
    }

    private static void writeFinite(DataOutput out, double value) throws IOException {
        if (!Double.isFinite(value) || Math.abs(value) > 1e6) throw new IOException("Invalid GRU weight");
        out.writeDouble(value);
    }

    private static double readFinite(DataInput in) throws IOException {
        double value = in.readDouble();
        if (!Double.isFinite(value) || Math.abs(value) > 1e6) throw new IOException("Invalid GRU weight");
        return value;
    }

    private static double sigmoid(double value) {
        if (value >= 0.0) return 1.0 / (1.0 + Math.exp(-value));
        double e = Math.exp(value);
        return e / (1.0 + e);
    }
}
