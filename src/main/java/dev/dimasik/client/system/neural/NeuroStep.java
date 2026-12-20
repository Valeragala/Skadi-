package dev.dimasik.client.system.neural;

/**
 * Turns the predicted distribution into the step actually applied this tick.
 *
 * <p>The mean is kept on the side of the error the player would move towards, bounded above so a
 * single tick never flies past the target and bounded below so the aim is allowed to drift back a
 * little. The sampled part is the model's own standard deviation, capped by how far the aim still
 * has to travel, scaled by the user's noise setting. Nothing here re-centres on the hitbox: that
 * would replace the learned behaviour with a classic aim controller.
 */
public final class NeuroStep {
    private static final float MIN_PROGRESS = 0.25F;
    private static final float MAX_OVERSHOOT = 1.2F;
    private static final float SLACK = 1.5F;
    private static final float SIGMA_BASE = 0.6F;
    private static final float SIGMA_PER_DEGREE = 0.25F;
    private static final float IDLE_SIGMA_DEGREES = 5.0F;

    private NeuroStep() {}

    public static float blend(float mean, float sigma, double noise, float gain,
                              float error, float tolerance, boolean hasTarget) {
        float magnitude = Math.abs(error);
        float step;
        if (!hasTarget) {
            step = clamp(mean, -IDLE_SIGMA_DEGREES, IDLE_SIGMA_DEGREES);
        } else if (magnitude < 1.0E-4F) {
            step = clamp(mean, -SLACK, SLACK);
        } else {
            float sign = Math.signum(error);
            float along = mean * sign;
            along = magnitude > tolerance ? Math.max(along, MIN_PROGRESS * magnitude) : Math.max(along, -SLACK);
            along = Math.min(along, MAX_OVERSHOOT * magnitude + SLACK);
            step = along * sign;
        }
        float cap = SIGMA_BASE + SIGMA_PER_DEGREE * (hasTarget ? magnitude : IDLE_SIGMA_DEGREES);
        return step + (float)(noise * Math.min(sigma, cap) * gain);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
