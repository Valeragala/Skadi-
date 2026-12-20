package dev.dimasik.client.system.neural.v2;

import java.io.IOException;
import java.io.DataInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.List;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Optional offline Python training. Runtime inference remains in NeuroGRU, without a Python server. */
public final class NeuroPythonTrainer {
    private static final List<String> RESOURCES = List.of("train.py", "train_new.py", "criteria.py",
            "train_new3.py", "criteria3.py", "requirements.txt", "setup.ps1");
    private NeuroPythonTrainer() {}

    public static Path prepare(Path directory) throws IOException {
        Path runtime = directory.toAbsolutePath().resolve("python");
        Files.createDirectories(runtime);
        for (String name : RESOURCES) {
            try (var stream = NeuroPythonTrainer.class.getResourceAsStream("/assets/dimasik/neurov2/python/" + name)) {
                if (stream == null) throw new IOException("В JAR отсутствует Python-тренер: " + name);
                Path temporary = Files.createTempFile(runtime, "bundle-", ".tmp");
                try {
                    Files.copy(stream, temporary, StandardCopyOption.REPLACE_EXISTING);
                    NeuroData.replace(temporary, runtime.resolve(name));
                } finally { Files.deleteIfExists(temporary); }
            }
        }
        return runtime;
    }

    private static Path executable(Path runtime) {
        String configured = System.getProperty("skadi.neurov2.python");
        if (configured != null && !configured.isBlank()) return Path.of(configured).toAbsolutePath();
        String relative = System.getProperty("os.name", "").startsWith("Windows") ? ".venv/Scripts/python.exe" : ".venv/bin/python";
        Path local = runtime.resolve(relative);
        // Both versions can reuse PyTorch without mixing their jobs or weights.
        if (!Files.isRegularFile(local) && List.of("new", "new3").contains(runtime.getParent().getFileName().toString())) {
            Path shared = runtime.getParent().getParent().resolve("python").resolve(relative);
            if (Files.isRegularFile(shared)) return shared;
        }
        return local;
    }

    public static Path pythonExecutable(Path runtime) { return executable(runtime); }

    public static boolean isInstalled(Path runtime) { return Files.isRegularFile(executable(runtime)); }

    private static String latestMessage(Path log) throws IOException {
        if (!Files.exists(log) || Files.size(log) > 256_000) return "";
        String latest = "";
        // A progress write can be observed mid-UTF-8 character; decode partial bytes leniently.
        for (String line : new String(Files.readAllBytes(log), StandardCharsets.UTF_8).split("\\R"))
            if (line.startsWith("NEURO ")) latest = line.substring(6);
        return latest.length() > 400 ? latest.substring(0, 400) : latest;
    }

    static double verifyProbe(NeuroData.Model model, Path probe) throws IOException {
        double maxError = 0;
        try (var in = new DataInputStream(Files.newInputStream(probe))) {
            int ticks = in.readInt(), hidden = in.readInt();
            if (ticks != 24 || hidden != model.network().hidden())
                throw new IOException("Несовместимые размеры проверочного прогноза Python");
            double[] state = new double[hidden];
            for (int tick = 0; tick < ticks; tick++) {
                if (in.readBoolean()) Arrays.fill(state, 0);
                float[] input = new float[model.network().inputs()];
                for (int i = 0; i < input.length; i++) input[i] = in.readFloat();
                double[] actual = model.network().forward(input, state);
                for (double value : actual) maxError = Math.max(maxError, Math.abs(value - in.readDouble()));
                for (double value : state) maxError = Math.max(maxError, Math.abs(value - in.readDouble()));
                if (model.timing() != null)
                    maxError = Math.max(maxError, Math.abs(model.timing().score(state, input, tick) - in.readDouble()));
            }
            for (double input : new double[] {-10.0, -4.0, -0.5, 0.0, 2.0})
                maxError = Math.max(maxError, Math.abs(NeuroGRU.sigma(input) - in.readDouble()));
            if (in.read() != -1) throw new IOException("Лишние данные проверочного прогноза Python");
        }
        if (!Double.isFinite(maxError) || maxError > 1e-9)
            throw new IOException("Прогнозы Python и Java не совпадают: " + maxError);
        return maxError;
    }

    public static NeuroData.Model train(Path directory, Path samples, Consumer<String> progress) throws IOException {
        return run(directory, samples, progress, false);
    }

    public static void validateRecording(Path directory, Path samples, Consumer<String> progress) throws IOException {
        run(directory, samples, progress, true);
    }

    private static NeuroData.Model run(Path directory, Path samples, Consumer<String> progress, boolean validateOnly) throws IOException {
        return run(directory, samples, progress, validateOnly, NeuroV2Mode.OLD, 0.15);
    }

    static NeuroData.Model run(Path directory, Path samples, Consumer<String> progress, boolean validateOnly, NeuroV2Mode mode, double quantum) throws IOException {
        boolean newCriteria = mode.usesCriteria();
        Path runtime = prepare(directory);
        Path python = executable(runtime);
        Path job = Files.createTempDirectory(directory.toAbsolutePath(), "python-job-");
        Path candidate = job.resolve("candidate.model"), log = job.resolve("training.log");
        Process process = null;
        try {
            if (!Files.isRegularFile(python)) {
                if (!System.getProperty("os.name", "").startsWith("Windows"))
                    throw new IOException("Python не подготовлен: " + runtime);
                progress.accept("Подготовка Python/PyTorch; при первой установке нужен интернет.");
                Path setupLog = job.resolve("setup.log");
                process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "BYPASS",
                    "-File", runtime.resolve("setup.ps1").toString()).directory(runtime.toFile())
                    .redirectErrorStream(true).redirectOutput(setupLog.toFile()).start();
                if (!process.waitFor(30, TimeUnit.MINUTES) || process.exitValue() != 0 || !Files.isRegularFile(python))
                    throw new IOException("Не удалось подготовить Python/PyTorch; лог: " + setupLog);
                process = null;
            }
            ProcessBuilder builder = new ProcessBuilder(python.toString(), "-u", runtime.resolve(mode.trainer).toString(),
                "--samples", samples.toAbsolutePath().toString(), "--output", candidate.toString(),
                "--report", job.resolve("report.json").toString(),
                "--probe", job.resolve("compatibility.probe").toString(),
                "--patience", System.getProperty("skadi.neurov2.patience", "50"),
                "--threads", System.getProperty("skadi.neurov2.threads", "4"),
                "--device", System.getProperty("skadi.neurov2.device", "cpu"),
                "--inputs", Integer.toString(NeuroData.INPUTS),
                "--min-samples", Integer.toString(newCriteria ? 256 : NeuroData.MIN_SAMPLES));
            if (newCriteria) { builder.command().add("--quantum"); builder.command().add(Double.toString(quantum)); }
            if (validateOnly) builder.command().add("--validate-only");
            builder.directory(runtime.toFile());
            builder.environment().put("PYTHONIOENCODING", "utf-8");
            builder.redirectErrorStream(true).redirectOutput(log.toFile());
            process = builder.start();
            long lastProgress = System.nanoTime(), lastSize = -1;
            String last = "";
            while (true) {
                boolean finished = process.waitFor(1, TimeUnit.SECONDS);
                long logSize = Files.size(log);
                if (logSize != lastSize) {
                    lastProgress = System.nanoTime();
                    lastSize = logSize;
                }
                String next = latestMessage(log);
                if (!next.isEmpty() && !next.equals(last)) {
                    progress.accept("Python: " + next);
                    last = next;
                }
                if (finished) break;
                if (System.nanoTime() - lastProgress >= TimeUnit.MINUTES.toNanos(30))
                    throw new IOException("Python: 30 минут без прогресса; лог: " + log);
            }
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            if (process.exitValue() != 0)
                throw new IOException("Python завершился с ошибкой. " + last + " | Лог: " + log);
            if (validateOnly) return null;
            // The active profile is published by NeuroTraining only after this native validation succeeds.
            NeuroData.Model model = NeuroData.loadModel(candidate);
            double probeError = verifyProbe(model, job.resolve("compatibility.probe"));
            progress.accept("Probe Python/Java OK: max error=" + probeError + " (limit 1e-9)");
            if (newCriteria) {
                Path temporary = Files.createTempFile(directory, "new-report-", ".tmp");
                try {
                    Files.copy(job.resolve("report.json"), temporary, StandardCopyOption.REPLACE_EXISTING);
                    NeuroData.replace(temporary, directory.resolve("last-new-report.json"));
                } finally { Files.deleteIfExists(temporary); }
            }
            return model;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Обучение Python прервано", ex);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
                // Reap before removing its candidate. Log/report remain for diagnostics.
                boolean interrupted = Thread.interrupted();
                try { process.onExit().get(5, TimeUnit.SECONDS); }
                catch (InterruptedException ex) { interrupted = true; }
                catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException ignored) {}
                finally { if (interrupted) Thread.currentThread().interrupt(); }
            }
            Files.deleteIfExists(candidate);
        }
    }
}
