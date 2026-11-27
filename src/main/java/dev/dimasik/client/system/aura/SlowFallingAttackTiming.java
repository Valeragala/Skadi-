package dev.dimasik.client.system.aura;

/** Opens one attack opportunity after an actual, uncancelled descending movement. */
public final class SlowFallingAttackTiming {
    private double previousY = Double.NaN;
    private double drop;
    private int movementTick = -1;
    private boolean window;
    private boolean consumed;
    private int lastAttackTick = -1;

    public void beginMovement() {
        drop = 0.0;
        movementTick = -1;
        window = false;
        consumed = false;
    }

    public void position(double y, boolean onGround, int tick) {
        if (!onGround && movementTick == tick && y == previousY) return;
        drop = !onGround && Double.isFinite(previousY) && Double.isFinite(y) ? previousY - y : 0.0;
        previousY = Double.isFinite(y) ? y : Double.NaN;
        movementTick = tick;
    }

    public void groundOnly(boolean onGround) {
        if (onGround) drop = 0.0;
    }

    public boolean openWindow(int tick) {
        window = movementTick >= 0 && (long) tick - movementTick == 1 && drop > 0.0;
        return ready(tick);
    }

    public boolean ready(int tick) {
        return window && !consumed && (long) tick - movementTick == 1 && lastAttackTick != movementTick && drop > 0.0;
    }

    public void consume() {
        consumed = true;
        lastAttackTick = movementTick;
    }

    public void closeWindow() {
        window = false;
    }

    public void reset() {
        previousY = Double.NaN;
        lastAttackTick = -1;
        beginMovement();
    }
}
