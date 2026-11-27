package dev.dimasik.client.system.social.radmin;

import dev.dimasik.client.system.core.ClientUserRecord;
import java.util.UUID;

/** One authenticated snapshot; coordinates are present only when a marker is set. */
public record RadminPartyPacket(int version, UUID sender, long sequence, boolean leaving,
                                String player, String server, String dimension, ClientUserRecord marker) {
    public boolean valid() {
        if (version != 1 || sender == null || sequence <= 0 || !text(player, 32, true)
                || !text(server, 255, true) || !text(dimension, 128, true)) return false;
        if (server.isEmpty() != dimension.isEmpty()) return false;
        return marker == null || !leaving && !player.isEmpty() && marker.valid()
                && marker.server().equals(server) && marker.dimension().equals(dimension);
    }

    private static boolean text(String value, int limit, boolean empty) {
        return value != null && value.length() <= limit && (empty || !value.isBlank())
                && value.codePoints().noneMatch(c -> Character.isISOControl(c) || c == 167);
    }

    public record State(String player, String server, String dimension, ClientUserRecord marker) {
        public static final State EMPTY = new State("", "", "", null);
    }
}
