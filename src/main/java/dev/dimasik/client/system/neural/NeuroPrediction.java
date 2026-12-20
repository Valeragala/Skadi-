package dev.dimasik.client.system.neural;

/** One tick of model output: the mean yaw/pitch step and its standard deviation, in degrees. */
public record NeuroPrediction(float yawMean, float pitchMean, float yawSigma, float pitchSigma) {

    public boolean valid() {
        return Float.isFinite(yawMean) && Float.isFinite(pitchMean)
            && Float.isFinite(yawSigma) && Float.isFinite(pitchSigma)
            && yawSigma >= 0.0F && pitchSigma >= 0.0F;
    }
}
