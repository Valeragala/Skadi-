package dev.dimasik.client.system.neural.v2.trajectory;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Standalone, degree-based pointer synthesis. Output is integer mouse counts, never degrees.
 * The caller converts counts with its real sensitivity. No trained GRU is required.
 */
public final class PointerTrajectory {
    public static final double SAMPLE_HZ = 120, DT = 1 / SAMPLE_HZ, EVENT_RATE = 0.3;
    public record Hitbox(double width, double height) {
        public Hitbox {
            if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0 || height <= 0)
                throw new IllegalArgumentException("Hitbox dimensions must be finite and positive");
        }
    }
    public record Step(int dx, int dy) { }
    public record Frame(double time, int dx, int dy, double quantum) { }
    public record Snapshot(List<Frame> internal, List<Frame> game, List<Double> events, double entropyLow, double entropyHigh) { }
    private final Random random;
    private final SpectralNoise noiseX, noiseY;
    private final double quantum;
    private final double[] phase = new double[3], frequency = new double[3];
    private final List<Frame> internal = new ArrayList<>(), game = new ArrayList<>();
    private final List<Double> events = new ArrayList<>();
    private double x, y, vx, vy, rx, ry, emittedX, emittedY, time, budget;
    private double omega, zeta, aimX, aimY, gazeX, gazeY, jitter, nextEvent, nextJitter;
    private double previousTargetX, previousTargetY;
    private double minY = Double.NEGATIVE_INFINITY, maxY = Double.POSITIVE_INFINITY;
    private boolean started;
    // A calibrated band uses Shannon entropy of a fixed 0.1 degree increment histogram.
    // Missing human reference means calibration is disabled, rather than inventing a human band.
    private double entropyLow = Double.NaN, entropyHigh = Double.NaN, noiseGain = 1;
    private final double[] entropyBins = new double[33];
    private double entropyCount;

    public PointerTrajectory(double quantum) { this(quantum, new Random()); }
    public PointerTrajectory(double quantum, Random random) {
        if (!Double.isFinite(quantum) || quantum <= 0) throw new IllegalArgumentException("Invalid quantum");
        this.quantum = quantum;
        this.random = java.util.Objects.requireNonNull(random);
        noiseX = new SpectralNoise(random, 0.8 + random.nextDouble() * 0.4);
        noiseY = new SpectralNoise(random, 0.8 + random.nextDouble() * 0.4);
        for (int i = 0; i < 3; i++) {
            phase[i] = random.nextDouble() * 2 * Math.PI;
            frequency[i] = 8 + random.nextDouble() * 4;
        }
        nextEvent = exponential(EVENT_RATE);
        nextJitter = exponential(12);
        String low = System.getProperty("skadi.neurov2.entropyMin"), high = System.getProperty("skadi.neurov2.entropyMax");
        if (low != null && high != null) {
            try { setEntropyBand(Double.parseDouble(low), Double.parseDouble(high)); }
            catch (IllegalArgumentException exception) { System.err.println("[NeuroV2 New] Invalid entropy reference: " + exception.getMessage()); }
        }
    }

    public double quantum() { return quantum; }
    public double time() { return time; }

    /** Physical bounds only; they never generate variation or attract the aim. */
    public void setVerticalBounds(double low, double high) {
        if (!Double.isFinite(low) || !Double.isFinite(high) || low >= high)
            throw new IllegalArgumentException("Invalid vertical bounds");
        minY = low; maxY = high;
    }

    public void setEntropyBand(double low, double high) {
        if (!Double.isFinite(low) || !Double.isFinite(high) || low < 0 || high <= low || high > Math.log(33) / Math.log(2))
            throw new IllegalArgumentException("Invalid reference entropy band");
        entropyLow = low; entropyHigh = high;
    }

    /** dx/dy and hitbox are angular degrees. Starts an independent, bounded-duration reach. */
    public Step[] reach(double dx, double dy, Hitbox hitbox) {
        finite(dx, dy);
        if (started) throw new IllegalStateException("Use a fresh generator for an independent reach");
        List<Step> result = new ArrayList<>();
        double duration = fitts(Math.hypot(dx, dy), Math.min(hitbox.width, hitbox.height));
        int limit = Math.min(1200, Math.max(120, (int)Math.ceil(duration * 5 * SAMPLE_HZ)));
        for (int i = 0; i < limit; i++) {
            result.add(advance(emittedX, emittedY, dx, dy, hitbox, DT));
            if (time > duration * 2 && Math.hypot(dx - emittedX, dy - emittedY) <= Math.max(quantum, Math.min(hitbox.width, hitbox.height) * 0.05)
                    && Math.hypot(vx, vy) < Math.max(quantum, 0.2)) break;
        }
        return result.toArray(Step[]::new);
    }

    /** Stateful tracking. elapsed is simulation time; frames are accumulated, never amplified. */
    public Step advance(double currentX, double currentY, double targetX, double targetY, Hitbox hitbox, double elapsed) {
        finite(currentX, currentY); finite(targetX, targetY);
        java.util.Objects.requireNonNull(hitbox);
        if (!Double.isFinite(elapsed) || elapsed <= 0 || elapsed > 0.25)
            throw new IllegalArgumentException("Invalid elapsed time; reset after a gap");
        if (!started) {
            x = emittedX = currentX; y = emittedY = currentY;
            previousTargetX = targetX; previousTargetY = targetY;
            begin(Math.hypot(targetX - x, targetY - y), hitbox);
            started = true;
        } else {
            // Preserve fractional state, but honour real camera changes and pitch bounds.
            x += currentX - emittedX; y += currentY - emittedY;
            emittedX = currentX; emittedY = currentY;
            if (Math.hypot(targetX - previousTargetX, targetY - previousTargetY) > Math.max(hitbox.width, hitbox.height))
                begin(Math.hypot(targetX - x, targetY - y), hitbox);
            previousTargetX = targetX; previousTargetY = targetY;
        }
        budget += elapsed;
        int qx = 0, qy = 0;
        while (budget + 1e-10 >= DT) {
            budget -= DT;
            Step step = tick(targetX, targetY, hitbox);
            qx += step.dx; qy += step.dy;
        }
        if (game.size() < 12000) game.add(new Frame(time, qx, qy, quantum));
        // Calibration and reference recordings use the emitted game tick stream.
        if (Math.abs(elapsed - 0.05) < 1e-9) { regulateEntropy(qx * quantum); regulateEntropy(qy * quantum); }
        return new Step(qx, qy);
    }

    private void begin(double distance, Hitbox box) {
        double duration = fitts(distance, Math.min(box.width, box.height)) * (0.90 + random.nextDouble() * 0.25);
        omega = 2 * Math.PI / duration;
        // Subset of the specified range: the noiseless response overshoots 3.4..6.8 percent.
        zeta = 0.65 + random.nextDouble() * 0.08;
    }

    public static double fitts(double distance, double width) {
        if (!Double.isFinite(distance) || !Double.isFinite(width) || distance < 0 || width <= 0)
            throw new IllegalArgumentException("Invalid Fitts geometry");
        return 0.09 + 0.14 * Math.max(0, Math.log(Math.max(1, 2 * distance / width)) / Math.log(2));
    }

    private Step tick(double targetX, double targetY, Hitbox box) {
        time += DT;
        double width = Math.min(box.width, box.height);
        double relax = Math.exp(-DT / 0.08);
        aimX = aimX * relax + random.nextGaussian() * 0.04 * box.width * Math.sqrt(1 - relax * relax);
        aimY = aimY * relax + random.nextGaussian() * 0.04 * box.height * Math.sqrt(1 - relax * relax);
        while (time >= nextEvent) {
            if (internal.size() < 72000 && events.size() < 4096) events.add(nextEvent);
            gazeX = truncatedGaussian(Math.min(0.4, box.width * 0.08));
            gazeY = truncatedGaussian(Math.min(0.3, box.height * 0.08));
            nextEvent += exponential(EVENT_RATE);
        }
        gazeX *= Math.exp(-DT / 0.18); gazeY *= Math.exp(-DT / 0.18);
        while (time >= nextJitter) {
            double scale = 0.35 * (0.5 + Math.min(Math.abs(targetY - y), 1));
            double u = random.nextDouble() - 0.5;
            double laplace = -scale * Math.signum(u) * Math.log(Math.max(1e-15, 1 - 2 * Math.abs(u)));
            jitter = Math.clamp(laplace, -3 * scale, 3 * scale);
            nextJitter += exponential(12);
        }
        double beforeX = x, beforeY = y;
        // Exact discretisation of the requested second-order equation avoids Euler instability
        // and preserves its natural overshoot even for very narrow/nearby hitboxes.
        double[] sx = spring(x, vx, targetX + aimX + gazeX, omega, zeta, DT);
        double[] sy = spring(y, vy, targetY + aimY + gazeY + jitter, omega, zeta, DT);
        vx = sx[1]; vy = sy[1];
        double tremor = 0;
        for (int i = 0; i < 3; i++) {
            frequency[i] = Math.clamp(frequency[i] + random.nextGaussian() * 0.015 * Math.sqrt(DT), 8, 12);
            phase[i] = (phase[i] + 2 * Math.PI * frequency[i] * DT + random.nextGaussian() * 0.03 * Math.sqrt(DT)) % (2 * Math.PI);
            tremor += Math.sin(phase[i]) / Math.sqrt(3);
        }
        double amplitude = Math.min(0.18, width * 0.025) * noiseGain;
        x = sx[0] + (noiseX.next() + 0.10 * tremor) * amplitude * DT;
        y = sy[0] + (noiseY.next() + 0.10 * tremor) * amplitude * DT;
        double ax = (x - beforeX) / quantum + rx, ay = (y - beforeY) / quantum + ry;
        if (Math.abs(ax) > Integer.MAX_VALUE || Math.abs(ay) > Integer.MAX_VALUE)
            throw new IllegalArgumentException("Mouse count overflow");
        int qx = (int)Math.round(ax), qy = (int)Math.round(ay);
        rx = ax - qx; ry = ay - qy;
        int boundedY = (int)Math.clamp((double)qy, Math.ceil((minY - emittedY) / quantum - 1e-9), Math.floor((maxY - emittedY) / quantum + 1e-9));
        if (boundedY != qy || y < minY || y > maxY) {
            qy = boundedY;
            y = emittedY + qy * quantum;
            vy = 0; ry = 0;
        }
        emittedX += qx * quantum; emittedY += qy * quantum;
        if (internal.size() < 72000) internal.add(new Frame(time, qx, qy, quantum));
        return new Step(qx, qy);
    }

    private void regulateEntropy(double delta) {
        if (!Double.isFinite(entropyLow)) return;
        double decay = Math.exp(-1.0 / 512);
        for (int i = 0; i < entropyBins.length; i++) entropyBins[i] *= decay;
        entropyCount = entropyCount * decay + 1;
        entropyBins[(int)Math.clamp(Math.floor(delta / 0.1) + 16, 0, 32)]++;
        if (entropyCount > 64) {
            double entropy = 0;
            for (double count : entropyBins) if (count > 0) {
                double p = count / entropyCount; entropy -= p * Math.log(p) / Math.log(2);
            }
            // Only a small additive noise component changes; the movement is never scaled.
            if (entropy < entropyLow) noiseGain = Math.min(2, noiseGain + 0.001 * (entropyLow - entropy));
            if (entropy > entropyHigh) noiseGain = Math.max(0.25, noiseGain - 0.001 * (entropy - entropyHigh));
        }
    }

    static double[] spring(double position, double velocity, double goal, double omega, double zeta, double dt) {
        double d = position - goal, a = zeta * omega, b = omega * Math.sqrt(1 - zeta * zeta);
        double decay = Math.exp(-a * dt), c = Math.cos(b * dt), s = Math.sin(b * dt);
        double next = decay * (d * c + (velocity + a * d) / b * s);
        double speed = decay * (velocity * c - (a * velocity + omega * omega * d) / b * s);
        return new double[] {goal + next, speed};
    }

    public Snapshot snapshot() { return new Snapshot(List.copyOf(internal), List.copyOf(game), List.copyOf(events), entropyLow, entropyHigh); }
    private double exponential(double rate) { return -Math.log1p(-random.nextDouble()) / rate; }
    private double truncatedGaussian(double sigma) {
        double v;
        do { v = random.nextGaussian(); } while (Math.abs(v) > 3);
        return v * sigma;
    }
    private static void finite(double a, double b) {
        if (!Double.isFinite(a) || !Double.isFinite(b) || Math.abs(a) > 1e7 || Math.abs(b) > 1e7)
            throw new IllegalArgumentException("Invalid coordinate");
    }
}
