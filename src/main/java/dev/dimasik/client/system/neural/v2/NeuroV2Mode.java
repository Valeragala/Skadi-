package dev.dimasik.client.system.neural.v2;

import java.nio.file.Path;
import java.util.Locale;

/** New2 keeps the original New profile directory and training entry point. */
public enum NeuroV2Mode {
    OLD("Old", "", "train.py"),
    NEW2("New2", "new", "train_new.py"),
    NEW3("New3", "new3", "train_new3.py");

    public final String label;
    public final String command;
    final String trainer;
    private final String folder;

    NeuroV2Mode(String label, String folder, String trainer) {
        this.label = label;
        this.command = label.toLowerCase(Locale.ROOT);
        this.folder = folder;
        this.trainer = trainer;
    }

    public static NeuroV2Mode fromLabel(String name) {
        if ("New".equalsIgnoreCase(name) || NEW2.label.equalsIgnoreCase(name)) return NEW2;
        return NEW3.label.equalsIgnoreCase(name) ? NEW3 : OLD;
    }

    Path directory(Path root) { return root.resolve(folder); }
    public boolean usesCriteria() { return this != OLD; }
    public boolean learnsTiming() { return this == NEW3; }
}
