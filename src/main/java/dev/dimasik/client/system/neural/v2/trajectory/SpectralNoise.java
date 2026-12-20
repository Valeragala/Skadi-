package dev.dimasik.client.system.neural.v2.trajectory;

import java.util.Random;

/** Fresh inverse-FFT blocks, equal-power overlap; no repeating noise table. */
final class SpectralNoise {
    private static final int SIZE = 4096, HOP = SIZE / 2;
    private final Random random;
    private final double beta;
    private double[] first, second;
    private int index;

    SpectralNoise(Random random, double beta) {
        this.random = random;
        this.beta = beta;
    }

    double next() {
        if (first == null) { first = block(); second = block(); }
        double phase = Math.PI * (index + 0.5) / (2 * HOP);
        double value = first[index + HOP] * Math.cos(phase) + second[index] * Math.sin(phase);
        if (++index == HOP) { index = 0; first = second; second = block(); }
        return value;
    }

    private double[] block() {
        double[] re = new double[SIZE], im = new double[SIZE];
        for (int k = 1; k < SIZE / 2; k++) {
            double amplitude = Math.pow(k, -beta / 2);
            double phase = random.nextDouble() * 2 * Math.PI;
            re[k] = re[SIZE - k] = amplitude * Math.cos(phase);
            im[k] = amplitude * Math.sin(phase);
            im[SIZE - k] = -im[k];
        }
        fft(re, im, true);
        double sum = 0;
        for (double v : re) sum += v * v;
        double scale = Math.sqrt(SIZE / sum);
        for (int i = 0; i < SIZE; i++) re[i] *= scale;
        return re;
    }

    static void fft(double[] re, double[] im, boolean inverse) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) j ^= bit;
            j ^= bit;
            if (i < j) {
                double t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int length = 2; length <= n; length <<= 1) {
            double angle = (inverse ? 2 : -2) * Math.PI / length;
            double wr = Math.cos(angle), wi = Math.sin(angle);
            for (int start = 0; start < n; start += length) {
                double ur = 1, ui = 0;
                for (int j = 0; j < length / 2; j++) {
                    int a = start + j, b = a + length / 2;
                    double vr = re[b] * ur - im[b] * ui, vi = re[b] * ui + im[b] * ur;
                    re[b] = re[a] - vr; im[b] = im[a] - vi;
                    re[a] += vr; im[a] += vi;
                    double next = ur * wr - ui * wi;
                    ui = ur * wi + ui * wr; ur = next;
                }
            }
        }
        if (inverse) for (int i = 0; i < n; i++) { re[i] /= n; im[i] /= n; }
    }
}
