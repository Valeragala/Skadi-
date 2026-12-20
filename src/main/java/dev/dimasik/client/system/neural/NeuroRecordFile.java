package dev.dimasik.client.system.neural;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Plain CSV of recorded ticks, so a recording stays readable and can be re-trained any time. */
public final class NeuroRecordFile {
    private static final String HEADER =
        "yaw,pitch,eyeX,eyeY,eyeZ,hasTarget,tgtX,tgtY,tgtZ,tgtHalfWidth,tgtHeight,attack";
    private static final int COLUMNS = 12;

    private NeuroRecordFile() {}

    public static void write(Path path, List<NeuroFrame> frames) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        try (BufferedWriter out = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            out.write(HEADER);
            out.newLine();
            for (NeuroFrame frame : frames) {
                out.write(String.format(Locale.ROOT, "%.5f,%.5f,%.4f,%.4f,%.4f,%d,%.4f,%.4f,%.4f,%.3f,%.3f,%d",
                    frame.yaw(), frame.pitch(), frame.eyeX(), frame.eyeY(), frame.eyeZ(),
                    frame.hasTarget() ? 1 : 0, frame.targetX(), frame.targetY(), frame.targetZ(),
                    frame.targetHalfWidth(), frame.targetHeight(), frame.attack() ? 1 : 0));
                out.newLine();
            }
        }
        NeuroData.replace(temporary, path);
    }

    public static List<NeuroFrame> read(Path path) throws IOException {
        List<NeuroFrame> frames = new ArrayList<>();
        try (BufferedReader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            in.readLine();
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] parts = line.split(",");
                if (parts.length < COLUMNS) continue;
                try {
                    frames.add(new NeuroFrame(
                        Float.parseFloat(parts[0]), Float.parseFloat(parts[1]),
                        Double.parseDouble(parts[2]), Double.parseDouble(parts[3]), Double.parseDouble(parts[4]),
                        "1".equals(parts[5]),
                        Double.parseDouble(parts[6]), Double.parseDouble(parts[7]), Double.parseDouble(parts[8]),
                        Float.parseFloat(parts[9]), Float.parseFloat(parts[10]),
                        "1".equals(parts[11])));
                } catch (NumberFormatException ex) {
                    throw new IOException("Повреждена запись " + path.getFileName() + ": " + line, ex);
                }
            }
        }
        return frames;
    }

    /** Line count without parsing, for status output on large recordings. */
    public static int count(Path path) throws IOException {
        if (!Files.isRegularFile(path)) return 0;
        try (BufferedReader in = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            int lines = 0;
            in.readLine();
            while (in.readLine() != null) lines++;
            return lines;
        }
    }
}
