package dev.dimasik.client.system.neural.v2;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Associates a trained model with the recording used to produce it. */
public final class NeuroSources {
    private NeuroSources() {}

    public static void write(Path directory, String model, String source) throws IOException {
        model = NeuroData.profile(model);
        source = NeuroData.profile(source);
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, "neuro-source-", ".tmp");
        try {
            Files.writeString(temporary, source);
            NeuroData.replace(temporary, directory.resolve(model + ".source"));
        } finally { Files.deleteIfExists(temporary); }
    }

    public static String read(Path directory, String model) throws IOException {
        model = NeuroData.profile(model);
        Path mapping = directory.resolve(model + ".source");
        if (Files.exists(mapping)) {
            try { return NeuroData.profile(Files.readString(mapping).trim()); }
            catch (IllegalArgumentException ex) { throw new IOException("Повреждена связь модели с записью: " + mapping, ex); }
        }
        return null;
    }
}
