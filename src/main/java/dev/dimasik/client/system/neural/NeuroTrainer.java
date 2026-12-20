package dev.dimasik.client.system.neural;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Trains a model from recordings, entirely inside the client — no Python, no external runtime.
 *
 * <p>The run ends with a self-play simulation against a circling, jumping target: it reports the
 * mean aim error and how often the crosshair sat inside the hitbox, which is the only honest way
 * to tell a model that learned to track from one that only learned to sit still.
 */
public final class NeuroTrainer {
    /** Roughly a minute of active fighting; below this the network has nothing to generalise from. */
    public static final int MIN_SAMPLES = 1_200;
    public static final int COMFORTABLE_SAMPLES = 6_000;

    private static final int EPOCHS = 60;
    private static final int BATCH_WINDOWS = 8;
    private static final int PATIENCE = 8;
    private static final int MAX_ATTACK_INTERVALS = 512;
    private static final int SIMULATION_EPISODES = 6;
    private static final int SIMULATION_TICKS = 300;
    private static final int SIMULATION_WARMUP = 20;
    private static final float SIMULATION_NOISE = 0.35F;
    private static final double EYE_HEIGHT = 1.62;
    private static final float MAX_YAW_STEP = 50.0F;
    private static final float MAX_PITCH_STEP = 35.0F;

    private NeuroTrainer() {}

    public record Trained(NeuroModel model, NeuroTrainingResult result) {}

    public static Trained train(List<List<NeuroFrame>> records, String name, Consumer<String> log)
            throws IOException {
        NeuroDataset.Built data = NeuroDataset.build(records);
        if (data.samples() < MIN_SAMPLES)
            throw new IOException("Мало сэмплов боя: " + data.samples() + " (нужно от " + MIN_SAMPLES
                + ", это минута активного боя; статичных тиков выкинуто " + data.staticTicks() + ")");
        if (data.samples() < COMFORTABLE_SAMPLES)
            log.accept("Сэмплов " + data.samples() + " — модель обучится, но от "
                + COMFORTABLE_SAMPLES + " поведение заметно живее");

        float[] errorLimit = errorLimit(data.sequences());
        for (NeuroDataset.Sequence sequence : data.sequences()) clamp(sequence.inputs(), errorLimit);

        float[] inputMean = new float[NeuroFeatures.COUNT];
        float[] inputDeviation = new float[NeuroFeatures.COUNT];
        float[] outputMean = new float[2];
        float[] outputDeviation = new float[2];
        statistics(data.sequences(), true, inputMean, inputDeviation);
        statistics(data.sequences(), false, outputMean, outputDeviation);

        List<NeuroDataset.Window> training = new ArrayList<>();
        List<NeuroDataset.Window> validation = new ArrayList<>();
        int index = 0;
        for (NeuroDataset.Sequence sequence : data.sequences()) {
            int length = sequence.inputs().length;
            double[][] inputs = new double[length][];
            double[][] targets = new double[length][2];
            for (int t = 0; t < length; t++) {
                inputs[t] = normalise(sequence.inputs()[t], inputMean, inputDeviation);
                targets[t][0] = (sequence.targets()[t][0] - outputMean[0]) / outputDeviation[0];
                targets[t][1] = (sequence.targets()[t][1] - outputMean[1]) / outputDeviation[1];
            }
            for (int start = 0; start < length; start += NeuroDataset.WINDOW) {
                int end = Math.min(length, start + NeuroDataset.WINDOW);
                if (end - start < NeuroDataset.MIN_WINDOW) continue;
                NeuroDataset.Window window = new NeuroDataset.Window(inputs, targets, start, end);
                if (index++ % NeuroDataset.VALIDATION_EVERY == NeuroDataset.VALIDATION_EVERY - 1)
                    validation.add(window);
                else training.add(window);
            }
        }
        if (training.isEmpty()) throw new IOException("Недостаточно непрерывных отрезков боя для обучения");
        if (validation.isEmpty()) validation.add(training.remove(training.size() - 1));
        if (training.isEmpty()) throw new IOException("Недостаточно данных для проверки модели");

        log.accept(String.format(Locale.ROOT,
            "Датасет: %d сэмплов, %d окон (валидация %d), статичных тиков выкинуто %d",
            data.samples(), training.size() + validation.size(), validation.size(), data.staticTicks()));

        NeuroGRU network = new NeuroGRU(NeuroFeatures.COUNT, NeuroGRU.DEFAULT_HIDDEN,
            NeuroGRU.DEFAULT_DENSE, new Random(42L));
        NeuroAdam adam = new NeuroAdam(network.size());
        Random shuffle = new Random(1337L);
        double bestNll = Double.POSITIVE_INFINITY;
        double bestYawError = 0.0;
        double[] bestParams = network.params.clone();
        int stale = 0;
        int epochs = 0;

        for (int epoch = 1; epoch <= EPOCHS; epoch++) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Обучение прервано");
            epochs = epoch;
            Collections.shuffle(training, shuffle);
            double[] trainStats = new double[3];
            for (int start = 0; start < training.size(); start += BATCH_WINDOWS) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Обучение прервано");
                java.util.Arrays.fill(network.grad, 0.0);
                double before = trainStats[1];
                int end = Math.min(training.size(), start + BATCH_WINDOWS);
                for (int i = start; i < end; i++) network.run(training.get(i), true, trainStats);
                adam.apply(network, 1.0 / (trainStats[1] - before));
            }
            double[] validationStats = new double[3];
            for (NeuroDataset.Window window : validation) network.run(window, false, validationStats);
            double nll = validationStats[0] / validationStats[1];
            double yawError = validationStats[2] / validationStats[1] * outputDeviation[0];
            boolean improved = nll < bestNll - 1.0E-4;
            if (improved) {
                bestNll = nll;
                bestYawError = yawError;
                bestParams = network.params.clone();
                stale = 0;
            } else {
                stale++;
            }
            if (epoch == 1 || epoch % 5 == 0 || stale >= PATIENCE)
                log.accept(String.format(Locale.ROOT, "эпоха %d: train %.3f, val %.3f, ошибка yaw %.2f°%s",
                    epoch, trainStats[0] / trainStats[1], nll, yawError, improved ? " *" : ""));
            if (stale >= PATIENCE) break;
        }
        if (!Double.isFinite(bestNll)) throw new IOException("Обучение дало некорректные веса");
        network.params = bestParams;

        List<Integer> intervals = new ArrayList<>(data.attackIntervals());
        if (intervals.size() > MAX_ATTACK_INTERVALS) {
            Collections.shuffle(intervals, new Random(7L));
            intervals = new ArrayList<>(intervals.subList(0, MAX_ATTACK_INTERVALS));
        }
        Collections.sort(intervals);
        int[] attackIntervals = intervals.stream().mapToInt(Integer::intValue).toArray();

        double[] simulated = simulate(network, inputMean, inputDeviation,
            outputMean, outputDeviation, errorLimit);
        log.accept(String.format(Locale.ROOT,
            "Симуляция боя: средняя ошибка прицела %.1f°, в хитбоксе %.0f%% тиков",
            simulated[0], simulated[1] * 100.0));
        if (simulated[1] < 0.25)
            log.accept("§cМодель плохо держит цель в симуляции — запиши больше боя с ручным аимом");

        NeuroModel model = new NeuroModel(name, network, NeuroFeatures.REACTION_TICKS, true,
            inputMean, inputDeviation, outputMean, outputDeviation, errorLimit,
            (float)NeuroGRU.LOG_SIGMA_MIN, (float)NeuroGRU.LOG_SIGMA_MAX, attackIntervals,
            data.samples(), bestNll, bestYawError, simulated[0], simulated[1]);
        NeuroTrainingResult result = new NeuroTrainingResult(data.samples(), data.staticTicks(),
            training.size() + validation.size(), validation.size(), epochs, bestNll, bestYawError,
            attackIntervals.length, simulated[0], simulated[1]);
        return new Trained(model, result);
    }

    /** 99th percentile of the yaw/pitch error seen while a target was tracked, floored at 15°. */
    private static float[] errorLimit(List<NeuroDataset.Sequence> sequences) {
        float[] limit = new float[2];
        for (int axis = 0; axis < 2; axis++) {
            List<Float> values = new ArrayList<>();
            for (NeuroDataset.Sequence sequence : sequences)
                for (float[] input : sequence.inputs())
                    if (input[7] > 0.5F) values.add(Math.abs(input[axis]));
            if (values.isEmpty()) {
                limit[axis] = 180.0F;
            } else {
                Collections.sort(values);
                float percentile = values.get(Math.min(values.size() - 1, (int)(values.size() * 0.99)));
                limit[axis] = Math.max(15.0F, percentile);
            }
        }
        return limit;
    }

    private static void clamp(float[][] inputs, float[] limit) {
        for (float[] input : inputs)
            for (int i = 0; i < limit.length; i++)
                input[i] = Math.max(-limit[i], Math.min(limit[i], input[i]));
    }

    private static void statistics(List<NeuroDataset.Sequence> sequences, boolean inputs,
                                   float[] mean, float[] deviation) {
        int columns = mean.length;
        double[] sum = new double[columns];
        double[] square = new double[columns];
        long count = 0;
        for (NeuroDataset.Sequence sequence : sequences) {
            for (float[] row : inputs ? sequence.inputs() : sequence.targets()) {
                for (int i = 0; i < columns; i++) {
                    sum[i] += row[i];
                    square[i] += (double)row[i] * row[i];
                }
                count++;
            }
        }
        for (int i = 0; i < columns; i++) {
            double average = sum[i] / count;
            double variance = Math.max(0.0, square[i] / count - average * average);
            mean[i] = (float)average;
            deviation[i] = variance < 1.0E-8 ? 1.0F : (float)Math.sqrt(variance);
        }
    }

    private static double[] normalise(float[] features, float[] mean, float[] deviation) {
        double[] normalised = new double[features.length];
        for (int i = 0; i < features.length; i++) {
            float z = (features[i] - mean[i]) / deviation[i];
            normalised[i] = Math.max(-5.0, Math.min(5.0, z));
        }
        return normalised;
    }

    /**
     * Drives the trained network against a synthetic opponent that circles, strafes and jumps.
     * Returns the mean angular error and the share of ticks the ray stayed inside the hitbox.
     */
    private static double[] simulate(NeuroGRU network, float[] inputMean, float[] inputDeviation,
                                     float[] outputMean, float[] outputDeviation, float[] errorLimit) {
        Random random = new Random(99L);
        int delay = NeuroFeatures.REACTION_TICKS;
        double[] update = new double[network.hidden], reset = new double[network.hidden];
        double[] candidate = new double[network.hidden], resetState = new double[network.hidden];
        double[] next = new double[network.hidden], dense = new double[network.dense];
        double[] out = new double[NeuroFeatures.OUTPUTS];
        double totalError = 0.0;
        int hits = 0;
        int ticks = 0;

        for (int episode = 0; episode < SIMULATION_EPISODES; episode++) {
            double radius = 2.6 + random.nextDouble() * 0.8;
            double angle = random.nextDouble() * Math.PI * 2.0;
            double angular = 0.0, height = 0.0, vertical = 0.0;
            List<double[]> history = new ArrayList<>();
            double[] state = new double[network.hidden];
            int lastAttack = -NeuroFeatures.IDLE_CAP;
            double targetX = -Math.sin(angle) * radius;
            double targetZ = Math.cos(angle) * radius;
            float[] start = NeuroFeatures.angles(0.0, EYE_HEIGHT, 0.0, targetX, 0.9, targetZ);
            float yaw = start[0] + (float)((random.nextBoolean() ? 1 : -1) * (20.0 + random.nextDouble() * 40.0));
            float pitch = Math.max(-90.0F, Math.min(90.0F, start[1] + (float)(random.nextGaussian() * 8.0)));

            for (int tick = 0; tick < SIMULATION_TICKS; tick++) {
                angular = 0.85 * angular + random.nextGaussian() * 0.03;
                if (random.nextDouble() < 0.03) angular = -angular;
                angle += angular;
                radius = Math.max(2.2, Math.min(3.8, radius + random.nextGaussian() * 0.05));
                if (height <= 0.0 && random.nextDouble() < 0.04) vertical = 0.42;
                height += vertical;
                vertical = (vertical - 0.08) * 0.98;
                if (height <= 0.0) { height = 0.0; vertical = 0.0; }
                targetX = -Math.sin(angle) * radius;
                double targetY = height + 0.9;
                targetZ = Math.cos(angle) * radius;
                history.add(new double[]{targetX, targetY, targetZ});
                if (history.size() > delay + 2) history.remove(0);

                int seen = history.size() - 1 - delay;
                boolean reacted = seen >= 0;
                float yawError = 0.0F, pitchError = 0.0F, yawDelta = 0.0F, pitchDelta = 0.0F;
                float distance = 0.0F, halfAngle = 0.0F;
                if (reacted) {
                    double[] delayed = history.get(seen);
                    double aimY = delayed[1] + 0.72;
                    float[] angles = NeuroFeatures.angles(0.0, EYE_HEIGHT, 0.0, delayed[0], aimY, delayed[2]);
                    yawError = NeuroFeatures.wrap(angles[0] - yaw);
                    pitchError = angles[1] - pitch;
                    distance = (float)NeuroFeatures.distance(0.0, EYE_HEIGHT, 0.0, delayed[0], aimY, delayed[2]);
                    halfAngle = NeuroFeatures.halfAngle(0.3, distance);
                    if (seen >= 1) {
                        double[] earlier = history.get(seen - 1);
                        float[] before = NeuroFeatures.angles(0.0, EYE_HEIGHT, 0.0,
                            earlier[0], earlier[1] + 0.72, earlier[2]);
                        yawDelta = NeuroFeatures.wrap(angles[0] - before[0]);
                        pitchDelta = angles[1] - before[1];
                    }
                }
                float[] features = NeuroFeatures.vector(yawError, pitchError, yawDelta, pitchDelta,
                    distance, halfAngle, tick - lastAttack, reacted);
                clamp(new float[][]{features}, errorLimit);
                network.forward(normalise(features, inputMean, inputDeviation), state,
                    update, reset, candidate, resetState, next, dense, out);
                System.arraycopy(next, 0, state, 0, network.hidden);

                float sigmaYaw = (float)(Math.exp(NeuroGRU.clampLogSigma(out[2])) * outputDeviation[0]);
                float sigmaPitch = (float)(Math.exp(NeuroGRU.clampLogSigma(out[3])) * outputDeviation[1]);
                float stepYaw = NeuroStep.blend((float)(out[0] * outputDeviation[0] + outputMean[0]),
                    sigmaYaw, random.nextGaussian(), SIMULATION_NOISE, yawError, halfAngle, reacted);
                float stepPitch = NeuroStep.blend((float)(out[1] * outputDeviation[1] + outputMean[1]),
                    sigmaPitch, random.nextGaussian(), SIMULATION_NOISE, pitchError, halfAngle * 2.0F, reacted);
                yaw += Math.max(-MAX_YAW_STEP, Math.min(MAX_YAW_STEP, stepYaw));
                pitch = Math.max(-90.0F, Math.min(90.0F,
                    pitch + Math.max(-MAX_PITCH_STEP, Math.min(MAX_PITCH_STEP, stepPitch))));

                float[] truth = NeuroFeatures.angles(0.0, EYE_HEIGHT, 0.0, targetX, targetY, targetZ);
                double errorYaw = NeuroFeatures.wrap(truth[0] - yaw);
                double errorPitch = truth[1] - pitch;
                double yawTolerance = Math.toDegrees(Math.atan2(0.3, radius));
                double pitchTolerance = Math.toDegrees(Math.atan2(0.9, radius));
                boolean onTarget = Math.abs(errorYaw) <= yawTolerance && Math.abs(errorPitch) <= pitchTolerance;
                if (onTarget && tick - lastAttack >= 10) lastAttack = tick;
                if (tick >= SIMULATION_WARMUP) {
                    totalError += Math.hypot(errorYaw, errorPitch);
                    if (onTarget) hits++;
                    ticks++;
                }
            }
        }
        return new double[]{totalError / ticks, (double)hits / ticks};
    }
}
