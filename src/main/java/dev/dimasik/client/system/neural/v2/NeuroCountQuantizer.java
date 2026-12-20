package dev.dimasik.client.system.neural.v2;

/** New's native mouse-count output. Residuals are carried in counts, matching criteria.py. */
public final class NeuroCountQuantizer {
    public record Counts(int yaw, int pitch) { }
    private final double quantum;
    private double residualYaw, residualPitch;

    public NeuroCountQuantizer(double quantum) {
        if (!Double.isFinite(quantum) || quantum <= 0) throw new IllegalArgumentException("Invalid mouse quantum");
        this.quantum = quantum;
    }

    public Counts step(double yawDegrees, double pitchDegrees, double currentPitch) {
        if (!Double.isFinite(yawDegrees) || !Double.isFinite(pitchDegrees) || !Double.isFinite(currentPitch))
            throw new IllegalArgumentException("Invalid rotation");
        double x = yawDegrees / quantum + residualYaw, y = pitchDegrees / quantum + residualPitch;
        int qx = Math.toIntExact(Math.round(x)), qy = Math.toIntExact(Math.round(y));
        residualYaw = x - qx; residualPitch = y - qy;
        int bounded = (int)Math.clamp((double)qy, Math.ceil((-90 - currentPitch) / quantum - 1e-9),
            Math.floor((90 - currentPitch) / quantum + 1e-9));
        if (bounded != qy) { qy = bounded; residualPitch = 0; }
        return new Counts(qx, qy);
    }
}
