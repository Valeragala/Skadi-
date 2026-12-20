package dev.dimasik.client.system.neural.v2.trajectory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Measurements of actual emitted counts. Failed criteria remain failures in the report. */
public final class TrajectoryReport {
    private TrajectoryReport() { }
    public record Spectrum(double slope, double peakDb, int windows, double upperHz) { }
    public record Axis(Spectrum spectrum, double[] acf, boolean decaysWithoutOscillation, double entropy, long gcd) { }
    public record Ks(int intervals, double statistic, double p) { }

    public static Axis axis(List<PointerTrajectory.Frame> frames, double hz, boolean vertical) {
        double[] values = new double[frames.size()];
        long gcd = 0;
        int[] histogram = new int[33];
        for (int i = 0; i < values.length; i++) {
            var frame = frames.get(i);
            int count = vertical ? frame.dy() : frame.dx();
            gcd = gcd(gcd, Math.abs((long)count));
            values[i] = count * frame.quantum();
            histogram[(int)Math.clamp(Math.floor(values[i] / 0.1) + 16, 0, 32)]++;
        }
        double entropy = 0;
        for (int count : histogram) if (count > 0) {
            double p = count / (double)values.length; entropy -= p * Math.log(p) / Math.log(2);
        }
        double[] acf = acf(values, Math.min((int)(hz * 2), values.length / 4));
        boolean decay = acf.length > 2 && Double.isFinite(acf[0]);
        double tolerance = Math.max(0.05, 1.96 / Math.sqrt(Math.max(1, values.length)));
        double previous = 1;
        for (int lag = 1; lag < acf.length; lag++) {
            if (acf[lag] < -tolerance || acf[lag] > previous + tolerance) decay = false;
            previous = Math.min(previous, Math.max(0, acf[lag]));
        }
        return new Axis(spectrum(values, hz), acf, decay, entropy, gcd);
    }

    public static Spectrum spectrum(double[] values, double hz) {
        int size = hz >= 60 ? 2048 : 512;
        if (values.length < size) return new Spectrum(Double.NaN, Double.NaN, 0, hz / 2);
        double[] power = new double[size / 2 + 1];
        int windows = 0;
        for (int start = 0; start + size <= values.length; start += size / 2) {
            double mean = 0;
            for (int i = 0; i < size; i++) mean += values[start + i] / size;
            double[] re = new double[size], im = new double[size];
            for (int i = 0; i < size; i++) re[i] = (values[start + i] - mean) * (0.5 - 0.5 * Math.cos(2 * Math.PI * i / (size - 1)));
            SpectralNoise.fft(re, im, false);
            for (int k = 1; k < power.length; k++) power[k] += re[k] * re[k] + im[k] * im[k];
            windows++;
        }
        // Equal weighting of logarithmic frequency bins prevents high frequencies dominating.
        double sx = 0, sy = 0, sxx = 0, sxy = 0;
        int bins = 0;
        double upper = Math.min(30, hz / 2 * 0.95);
        for (int bin = 0; bin < 24; bin++) {
            double low = 0.5 * Math.pow(upper / 0.5, bin / 24.0);
            double high = 0.5 * Math.pow(upper / 0.5, (bin + 1) / 24.0);
            double p = 0, f = 0; int count = 0;
            for (int k = 1; k < power.length; k++) {
                double frequency = k * hz / size;
                if (frequency >= low && frequency < high) { p += power[k]; f += frequency; count++; }
            }
            if (count == 0 || p <= 0) continue;
            double x = Math.log(f / count), y = Math.log(p / count / windows);
            sx += x; sy += y; sxx += x * x; sxy += x * y; bins++;
        }
        double denominator = bins * sxx - sx * sx;
        double slope = bins < 3 || denominator == 0 ? Double.NaN : (bins * sxy - sx * sy) / denominator;
        double peak = Double.NEGATIVE_INFINITY;
        for (int k = 3; k < power.length - 2; k++) {
            double frequency = k * hz / size;
            if (frequency < 0.5 || frequency > upper || power[k] <= 0) continue;
            double[] neighbours = new double[16]; int count = 0;
            for (int j = Math.max(1, k - 10); j <= Math.min(power.length - 1, k + 10); j++) {
                if (Math.abs(j - k) <= 2) continue;
                neighbours[count++] = power[j];
            }
            Arrays.sort(neighbours, 0, count);
            double floor = neighbours[count / 2];
            if (floor > 0) peak = Math.max(peak, 10 * Math.log10(power[k] / floor));
        }
        return new Spectrum(slope, Double.isFinite(peak) ? peak : Double.NaN, windows, upper);
    }

    public static double[] acf(double[] values, int lags) {
        double mean = Arrays.stream(values).average().orElse(0), variance = 0;
        for (double v : values) variance += (v - mean) * (v - mean);
        double[] result = new double[lags + 1];
        if (variance == 0) { Arrays.fill(result, Double.NaN); return result; }
        for (int lag = 0; lag <= lags; lag++) {
            double sum = 0;
            for (int i = lag; i < values.length; i++) sum += (values[i] - mean) * (values[i - lag] - mean);
            result[lag] = sum / variance;
        }
        return result;
    }

    /** One-sample KS against the specified rate, not a rate fitted to these samples. */
    public static Ks intervals(List<Double> events) {
        double[] intervals = new double[Math.max(0, events.size() - 1)];
        for (int i = 0; i < intervals.length; i++) intervals[i] = events.get(i + 1) - events.get(i);
        if (intervals.length < 8) return new Ks(intervals.length, Double.NaN, Double.NaN);
        Arrays.sort(intervals);
        double d = 0;
        for (int i = 0; i < intervals.length; i++) {
            double cdf = -Math.expm1(-PointerTrajectory.EVENT_RATE * intervals[i]);
            d = Math.max(d, Math.max((i + 1.0) / intervals.length - cdf, cdf - i / (double)intervals.length));
        }
        double root = Math.sqrt(intervals.length), z = (root + 0.12 + 0.11 / root) * d;
        double p = 0;
        for (int k = 1; k < 200; k++) p += (k % 2 == 1 ? 2 : -2) * Math.exp(-2 * k * k * z * z);
        return new Ks(intervals.length, d, Math.clamp(p, 0, 1));
    }

    public static Path write(Path directory, PointerTrajectory.Snapshot snapshot, String source, double[] overshoots) throws IOException {
        Files.createDirectories(directory);
        StringBuilder report = new StringBuilder(snapshot.internal().isEmpty() ? "# NeuroV2 learned New live report\n\nSource: " : "# Procedural reference trajectory report\n\nSource: ").append(source).append("\n\n");
        report.append("Measurements describe emitted integer counts, not a human-equivalence or server acceptance guarantee.\n")
            .append("PSD: Welch/Hann, 50% overlap, log-binned fit; peaks: maximum above local median floor.\n")
            .append("ACF: two seconds, monotone decay within max(0.05, 1.96/sqrt(N)); significant negative lobes fail.\n")
            .append("Entropy: fixed 0.1 degree histogram, 33 bins with overflow tails.\n");
        if (Double.isFinite(snapshot.entropyLow())) {
            int[] bins = new int[33];
            for (var f : snapshot.game()) for (int count : new int[] {f.dx(), f.dy()})
                bins[(int)Math.clamp(Math.floor(count * f.quantum() / 0.1) + 16, 0, 32)]++;
            double entropy = 0;
            for (int count : bins) if (count > 0) { double p = count / (2.0 * snapshot.game().size()); entropy -= p * Math.log(p) / Math.log(2); }
            report.append(String.format(Locale.ROOT, "Configured pooled game-tick entropy band: %.4f..%.4f, observed=%.4f [%s]. Reference provenance is caller supplied.\n\n",
                snapshot.entropyLow(), snapshot.entropyHigh(), entropy,
                snapshot.game().isEmpty() ? "NOT ASSESSED" : entropy >= snapshot.entropyLow() && entropy <= snapshot.entropyHigh() ? "PASS" : "FAIL"));
        } else report.append("Human entropy reference: NOT PROVIDED; entropy acceptance NOT ASSESSED.\n\n");
        boolean learned = snapshot.internal().isEmpty();
        if (!learned) appendStream(report, "Internal synthesis", snapshot.internal(), 120);
        appendStream(report, "Game tick output", snapshot.game(), 20);
        Ks ks = intervals(snapshot.events());
        report.append(String.format(Locale.ROOT, learned
            ? "\nActual direction reversals: N=%d, KS D=%.5f, approximate p=%.5f, %s.\n"
            : "\nPoisson gaze-offset events (not every emitted step or sign change): N=%d, KS D=%.5f, approximate p=%.5f, %s.\n",
            ks.intervals, ks.statistic, ks.p, verdict(ks.p, ks.p > 0.05)));
        report.append(learned ? "KS uses actual nonzero count sign reversals and rate 0.3/s. 20 Hz times are discrete, so continuous-exponential p is approximate; fewer than 8 intervals are not assessed.\n"
            : "KS uses continuous scheduled timestamps and the configured rate 0.3/s; fewer than 8 intervals are not assessed.\n");
        if (overshoots == null || overshoots.length == 0) {
            report.append("\nOvershoot: NOT ASSESSED for a moving live target; run the standalone fixed-target suite.\n");
        } else {
            long good = Arrays.stream(overshoots).filter(v -> v >= 3 && v <= 10).count();
            report.append(String.format(Locale.ROOT, "\nFixed-target emitted-trajectory overshoot: %d/%d in 3..10%% (%.1f%%), %s; min=%.3f%% max=%.3f%%.\n",
                good, overshoots.length, 100.0 * good / overshoots.length, good >= 0.9 * overshoots.length ? "PASS" : "FAIL",
                Arrays.stream(overshoots).min().orElse(0), Arrays.stream(overshoots).max().orElse(0)));
        }
        report.append("\nA 20 Hz game stream has Nyquist frequency 10 Hz: the 0.5..30 Hz criterion is NOT ASSESSABLE on that stream. Internal samples do not change network tick rate.\n")
            .append("Underdamped correction and Laplace uncertainty can change the total spectrum/ACF. Quantisation does not mathematically guarantee gcd=1 for every finite sequence.\n");
        Files.writeString(directory.resolve("report.md"), report, StandardCharsets.UTF_8);
        writeFrames(directory.resolve("internal.csv"), snapshot.internal());
        writeFrames(directory.resolve("game.csv"), snapshot.game());
        StringBuilder events = new StringBuilder("time_seconds\n");
        for (double event : snapshot.events()) events.append(event).append('\n');
        Files.writeString(directory.resolve("events.csv"), events, StandardCharsets.UTF_8);
        if (overshoots != null) {
            StringBuilder csv = new StringBuilder("trial,overshoot_percent\n");
            for (int i = 0; i < overshoots.length; i++) csv.append(i).append(',').append(overshoots[i]).append('\n');
            Files.writeString(directory.resolve("overshoot.csv"), csv, StandardCharsets.UTF_8);
        }
        return directory.resolve("report.md");
    }

    private static void appendStream(StringBuilder report, String name, List<PointerTrajectory.Frame> frames, double hz) {
        report.append("## ").append(name).append("\n\nN=").append(frames.size()).append("; sample rate=").append(hz).append(" Hz.\n\n");
        for (boolean vertical : new boolean[] {false, true}) {
            Axis axis = axis(frames, hz, vertical);
            Spectrum s = axis.spectrum;
            report.append(String.format(Locale.ROOT, "- %s: slope=%.4f [%s], peak=%.3f dB [%s], Welch windows=%d, fitted band=0.5..%.2f Hz; ACF=%s; gcd=%d [%s]; entropy=%.4f bits.\n",
                vertical ? "Pitch" : "Yaw", s.slope, verdict(s.slope, s.slope >= -1.2 && s.slope <= -0.8),
                s.peakDb, verdict(s.peakDb, s.peakDb <= 6), s.windows, s.upperHz,
                frames.size() < hz * 4 || !Double.isFinite(axis.acf[0]) ? "NOT ASSESSED" : axis.decaysWithoutOscillation ? "PASS" : "FAIL",
                axis.gcd, frames.isEmpty() ? "NOT ASSESSED" : axis.gcd == 1 ? "PASS" : "FAIL", axis.entropy));
            report.append("  ACF lags (seconds:value): ");
            for (double seconds : new double[] {0.05, 0.1, 0.25, 0.5, 1, 2}) {
                int lag = (int)Math.round(seconds * hz);
                if (lag < axis.acf.length) report.append(String.format(Locale.ROOT, "%.2f:%.4f ", seconds, axis.acf[lag]));
            }
            report.append('\n');
        }
    }

    private static String verdict(double value, boolean pass) { return !Double.isFinite(value) ? "NOT ASSESSED" : pass ? "PASS" : "FAIL"; }
    private static void writeFrames(Path path, List<PointerTrajectory.Frame> frames) throws IOException {
        StringBuilder csv = new StringBuilder("time_seconds,dx_counts,dy_counts,degrees_per_count\n");
        for (var f : frames) csv.append(f.time()).append(',').append(f.dx()).append(',').append(f.dy()).append(',').append(f.quantum()).append('\n');
        Files.writeString(path, csv, StandardCharsets.UTF_8);
    }
    private static long gcd(long a, long b) { while (b != 0) { long t = a % b; a = b; b = t; } return a; }

    public static double[] overshootSuite(int trials, long seed) {
        Random random = new Random(seed);
        double[] result = new double[trials];
        for (int i = 0; i < trials; i++) {
            double distance = 20 + random.nextDouble() * 100, angle = random.nextDouble() * 2 * Math.PI;
            double tx = Math.cos(angle) * distance, ty = Math.sin(angle) * distance;
            PointerTrajectory trajectory = new PointerTrajectory(0.15, new Random(random.nextLong()));
            var steps = trajectory.reach(tx, ty, new PointerTrajectory.Hitbox(2 + random.nextDouble() * 6, 3 + random.nextDouble() * 8));
            double x = 0, y = 0, peak = distance;
            for (var step : steps) {
                x += step.dx() * trajectory.quantum(); y += step.dy() * trajectory.quantum();
                peak = Math.max(peak, (x * tx + y * ty) / distance);
            }
            result[i] = (peak / distance - 1) * 100;
        }
        return result;
    }

    /** Reproducible offline report, distinct from live game/server verification. */
    public static void main(String[] args) throws IOException {
        Path directory = Path.of(args.length == 0 ? "work/neurov2-procedural-reference-report" : args[0]);
        PointerTrajectory trajectory = new PointerTrajectory(0.15, new Random(20261216));
        double x = 0, y = 0;
        for (int i = 0; i < 20 * 240; i++) {
            var step = trajectory.advance(x, y, 70, 15, new PointerTrajectory.Hitbox(6, 10), 0.05);
            x += step.dx() * trajectory.quantum(); y += step.dy() * trajectory.quantum();
        }
        System.out.println(write(directory, trajectory.snapshot(), "synthetic 240s fixed target, seed 20261216; separate 200-target overshoot suite", overshootSuite(200, 9123)).toAbsolutePath());
    }
}
