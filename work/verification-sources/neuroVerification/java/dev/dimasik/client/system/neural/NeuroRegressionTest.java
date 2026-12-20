package dev.dimasik.client.system.neural;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Standalone checks for the Neuro pipeline, run by the verifyNeuro Gradle task.
 *
 * <p>Nothing here needs Minecraft or Python: a recording is synthesised, segmented, trained,
 * written to disk and replayed, and the GRU gradient is checked against finite differences.
 */
public final class NeuroRegressionTest {
    public static void main(String[] args) throws Exception {
        recordRoundTrip();
        datasetSegmentation();
        attackIntervals();
        reactionDelay();
        stepBounds();
        gradients();
        trainingAndPersistence();
        sourceMapping();
        System.out.println("Neuro regressions passed: csv round-trip, segmentation, attack rhythm, "
            + "reaction delay, step bounds, gradients, training, persistence.");
    }

    // ------------------------------------------------------------------ recordings

    private static void recordRoundTrip() throws Exception {
        Path dir = Files.createTempDirectory("neuro-record-");
        try {
            List<NeuroFrame> frames = fight(400, new Random(5));
            Path path = dir.resolve("capture.csv");
            NeuroRecordFile.write(path, frames);
            check(NeuroRecordFile.count(path) == frames.size(), "Line count matches the recording");
            List<NeuroFrame> read = NeuroRecordFile.read(path);
            check(read.size() == frames.size(), "Every recorded tick survives the round trip");
            for (int i = 0; i < frames.size(); i++) {
                NeuroFrame a = frames.get(i), b = read.get(i);
                near(b.yaw(), a.yaw(), 1.0E-3, "yaw survives");
                near(b.pitch(), a.pitch(), 1.0E-3, "pitch survives");
                near(b.eyeX(), a.eyeX(), 1.0E-3, "eye survives");
                near(b.targetY(), a.targetY(), 1.0E-3, "target survives");
                check(a.hasTarget() == b.hasTarget(), "Target flag survives");
                check(a.attack() == b.attack(), "Attack flag survives");
            }
        } finally { delete(dir); }
    }

    /** Ticks without a target, camera teleports and long motionless runs must never train anything. */
    private static void datasetSegmentation() {
        List<NeuroFrame> frames = new ArrayList<>(fight(300, new Random(11)));
        int before = NeuroDataset.build(List.of(frames)).samples();
        check(before > 200, "A clean fight yields samples: " + before);

        List<NeuroFrame> withoutTarget = new ArrayList<>(frames);
        for (int i = 0; i < withoutTarget.size(); i++) {
            NeuroFrame f = withoutTarget.get(i);
            withoutTarget.set(i, new NeuroFrame(f.yaw(), f.pitch(), f.eyeX(), f.eyeY(), f.eyeZ(),
                false, 0, 0, 0, 0, 0, f.attack()));
        }
        check(NeuroDataset.build(List.of(withoutTarget)).samples() == 0,
            "Ticks without a target are never trained on");

        List<NeuroFrame> teleport = new ArrayList<>(frames);
        NeuroFrame middle = teleport.get(150);
        teleport.set(150, new NeuroFrame(middle.yaw() + 170.0F, middle.pitch(), middle.eyeX(), middle.eyeY(),
            middle.eyeZ(), true, middle.targetX(), middle.targetY(), middle.targetZ(),
            middle.targetHalfWidth(), middle.targetHeight(), middle.attack()));
        check(NeuroDataset.build(List.of(teleport)).samples() < before,
            "A camera teleport cuts the sequence instead of becoming a label");

        List<NeuroFrame> idle = new ArrayList<>();
        // Crosshair already dead on the hitbox and nothing moving: the worst thing to train on.
        NeuroFrame parked = new NeuroFrame(0.0F, 0.0F, 0.0, 1.62, 0.0, true,
            0.0, 0.9, 3.0, 0.3F, 1.8F, false);
        for (int i = 0; i < 120; i++) idle.add(parked);
        NeuroDataset.Built built = NeuroDataset.build(List.of(idle));
        check(built.samples() == 0, "Standing still with the crosshair parked teaches nothing");
        check(built.staticTicks() > 0, "Dropped motionless ticks are reported");
    }

    private static void attackIntervals() {
        List<NeuroFrame> frames = new ArrayList<>(fight(400, new Random(13)));
        for (int i = 20; i + 1 < frames.size(); i += 12) {
            NeuroFrame f = frames.get(i);
            frames.set(i, new NeuroFrame(f.yaw(), f.pitch(), f.eyeX(), f.eyeY(), f.eyeZ(), f.hasTarget(),
                f.targetX(), f.targetY(), f.targetZ(), f.targetHalfWidth(), f.targetHeight(), true));
        }
        List<Integer> intervals = NeuroDataset.build(List.of(frames)).attackIntervals();
        check(!intervals.isEmpty(), "Gaps between hits are collected");
        for (int gap : intervals) check(gap == 12, "Recorded rhythm is kept exactly: " + gap);
    }

    /** The first ticks of a sequence cannot have reacted to anything yet. */
    private static void reactionDelay() {
        NeuroDataset.Built built = NeuroDataset.build(List.of(fight(300, new Random(17))));
        check(!built.sequences().isEmpty(), "A fight produces at least one sequence");
        float[][] inputs = built.sequences().get(0).inputs();
        for (int t = 0; t < NeuroFeatures.REACTION_TICKS; t++) {
            check(inputs[t][7] == 0.0F, "Tick " + t + " is marked as not yet reacting");
            check(inputs[t][0] == 0.0F && inputs[t][1] == 0.0F, "No error is reported before the delay");
        }
        check(inputs[NeuroFeatures.REACTION_TICKS][7] == 1.0F, "Tracking starts after the reaction delay");
    }

    private static void stepBounds() {
        float step = NeuroStep.blend(100.0F, 0.0F, 0.0, 0.0F, 3.0F, 0.5F, true);
        check(step <= 1.2F * 3.0F + 1.5F + 1.0E-4F, "A single tick never flies far past the target");
        check(step > 0.0F, "The step follows the sign of the error");
        float back = NeuroStep.blend(-100.0F, 0.0F, 0.0, 0.0F, 3.0F, 0.5F, true);
        check(back >= -1.5F - 1.0E-4F, "Drifting away is bounded");
        float idle = NeuroStep.blend(500.0F, 0.0F, 0.0, 0.0F, 0.0F, 0.0F, false);
        check(Math.abs(idle) <= 5.0F + 1.0E-4F, "With no target the step stays small");
        float noisy = NeuroStep.blend(0.0F, 1000.0F, 1.0, 1.0F, 1.0F, 0.5F, true);
        check(Math.abs(noisy) <= 1.5F + 0.6F + 0.25F + 1.0E-3F, "Noise is capped by how far the aim must travel");
    }

    // ------------------------------------------------------------------ network

    /** Analytic back-propagation against central finite differences. */
    private static void gradients() {
        Random random = new Random(29);
        NeuroGRU network = new NeuroGRU(NeuroFeatures.COUNT, 4, 3, random);
        int length = 6;
        double[][] inputs = new double[length][NeuroFeatures.COUNT];
        double[][] targets = new double[length][2];
        for (int t = 0; t < length; t++) {
            for (int i = 0; i < NeuroFeatures.COUNT; i++) inputs[t][i] = random.nextGaussian();
            targets[t][0] = random.nextGaussian() * 0.3;
            targets[t][1] = random.nextGaussian() * 0.3;
        }
        NeuroDataset.Window window = new NeuroDataset.Window(inputs, targets, 0, length);

        java.util.Arrays.fill(network.grad, 0.0);
        network.run(window, true, new double[3]);
        double[] analytic = network.grad.clone();

        double epsilon = 1.0E-6;
        int checked = 0;
        for (int i = 0; i < network.params.length; i += Math.max(1, network.params.length / 40)) {
            double original = network.params[i];
            network.params[i] = original + epsilon;
            double[] up = new double[3];
            network.run(window, false, up);
            network.params[i] = original - epsilon;
            double[] down = new double[3];
            network.run(window, false, down);
            network.params[i] = original;
            double numeric = (up[0] - down[0]) / (2.0 * epsilon);
            double tolerance = 1.0E-4 * Math.max(1.0, Math.abs(numeric));
            check(Math.abs(numeric - analytic[i]) <= Math.max(1.0E-5, tolerance),
                "Gradient " + i + ": analytic " + analytic[i] + " vs numeric " + numeric);
            checked++;
        }
        check(checked >= 20, "Enough parameters were cross-checked: " + checked);
    }

    private static void trainingAndPersistence() throws Exception {
        Path dir = Files.createTempDirectory("neuro-train-");
        try {
            List<List<NeuroFrame>> records = new ArrayList<>();
            for (int i = 0; i < 6; i++) records.add(fight(900, new Random(100 + i)));
            List<String> log = new ArrayList<>();
            NeuroTrainer.Trained trained = NeuroTrainer.train(records, "test", log::add);
            NeuroTrainingResult result = trained.result();
            check(result.samples() >= NeuroTrainer.MIN_SAMPLES, "Enough samples were kept: " + result.samples());
            check(Double.isFinite(result.validationNll()), "Validation NLL is finite");
            check(result.validationWindows() > 0, "Some windows are held back for validation");
            check(result.epochs() >= 1, "At least one epoch ran");
            check(result.simulatedHitRate() > 0.2,
                "The trained model tracks the simulated target: " + result.simulatedHitRate());
            check(result.attackIntervals() >= 0, "Attack intervals are reported");
            check(!log.isEmpty(), "Training reports progress");

            Path path = dir.resolve("test.model");
            NeuroData.saveModel(path, trained.model());
            NeuroModel reloaded = NeuroData.loadModel(path);
            check(reloaded.network().hidden == trained.model().network().hidden, "Hidden size survives");
            check(reloaded.reaction() == NeuroFeatures.REACTION_TICKS, "Reaction delay survives");
            check(reloaded.attackIntervalCount() == trained.model().attackIntervalCount(),
                "Attack rhythm survives");

            var first = trained.model().inference();
            var second = reloaded.inference();
            Random random = new Random(3);
            for (int t = 0; t < 40; t++) {
                float[] features = NeuroFeatures.vector((float)(random.nextGaussian() * 10),
                    (float)(random.nextGaussian() * 5), (float)random.nextGaussian(),
                    (float)random.nextGaussian(), 3.5F, 5.0F, t % 20, true);
                NeuroPrediction a = trained.model().predict(features, first);
                NeuroPrediction b = reloaded.predict(features.clone(), second);
                check(a.valid() && b.valid(), "Predictions stay finite");
                near(b.yawMean(), a.yawMean(), 1.0E-6, "Reloaded model predicts the same yaw");
                near(b.pitchMean(), a.pitchMean(), 1.0E-6, "Reloaded model predicts the same pitch");
                near(b.yawSigma(), a.yawSigma(), 1.0E-6, "Reloaded model predicts the same spread");
            }

            if (reloaded.attackIntervalCount() > 0) {
                int[] allowed = reloaded.attackIntervals();
                for (int i = 0; i < 50; i++) {
                    int interval = reloaded.attackInterval(random);
                    boolean known = false;
                    for (int value : allowed) known |= value == interval;
                    check(known, "Sampled gap comes from the recording: " + interval);
                }
            }

            Files.write(path, new byte[]{1, 2, 3, 4});
            try { NeuroData.loadModel(path); throw new AssertionError("A corrupt model file was accepted"); }
            catch (IOException expected) { }

            try {
                NeuroTrainer.train(List.of(fight(60, new Random(7))), "tiny", message -> {});
                throw new AssertionError("A recording far below the minimum was accepted");
            } catch (IOException expected) { }
        } finally { delete(dir); }
    }

    private static void sourceMapping() throws Exception {
        Path dir = Files.createTempDirectory("neuro-source-");
        try {
            Files.writeString(dir.resolve("model.model"), "unrelated");
            check(NeuroSources.read(dir, "model") == null, "Never guess a source from a matching filename");
            NeuroSources.write(dir, "model", "capture_123");
            check("capture_123".equals(NeuroSources.read(dir, "model")), "A saved model points at its recording");
            Files.writeString(dir.resolve("model.source"), "../outside");
            try { NeuroSources.read(dir, "model"); throw new AssertionError("Invalid source accepted"); }
            catch (IOException expected) { }
        } finally { delete(dir); }
    }

    // ------------------------------------------------------------------ fixtures

    /**
     * A synthetic recording of a player tracking a circling, jumping opponent with a human-like
     * three-tick delay, a proportional hand and some tremor.
     */
    private static List<NeuroFrame> fight(int ticks, Random random) {
        List<NeuroFrame> frames = new ArrayList<>(ticks);
        double radius = 3.0;
        double angle = random.nextDouble() * Math.PI * 2.0;
        double angular = 0.06;
        double height = 0.0, vertical = 0.0;
        float yaw = 0.0F, pitch = 0.0F;
        List<double[]> history = new ArrayList<>();
        double eyeX = 0.0, eyeY = 1.62, eyeZ = 0.0;
        for (int tick = 0; tick < ticks; tick++) {
            angular = 0.9 * angular + random.nextGaussian() * 0.01;
            angle += angular;
            radius = Math.max(2.2, Math.min(3.8, radius + random.nextGaussian() * 0.03));
            if (height <= 0.0 && random.nextDouble() < 0.05) vertical = 0.42;
            height += vertical;
            vertical = (vertical - 0.08) * 0.98;
            if (height <= 0.0) { height = 0.0; vertical = 0.0; }
            double targetX = eyeX - Math.sin(angle) * radius;
            double targetZ = eyeZ + Math.cos(angle) * radius;
            double centerY = height + 0.9;
            history.add(new double[]{targetX, centerY, targetZ});
            if (history.size() > NeuroFeatures.REACTION_TICKS + 1) history.remove(0);
            double[] seen = history.get(0);
            float[] angles = NeuroFeatures.angles(eyeX, eyeY, eyeZ, seen[0], seen[1] + 1.8 * 0.4, seen[2]);
            float yawError = NeuroFeatures.wrap(angles[0] - yaw);
            float pitchError = angles[1] - pitch;
            frames.add(new NeuroFrame(yaw, pitch, eyeX, eyeY, eyeZ, true,
                targetX, centerY, targetZ, 0.3F, 1.8F, false));
            yaw += (float)(yawError * 0.45 + random.nextGaussian() * 0.25);
            pitch = (float)Math.max(-90.0, Math.min(90.0, pitch + pitchError * 0.4 + random.nextGaussian() * 0.15));
        }
        return frames;
    }

    private static void delete(Path dir) throws IOException {
        try (var paths = Files.walk(dir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void near(double actual, double expected, double tolerance, String message) {
        check(Double.isFinite(actual) && Math.abs(actual - expected) <= tolerance,
            message + ": " + actual + " != " + expected);
    }
}
