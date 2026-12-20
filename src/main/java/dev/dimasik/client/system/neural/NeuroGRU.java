package dev.dimasik.client.system.neural;

import java.util.Arrays;
import java.util.Random;

/**
 * GRU(features -> hidden) + tanh dense + linear head, with a direct linear path from the input.
 *
 * <p>The head emits four numbers: the mean yaw and pitch step for this tick and the logarithm of
 * each standard deviation. Training minimises the Gaussian negative log-likelihood of the step the
 * player actually made, so the network learns both where a human moves and how inconsistently —
 * the spread is what makes the replayed motion look human instead of a smoothed curve.
 *
 * <p>All parameters live in one flat array so the optimiser and the model file can treat them as a
 * single vector. Forward and backward are the same code for training, the offline simulation and
 * live aiming; there is no second inference path that could drift apart.
 */
public final class NeuroGRU {
    public static final int DEFAULT_HIDDEN = 32;
    public static final int DEFAULT_DENSE = 32;
    public static final double LOG_SIGMA_MIN = -4.0;
    public static final double LOG_SIGMA_MAX = 3.0;

    public final int inputs;
    public final int hidden;
    public final int dense;

    /** Offsets into {@link #params}: input weights, recurrent weights, gate bias, dense, head, skip. */
    public final int gateInput;
    public final int gateHidden;
    public final int gateBias;
    public final int denseWeight;
    public final int denseBias;
    public final int headWeight;
    public final int headBias;
    public final int skipWeight;

    public double[] params;
    public final double[] grad;

    public NeuroGRU(int inputs, int hidden, int dense) {
        this.inputs = inputs;
        this.hidden = hidden;
        this.dense = dense;
        int gates = 3 * hidden;
        this.gateInput = 0;
        this.gateHidden = gateInput + gates * inputs;
        this.gateBias = gateHidden + gates * hidden;
        this.denseWeight = gateBias + gates;
        this.denseBias = denseWeight + dense * hidden;
        this.headWeight = denseBias + dense;
        this.headBias = headWeight + NeuroFeatures.OUTPUTS * dense;
        this.skipWeight = headBias + NeuroFeatures.OUTPUTS;
        this.params = new double[skipWeight + NeuroFeatures.OUTPUTS * inputs];
        this.grad = new double[params.length];
    }

    public NeuroGRU(int inputs, int hidden, int dense, Random random) {
        this(inputs, hidden, dense);
        double gateBound = 1.0 / Math.sqrt(hidden);
        for (int i = gateInput; i < gateBias; i++) params[i] = (random.nextDouble() * 2.0 - 1.0) * gateBound;
        double denseBound = Math.sqrt(6.0 / (hidden + dense));
        for (int i = denseWeight; i < denseBias; i++) params[i] = (random.nextDouble() * 2.0 - 1.0) * denseBound;
        // The head starts near zero: the first epochs should predict "barely move", not jerk around.
        double headBound = 0.1 * Math.sqrt(6.0 / (dense + NeuroFeatures.OUTPUTS));
        for (int i = headWeight; i < headBias; i++) params[i] = (random.nextDouble() * 2.0 - 1.0) * headBound;
    }

    public int size() { return params.length; }

    /** True for the bias vectors, which are exempt from weight decay. */
    public boolean bias(int index) {
        return index >= gateBias && index < denseWeight
            || index >= denseBias && index < headWeight
            || index >= headBias && index < skipWeight;
    }

    private double gate(int row, double[] x, double[] state) {
        double sum = params[gateBias + row];
        int wx = gateInput + row * inputs;
        for (int i = 0; i < inputs; i++) sum += params[wx + i] * x[i];
        int wh = gateHidden + row * hidden;
        for (int i = 0; i < hidden; i++) sum += params[wh + i] * state[i];
        return sum;
    }

    /**
     * One tick. {@code state} is the incoming hidden state; {@code next} receives the outgoing one,
     * and the remaining arrays keep the activations the backward pass needs.
     */
    public void forward(double[] x, double[] state,
                        double[] update, double[] reset, double[] candidate,
                        double[] resetState, double[] next, double[] denseOut, double[] out) {
        for (int i = 0; i < hidden; i++) {
            update[i] = sigmoid(gate(i, x, state));
            reset[i] = sigmoid(gate(hidden + i, x, state));
        }
        for (int i = 0; i < hidden; i++) resetState[i] = reset[i] * state[i];
        for (int i = 0; i < hidden; i++) {
            candidate[i] = Math.tanh(gate(2 * hidden + i, x, resetState));
            next[i] = (1.0 - update[i]) * candidate[i] + update[i] * state[i];
        }
        for (int j = 0; j < dense; j++) {
            double sum = params[denseBias + j];
            int row = denseWeight + j * hidden;
            for (int i = 0; i < hidden; i++) sum += params[row + i] * next[i];
            denseOut[j] = Math.tanh(sum);
        }
        for (int k = 0; k < NeuroFeatures.OUTPUTS; k++) {
            double sum = params[headBias + k];
            int row = headWeight + k * dense;
            for (int j = 0; j < dense; j++) sum += params[row + j] * denseOut[j];
            int skip = skipWeight + k * inputs;
            for (int i = 0; i < inputs; i++) sum += params[skip + i] * x[i];
            out[k] = sum;
        }
    }

    /** Allocates the per-tick scratch a caller needs for {@link #forward}. */
    public double[][] scratch() {
        return new double[][]{new double[hidden], new double[hidden], new double[hidden],
            new double[hidden], new double[hidden], new double[dense], new double[NeuroFeatures.OUTPUTS]};
    }

    public static double clampLogSigma(double value) {
        return Math.max(LOG_SIGMA_MIN, Math.min(LOG_SIGMA_MAX, value));
    }

    /**
     * Runs one training window: warms the hidden state up on the ticks before it, then accumulates
     * the negative log-likelihood over the window itself and, when {@code backward} is set, its
     * gradient. {@code stats} collects {loss, ticks, absolute yaw error}.
     */
    public void run(NeuroDataset.Window window, boolean backward, double[] stats) {
        double[] state = new double[hidden];
        double[] update = new double[hidden], reset = new double[hidden], candidate = new double[hidden];
        double[] resetState = new double[hidden], next = new double[hidden];
        double[] denseOut = new double[dense], out = new double[NeuroFeatures.OUTPUTS];

        for (int t = Math.max(0, window.start() - NeuroDataset.WINDOW); t < window.start(); t++) {
            forward(window.inputs()[t], state, update, reset, candidate, resetState, next, denseOut, out);
            System.arraycopy(next, 0, state, 0, hidden);
        }

        int length = window.end() - window.start();
        double[] warm = state;
        double[][] updates = new double[length][hidden];
        double[][] resets = new double[length][hidden];
        double[][] candidates = new double[length][hidden];
        double[][] resetStates = new double[length][hidden];
        double[][] states = new double[length][hidden];
        double[][] denses = new double[length][dense];
        double[][] outs = new double[length][NeuroFeatures.OUTPUTS];
        double[][] dOut = backward ? new double[length][NeuroFeatures.OUTPUTS] : null;

        for (int t = 0; t < length; t++) {
            forward(window.inputs()[window.start() + t], t == 0 ? warm : states[t - 1],
                updates[t], resets[t], candidates[t], resetStates[t], states[t], denses[t], outs[t]);
            double[] target = window.targets()[window.start() + t];
            for (int axis = 0; axis < 2; axis++) {
                double mean = outs[t][axis];
                double raw = outs[t][2 + axis];
                double logSigma = clampLogSigma(raw);
                double inverse = Math.exp(-logSigma);
                double z = (target[axis] - mean) * inverse;
                stats[0] += 0.5 * z * z + logSigma;
                if (backward) {
                    dOut[t][axis] = -z * inverse;
                    dOut[t][2 + axis] = raw > LOG_SIGMA_MIN && raw < LOG_SIGMA_MAX ? 1.0 - z * z : 0.0;
                }
            }
            stats[2] += Math.abs(target[0] - outs[t][0]);
        }
        stats[1] += length;
        if (!backward) return;

        double[] carry = new double[hidden];
        double[] dState = new double[hidden];
        double[] dPrev = new double[hidden];
        double[] dDense = new double[dense];
        double[] dCandidate = new double[hidden];
        double[] dUpdate = new double[hidden];
        double[] dReset = new double[hidden];
        double[] dResetState = new double[hidden];

        for (int t = length - 1; t >= 0; t--) {
            double[] x = window.inputs()[window.start() + t];
            double[] prev = t == 0 ? warm : states[t - 1];
            Arrays.fill(dDense, 0.0);

            for (int k = 0; k < NeuroFeatures.OUTPUTS; k++) {
                double g = dOut[t][k];
                if (g == 0.0) continue;
                grad[headBias + k] += g;
                int skip = skipWeight + k * inputs;
                for (int i = 0; i < inputs; i++) grad[skip + i] += g * x[i];
                int row = headWeight + k * dense;
                for (int j = 0; j < dense; j++) {
                    grad[row + j] += g * denses[t][j];
                    dDense[j] += params[row + j] * g;
                }
            }

            System.arraycopy(carry, 0, dState, 0, hidden);
            for (int j = 0; j < dense; j++) {
                double g = dDense[j] * (1.0 - denses[t][j] * denses[t][j]);
                grad[denseBias + j] += g;
                int row = denseWeight + j * hidden;
                for (int i = 0; i < hidden; i++) {
                    grad[row + i] += g * states[t][i];
                    dState[i] += params[row + i] * g;
                }
            }

            for (int i = 0; i < hidden; i++) {
                double z = updates[t][i];
                double n = candidates[t][i];
                dCandidate[i] = dState[i] * (1.0 - z) * (1.0 - n * n);
                dUpdate[i] = dState[i] * (prev[i] - n) * z * (1.0 - z);
                dPrev[i] = dState[i] * z;
            }

            Arrays.fill(dResetState, 0.0);
            for (int i = 0; i < hidden; i++) {
                double g = dCandidate[i];
                int row = 2 * hidden + i;
                grad[gateBias + row] += g;
                int wx = gateInput + row * inputs;
                for (int k = 0; k < inputs; k++) grad[wx + k] += g * x[k];
                int wh = gateHidden + row * hidden;
                for (int k = 0; k < hidden; k++) {
                    grad[wh + k] += g * resetStates[t][k];
                    dResetState[k] += params[wh + k] * g;
                }
            }

            for (int i = 0; i < hidden; i++) {
                double r = resets[t][i];
                dReset[i] = dResetState[i] * prev[i] * r * (1.0 - r);
                dPrev[i] += dResetState[i] * r;
            }

            for (int gateIndex = 0; gateIndex < 2; gateIndex++) {
                double[] source = gateIndex == 0 ? dUpdate : dReset;
                for (int i = 0; i < hidden; i++) {
                    double g = source[i];
                    int row = gateIndex * hidden + i;
                    grad[gateBias + row] += g;
                    int wx = gateInput + row * inputs;
                    for (int k = 0; k < inputs; k++) grad[wx + k] += g * x[k];
                    int wh = gateHidden + row * hidden;
                    for (int k = 0; k < hidden; k++) {
                        grad[wh + k] += g * prev[k];
                        dPrev[k] += params[wh + k] * g;
                    }
                }
            }

            double[] swap = carry;
            carry = dPrev;
            dPrev = swap;
        }
    }

    private static double sigmoid(double value) {
        return 1.0 / (1.0 + Math.exp(-value));
    }
}
