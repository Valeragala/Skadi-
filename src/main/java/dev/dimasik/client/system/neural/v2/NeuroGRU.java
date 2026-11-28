package dev.dimasik.client.system.neural.v2;

import java.io.*;
import java.util.Random;

/**
 * Single-layer GRU that predicts the next yaw/pitch step as a Gaussian distribution.
 *
 * <p>Inputs: one feature vector per client tick. Outputs: {@code muYaw, muPitch, logSigmaYaw,
 * logSigmaPitch} in normalised delta units. Training uses the negative log-likelihood of the
 * observed manual delta. The learned variance describes conditional uncertainty; it does not
 * by itself guarantee realistic trajectories or performance on unseen situations.
 *
 * <p>Both training and inference share the exact same forward pass. Training uses truncated
 * back-propagation through time over short windows and Adam with global gradient clipping.
 */
public final class NeuroGRU {
    public static final int OUT = 4;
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
    private final double[][] grad;
    private final double[][] moment1;
    private final double[][] moment2;
    private int adamStep;

    /** Scratch buffers for training; the trainer is single-threaded. */
    private double[][] zs, rs, ns, rhs, hs, hPrev;
    private double[] state, outTmp, dhNext, dy, dh, dan, daz, dar, drh;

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
        this.grad = new double[value.length][];
        this.moment1 = new double[value.length][];
        this.moment2 = new double[value.length][];
        for (int i = 0; i < value.length; i++) {
            grad[i] = new double[value[i].length];
            moment1[i] = new double[value[i].length];
            moment2[i] = new double[value[i].length];
        }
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
        for (int i = 0; i < in; i++) sum += x[i] * w[i * hidden + j];
        return sum;
    }

    private double dotState(double[] s, double[] w, int j) {
        double sum = 0.0;
        for (int i = 0; i < hidden; i++) sum += s[i] * w[i * hidden + j];
        return sum;
    }

    /** NLL of one observation in normalised units; used for validation. */
    public static double nll(double[] out, float targetYaw, float targetPitch) {
        double logSy = clamp(out[2]);
        double logSp = clamp(out[3]);
        double sy = Math.exp(logSy);
        double sp = Math.exp(logSp);
        double ey = (out[0] - targetYaw) / sy;
        double ep = (out[1] - targetPitch) / sp;
        return 0.5 * (ey * ey + ep * ep) + logSy + logSp;
    }

    private static double clamp(double logSigma) {
        return Math.max(LOG_SIGMA_MIN, Math.min(LOG_SIGMA_MAX, logSigma));
    }

    /** Standard deviation in normalised delta units, using the same clamp as training. */
    public static double sigma(double logSigma) {
        return Math.exp(clamp(logSigma));
    }

    public double validationError(float[][] x, float[] yaw, float[] pitch) {
        double[] state = new double[hidden];
        double sum = 0.0;
        for (int t = 0; t < x.length; t++) {
            double[] out = forward(x[t], state);
            sum += nll(out, yaw[t], pitch[t]);
        }
        return x.length == 0 ? Double.NaN : sum / x.length;
    }

    // ------------------------------------------------------------------ training

    /**
     * Accumulates gradients for one contiguous window. {@link #applyGradients} performs the Adam
     * update once per batch. The window always starts from a zero hidden state.
     */
    public void accumulate(float[][] xs, float[] yaw, float[] pitch, int batchSize) {
        int t = xs.length;
        if (t == 0) return;
        int h = hidden;
        ensureScratch(t);
        java.util.Arrays.fill(state, 0.0);

        // Aliases for the gradient arrays in constructor order.
        double[] gwz = grad[0], guz = grad[1], gbz = grad[2];
        double[] gwr = grad[3], gur = grad[4], gbr = grad[5];
        double[] gwn = grad[6], gun = grad[7], gbn = grad[8];
        double[] gwo = grad[9], gbo = grad[10];

        for (int step = 0; step < t; step++) {
            System.arraycopy(state, 0, hPrev[step], 0, h);
            forwardStep(xs[step], hPrev[step], hs[step], outTmp,
                    zs[step], rs[step], ns[step], rhs[step]);
            System.arraycopy(hs[step], 0, state, 0, h);
        }

        double scale = 1.0 / (t * Math.max(1, batchSize));
        java.util.Arrays.fill(dhNext, 0.0);

        for (int step = t - 1; step >= 0; step--) {
            for (int o = 0; o < OUT; o++) {
                double sum = bo[o];
                for (int j = 0; j < h; j++) sum += hs[step][j] * wo[j * OUT + o];
                outTmp[o] = sum;
            }
            double logSyRaw = outTmp[2];
            double logSpRaw = outTmp[3];
            double logSy = clamp(logSyRaw);
            double logSp = clamp(logSpRaw);
            double sy = Math.exp(logSy);
            double sp = Math.exp(logSp);
            double ey = (outTmp[0] - yaw[step]) / sy;
            double ep = (outTmp[1] - pitch[step]) / sp;

            dy[0] = ey / sy;
            dy[1] = ep / sp;
            dy[2] = logSyRaw < LOG_SIGMA_MIN || logSyRaw > LOG_SIGMA_MAX ? 0.0 : 1.0 - ey * ey;
            dy[3] = logSpRaw < LOG_SIGMA_MIN || logSpRaw > LOG_SIGMA_MAX ? 0.0 : 1.0 - ep * ep;

            java.util.Arrays.fill(dh, 0.0);
            for (int o = 0; o < OUT; o++) {
                double g = dy[o] * scale;
                gbo[o] += g;
                for (int j = 0; j < h; j++) {
                    gwo[j * OUT + o] += g * hs[step][j];
                    dh[j] += wo[j * OUT + o] * dy[o];
                }
            }
            for (int j = 0; j < h; j++) dh[j] += dhNext[j];

            for (int j = 0; j < h; j++) {
                double dz = dh[j] * (ns[step][j] - hPrev[step][j]);
                double dn = dh[j] * zs[step][j];
                daz[j] = dz * zs[step][j] * (1.0 - zs[step][j]);
                dan[j] = dn * (1.0 - ns[step][j] * ns[step][j]);
            }
            for (int i = 0; i < h; i++) {
                double sum = 0.0;
                for (int j = 0; j < h; j++) sum += dan[j] * un[i * h + j];
                drh[i] = sum;
            }
            for (int i = 0; i < h; i++) {
                dar[i] = drh[i] * hPrev[step][i] * rs[step][i] * (1.0 - rs[step][i]);
            }

            for (int i = 0; i < in; i++) {
                double xi = xs[step][i] * scale;
                for (int j = 0; j < h; j++) {
                    gwz[i * h + j] += daz[j] * xi;
                    gwr[i * h + j] += dar[j] * xi;
                    gwn[i * h + j] += dan[j] * xi;
                }
            }
            for (int i = 0; i < h; i++) {
                double hi = hPrev[step][i] * scale;
                double rhi = rhs[step][i] * scale;
                for (int j = 0; j < h; j++) {
                    guz[i * h + j] += daz[j] * hi;
                    gur[i * h + j] += dar[j] * hi;
                    gun[i * h + j] += dan[j] * rhi;
                }
            }
            for (int j = 0; j < h; j++) {
                gbz[j] += daz[j] * scale;
                gbr[j] += dar[j] * scale;
                gbn[j] += dan[j] * scale;
            }

            for (int i = 0; i < h; i++) {
                double next = dh[i] * (1.0 - zs[step][i]) + drh[i] * rs[step][i];
                for (int j = 0; j < h; j++) {
                    next += daz[j] * uz[i * h + j] + dar[j] * ur[i * h + j];
                }
                dhNext[i] = next;
            }
        }
    }

    private void ensureScratch(int t) {
        int h = hidden;
        if (zs == null || zs.length < t) {
            zs = new double[t][h];
            rs = new double[t][h];
            ns = new double[t][h];
            rhs = new double[t][h];
            hs = new double[t][h];
            hPrev = new double[t][h];
        }
        if (state == null) {
            state = new double[h];
            outTmp = new double[OUT];
            dhNext = new double[h];
            dy = new double[OUT];
            dh = new double[h];
            dan = new double[h];
            daz = new double[h];
            dar = new double[h];
            drh = new double[h];
        }
    }

    /** Adam update with global gradient-norm clipping. */
    public void applyGradients(double learningRate) {
        double norm = 0.0;
        for (double[] g : grad) for (double v : g) {
            if (!Double.isFinite(v)) throw new IllegalStateException("Non-finite GRU gradient");
            norm += v * v;
        }
        if (!Double.isFinite(norm)) throw new IllegalStateException("GRU gradient overflow");
        norm = Math.sqrt(norm);
        double clip = norm > 5.0 ? 5.0 / norm : 1.0;
        adamStep++;
        double beta1 = 0.9, beta2 = 0.999, eps = 1e-8;
        double bc1 = 1.0 - Math.pow(beta1, adamStep);
        double bc2 = 1.0 - Math.pow(beta2, adamStep);
        for (int p = 0; p < value.length; p++) {
            double[] w = value[p], g = grad[p], m = moment1[p], v = moment2[p];
            for (int i = 0; i < w.length; i++) {
                double gi = g[i] * clip;
                m[i] = beta1 * m[i] + (1.0 - beta1) * gi;
                v[i] = beta2 * v[i] + (1.0 - beta2) * gi * gi;
                w[i] -= learningRate * (m[i] / bc1) / (Math.sqrt(v[i] / bc2) + eps);
            }
        }
        zeroGradients();
    }

    public void zeroGradients() {
        for (double[] g : grad) java.util.Arrays.fill(g, 0.0);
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
