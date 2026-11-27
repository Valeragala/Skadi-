package dev.dimasik.client.module.autobuy;

import java.util.function.Consumer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;

/** The connection event contains a whole bundle; its children do not fire that event again. */
final class AuctionPackets {
    private AuctionPackets() {}

    static void forEach(Packet<?> packet, Consumer<Packet<?>> consumer) {
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (Packet<?> child : bundle.subPackets()) forEach(child, consumer);
        } else {
            consumer.accept(packet);
        }
    }
}
