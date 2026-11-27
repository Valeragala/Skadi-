package dev.dimasik.client.system.neural;

import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Opt-in integration checks; requires an installed PyTorch environment, never downloads packages. */
public final class NeuroPythonProcessTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected Python executable");
        Path python = Path.of(args[0]).toAbsolutePath();
        if (!Files.isRegularFile(python)) throw new AssertionError("Install the Python environment first: " + python);
        Process unit = new ProcessBuilder(python.toString(), "-m", "unittest", "discover", "-s",
            "work/verification-sources/neuroVerification/python", "-v").inheritIO().start();
        if (!unit.waitFor(60, TimeUnit.SECONDS)) { unit.destroyForcibly(); throw new AssertionError("Python unit timeout"); }
        if (unit.exitValue() != 0) throw new AssertionError("Python unit checks failed");
        Path root = Path.of("build/neuro-python-tests");
        Files.createDirectories(root);
        Path directory = Files.createTempDirectory(root, "process with spaces-");
        String previous = System.getProperty("skadi.neuro.python");
        try {
            System.clearProperty("skadi.neuro.python");
            Path runtime = NeuroPythonTrainer.prepare(directory);
            if (NeuroPythonTrainer.isInstalled(runtime)) throw new AssertionError("Missing runtime reported installed");
            System.setProperty("skadi.neuro.python", python.toString());
            Path samples = directory.resolve("manual.samples");
            record(samples, 500);
            Path frames = directory.resolve("manual.frames");
            try (var recorder = new NeuroFrameRecording(samples, frames)) {
                for (int i = 0; i < 1800; i++) {
                    int step = i / 2;
                    float[] x = new float[NeuroData.INPUTS];
                    x[0] = (float)Math.sin(step * .13) * .6f;
                    x[1] = (float)Math.cos(step * .17) * .4f;
                    x[6] = .4f;
                    long now = i * 25_000_000L + (i >= 800 ? NeuroFrameRecording.PART : 0);
                    recorder.append(new NeuroData.Sample(x, x[0] * 10, x[1] * 6, i % 200 == 0), 25_000_000L, now);
                }
            }
            var info = NeuroFrameRecording.info(samples, frames);
            if (info.count() != 2300 || info.nanos() != 1400 * NeuroFrameRecording.TICK
                    || !Files.exists(frames.resolve("part-00000002.frames")))
                throw new AssertionError("Multi-part FPS capture or legacy duration lost");
            Path active = directory.resolve("previous.model");
            byte[] marker = {4, 3, 2, 1};
            Files.write(active, marker);
            NeuroData.Model result = NeuroPythonTrainer.train(directory, frames, System.out::println);
            if (result.samples() != 1400 || result.validationError() >= -2)
                throw new AssertionError("Python training did not learn the synthetic recording");
            if (!Arrays.equals(Files.readAllBytes(active), marker)) throw new AssertionError("Previous model modified");
            Path probe;
            try (var files = Files.walk(directory)) {
                probe = files.filter(p -> p.getFileName().toString().equals("compatibility.probe"))
                    .findFirst().orElseThrow();
            }
            String report = Files.readString(probe.resolveSibling("report.json"));
            var resultReport = com.google.gson.JsonParser.parseString(report).getAsJsonObject();
            var history = resultReport.getAsJsonArray("history");
            if (history.size() != 1000) throw new AssertionError("Expected 1000 training epochs");
            var best = history.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject)
                .min(java.util.Comparator.comparingDouble(row -> row.get("nll").getAsDouble())).orElseThrow();
            if (best.get("epoch").getAsInt() != resultReport.get("best_epoch").getAsInt()
                    || best.get("nll").getAsDouble() != result.validationError())
                throw new AssertionError("Exported checkpoint does not match the best validation epoch");
            byte[] corrupt = Files.readAllBytes(probe);
            java.nio.ByteBuffer.wrap(corrupt).putDouble(8 + 1 + 16 * 4, Double.NaN);
            Path corruptProbe = directory.resolve("corrupt.probe");
            Files.write(corruptProbe, corrupt);
            try {
                NeuroPythonTrainer.verifyProbe(result, corruptProbe);
                throw new AssertionError("Corrupt exported predictions accepted");
            } catch (IOException expected) {
                if (!expected.getMessage().contains("не совпадают")) throw expected;
            }

            Path invalid = directory.resolve("invalid.samples");
            Files.write(invalid, new byte[16]);
            try {
                NeuroPythonTrainer.train(directory, invalid, message -> {});
                throw new AssertionError("Python failure was accepted");
            } catch (IOException expected) {
                if (!expected.getMessage().contains("Python завершился")) throw expected;
            }

            Path longer = directory.resolve("longer.samples");
            record(longer, 20000);
            CountDownLatch started = new CountDownLatch(1);
            AtomicReference<Throwable> outcome = new AtomicReference<>();
            Thread worker = new Thread(() -> {
                try {
                    NeuroPythonTrainer.train(directory, longer, message -> started.countDown());
                    outcome.set(new AssertionError("Interrupted training published a model"));
                } catch (Throwable ex) { outcome.set(ex); }
            });
            worker.start();
            boolean observed = started.await(30, TimeUnit.SECONDS);
            worker.interrupt();
            worker.join(10000);
            if (!observed || worker.isAlive()) throw new AssertionError("Python cancellation did not finish");
            if (!(outcome.get() instanceof IOException error) || !(error.getCause() instanceof InterruptedException))
                throw new AssertionError("Unexpected cancellation outcome", outcome.get());
            try (var files = Files.walk(directory)) {
                if (files.anyMatch(p -> p.getFileName().toString().equals("candidate.model")))
                    throw new AssertionError("Candidate was not cleaned up");
            }
            System.out.println("Python process checks passed: missing runtime, training, failure, cancellation, isolated publication.");
        } finally {
            if (previous == null) System.clearProperty("skadi.neuro.python");
            else System.setProperty("skadi.neuro.python", previous);
        }
    }

    private static void record(Path path, int count) throws IOException {
        try (var recorder = new NeuroData.Recorder(path)) {
            for (int i = 0; i < count; i++) {
                float[] x = new float[NeuroData.INPUTS];
                x[0] = (float)Math.sin(i * .13) * .6f;
                x[1] = (float)Math.cos(i * .17) * .4f;
                x[6] = .4f;
                recorder.append(new NeuroData.Sample(x, x[0] * 20, x[1] * 12, i % 100 == 0));
            }
        }
    }
}
