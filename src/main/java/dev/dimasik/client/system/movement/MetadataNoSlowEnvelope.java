package dev.dimasik.client.system.movement;

/**
 * Per-use strength envelope for the Metadata mode.
 *
 * <p>The gates (start delay, hurt pause, ground, movement) no longer switch the
 * multiplier instantly. They form a target, and the effective strength moves toward it
 * with a smoothstep attack/release, so the input multiplier never jumps in either
 * direction - including when a gate closes mid-use.
 *
 * <p>Minecraft-free and tick-driven: feed it {@code player.tickCount}; repeated calls
 * within the same tick return the same value.
 */
public final class MetadataNoSlowEnvelope {
    private float strength;
    private float from;
    private float target;
    private int transitionTicks;
    private int ticksDone;
    private int lastTick = Integer.MIN_VALUE;

    public void reset() {
        this.strength = 0.0F;
        this.from = 0.0F;
        this.target = 0.0F;
        this.transitionTicks = 0;
        this.ticksDone = 0;
        this.lastTick = Integer.MIN_VALUE;
    }

    /**
     * Keep the edges of a consumption action vanilla. The input hook skips stationary
     * ticks, so a resumed walk needs a fresh ramp even if the item is still in use.
     */
    public float updateFood(int tick, int elapsed, int remaining, float baseStrength, int attackTicks, int releaseTicks) {
        if (elapsed <= 1 || remaining <= 1 || baseStrength <= 0.0F) {
            reset();
            return 0.0F;
        }
        if (tick != this.lastTick && tick != this.lastTick + 1) {
            reset();
        }
        boolean active = remaining > Math.max(1, releaseTicks);
        return update(tick, active, baseStrength, attackTicks, releaseTicks);
    }

    /**
     * @param tick         current player tickCount, deduplicates calls inside one tick
     * @param gateOpen     whether the mode is allowed to act right now
     * @param baseStrength strength to reach while the gate is open, 0..1
     * @param attackTicks  ticks to ramp up, 0 = instant
     * @param releaseTicks ticks to fade back to vanilla, 0 = instant
     * @return effective strength for this tick
     */
    public float update(int tick, boolean gateOpen, float baseStrength, int attackTicks, int releaseTicks) {
        if (tick == this.lastTick) {
            return this.strength;
        }
        this.lastTick = tick;
        float goal = gateOpen ? Math.clamp(Float.isNaN(baseStrength) ? 0.0F : baseStrength, 0.0F, 1.0F) : 0.0F;
        if (goal != this.target) {
            // Re-anchor from the current value: a gate flicker bends the curve, never steps it.
            this.from = this.strength;
            this.target = goal;
            this.transitionTicks = Math.max(0, goal > this.strength ? attackTicks : releaseTicks);
            this.ticksDone = 0;
        }
        if (this.transitionTicks <= 0) {
            this.strength = this.target;
        } else if (this.ticksDone < this.transitionTicks) {
            this.ticksDone++;
            float progress = this.ticksDone / (float)this.transitionTicks;
            this.strength = this.from + (this.target - this.from) * MetadataNoSlow.ease(progress);
        } else {
            this.strength = this.target;
        }
        return this.strength;
    }

    public float strength() {
        return this.strength;
    }
}
