package dev.dimasik.client.system.neural;

/**
 * One recorded client tick of raw state, exactly as the player saw it.
 *
 * <p>Nothing is pre-processed here: the recorder stores where the camera looked, where the eyes
 * were and where the target hitbox was. Features and labels are derived later, at training time,
 * so the feature layout can change without throwing away recordings.
 */
public record NeuroFrame(float yaw, float pitch,
                         double eyeX, double eyeY, double eyeZ,
                         boolean hasTarget,
                         double targetX, double targetY, double targetZ,
                         float targetHalfWidth, float targetHeight,
                         boolean attack) {

    /** Aim anchor used for training: the upper part of the hitbox, where a human actually aims. */
    public static final float HEAD_ANCHOR = 0.4F;

    public double headY() {
        return targetY + targetHeight * HEAD_ANCHOR;
    }
}
