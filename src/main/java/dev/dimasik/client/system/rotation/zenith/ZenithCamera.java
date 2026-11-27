package dev.dimasik.client.system.rotation.zenith;

import java.util.Random;

/** Stateful TestNerv variant 4, shared by both FunTime choices in Zenith. */
public final class ZenithCamera {
    private final BcCameraNet model;
    private final Random random;
    private final BcCameraNet.History history;
    private boolean hasPrevious, waitingForTarget = true;
    private double previousYaw, previousPitch;
    private int targetId = -1;
    private long tick, appliedTick = Long.MIN_VALUE;
    private double[] features;
    private float[] rotation;

    public ZenithCamera(BcCameraNet model, Random random) {
        this.model = model;
        this.random = random;
        this.history = model.createHistory();
    }

    public void tick(BcCameraNet.TickSample sample, int pressedKeys, double mouseStep, double holdFraction) {
        tick++;
        if (model.holdFraction >= 0) model.holdFraction = holdFraction;
        sample.validDelta = hasPrevious;
        if (hasPrevious) {
            sample.yawDelta = sample.yaw - previousYaw;
            sample.pitchDelta = sample.pitch - previousPitch;
            sample.validDelta = Math.abs(sample.yawDelta) <= 180.0;
        }
        previousYaw = sample.yaw;
        previousPitch = sample.pitch;
        hasPrevious = true;
        history.appendSample(sample);
        if (sample.targetId < 0) {
            waitingForTarget = true;
            features = null;
            rotation = null;
            return;
        }
        if (waitingForTarget || targetId != sample.targetId) history.resetRecurrentState();
        waitingForTarget = false;
        targetId = sample.targetId;
        if (appliedTick != tick - 1) history.resetRemainder();
        features = model.buildFeatures(history, mouseStep);
        double[] input = model.appendInputFeatures(features, pressedKeys);
        double[] delta;
        if (model.hasGuide()) delta = model.sampleWithGuide(history, features, input, mouseStep, random);
        else if (model.motionLimits != null) delta = model.sampleWithLimits(history, features, input, mouseStep, random);
        else if (model.maskGuard) delta = model.sampleMasked(history, features, input, mouseStep, random);
        else delta = model.sampleMotion(history, input, mouseStep, random);
        delta = model.applyGuard(features, delta[0], delta[1]);
        double[] step = BcCameraNet.quantizeMotion(history, delta[0], delta[1], mouseStep, sample.pitch);
        rotation = new float[]{(float)sample.yaw + (float)step[0],
                Math.clamp((float)sample.pitch + (float)step[1], -90f, 90f)};
    }

    float[] apply() {
        if (rotation != null) appliedTick = tick;
        return rotation;
    }

    int correctInput(KeyFixNet keys, int mask) {
        return keys != null && features != null && keys.shouldCorrect(features)
                ? keys.sampleInput(features, mask, random) : mask;
    }
}
