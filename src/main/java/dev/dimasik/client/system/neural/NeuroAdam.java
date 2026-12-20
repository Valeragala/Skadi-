package dev.dimasik.client.system.neural;

/** Adam with global gradient-norm clipping and weight decay on everything but the biases. */
public final class NeuroAdam {
    private static final double BETA1 = 0.9;
    private static final double BETA2 = 0.999;
    private static final double EPSILON = 1.0E-8;
    private static final double LEARNING_RATE = 0.002;
    private static final double WEIGHT_DECAY = 2.0E-6;
    private static final double MAX_NORM = 1.0;

    private final double[] moment1;
    private final double[] moment2;
    private int step;

    public NeuroAdam(int size) {
        moment1 = new double[size];
        moment2 = new double[size];
    }

    /** {@code scale} averages the accumulated gradient over the ticks in the mini-batch. */
    public void apply(NeuroGRU network, double scale) {
        double norm = 0.0;
        for (double g : network.grad) norm += g * g * scale * scale;
        norm = Math.sqrt(norm);
        double effective = scale * (norm > MAX_NORM ? MAX_NORM / norm : 1.0);
        step++;
        double correction1 = 1.0 - Math.pow(BETA1, step);
        double correction2 = 1.0 - Math.pow(BETA2, step);
        for (int i = 0; i < network.params.length; i++) {
            double g = network.grad[i] * effective;
            moment1[i] = BETA1 * moment1[i] + (1.0 - BETA1) * g;
            moment2[i] = BETA2 * moment2[i] + (1.0 - BETA2) * g * g;
            network.params[i] -= LEARNING_RATE * (moment1[i] / correction1)
                / (Math.sqrt(moment2[i] / correction2) + EPSILON);
            if (!network.bias(i)) network.params[i] -= WEIGHT_DECAY * network.params[i];
        }
    }
}
