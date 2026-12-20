package dev.dimasik.client.module.autobuy;

import net.minecraft.world.entity.player.Player;

/** Small periodic movement shared by buying and price parsing. */
final class AutoBuyAntiAfk {
    private static final long INTERVAL_MS = 20_000L;
    private long nextJump;
    private Player player;

    void tick(Player current, boolean active, long now) {
        if (!active || current == null) { reset(); return; }
        if (player != current) {
            reset();
            player = current;
            nextJump = now + INTERVAL_MS;
        }
        if (now < nextJump) return;
        // Only a jump: no head turn or hand swing. Disabled for the SpookyTime catalog.
        if (current.onGround()) current.jumpFromGround();
        nextJump = now + INTERVAL_MS;
    }

    void reset() {
        player = null;
        nextJump = 0;
    }
}
