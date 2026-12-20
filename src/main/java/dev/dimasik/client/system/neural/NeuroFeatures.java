package dev.dimasik.client.system.neural;

/**
 * The feature layout shared by recording, training, the offline simulation and live aiming.
 *
 * <p>Eight values per tick. The target position is always read with a {@link #REACTION_TICKS}
 * delay: a human cannot react to the frame that is on screen right now, and feeding the network
 * the undelayed position is what makes a model look like an aimbot instead of a player.
 */
public final class NeuroFeatures {
    /** Architecture tag stored in every model file; an older tag is rejected instead of guessed. */
    public static final String ARCH = "gru-v2";
    /** Ticks of human reaction delay applied to the target position. */
    public static final int REACTION_TICKS = 3;
    public static final int COUNT = 8;
    /** muYaw, muPitch, logSigmaYaw, logSigmaPitch. */
    public static final int OUTPUTS = 4;
    /** Ticks since the last attack, saturated so a long peaceful stretch looks the same. */
    public static final int IDLE_CAP = 40;

    private NeuroFeatures() {}

    public static float[] vector(float yawError, float pitchError,
                                 float yawErrorDelta, float pitchErrorDelta,
                                 float distance, float halfAngle,
                                 int ticksSinceAttack, boolean hasTarget) {
        return new float[]{yawError, pitchError, yawErrorDelta, pitchErrorDelta,
            distance, halfAngle, Math.min(ticksSinceAttack, IDLE_CAP), hasTarget ? 1.0F : 0.0F};
    }

    /** Absolute yaw/pitch that points from the eye position straight at the given point. */
    public static float[] angles(double eyeX, double eyeY, double eyeZ,
                                 double targetX, double targetY, double targetZ) {
        double dx = targetX - eyeX;
        double dy = targetY - eyeY;
        double dz = targetZ - eyeZ;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        return new float[]{
            (float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0),
            (float)(-Math.toDegrees(Math.atan2(dy, horizontal)))
        };
    }

    public static float wrap(float degrees) {
        float wrapped = degrees % 360.0F;
        if (wrapped >= 180.0F) wrapped -= 360.0F;
        if (wrapped < -180.0F) wrapped += 360.0F;
        return wrapped;
    }

    /** Angular half-width of the hitbox at that distance: how much slack the aim has. */
    public static float halfAngle(double halfWidth, double distance) {
        return (float)Math.toDegrees(Math.atan2(halfWidth, Math.max(0.1, distance)));
    }

    public static double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x1 - x2, dy = y1 - y2, dz = z1 - z2;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
