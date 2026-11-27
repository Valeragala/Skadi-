package dev.dimasik.client.system.rotation.zenith;

/** Zenith pauses attack decisions for three target ticks after a server correction. */
public final class ZenithAttackDelay {
    private int remaining;
    private boolean blocked;

    public void onCorrection() {
        remaining = 3;
        blocked = true;
    }

    public void tick(boolean hasTarget) {
        blocked = hasTarget && remaining > 0;
        if (blocked) remaining--;
    }

    public boolean blocksAttack() {
        return blocked || remaining > 0;
    }

    public void reset() {
        remaining = 0;
        blocked = false;
    }
}
