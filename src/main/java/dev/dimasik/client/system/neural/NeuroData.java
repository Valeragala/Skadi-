package dev.dimasik.client.system.neural;

import java.io.BufferedInputStream;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/** Model files on disk, written to a temporary file and moved into place. No Minecraft here. */
public final class NeuroData {
    private static final int MAGIC = 0x534B4E33;
    private static final int VERSION = 3;

    public static final int INPUTS = NeuroFeatures.COUNT;
    public static final int OUTPUTS = NeuroFeatures.OUTPUTS;
    /** Shared with the other recorders in this package for their own "enough data" checks. */
    public static final int MIN_SAMPLES = NeuroTrainer.MIN_SAMPLES;
    public static final int MAX_SAMPLES = 200_000;

    private NeuroData() {}

    public static String profile(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,40}"))
            throw new IllegalArgumentException("Имя профиля: 1–40 букв латиницы, цифр, _ или -");
        return name.toLowerCase(Locale.ROOT);
    }

    public static float wrap(float angle) { return NeuroFeatures.wrap(angle); }

    public static void replace(Path from, Path to) throws IOException {
        try { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
        catch (AtomicMoveNotSupportedException ex) { Files.move(from, to, StandardCopyOption.REPLACE_EXISTING); }
    }

    public static void saveModel(Path path, NeuroModel model) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "neuro-", ".tmp");
        try {
            try (FileOutputStream stream = new FileOutputStream(temporary.toFile());
                 DataOutputStream out = new DataOutputStream(stream)) {
                write(out, model);
                out.flush();
                stream.getChannel().force(true);
            }
            replace(temporary, path);
        } finally { Files.deleteIfExists(temporary); }
    }

    private static void write(DataOutput out, NeuroModel model) throws IOException {
        NeuroGRU network = model.network();
        out.writeInt(MAGIC);
        out.writeInt(VERSION);
        out.writeUTF(NeuroFeatures.ARCH);
        out.writeInt(network.inputs);
        out.writeInt(network.hidden);
        out.writeInt(network.dense);
        out.writeInt(NeuroFeatures.OUTPUTS);
        out.writeInt(model.reaction());
        out.writeBoolean(model.aimHead());
        out.writeInt(model.samples());
        out.writeDouble(model.validationNll());
        out.writeDouble(model.yawError());
        out.writeDouble(model.simulatedError());
        out.writeDouble(model.simulatedHitRate());
        out.writeFloat(model.logSigmaMin());
        out.writeFloat(model.logSigmaMax());
        floats(out, model.errorLimit());
        floats(out, model.inputMean());
        floats(out, model.inputDeviation());
        floats(out, model.outputMean());
        floats(out, model.outputDeviation());
        int[] intervals = model.attackIntervals();
        out.writeInt(intervals.length);
        for (int interval : intervals) out.writeInt(interval);
        out.writeInt(network.params.length);
        for (double value : network.params) {
            if (!Double.isFinite(value)) throw new IOException("В модели есть некорректные веса");
            out.writeDouble(value);
        }
    }

    public static NeuroModel loadModel(Path path) throws IOException {
        String name = path.getFileName().toString().replaceFirst("\\.model$", "");
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            if (in.readInt() != MAGIC)
                throw new IOException("Это не файл модели Neuro: " + path.getFileName());
            int version = in.readInt();
            if (version != VERSION)
                throw new IOException("Модель версии " + version + ", нужна " + VERSION
                    + " — переобучи: .neuro save <имя>");
            String arch = in.readUTF();
            if (!NeuroFeatures.ARCH.equals(arch))
                throw new IOException("Модель обучена под другую архитектуру (" + arch + ") — переобучи её");
            int inputs = in.readInt();
            int hidden = in.readInt();
            int dense = in.readInt();
            int outputs = in.readInt();
            if (inputs != NeuroFeatures.COUNT || outputs != NeuroFeatures.OUTPUTS)
                throw new IOException("Модель обучена под другой набор признаков (" + inputs
                    + "→" + outputs + ") — переобучи её");
            if (hidden <= 0 || hidden > 1_024 || dense <= 0 || dense > 1_024)
                throw new IOException("Повреждён размер сети в модели");
            int reaction = in.readInt();
            boolean aimHead = in.readBoolean();
            int samples = in.readInt();
            double validationNll = in.readDouble();
            double yawError = in.readDouble();
            double simulatedError = in.readDouble();
            double simulatedHitRate = in.readDouble();
            float logSigmaMin = in.readFloat();
            float logSigmaMax = in.readFloat();
            float[] errorLimit = floats(in, 2);
            float[] inputMean = floats(in, inputs);
            float[] inputDeviation = floats(in, inputs);
            float[] outputMean = floats(in, 2);
            float[] outputDeviation = floats(in, 2);
            int intervalCount = in.readInt();
            if (intervalCount < 0 || intervalCount > 100_000) throw new IOException("Повреждены интервалы ударов");
            int[] intervals = new int[intervalCount];
            for (int i = 0; i < intervalCount; i++) intervals[i] = in.readInt();
            int parameters = in.readInt();
            NeuroGRU network = new NeuroGRU(inputs, hidden, dense);
            if (parameters != network.params.length)
                throw new IOException("Повреждён файл модели: весов " + parameters
                    + ", ожидалось " + network.params.length);
            for (int i = 0; i < parameters; i++) {
                double value = in.readDouble();
                if (!Double.isFinite(value)) throw new IOException("Повреждены веса модели");
                network.params[i] = value;
            }
            if (in.read() != -1) throw new IOException("Лишние данные в файле модели");
            if (reaction < 0 || reaction > NeuroFeatures.IDLE_CAP) throw new IOException("Повреждена задержка реакции");
            if (samples < 1 || samples > MAX_SAMPLES || !Double.isFinite(validationNll))
                throw new IOException("Повреждены метаданные модели");
            return new NeuroModel(name, network, reaction, aimHead, inputMean, inputDeviation,
                outputMean, outputDeviation, errorLimit, logSigmaMin, logSigmaMax, intervals,
                samples, validationNll, yawError, simulatedError, simulatedHitRate);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Повреждён файл модели: " + ex.getMessage(), ex);
        }
    }

    private static void floats(DataOutput out, float[] values) throws IOException {
        out.writeInt(values == null ? 0 : values.length);
        if (values == null) return;
        for (float value : values) {
            if (!Float.isFinite(value)) throw new IOException("В модели есть некорректная нормализация");
            out.writeFloat(value);
        }
    }

    private static float[] floats(DataInput in, int expected) throws IOException {
        int length = in.readInt();
        if (length == 0) return null;
        if (length != expected) throw new IOException("Повреждена нормализация модели");
        float[] values = new float[length];
        for (int i = 0; i < length; i++) {
            values[i] = in.readFloat();
            if (!Float.isFinite(values[i])) throw new IOException("Повреждена нормализация модели");
        }
        return values;
    }
}
