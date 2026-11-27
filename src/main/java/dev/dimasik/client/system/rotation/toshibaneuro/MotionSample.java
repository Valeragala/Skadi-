package dev.dimasik.client.system.rotation.toshibaneuro;

public record MotionSample(float yawVelocity, float pitchVelocity, int component, float probability, boolean stopped) {
}
