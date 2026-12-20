package dev.dimasik.client.system.neural.v2;

import java.nio.file.Files;
import java.nio.file.Path;

/** Consumes the model/probe produced by test_neurov2_new.py, not a mocked network. */
public final class NeuroNewInteropTest {
    public static void main(String[] args) throws Exception {
        Path fixture = Path.of(args.length == 0 ? "work/neurov2-new-training-check" : args[0]);
        if (NeuroV2Mode.fromLabel("New") != NeuroV2Mode.NEW2
                || !NeuroV2Mode.NEW2.directory(fixture).equals(fixture.resolve("new"))
                || !NeuroV2Mode.NEW3.directory(fixture).equals(fixture.resolve("new3"))
                || !NeuroV2Mode.OLD.directory(fixture).equals(fixture))
            throw new AssertionError("Profile mapping changed");
        for (var mode : NeuroV2Mode.values()) {
            if (NeuroV2Mode.fromLabel(mode.label) != mode || mode.learnsTiming() != (mode == NeuroV2Mode.NEW3))
                throw new AssertionError("Wrong mode " + mode);
            Path runtime = NeuroPythonTrainer.prepare(mode.directory(fixture.resolve("runtime-check")));
            String script = Files.readString(runtime.resolve(mode.trainer));
            if (script.contains("fit_timing(") != mode.learnsTiming()
                    || script.contains("reach_loss") != (mode == NeuroV2Mode.NEW2))
                throw new AssertionError("Wrong bundled trainer " + mode);
        }
        NeuroData.Model previous = NeuroData.loadModel(fixture.resolve("new2.model"));
        if (previous.timing() != null || previous.samples() != 1007) throw new AssertionError("New2 export changed");
        NeuroPythonTrainer.verifyProbe(previous, fixture.resolve("new2.probe"));
        NeuroData.Model model = NeuroData.loadModel(fixture.resolve("new.model"));
        if (model.network().inputs() != 24 || model.network().hidden() != 4 || model.samples() != 768)
            throw new AssertionError("Unexpected New training export metadata");
        double error = NeuroPythonTrainer.verifyProbe(model, fixture.resolve("compatibility.probe"));
        if (model.timing() != null) throw new AssertionError("Legacy labels were invented");
        NeuroData.Model timed = NeuroData.loadModel(fixture.resolve("timed.model"));
        if (timed.timing() == null) throw new AssertionError("Missing timing coefficients");
        error = Math.max(error, NeuroPythonTrainer.verifyProbe(timed, fixture.resolve("timed.probe")));
        Path timedCopy = fixture.resolve("timed-roundtrip.model");
        NeuroData.saveModel(timedCopy, timed);
        if (Files.mismatch(timedCopy, fixture.resolve("timed.model")) != -1)
            throw new AssertionError("Timing coefficients lost in native persistence");
        Path captures = Files.createTempDirectory(fixture, "recorded-");
        Path legacy = captures.resolve("absent.samples");
        for (boolean withAttacks : new boolean[]{false, true}) {
            try (var recorder = new NeuroFrameRecording(legacy, captures, withAttacks)) {
                recorder.append(new NeuroData.Sample(new float[22], 1f, -1f, true), 50_000_000L, 50_000_000L, true);
            }
            byte[] part = Files.readAllBytes(captures.resolve(withAttacks ? "part-00000002.frames" : "part-00000001.frames"));
            if (part[7] != (withAttacks ? 5 : 4) || part[16 + 24 * 4] != (withAttacks ? 3 : 1))
                throw new AssertionError("Recording format or flags changed");
        }
        if (NeuroFrameRecording.info(legacy, captures).count() != 2) throw new AssertionError("Mixed recordings unreadable");
        Path copy = fixture.resolve("java-roundtrip.model");
        NeuroData.saveModel(copy, model);
        if (!java.util.Arrays.equals(Files.readAllBytes(copy), Files.readAllBytes(fixture.resolve("new.model"))))
            throw new AssertionError("Native persistence changed New weights");
        if (!Files.readString(fixture.resolve("old.model")).equals("old model must remain untouched"))
            throw new AssertionError("Old isolation sentinel changed");
        var report = com.google.gson.JsonParser.parseString(Files.readString(fixture.resolve("metrics.json"))).getAsJsonObject();
        if (!report.get("objective").getAsString().equals("human_criteria_v1")) throw new AssertionError("Wrong New objective");
        var quantizer = new NeuroCountQuantizer(0.15);
        int yaw = 0, pitch = 0;
        for (int i = 0; i < 21; i++) {
            var counts = quantizer.step(0.075, -0.075, 0);
            yaw += counts.yaw(); pitch += counts.pitch();
        }
        if (yaw != 11 || pitch != -10) throw new AssertionError("Residual quantisation differs from Java/Python rounding");
        var bounded = new NeuroCountQuantizer(0.15).step(0, 3, 89.97);
        if (bounded.pitch() != 0) throw new AssertionError("Pitch limit introduced a fractional count");
        System.out.println("New learned-model Python/Java probe passed; max error=" + error + "; persistence and Old isolation passed");
    }
}
