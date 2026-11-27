package dev.dimasik.client.module.autobuy;

import net.minecraft.client.player.LocalPlayer;

/** Small periodic look movement shared by buying and price parsing. */
final class AutoBuyAntiAfk {
    private static final long INTERVAL_MS = 20_000L;
    private static final long TURN_MS = 2_000L;
    private static final float AMPLITUDE = 10.0F;
    private long nextTurn;
    private long turnStarted;
    private float previousOffset;
    private int direction = 1;
    private LocalPlayer player;

    void tick(LocalPlayer current, boolean active, long now) {
        if (!active || current == null) { reset(); return; }
        if (player != current) {
            reset();
            player = current;
            nextTurn = now + INTERVAL_MS;
        }
        if (turnStarted == 0) {
            if (now < nextTurn) return;
            turnStarted = now;
            previousOffset = 0;
        }
        float progress = Math.clamp((float)(now - turnStarted) / TURN_MS, 0.0F, 1.0F);
        float offset = (float)Math.sin(progress * Math.PI) * AMPLITUDE * direction;
        current.setYRot(current.getYRot() + offset - previousOffset);
        previousOffset = offset;
        if (progress >= 1.0F) {
            turnStarted = 0;
            previousOffset = 0;
            direction = -direction;
            nextTurn = now + INTERVAL_MS;
        }
    }
    void reset() {
        player = null;
        nextTurn = turnStarted = 0;
        previousOffset = 0;
    }
}
