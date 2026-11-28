package dev.dimasik.client.system.neural.v2;

/**
 * Pairs an observed state with the following frame's manual movement, never across a discontinuity.
 *
 * <p>The feature vector for the current state needs the movement that just happened (previous
 * yaw/pitch step), so the caller supplies a builder that receives those two values. A sample is
 * marked as a sequence start whenever the previous state was not successfully paired, which lets
 * the trainer reset the GRU hidden state at exactly the places the live model also resets it.
 */
public final class NeuroCaptureSequence {
    public static final long MAX_GAP_NANOS = 250_000_000L;
    @FunctionalInterface
    public interface FeatureBuilder {
        float[] build(float previousYawStep, float previousPitchStep);
    }

    private Object world, target;
    private int observation = Integer.MIN_VALUE;
    private long time;
    private float yaw, pitch;
    private float[] pending;
    private boolean pendingStart = true;

    public void reset() {
        world = target = null;
        observation = Integer.MIN_VALUE;
        pending = null;
        pendingStart = true;
        time = 0;
    }

    public NeuroData.Sample observe(Object world, Object target, int observation, long time, float yaw, float pitch,
                                    FeatureBuilder builder) {
        if (!Float.isFinite(yaw) || !Float.isFinite(pitch)) {
            reset();
            return null;
        }
        if (this.world == world && this.target == target && this.observation == observation) return null;

        boolean continuous = this.world == world && this.target == target && observation == this.observation + 1
            && time > this.time && time - this.time < MAX_GAP_NANOS && pending != null;
        NeuroData.Sample sample = null;
        float dy = 0.0F, dp = 0.0F;
        if (continuous) {
            dy = NeuroData.wrap(yaw - this.yaw);
            dp = pitch - this.pitch;
            if (Math.abs(dy) <= 90 && Math.abs(dp) <= 60) {
                sample = new NeuroData.Sample(pending, dy, dp, pendingStart);
            } else {
                dy = 0.0F;
                dp = 0.0F;
            }
        }

        float[] input = builder.build(dy, dp);
        if (input == null || input.length != NeuroData.INPUTS) {
            reset();
            return null;
        }
        for (float value : input) {
            if (!Float.isFinite(value)) {
                reset();
                return null;
            }
        }
        pending = input;
        pendingStart = sample == null;
        this.world = world;
        this.target = target;
        this.observation = observation;
        this.time = time;
        this.yaw = yaw;
        this.pitch = pitch;
        return sample;
    }
}
