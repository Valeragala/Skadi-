package dev.dimasik.client.system.neural;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

/**
 * Versioned append-only samples and atomically replaced models. No Minecraft dependency.
 *
 * <p>v2 stores a richer 16-value feature vector, a per-sample sequence-break flag and a GRU model
 * trained with a Gaussian negative log-likelihood. The old v1 MLP files are intentionally rejected:
 * mixing the two data sets would silently teach the network the wrong scale.
 */
public final class NeuroData {
    public static final int INPUTS = 16, OUTPUTS = 2;
    public static final int MIN_SAMPLES = 1_000, MAX_SAMPLES = 200_000;
    private static final int MAGIC = 0x534E4149, VERSION = 2, HEADER_BYTES = 16;
    private static final int SAMPLE_BYTES = INPUTS * 4 + 4 + 4 + 1;

    private static final int WINDOW = 32, WINDOW_MIN = 8, STRIDE = 16;
    private static final int MAX_TRAIN_WINDOWS = 4_000;
    private static final int EPOCHS = 18, BATCH = 8;
    private static final int PATIENCE = 4;
    private static final double LEARNING_RATE = 0.004;

    public record Sample(float[] input, float yaw, float pitch, boolean sequenceStart) {
        public Sample {
            validate(input, yaw, pitch);
            input = input.clone();
        }
    }

    public record Model(NeuroGRU network, int samples, double validationError) {}

    public record Statistics(int total, int usable, int discarded, int sequences, int moving) {}
    public record Progress(int epoch, int maxEpochs, double validationNll, double bestNll,
                           int bestEpoch, double baselineNll) {}
    record Split(List<List<Sample>> training, List<List<Sample>> validation) {}

    private NeuroData() {}

    public static String profile(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,40}"))
            throw new IllegalArgumentException("Имя профиля: 1–40 букв латиницы, цифр, _ или -");
        return name.toLowerCase(Locale.ROOT);
    }

    private static void validate(float[] input, float yaw, float pitch) {
        if (input == null || input.length != INPUTS) throw new IllegalArgumentException("Invalid feature count");
        for (float value : input) if (!Float.isFinite(value) || Math.abs(value) > 100)
            throw new IllegalArgumentException("Invalid sample feature");
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch) || Math.abs(yaw) > 90 || Math.abs(pitch) > 60)
            throw new IllegalArgumentException("Invalid rotation delta");
    }

    public static float wrap(float angle) { return (angle % 360 + 540) % 360 - 180; }

    /**
     * Builds the feature vector shared by capture and inference.
     *
     * <p>Radial/lateral speeds are the target velocity relative to the player projected on the
     * line of sight; lateral acceleration is what makes a strafing target hard to track, so the GRU
     * can learn the anticipation instead of only reacting to the current error.
     */
    public static float[] features(float yawError, float pitchError,
                                   float previousYaw, float previousPitch,
                                   float playerHorizontalSpeed, float playerVerticalSpeed,
                                   float distance,
                                   float targetRadialSpeed, float targetLateralSpeed,
                                   float targetVerticalSpeed, float targetLateralAcceleration,
                                   float attackCharge, boolean airborne, boolean sprinting,
                                   float hurtTime, float targetHealth) {
        return new float[]{
            wrap(yawError) / 180f,
            clamp(pitchError / 90f, -2, 2),
            clamp(previousYaw / 30f, -3, 3),
            clamp(previousPitch / 20f, -3, 3),
            clamp(playerHorizontalSpeed / 2f, 0, 2),
            clamp(playerVerticalSpeed / 1.5f, -2, 2),
            clamp(distance / 8f, 0, 2),
            clamp(targetRadialSpeed / 2f, -2, 2),
            clamp(targetLateralSpeed / 2f, -2, 2),
            clamp(targetVerticalSpeed / 1.5f, -2, 2),
            clamp(targetLateralAcceleration / 0.5f, -2, 2),
            clamp(attackCharge, 0, 1),
            airborne ? 1f : 0f,
            sprinting ? 1f : 0f,
            clamp(hurtTime / 10f, 0, 1),
            clamp(targetHealth / 20f, 0, 1)
        };
    }

    private static float clamp(float value, float min, float max) { return Math.max(min, Math.min(max, value)); }

    private static void header(DataOutput out) throws IOException {
        out.writeInt(MAGIC); out.writeInt(VERSION); out.writeInt(INPUTS); out.writeInt(OUTPUTS);
    }

    private static void checkHeader(DataInput in) throws IOException {
        if (in.readInt() != MAGIC || in.readInt() != VERSION || in.readInt() != INPUTS || in.readInt() != OUTPUTS)
            throw new IOException("Несовместимый файл Neuro v2; перезапиши семплы и обучи модель заново");
    }

    /** Preserve known v1 files; unknown or corrupt formats are never moved automatically. */
    private static boolean isLegacyV1(Path path) throws IOException {
        if (!Files.exists(path) || Files.size(path) < HEADER_BYTES) return false;
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) {
            return in.readInt() == MAGIC && in.readInt() == 1 && in.readInt() == 6 && in.readInt() == OUTPUTS;
        }
    }

    private static Path legacyBackupPath(Path path) {
        return path.resolveSibling(path.getFileName() + ".v1-" + UUID.randomUUID() + ".bak");
    }

    public static Path preserveLegacySamples(Path path) throws IOException {
        if (!isLegacyV1(path)) return null;
        Path backup = legacyBackupPath(path);
        Files.move(path, backup);
        return backup;
    }

    public static int count(Path path) throws IOException {
        if (!Files.exists(path)) return 0;
        long size = Files.size(path);
        if (size == 0) return 0;
        if (size < HEADER_BYTES)
            throw new IOException("Повреждён заголовок семплов: " + path.getFileName());
        // A crash can leave a partially written sample; the recorder trims it on the next start.
        long count = (size - HEADER_BYTES) / SAMPLE_BYTES;
        if (count > MAX_SAMPLES) throw new IOException("Слишком большой файл семплов");
        try (DataInputStream in = new DataInputStream(Files.newInputStream(path))) { checkHeader(in); }
        return (int) count;
    }

    public static final class Recorder implements AutoCloseable {
        private final RandomAccessFile file;
        private int count;
        public Recorder(Path path) throws IOException {
            count = NeuroData.count(path);
            Files.createDirectories(path.toAbsolutePath().getParent());
            file = new RandomAccessFile(path.toFile(), "rw");
            try {
                if (file.length() == 0) { header(file); file.getChannel().force(true); }
                long complete = HEADER_BYTES + (long) count * SAMPLE_BYTES;
                if (file.length() > complete) {
                    file.setLength(complete);
                    file.getChannel().force(true);
                }
                file.seek(complete);
            } catch (IOException ex) { file.close(); throw ex; }
        }
        public int count() { return count; }
        public void append(Sample sample) throws IOException {
            validate(sample.input(), sample.yaw(), sample.pitch());
            if (count >= MAX_SAMPLES) throw new IOException("Лимит 200000 семплов; начни новый профиль");
            long start = file.getFilePointer();
            try {
                for (float value : sample.input()) file.writeFloat(value);
                file.writeFloat(sample.yaw()); file.writeFloat(sample.pitch());
                file.writeBoolean(sample.sequenceStart());
                if ((count + 1) % 20 == 0) flush();
                count++;
            } catch (IOException ex) { file.setLength(start); file.seek(start); throw ex; }
        }
        public void flush() throws IOException { file.getChannel().force(true); }
        @Override public void close() throws IOException { try { flush(); } finally { file.close(); } }
    }

    public static List<Sample> readSamples(Path path) throws IOException {
        int count = count(path);
        if (count == 0) return List.of();
        List<Sample> samples = new ArrayList<>(count);
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            checkHeader(in);
            for (int i = 0; i < count; i++) {
                float[] input = new float[INPUTS];
                for (int j = 0; j < INPUTS; j++) input[j] = in.readFloat();
                float yaw = in.readFloat(), pitch = in.readFloat();
                boolean sequenceStart = in.readBoolean();
                try { samples.add(new Sample(input, yaw, pitch, sequenceStart)); }
                catch (IllegalArgumentException ex) { throw new IOException("Повреждён семпл " + i, ex); }
            }
        }
        return samples;
    }

    // ------------------------------------------------------------------ training

    private static final class Window {
        final float[][] x;
        final float[] yaw, pitch;
        Window(List<Sample> samples) {
            int n = samples.size();
            x = new float[n][];
            yaw = new float[n];
            pitch = new float[n];
            for (int i = 0; i < n; i++) {
                Sample s = samples.get(i);
                x[i] = s.input();
                yaw[i] = s.yaw() / 30f;
                pitch[i] = s.pitch() / 20f;
            }
        }
        int length() { return x.length; }
    }

    private static List<Window> windows(List<List<Sample>> sequences) {
        List<Window> windows = new ArrayList<>();
        for (List<Sample> sequence : sequences) {
            for (int start = 0; start + WINDOW_MIN <= sequence.size(); start += STRIDE) {
                int end = Math.min(start + WINDOW, sequence.size());
                windows.add(new Window(sequence.subList(start, end)));
            }
        }
        return windows;
    }

    private static <T> List<T> cap(List<T> items, int limit) {
        if (items.size() <= limit) return items;
        List<T> capped = new ArrayList<>(limit);
        for (int i = 0; i < limit; i++) capped.add(items.get((int)((long)i * items.size() / limit)));
        return capped;
    }

    private static List<List<Sample>> sequences(List<Sample> source) {
        List<List<Sample>> sequences = new ArrayList<>();
        List<Sample> current = null;
        for (Sample sample : source) {
            if (sample.sequenceStart() || current == null) {
                current = new ArrayList<>();
                sequences.add(current);
            }
            current.add(sample);
        }
        sequences.removeIf(sequence -> sequence.size() < WINDOW_MIN);
        return sequences;
    }

    public static Statistics statistics(List<Sample> source) {
        List<List<Sample>> sequences = sequences(source);
        int usable = 0, moving = 0;
        for (List<Sample> sequence : sequences) {
            usable += sequence.size();
            for (Sample sample : sequence)
                if (Math.abs(sample.yaw()) + Math.abs(sample.pitch()) > 0.02f) moving++;
        }
        return new Statistics(source.size(), usable, source.size() - usable, sequences.size(), moving);
    }

    /** Chronological 80/20 split by usable samples, not by the number of target switches. */
    static Split split(List<Sample> source) throws IOException {
        List<List<Sample>> sequences = sequences(source);
        int usable = sequences.stream().mapToInt(List::size).sum();
        if (usable < MIN_SAMPLES)
            throw new IOException("Нужно минимум " + MIN_SAMPLES + " семплов в сериях от " + WINDOW_MIN
                + " тиков; пригодно " + usable + " из " + source.size());
        int remaining = usable * 4 / 5;
        List<List<Sample>> training = new ArrayList<>(), validation = new ArrayList<>();
        for (List<Sample> sequence : sequences) {
            if (remaining >= sequence.size()) training.add(sequence);
            else if (remaining <= 0) validation.add(sequence);
            else {
                // Avoid tiny fragments at the boundary; never share a sample across the split.
                int cut = remaining;
                if (cut < WINDOW_MIN) cut = 0;
                else if (sequence.size() - cut < WINDOW_MIN) cut = sequence.size();
                if (cut > 0) training.add(sequence.subList(0, cut));
                if (cut < sequence.size()) validation.add(sequence.subList(cut, sequence.size()));
            }
            remaining -= sequence.size();
        }
        if (training.isEmpty() || validation.isEmpty())
            throw new IOException("Недостаточно независимых данных для проверки модели");
        return new Split(training, validation);
    }

    private static double validationError(NeuroGRU network, List<Window> validation) throws IOException {
        long steps = 0;
        double error = 0.0;
        for (Window sequence : validation) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Обучение прервано");
            double loss = network.validationError(sequence.x, sequence.yaw, sequence.pitch);
            if (!Double.isFinite(loss)) throw new IOException("Обучение дало некорректные веса");
            error += loss * sequence.length();
            steps += sequence.length();
        }
        return error / steps;
    }

    /** Constant Gaussian fitted only to training labels, to detect models learning no useful context. */
    private static double baselineError(List<List<Sample>> training, List<Window> validation) {
        double yaw = 0, pitch = 0;
        int count = 0;
        for (List<Sample> sequence : training) for (Sample sample : sequence) {
            yaw += sample.yaw() / 30.0; pitch += sample.pitch() / 20.0; count++;
        }
        yaw /= count; pitch /= count;
        double vy = 0, vp = 0;
        for (List<Sample> sequence : training) for (Sample sample : sequence) {
            vy += Math.pow(sample.yaw() / 30.0 - yaw, 2);
            vp += Math.pow(sample.pitch() / 20.0 - pitch, 2);
        }
        double[] prediction = {yaw, pitch, 0.5 * Math.log(Math.max(1e-12, vy / count)),
            0.5 * Math.log(Math.max(1e-12, vp / count))};
        double loss = 0;
        int steps = 0;
        for (Window sequence : validation) for (int i = 0; i < sequence.length(); i++) {
            loss += NeuroGRU.nll(prediction, sequence.yaw[i], sequence.pitch[i]); steps++;
        }
        return loss / steps;
    }

    public static Model train(List<Sample> source) throws IOException {
        return train(source, progress -> {});
    }

    /** Evaluate full held-out sequences with persistent state and retain the best epoch. */
    public static Model train(List<Sample> source, Consumer<Progress> listener) throws IOException {
        if (source.size() > MAX_SAMPLES) throw new IOException("Слишком много семплов");
        Split split = split(source);
        long movements = split.training().stream().flatMap(List::stream)
            .filter(s -> Math.abs(s.yaw()) + Math.abs(s.pitch()) > 0.02f).limit(50).count();
        if (movements < 50)
            throw new IOException("Слишком мало движений в обучающей части: записывай ручное наведение");
        List<Window> training = cap(windows(split.training()), MAX_TRAIN_WINDOWS);
        List<Window> validation = split.validation().stream().map(Window::new).toList();
        double baseline = baselineError(split.training(), validation);

        Random random = new Random(42);
        NeuroGRU network = new NeuroGRU(INPUTS, NeuroGRU.DEFAULT_HIDDEN, random);
        NeuroGRU best = null;
        double bestError = Double.POSITIVE_INFINITY, patienceError = Double.POSITIVE_INFINITY;
        int bestEpoch = 0, stale = 0;
        for (int epoch = 0; epoch < EPOCHS; epoch++) {
            if (Thread.currentThread().isInterrupted()) throw new IOException("Обучение прервано");
            Collections.shuffle(training, random);
            double learningRate = LEARNING_RATE * (1.0 - 0.7 * epoch / EPOCHS);
            for (int start = 0; start < training.size(); start += BATCH) {
                if (Thread.currentThread().isInterrupted()) throw new IOException("Обучение прервано");
                int batch = Math.min(BATCH, training.size() - start);
                for (int i = 0; i < batch; i++) {
                    Window window = training.get(start + i);
                    network.accumulate(window.x, window.yaw, window.pitch, batch);
                }
                network.applyGradients(learningRate);
            }
            double error = validationError(network, validation);
            if (error < bestError) {
                bestError = error;
                best = network.copyForInference();
                bestEpoch = epoch + 1;
            }
            if (error < patienceError - 1e-4) { patienceError = error; stale = 0; }
            else stale++;
            listener.accept(new Progress(epoch + 1, EPOCHS, error, bestError, bestEpoch, baseline));
            if (stale >= PATIENCE) break;
        }
        if (best == null || !Double.isFinite(bestError)) throw new IOException("Обучение дало некорректные веса");
        if (bestError >= baseline - 1e-4)
            throw new IOException(String.format(Locale.ROOT,
                "GRU не улучшила базовый прогноз (NLL %.3f / %.3f). Добавь разнообразные записи; прежняя модель сохранена.",
                bestError, baseline));
        return new Model(best, source.size(), bestError);
    }

    // ------------------------------------------------------------------ persistence

    public static void saveModel(Path path, Model model) throws IOException {
        if (model == null || model.samples() < 1 || !Double.isFinite(model.validationError()))
            throw new IOException("Нет обученной модели");
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "neuro-", ".tmp");
        try {
            try (FileOutputStream stream = new FileOutputStream(temporary.toFile());
                 DataOutputStream out = new DataOutputStream(stream)) {
                header(out); out.writeInt(model.samples()); out.writeDouble(model.validationError());
                model.network().write(out); out.flush(); stream.getChannel().force(true);
            }
            if (isLegacyV1(path)) Files.copy(path, legacyBackupPath(path));
            replace(temporary, path);
        } finally { Files.deleteIfExists(temporary); }
    }

    public static void replace(Path from, Path to) throws IOException {
        try { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException ex) { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING); }
    }

    public static Model loadModel(Path path) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            checkHeader(in);
            int samples = in.readInt(); double error = in.readDouble();
            // NLL is a log-density and can legitimately be negative; only reject garbage.
            if (samples < 1 || samples > MAX_SAMPLES || !Double.isFinite(error) || Math.abs(error) > 1_000)
                throw new IOException("Повреждены метаданные модели");
            NeuroGRU network = NeuroGRU.read(in, INPUTS);
            if (in.read() != -1) throw new IOException("Лишние данные в файле модели");
            return new Model(network, samples, error);
        }
    }
}
