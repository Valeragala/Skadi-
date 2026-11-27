package dev.dimasik.client.system.neural;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

/** Compares an exported PyTorch model against native recurrent inference, including state resets. */
public final class NeuroPythonInteropTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Expected model and probe paths");
        NeuroData.Model model = NeuroData.loadModel(Path.of(args[0]));
        double maxError = 0;
        try (var in = new DataInputStream(Files.newInputStream(Path.of(args[1])))) {
            int ticks = in.readInt(), hidden = in.readInt();
            if (hidden != model.network().hidden() || ticks != 24) throw new AssertionError("Probe dimensions");
            double[] state = new double[hidden];
            for (int tick = 0; tick < ticks; tick++) {
                if (in.readBoolean()) Arrays.fill(state, 0);
                float[] input = new float[NeuroData.INPUTS];
                for (int i = 0; i < input.length; i++) input[i] = in.readFloat();
                double[] actual = model.network().forward(input, state);
                for (double value : actual) maxError = Math.max(maxError, Math.abs(value - in.readDouble()));
                for (double value : state) maxError = Math.max(maxError, Math.abs(value - in.readDouble()));
            }
            if (in.read() != -1) throw new AssertionError("Unexpected probe tail");
        }
        if (!Double.isFinite(maxError) || maxError > 1e-9)
            throw new AssertionError("Python/Java recurrent mismatch: " + maxError);
        System.out.println("Python/Java predictions and hidden states agree; max error=" + maxError);
    }
}
