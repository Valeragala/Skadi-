package dev.dimasik.client.system.neural;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Turns raw recordings into training sequences.
 *
 * <p>Only stretches of real fighting survive: both ticks must have a target, the camera must not
 * teleport, the target and the player must not jump more than a few blocks between ticks, and the
 * target has to be roughly in front of the player. Long motionless stretches are dropped as well —
 * a player standing still with the crosshair parked on someone teaches the network to do nothing.
 *
 * <p>The gaps between the player's own hits are collected too, so the clicker can later reproduce
 * the recorded rhythm instead of a fixed CPS.
 */
public final class NeuroDataset {
    /** Ticks per training window, and the warm-up length used before each window. */
    public static final int WINDOW = 48;
    public static final int MIN_WINDOW = 8;
    /** Every fifth window is held back for validation. */
    public static final int VALIDATION_EVERY = 5;

    private static final float MAX_STEP_DEGREES = 90.0F;
    private static final double MAX_JUMP_BLOCKS = 4.0;
    private static final float MAX_OFF_AXIS_DEGREES = 75.0F;
    private static final int STATIC_RUN_TICKS = 20;
    private static final int MIN_ATTACK_INTERVAL = 9;
    private static final int MAX_ATTACK_INTERVAL = 40;

    private NeuroDataset() {}

    /** One continuous stretch of fighting: per-tick features and the step the player then made. */
    public record Sequence(float[][] inputs, float[][] targets) {}

    /** A slice of a normalised sequence; ticks before {@code start} only warm the hidden state. */
    public record Window(double[][] inputs, double[][] targets, int start, int end) {}

    public record Built(List<Sequence> sequences, List<Integer> attackIntervals,
                        int samples, int staticTicks) {}

    public static Built build(List<List<NeuroFrame>> records) {
        List<Sequence> sequences = new ArrayList<>();
        List<Integer> intervals = new ArrayList<>();
        int samples = 0;
        int staticTicks = 0;

        for (List<NeuroFrame> frames : records) {
            int n = frames.size();
            if (n < 2) continue;
            boolean[] usable = new boolean[n - 1];
            boolean[] moving = new boolean[n - 1];

            for (int i = 0; i < n - 1; i++) {
                NeuroFrame a = frames.get(i);
                NeuroFrame b = frames.get(i + 1);
                float yawStep = NeuroFeatures.wrap(b.yaw() - a.yaw());
                float pitchStep = b.pitch() - a.pitch();
                usable[i] = a.hasTarget() && b.hasTarget()
                    && Math.abs(yawStep) <= MAX_STEP_DEGREES && Math.abs(pitchStep) <= MAX_STEP_DEGREES
                    && NeuroFeatures.distance(a.targetX(), a.targetY(), a.targetZ(),
                        b.targetX(), b.targetY(), b.targetZ()) <= MAX_JUMP_BLOCKS
                    && NeuroFeatures.distance(a.eyeX(), a.eyeY(), a.eyeZ(),
                        b.eyeX(), b.eyeY(), b.eyeZ()) <= MAX_JUMP_BLOCKS;
                moving[i] = Math.abs(yawStep) > 1.0E-4F || Math.abs(pitchStep) > 1.0E-4F;
                if (usable[i]) {
                    float[] angles = NeuroFeatures.angles(a.eyeX(), a.eyeY(), a.eyeZ(),
                        a.targetX(), a.targetY(), a.targetZ());
                    usable[i] = Math.abs(NeuroFeatures.wrap(angles[0] - a.yaw())) <= MAX_OFF_AXIS_DEGREES;
                }
            }

            for (int i = 0; i < n - 1; ) {
                if (usable[i] && !moving[i]) {
                    int end = i;
                    while (end < n - 1 && usable[end] && !moving[end]) end++;
                    if (end - i >= STATIC_RUN_TICKS) {
                        Arrays.fill(usable, i, end, false);
                        staticTicks += end - i;
                    }
                    i = end;
                } else {
                    i++;
                }
            }

            int[] sinceAttack = new int[n];
            int lastAttack = -NeuroFeatures.IDLE_CAP;
            int lastHitOnTarget = -1;
            for (int i = 0; i < n; i++) {
                NeuroFrame frame = frames.get(i);
                if (frame.attack()) {
                    if (frame.hasTarget() && lastHitOnTarget >= 0) {
                        int gap = i - lastHitOnTarget;
                        if (gap >= MIN_ATTACK_INTERVAL && gap <= MAX_ATTACK_INTERVAL) intervals.add(gap);
                    }
                    lastHitOnTarget = frame.hasTarget() ? i : -1;
                    lastAttack = i;
                }
                sinceAttack[i] = i - lastAttack;
            }

            for (int i = 0; i < n - 1; ) {
                if (!usable[i]) {
                    i++;
                    continue;
                }
                int end = i;
                while (end < n - 1 && usable[end]) end++;
                if (end - i >= MIN_WINDOW) {
                    sequences.add(sequence(frames, i, end - i, sinceAttack));
                    samples += end - i;
                }
                i = end;
            }
        }
        return new Built(sequences, intervals, samples, staticTicks);
    }

    /**
     * Features for one stretch. The target position is read {@link NeuroFeatures#REACTION_TICKS}
     * ticks late against the eye position of the current tick, which is what the player was
     * actually reacting to; the label is the step they made into the next tick.
     */
    private static Sequence sequence(List<NeuroFrame> frames, int start, int length, int[] sinceAttack) {
        int delay = NeuroFeatures.REACTION_TICKS;
        float[][] inputs = new float[length][];
        float[][] targets = new float[length][2];
        for (int t = 0; t < length; t++) {
            int index = start + t;
            NeuroFrame frame = frames.get(index);
            NeuroFrame after = frames.get(index + 1);
            boolean reacted = t >= delay;
            float yawError = 0.0F, pitchError = 0.0F, yawDelta = 0.0F, pitchDelta = 0.0F;
            float distance = 0.0F, halfAngle = 0.0F;
            if (reacted) {
                NeuroFrame seen = frames.get(index - delay);
                double aimY = seen.headY();
                float[] angles = NeuroFeatures.angles(frame.eyeX(), frame.eyeY(), frame.eyeZ(),
                    seen.targetX(), aimY, seen.targetZ());
                yawError = NeuroFeatures.wrap(angles[0] - frame.yaw());
                pitchError = angles[1] - frame.pitch();
                distance = (float)NeuroFeatures.distance(frame.eyeX(), frame.eyeY(), frame.eyeZ(),
                    seen.targetX(), aimY, seen.targetZ());
                halfAngle = NeuroFeatures.halfAngle(seen.targetHalfWidth(), distance);
                if (t >= delay + 1) {
                    NeuroFrame earlier = frames.get(index - delay - 1);
                    float[] before = NeuroFeatures.angles(frame.eyeX(), frame.eyeY(), frame.eyeZ(),
                        earlier.targetX(), earlier.headY(), earlier.targetZ());
                    yawDelta = NeuroFeatures.wrap(angles[0] - before[0]);
                    pitchDelta = angles[1] - before[1];
                }
            }
            inputs[t] = NeuroFeatures.vector(yawError, pitchError, yawDelta, pitchDelta,
                distance, halfAngle, sinceAttack[index], reacted);
            targets[t][0] = NeuroFeatures.wrap(after.yaw() - frame.yaw());
            targets[t][1] = after.pitch() - frame.pitch();
        }
        return new Sequence(inputs, targets);
    }
}
