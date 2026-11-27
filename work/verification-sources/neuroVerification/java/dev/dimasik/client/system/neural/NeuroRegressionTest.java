package dev.dimasik.client.system.neural;

import java.io.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;

/** Standalone checks run by the existing verifyNeuro Gradle task. */
public final class NeuroRegressionTest {
    public static void main(String[] args) throws Exception {
        captureTiming();
        splitAndQuality();
        gradientsAndCheckpoint();
        sampling();
        persistence();
        sourceMapping();
        legacyPersistence();
        training();
        uninformativeTraining();
        System.out.println("Neuro regressions passed: capture, split, quality, gradients, sampling, persistence, best epoch.");
    }

    private static void sourceMapping() throws Exception {
        Path dir = Files.createTempDirectory("neuro-source-test-");
        try {
            Files.writeString(dir.resolve("model.samples"), "unrelated");
            check(NeuroSources.read(dir, "model") == null, "Never guess a source from a matching filename");
            NeuroSources.write(dir, "model", "capture_123");
            check("capture_123".equals(NeuroSources.read(dir, "model")), "Saved model points to its recorded samples");
            Files.writeString(dir.resolve("model.source"), "../outside");
            try { NeuroSources.read(dir, "model"); throw new AssertionError("Invalid source accepted"); }
            catch (IOException expected) { }
        } finally {
            try (var paths = Files.walk(dir)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void near(double actual, double expected, double tolerance, String message) {
        check(Double.isFinite(actual) && Math.abs(actual - expected) <= tolerance,
            message + ": " + actual + " != " + expected);
    }

    private static NeuroData.Sample sample(int index, boolean start) {
        float[] input = new float[NeuroData.INPUTS];
        input[0] = (float)Math.sin(index * 0.13) * 0.6f;
        input[1] = (float)Math.cos(index * 0.17) * 0.4f;
        input[6] = 0.4f;
        return new NeuroData.Sample(input, input[0] * 20, input[1] * 12, start);
    }

    private static void captureTiming() {
        NeuroCaptureSequence capture = new NeuroCaptureSequence();
        Object world = new Object(), target = new Object();
        NeuroCaptureSequence.FeatureBuilder builder = (yaw, pitch) -> {
            float[] x = new float[NeuroData.INPUTS]; x[2] = yaw; x[3] = pitch; return x;
        };
        check(capture.observe(world, target, 1, 50_000_000, 179, 0, builder) == null, "First tick has no label");
        var first = capture.observe(world, target, 2, 100_000_000, -179, 1, builder);
        near(first.yaw(), 2, 1e-6, "Wrapped manual label");
        check(first.sequenceStart(), "First pair starts a sequence");
        near(first.input()[2], 0, 0, "Input cannot contain its future label");
        check(capture.observe(world, target, 2, 110_000_000, -177, 2, builder) == null, "Duplicate tick ignored");
        var second = capture.observe(world, target, 3, 150_000_000, -176, 2, builder);
        near(second.input()[2], 2, 1e-6, "Previous movement feature");
        near(second.yaw(), 3, 1e-6, "Duplicate did not overwrite pending view");
        check(!second.sequenceStart(), "Continuous pair");
        check(capture.observe(world, target, 5, 250_000_000, -175, 2, builder) == null, "Tick gap breaks pairing");
        check(capture.observe(world, target, 6, 300_000_000, -174, 2, builder).sequenceStart(), "Gap resets sequence");
        check(capture.observe(world, new Object(), 7, 350_000_000, -173, 2, builder) == null, "Target switch breaks pairing");
        capture.reset();
        capture.observe(world, target, 1, 50_000_000, 0, 0, builder);
        check(capture.observe(world, target, 2, 300_000_000, 1, 0, builder) == null, "250ms stall breaks pairing");
        check(capture.observe(world, target, 3, 350_000_000, 2, 0, builder).sequenceStart(), "Stall resets sequence");
    }

    private static void splitAndQuality() throws Exception {
        List<NeuroData.Sample> data = new ArrayList<>();
        for (int i = 0; i < 1100; i++) data.add(sample(i, i == 0));
        for (int i = 0; i < 160; i++) data.add(sample(i + 1100, i % 16 == 0));
        var split = NeuroData.split(data);
        int trainingCount = split.training().stream().mapToInt(List::size).sum();
        int validationCount = split.validation().stream().mapToInt(List::size).sum();
        check(trainingCount == 1008 && validationCount == 252, "Split is by samples, not sequence count");
        Set<NeuroData.Sample> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        split.training().forEach(seen::addAll);
        for (var sequence : split.validation()) for (var sample : sequence)
            check(!seen.contains(sample), "No validation leakage");
        check(split.training().getFirst().getFirst() == data.getFirst(), "Chronological training");
        check(split.validation().getLast().getLast() == data.getLast(), "Chronological holdout");

        List<NeuroData.Sample> fragments = new ArrayList<>();
        for (int i = 0; i < 1200; i++) fragments.add(sample(i, true));
        var stats = NeuroData.statistics(fragments);
        check(stats.usable() == 0 && stats.discarded() == 1200, "Fragments do not inflate useful data");
        try { NeuroData.train(fragments); throw new AssertionError("Fragmented data accepted"); }
        catch (IOException expected) { check(expected.getMessage().contains("пригодно 0"), "Quality failure explained"); }
    }

    private static double[][] arrays(NeuroGRU network, String name) throws Exception {
        Field field = NeuroGRU.class.getDeclaredField(name);
        field.setAccessible(true);
        return (double[][])field.get(network);
    }

    private static void gradientsAndCheckpoint() throws Exception {
        NeuroGRU network = new NeuroGRU(NeuroData.INPUTS, 4, new Random(19));
        float[][] x = new float[4][NeuroData.INPUTS];
        Random random = new Random(8);
        for (float[] tick : x) for (int i = 0; i < tick.length; i++) tick[i] = (random.nextFloat() - .5f) * .3f;
        float[] yaw = {.1f, -.2f, .05f, .15f}, pitch = {-.1f, .1f, -.05f, .07f};
        network.accumulate(x, yaw, pitch, 1);
        double[][] values = arrays(network, "value"), gradients = arrays(network, "grad");
        double epsilon = 1e-5;
        for (int p = 0; p < values.length; p++) for (int i = 0; i < values[p].length; i++) {
            double original = values[p][i];
            values[p][i] = original + epsilon;
            double plus = network.validationError(x, yaw, pitch);
            values[p][i] = original - epsilon;
            double minus = network.validationError(x, yaw, pitch);
            values[p][i] = original;
            near(gradients[p][i], (plus - minus) / (2 * epsilon), 2e-6, "BPTT gradient " + p + "/" + i);
        }
        NeuroGRU best = network.copyForInference();
        double before = best.validationError(x, yaw, pitch);
        network.applyGradients(.01);
        near(best.validationError(x, yaw, pitch), before, 0, "Checkpoint weights remain independent");
        check(network.validationError(x, yaw, pitch) < before, "Gradient update reduces loss");
    }

    private static void sampling() {
        Random zeroNoise = new Random(0) { @Override public double nextGaussian() { return 0; } };
        float[] step = NeuroPrediction.sample(new double[]{.2, -.1, -2, -2}, zeroNoise);
        near(step[0], 6, 1e-6, "Learned mean is not mixed with a fixed correction");
        near(step[1], -2, 1e-6, "Pitch scale");
        step = NeuroPrediction.sample(new double[]{1e308, -1e308, 0, 0}, zeroNoise);
        near(step[0], 40, 0, "Large output remains finite and bounded");
        near(step[1], -25, 0, "Pitch cap");
        check(!NeuroPrediction.valid(new double[]{0, Double.NaN, 0, 0}), "NaN rejected");
        Random random = new Random(6);
        double sum = 0, square = 0;
        for (int i = 0; i < 20000; i++) {
            float value = NeuroPrediction.sample(new double[]{.1, 0, Math.log(.05), -3}, random)[0];
            sum += value; square += value * value;
        }
        near(sum / 20000, 3, .05, "Sampling mean");
        near(square / 20000 - Math.pow(sum / 20000, 2), 2.25, .08, "Sampling variance");
    }

    private static void persistence() throws Exception {
        Path directory = Files.createTempDirectory("neuro-regression-");
        Path path = directory.resolve("manual.samples"), modelPath = directory.resolve("manual.model");
        try {
            try (var recorder = new NeuroData.Recorder(path)) {
                for (int i = 0; i < 25; i++) recorder.append(sample(i, i == 0));
            }
            Files.write(path, new byte[]{1, 2, 3}, StandardOpenOption.APPEND);
            try (var recorder = new NeuroData.Recorder(path)) {
                check(recorder.count() == 25, "Partial crash tail recovered");
                recorder.append(sample(25, true));
            }
            var read = NeuroData.readSamples(path);
            check(read.size() == 26 && read.getLast().sequenceStart(), "Durable recording and sequence flags");
            NeuroGRU network = new NeuroGRU(NeuroData.INPUTS, 4, new Random(3));
            NeuroData.saveModel(modelPath, new NeuroData.Model(network, 1200, -1.5));
            var reloaded = NeuroData.loadModel(modelPath);
            check(reloaded.samples() == 1200 && reloaded.validationError() == -1.5, "v2 metadata round trip");
            check(Arrays.equals(network.forward(read.getFirst().input(), new double[4]),
                reloaded.network().forward(read.getFirst().input(), new double[4])), "Model output round trip");
        } finally {
            Files.deleteIfExists(path); Files.deleteIfExists(modelPath); Files.deleteIfExists(directory);
        }
    }

    private static void legacyPersistence() throws Exception {
        Path directory = Files.createTempDirectory("neuro-v1-migration-");
        Path samples = directory.resolve("default.samples"), model = directory.resolve("default.model");
        try {
            byte[] legacy;
            try (var bytes = new ByteArrayOutputStream(); var out = new DataOutputStream(bytes)) {
                out.writeInt(0x534E4149); out.writeInt(1); out.writeInt(6); out.writeInt(2);
                out.writeLong(0x123456789abcdef0L);
                legacy = bytes.toByteArray();
            }
            Files.write(samples, legacy);
            Path backup = NeuroData.preserveLegacySamples(samples);
            check(backup != null && !Files.exists(samples) && Arrays.equals(Files.readAllBytes(backup), legacy),
                "Legacy samples preserved before starting new recording");
            try (var recorder = new NeuroData.Recorder(samples)) {
                check(recorder.count() == 0, "New recording starts empty");
                recorder.append(sample(1, true));
            }
            check(NeuroData.preserveLegacySamples(samples) == null && NeuroData.count(samples) == 1,
                "Current samples remain available on restart");
            Files.write(model, legacy);
            NeuroData.saveModel(model, new NeuroData.Model(new NeuroGRU(NeuroData.INPUTS, 4, new Random(7)), 1000, -1));
            try (var entries = Files.list(directory)) {
                Path modelBackup = entries.filter(p -> p.getFileName().toString().startsWith("default.model.v1-")).findFirst().orElseThrow();
                check(Arrays.equals(Files.readAllBytes(modelBackup), legacy), "Legacy model preserved before replacement");
            }
            check(NeuroData.loadModel(model).samples() == 1000, "New model loads after replacement");
            Files.write(samples, new byte[0]);
            try (var recorder = new NeuroData.Recorder(samples)) { check(recorder.count() == 0, "Empty interrupted file recovers"); }
            try (var out = new DataOutputStream(Files.newOutputStream(samples))) {
                out.writeInt(0x534E4149); out.writeInt(99); out.writeInt(6); out.writeInt(2);
            }
            check(NeuroData.preserveLegacySamples(samples) == null && Files.exists(samples), "Unknown version is not moved");
        } finally {
            try (var entries = Files.list(directory)) {
                for (Path file : entries.toList()) Files.deleteIfExists(file);
            }
            Files.deleteIfExists(directory);
        }
    }

    private static void training() throws Exception {
        List<NeuroData.Sample> data = new ArrayList<>();
        for (int i = 0; i < 1400; i++) data.add(sample(i, i % 100 == 0));
        List<NeuroData.Progress> progress = new ArrayList<>();
        NeuroData.Model model = NeuroData.train(data, progress::add);
        double lowest = progress.stream().mapToDouble(NeuroData.Progress::validationNll).min().orElseThrow();
        near(model.validationError(), lowest, 1e-12, "Returned checkpoint has best validation NLL");
        check(lowest < progress.getLast().baselineNll(), "Conditioned model beats constant Gaussian");
        var split = NeuroData.split(data);
        double sum = 0; int count = 0;
        for (var sequence : split.validation()) {
            double[] state = new double[model.network().hidden()];
            for (var sample : sequence) {
                sum += NeuroGRU.nll(model.network().forward(sample.input(), state), sample.yaw() / 30f, sample.pitch() / 20f);
                count++;
            }
        }
        near(sum / count, model.validationError(), 1e-10, "Full-sequence checkpoint metric recomputes exactly");
        System.out.printf(Locale.ROOT, "Synthetic training: best epoch %d/%d, NLL %.4f, baseline %.4f%n",
            progress.getLast().bestEpoch(), progress.size(), lowest, progress.getLast().baselineNll());
    }

    private static void uninformativeTraining() throws Exception {
        List<NeuroData.Sample> data = new ArrayList<>();
        for (int i = 0; i < 1000; i++)
            data.add(new NeuroData.Sample(new float[NeuroData.INPUTS], 1, 1, i % 100 == 0));
        // The constant baseline is optimal for this recording; a GRU cannot improve its NLL.
        try { NeuroData.train(data); throw new AssertionError("Uninformative candidate accepted"); }
        catch (IOException expected) {
            check(expected.getMessage().contains("базовый прогноз"), "Baseline rejection explained");
        }
        Thread.currentThread().interrupt();
        try { NeuroData.train(data); throw new AssertionError("Interrupted training continued"); }
        catch (IOException expected) { check(expected.getMessage().contains("прервано"), "Cancellation explained"); }
        finally { Thread.interrupted(); }
    }
}
