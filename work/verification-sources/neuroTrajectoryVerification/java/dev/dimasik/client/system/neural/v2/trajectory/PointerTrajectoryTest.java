package dev.dimasik.client.system.neural.v2.trajectory;

import java.util.List;
import java.util.Random;

/** Deterministic numeric regressions; not server or human-equivalence certification. */
public final class PointerTrajectoryTest {
    private static int checks;
    public static void main(String[] args) {
        oscillator(); batching(); reaches(); bounds(); spectrum(); reportEdges(); poisson(); validation();
        System.out.println("PointerTrajectory: " + checks + " checks passed");
    }
    private static void oscillator() {
        double x = 0, v = 0, peak = 0, zeta = 0.72, omega = 10;
        for (int i = 0; i < 1200; i++) {
            double[] state = PointerTrajectory.spring(x, v, 1, omega, zeta, 1.0 / 120);
            x = state[0]; v = state[1]; peak = Math.max(peak, x);
        }
        double expected = Math.exp(-Math.PI * zeta / Math.sqrt(1 - zeta * zeta));
        near(peak - 1, expected, 0.0001, "natural oscillator overshoot");
        near(x, 1, 1e-10, "oscillator settles");
        double[] stiff = PointerTrajectory.spring(0, 0, 1, 70, 0.7, 0.05);
        check(Double.isFinite(stiff[0]) && Math.abs(stiff[0]) < 2, "short Fitts reach stays stable");
    }
    private static void batching() {
        var box = new PointerTrajectory.Hitbox(5, 10);
        var micro = new PointerTrajectory(0.15, new Random(55));
        var batch = new PointerTrajectory(0.15, new Random(55));
        double mx = 0, my = 0, bx = 0, by = 0;
        for (int tick = 0; tick < 300; tick++) {
            int qx = 0, qy = 0;
            for (int i = 0; i < 6; i++) {
                var step = micro.advance(mx, my, 45, 12, box, PointerTrajectory.DT);
                qx += step.dx(); qy += step.dy(); mx += step.dx() * 0.15; my += step.dy() * 0.15;
            }
            var step = batch.advance(bx, by, 45, 12, box, 0.05);
            check(qx == step.dx() && qy == step.dy(), "batch sums integer substeps without scaling");
            bx += step.dx() * 0.15; by += step.dy() * 0.15;
        }
        near(mx, bx, 1e-9, "batched yaw position"); near(my, by, 1e-9, "batched pitch position");
    }
    private static void reaches() {
        for (int seed = 0; seed < 30; seed++) {
            var trajectory = new PointerTrajectory(0.15, new Random(seed));
            double tx = seed % 2 == 0 ? 80 : -80, ty = seed % 3 == 0 ? 25 : -25;
            var steps = trajectory.reach(tx, ty, new PointerTrajectory.Hitbox(5, 10));
            double x = 0, y = 0;
            for (var step : steps) { x += step.dx() * 0.15; y += step.dy() * 0.15; }
            check(steps.length >= 120 && steps.length <= 1200, "bounded reach length");
            check(Math.hypot(tx - x, ty - y) < 2, "reach converges without final snap");
        }
        double[] overshoot = TrajectoryReport.overshootSuite(200, 9123);
        long good = java.util.Arrays.stream(overshoot).filter(v -> v >= 3 && v <= 10).count();
        check(good >= 180, "at least 90 percent of benchmark reaches overshoot by 3..10 percent: " + good);
        var trajectory = new PointerTrajectory(0.15, new Random(77));
        var box = new PointerTrajectory.Hitbox(5, 10);
        trajectory.advance(0, 0, 0, 0, box, 0.05);
        var result = trajectory.advance(160, 20, 160, 20, box, 0.05);
        check(Math.abs(result.dx()) < 10 && Math.abs(result.dy()) < 10, "external camera change is reanchored");
    }
    private static void spectrum() {
        var noise = new SpectralNoise(new Random(123), 1);
        double[] data = new double[28800];
        for (int i = 0; i < data.length; i++) data[i] = noise.next();
        var spectrum = TrajectoryReport.spectrum(data, 120);
        check(spectrum.slope() >= -1.2 && spectrum.slope() <= -0.8, "raw spectral noise slope: " + spectrum.slope());
        check(spectrum.peakDb() < 6, "no excessive raw noise peaks");
        double difference = 0;
        for (int i = 0; i < 4096; i++) difference += Math.abs(data[i] - data[i + 4096]);
        check(difference > 100, "noise blocks do not repeat");
        // A spectral check must reject a flat white sequence rather than rubber-stamp the generator.
        Random random = new Random(3);
        for (int i = 0; i < data.length; i++) data[i] = random.nextGaussian();
        check(Math.abs(TrajectoryReport.spectrum(data, 120).slope()) < 0.2, "white-spectrum diagnostic");
    }
    private static void bounds() {
        var trajectory = new PointerTrajectory(0.15, new Random(10));
        trajectory.setVerticalBounds(-90, 90);
        double x = 0, y = 89.97;
        for (int i = 0; i < 200; i++) {
            var step = trajectory.advance(x, y, 0, i < 100 ? 90 : -90, new PointerTrajectory.Hitbox(4, 8), 0.05);
            x += step.dx() * 0.15; y += step.dy() * 0.15;
            check(y >= -90 && y <= 90, "pitch limits preserve integer steps");
        }
        var snapshot = trajectory.snapshot();
        int internal = snapshot.internal().stream().mapToInt(PointerTrajectory.Frame::dy).sum();
        int game = snapshot.game().stream().mapToInt(PointerTrajectory.Frame::dy).sum();
        check(internal == game, "clipped-pitch trace reports the counts actually emitted");
        var fresh = new PointerTrajectory(0.15);
        fresh.setEntropyBand(0.8, 1.5);
        near(fresh.snapshot().entropyLow(), 0.8, 0, "entropy reference reaches report");
    }
    private static void reportEdges() {
        var empty = TrajectoryReport.axis(List.of(), 120, false);
        check(empty.gcd() == 0 && !Double.isFinite(empty.spectrum().slope()), "empty report is not a passing measurement");
        var constant = TrajectoryReport.axis(java.util.Collections.nCopies(3000, new PointerTrajectory.Frame(0, 2, 0, 0.15)), 120, false);
        check(constant.gcd() == 2 && !Double.isFinite(constant.acf()[0]), "gcd and constant ACF are measured honestly");
        check(!Double.isFinite(TrajectoryReport.intervals(List.of(1.0, 2.0)).p()), "insufficient events are not assessed");
    }
    private static void poisson() {
        Random random = new Random(71);
        var events = new java.util.ArrayList<Double>();
        double time = 0;
        for (int i = 0; i < 1000; i++) { time += -Math.log1p(-random.nextDouble()) / 0.3; events.add(time); }
        check(TrajectoryReport.intervals(events).p() > 0.05, "exponential KS reference");
        events.clear();
        for (int i = 0; i < 1000; i++) events.add(i / 0.3);
        check(TrajectoryReport.intervals(events).p() < 0.05, "KS rejects fixed intervals");
    }
    private static void validation() {
        expect(() -> new PointerTrajectory(0), "zero quantum");
        expect(() -> new PointerTrajectory.Hitbox(Double.NaN, 1), "invalid hitbox");
        expect(() -> new PointerTrajectory(0.15).reach(Double.NaN, 1, new PointerTrajectory.Hitbox(1, 1)), "invalid target");
        expect(() -> new PointerTrajectory(0.15).advance(0, 0, 1, 1, new PointerTrajectory.Hitbox(1, 1), 1), "gap requires reset");
        expect(() -> new PointerTrajectory(0.15).setEntropyBand(3, 2), "invalid entropy band");
    }
    private static void expect(Runnable code, String message) {
        try { code.run(); throw new AssertionError(message); } catch (IllegalArgumentException expected) { checks++; }
    }
    private static void near(double a, double b, double tolerance, String message) { check(Math.abs(a - b) <= tolerance, message + ": " + a + " vs " + b); }
    private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); checks++; }
}
