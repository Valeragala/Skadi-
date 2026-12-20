package dev.dimasik.client.system.neural;

/** What one training run measured, for the chat report. */
public record NeuroTrainingResult(int samples, int staticTicks, int windows, int validationWindows,
                                  int epochs, double validationNll, double yawError,
                                  int attackIntervals, double simulatedError, double simulatedHitRate) {}
