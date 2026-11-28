package dev.dimasik.client.system.neural.v2;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Versioned append-only samples and atomically replaced models. No Minecraft dependency.
 *
 * <p>Version 3 stores 15 features by default, or 16 if target health is enabled at startup.
 * Older files and files with a different feature count are rejected.
 */
public final class NeuroData {
    public static final boolean INCLUDE_TARGET_HEALTH = Boolean.getBoolean("skadi.neurov2.includeTargetHealth");
    public static final int INPUTS = INCLUDE_TARGET_HEALTH ? 16 : 15, OUTPUTS = 2;
    public static final int MIN_SAMPLES = (int)Math.max(1200L, Math.min(200_000L, Integer.getInteger("skadi.neurov2.minMinutes", 10).longValue() * 1200L)), MAX_SAMPLES = 200_000;
    private static final int MAGIC = 0x534E4149, VERSION = 3, HEADER_BYTES = 16;
    private static final int SAMPLE_BYTES = INPUTS * 4 + 4 + 4 + 1;

    public record Sample(float[] input, float yaw, float pitch, boolean sequenceStart) {
        public Sample {
            validate(input, yaw, pitch);
            input = input.clone();
        }
    }

    public record Model(NeuroGRU network, int samples, double validationError) {}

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
        float[] values = new float[]{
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
            clamp(hurtTime / 10f, 0, 1)
        };
        if (!INCLUDE_TARGET_HEALTH) return values;
        float[] expanded = Arrays.copyOf(values, INPUTS);
        expanded[15] = clamp(targetHealth / 20f, 0, 1);
        return expanded;
    }

    private static float clamp(float value, float min, float max) { return Math.max(min, Math.min(max, value)); }

    private static void header(DataOutput out) throws IOException {
        out.writeInt(MAGIC); out.writeInt(VERSION); out.writeInt(INPUTS); out.writeInt(OUTPUTS);
    }

    private static void checkHeader(DataInput in) throws IOException {
        if (in.readInt() != MAGIC || in.readInt() != VERSION || in.readInt() != INPUTS || in.readInt() != OUTPUTS)
            throw new IOException("Несовместимый формат NeuroV2: требуется версия 3 и выбранный набор признаков; запиши данные и обучи модель заново");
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
