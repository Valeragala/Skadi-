package dev.dimasik.client.system.neural.v2;

/** Bounded yaw catch-up when a sampled step would leave a moving target far off-centre. */
public final class NeuroTracking {
    private static final float DEAD_ZONE = 6.0F;
    private static final float ERROR_GAIN = 0.45F;
    private static final float MOTION_GAIN = 0.35F;
    private static final float MAX_YAW_STEP = 40.0F;

    private NeuroTracking() {}

    /** The caller supplies the shortest yaw error and target angular movement in degrees per tick. */
    public static float catchUpYaw(float sampledStep, float yawError, float targetYawMovement) {
        float error = wrap(yawError);
        float magnitude = Math.abs(error);
        if (magnitude <= DEAD_ZONE) return sampledStep;
        float required = (magnitude - DEAD_ZONE) * ERROR_GAIN
            + Math.abs(wrap(targetYawMovement)) * MOTION_GAIN;
        required = Math.min(Math.min(required, magnitude), MAX_YAW_STEP);
        return error > 0.0F ? Math.max(sampledStep, required) : Math.min(sampledStep, -required);
    }

    private static float wrap(float angle) {
        float wrapped = angle % 360.0F;
        if (wrapped >= 180.0F) wrapped -= 360.0F;
        if (wrapped < -180.0F) wrapped += 360.0F;
        return wrapped;
    }
}
