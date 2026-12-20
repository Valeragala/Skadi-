package dev.dimasik.client.system.neural.v2;

import java.io.*;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;

/** Separate, bounded recording parts. Each row ends with cumulative active nanoseconds in this part. */
final class NeuroFrameRecording implements Closeable, Flushable {
    static final long TICK = 50_000_000L, PART = 120_000_000_000L;
    private static final int MAGIC = 0x534E4652, VERSION = 4, WITH_ATTACKS = 5;
    private static final int HEADER = 16, ROW = NeuroData.INPUTS * 4 + 17;
    record Info(long count, long nanos) {}

    private final Path directory;
    private final boolean withAttacks;
    private int nextPart;
    private DataOutputStream output;
    private long openedAt, flushedAt, partNanos, count, nanos;

    private static List<Path> parts(Path directory) throws IOException {
        if (!Files.exists(directory)) return List.of();
        try (var entries = Files.list(directory)) {
            return entries.filter(p -> p.getFileName().toString().matches("part-[0-9]{8}\\.frames"))
                .sorted().toList();
        }
    }

    static Info info(Path legacy, Path directory) throws IOException {
        long count = NeuroData.count(legacy), nanos = count * TICK;
        for (Path part : parts(directory)) {
            try (var file = new RandomAccessFile(part.toFile(), "r")) {
                if (file.length() == 0) continue;
                int magic = file.readInt(), version = file.readInt();
                if (magic != MAGIC || (version != VERSION && version != WITH_ATTACKS) || file.readInt() != NeuroData.INPUTS
                    || file.readInt() != NeuroData.OUTPUTS) throw new IOException("Несовместимый формат .frames: " + part);
                long rows = (file.length() - HEADER) / ROW;
                if (rows == 0) continue;
                file.seek(HEADER + rows * ROW - Long.BYTES);
                long duration = file.readLong();
                if (duration <= 0 || duration >= rows * NeuroCaptureSequence.MAX_GAP_NANOS)
                    throw new IOException("Invalid frame duration: " + part);
                count += rows;
                nanos += duration;
            }
        }
        return new Info(count, nanos);
    }

    NeuroFrameRecording(Path legacy, Path directory) throws IOException {
        this(legacy, directory, false);
    }

    NeuroFrameRecording(Path legacy, Path directory, boolean withAttacks) throws IOException {
        this.withAttacks = withAttacks;
        this.directory = Files.createDirectories(directory);
        // Reopening a v2 recording recovers an incomplete last row left by the older recorder.
        if (Files.isRegularFile(legacy)) {
            try (var recovered = new NeuroData.Recorder(legacy)) { /* closed before scanning parts */ }
        }
        Info previous = info(legacy, directory);
        count = previous.count();
        nanos = previous.nanos();
        List<Path> existing = parts(directory);
        nextPart = existing.isEmpty() ? 1 : 1 + Integer.parseInt(existing.getLast().getFileName().toString().substring(5, 13));
    }

    long count() { return count; }
    long nanos() { return nanos; }

    void append(NeuroData.Sample sample, long interval, long now) throws IOException {
        append(sample, interval, now, false);
    }

    void append(NeuroData.Sample sample, long interval, long now, boolean attack) throws IOException {
        if (interval <= 0 || interval >= NeuroCaptureSequence.MAX_GAP_NANOS)
            throw new IllegalArgumentException("Invalid frame interval");
        if (nanos + interval > NeuroData.MAX_SAMPLES * TICK)
            throw new IOException("Достигнут лимит профиля. Сохрани модель и начни новую запись.");
        if (output == null || now - openedAt >= PART) {
            close();
            Path path = directory.resolve(String.format(Locale.ROOT, "part-%08d.frames", nextPart++));
            output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(path, StandardOpenOption.CREATE_NEW)));
            output.writeInt(MAGIC);
            output.writeInt(withAttacks ? WITH_ATTACKS : VERSION);
            output.writeInt(NeuroData.INPUTS);
            output.writeInt(NeuroData.OUTPUTS);
            openedAt = flushedAt = now;
            partNanos = 0;
        }
        for (float feature : sample.input()) output.writeFloat(feature);
        output.writeFloat(sample.yaw());
        output.writeFloat(sample.pitch());
        int flags = partNanos == 0 || sample.sequenceStart() ? 1 : 0;
        output.writeByte(flags | (withAttacks && attack ? 2 : 0));
        output.writeLong(partNanos + interval);
        partNanos += interval;
        count++;
        nanos += interval;
        if (now - flushedAt >= 1_000_000_000L) {
            flush();
            flushedAt = now;
        }
    }

    @Override public void flush() throws IOException { if (output != null) output.flush(); }
    @Override public void close() throws IOException {
        if (output != null) {
            try { output.close(); } finally { output = null; }
        }
    }
}
