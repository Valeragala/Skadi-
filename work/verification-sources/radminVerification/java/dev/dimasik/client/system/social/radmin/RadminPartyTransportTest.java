package dev.dimasik.client.system.social.radmin;

import dev.dimasik.client.system.core.ClientUserRecord;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public final class RadminPartyTransportTest {
    public static void main(String[] args) throws Exception {
        var key = RadminPartyTransport.deriveKey("test-party", "correct-password");
        var wrong = RadminPartyTransport.deriveKey("test-party", "wrong-password");
        var otherGroup = RadminPartyTransport.deriveKey("other-party", "correct-password");
        var marker = new ClientUserRecord(UUID.randomUUID(), "Marker", "play.example", "minecraft:overworld", 12, 64, -33, 15_000);
        var packet = new RadminPartyPacket(1, UUID.randomUUID(), 2, false, "Alice", marker.server(), marker.dimension(), marker);
        byte[] encrypted = RadminPartyTransport.encode(packet, key);
        require(packet.equals(RadminPartyTransport.decode(encrypted, key)), "Authenticated snapshot round trip");
        require(RadminPartyTransport.decode(encrypted, wrong) == null, "Wrong password accepted");
        require(RadminPartyTransport.decode(encrypted, otherGroup) == null, "Wrong group accepted");
        byte[] tampered = encrypted.clone(); tampered[tampered.length - 1] ^= 1;
        require(RadminPartyTransport.decode(tampered, key) == null, "Tampered packet accepted");
        require(RadminPartyTransport.decode(new byte[9000], key) == null, "Oversized packet accepted");
        require(!new RadminPartyPacket(1, UUID.randomUUID(), 1, false, "Alice", "another-server", marker.dimension(), marker).valid(), "Marker escaped server context");
        require(!new RadminPartyPacket(1, UUID.randomUUID(), 1, false, "Alice", marker.server(), "minecraft:the_nether", marker).valid(), "Marker escaped dimension context");
        for (String invalid : new String[]{"localhost", "26.0.0.256", "26.0.0.1:0", "26.0.0.1:70000", "0.0.0.0", "224.0.0.1", "26.0.0.1:1234:5"}) {
            try { RadminPartyTransport.endpoint(invalid); throw new AssertionError("Invalid endpoint accepted: " + invalid); }
            catch (IllegalArgumentException expected) { }
        }
        require(RadminPartyTransport.endpoint("26.1.2.3").getPort() == 28642, "Default port");
        var atA = new LinkedBlockingQueue<RadminPartyTransport.Received>();
        var atB = new LinkedBlockingQueue<RadminPartyTransport.Received>();
        try (var a = new RadminPartyTransport(0, key, atA::offer);
             var b = new RadminPartyTransport(0, key, atB::offer);
             var outsider = new DatagramSocket(0)) {
            var addrA = new InetSocketAddress("127.0.0.1", a.localPort());
            var addrB = new InetSocketAddress("127.0.0.1", b.localPort());
            a.peers(Set.of(addrB)); b.peers(Set.of(addrA));
            a.publish(new RadminPartyPacket.State("Alice", marker.server(), marker.dimension(), marker), true);
            var received = awaitMarker(atB, marker.id(), 3000);
            require(received != null && received.packet().marker().x() == 12, "Marker did not cross real UDP sockets");
            b.publish(new RadminPartyPacket.State("Bob", "play.example", "minecraft:overworld", null), true);
            require(awaitPlayer(atA, "Bob", 3000) != null, "Bidirectional heartbeat failed");
            atB.clear();
            a.publish(new RadminPartyPacket.State("Alice", marker.server(), marker.dimension(), null), true);
            var cleared = awaitPlayer(atB, "Alice", 3000);
            require(cleared != null && cleared.packet().marker() == null, "Marker removal failed");
            b.peers(Set.of()); atB.clear();
            send(outsider, addrB, encrypted);
            require(atB.poll(350, TimeUnit.MILLISECONDS) == null, "Unconfigured endpoint accepted");
            a.close();
            // A closed endpoint must immediately release its port.
            try (var rebound = new DatagramSocket(addrA.getPort())) { require(rebound.isBound(), "Port leaked after close"); }
        }
        var received = new LinkedBlockingQueue<RadminPartyTransport.Received>();
        try (var target = new RadminPartyTransport(0, key, received::offer); var source = new DatagramSocket(0)) {
            var address = new InetSocketAddress("127.0.0.1", target.localPort());
            target.peers(Set.of(new InetSocketAddress("127.0.0.1", source.getLocalPort())));
            UUID session = UUID.randomUUID();
            send(source, address, RadminPartyTransport.encode(new RadminPartyPacket(1, session, 2, false, "Alice", marker.server(), marker.dimension(), marker), key));
            require(received.poll(2, TimeUnit.SECONDS) != null, "Probe not received");
            send(source, address, RadminPartyTransport.encode(new RadminPartyPacket(1, session, 1, false, "Alice", marker.server(), marker.dimension(), marker), key));
            send(source, address, RadminPartyTransport.encode(new RadminPartyPacket(1, session, 2, false, "Alice", marker.server(), marker.dimension(), marker), key));
            require(received.poll(350, TimeUnit.MILLISECONDS) == null, "Replay/out-of-order packet accepted");
            UUID nextSession = UUID.randomUUID();
            send(source, address, RadminPartyTransport.encode(new RadminPartyPacket(1, nextSession, 1, false, "Alice", marker.server(), marker.dimension(), null), key));
            require(received.poll(2, TimeUnit.SECONDS) != null, "Peer restart was rejected");
            send(source, address, RadminPartyTransport.encode(new RadminPartyPacket(1, session, 3, false, "Alice", marker.server(), marker.dimension(), marker), key));
            require(received.poll(350, TimeUnit.MILLISECONDS) == null, "Retired session resurrected a marker");
            send(source, address, tampered); send(source, address, new byte[9000]);
            require(received.poll(350, TimeUnit.MILLISECONDS) == null, "Invalid datagram reached the application");
            send(source, address, RadminPartyTransport.encode(new RadminPartyPacket(1, nextSession, 2, true, "Alice", "", "", null), key));
            require(received.poll(2, TimeUnit.SECONDS).packet().leaving(), "Departure was lost");
        }
        System.out.println("PASS: UDP bidirectional exchange, marker removal, authenticated encryption, peer allowlist, replay/restart handling, context validation, endpoint validation and socket cleanup");
    }
    private static void send(DatagramSocket socket, InetSocketAddress address, byte[] bytes) throws Exception {
        socket.send(new DatagramPacket(bytes, bytes.length, address));
    }
    private static RadminPartyTransport.Received awaitMarker(LinkedBlockingQueue<RadminPartyTransport.Received> queue, UUID marker, long millis) throws Exception {
        long until = System.nanoTime() + millis * 1_000_000L;
        while (System.nanoTime() < until) {
            var message = queue.poll(100, TimeUnit.MILLISECONDS);
            if (message != null && message.packet().marker() != null && message.packet().marker().id().equals(marker)) return message;
        }
        return null;
    }
    private static RadminPartyTransport.Received awaitPlayer(LinkedBlockingQueue<RadminPartyTransport.Received> queue, String player, long millis) throws Exception {
        long until = System.nanoTime() + millis * 1_000_000L;
        while (System.nanoTime() < until) {
            var message = queue.poll(100, TimeUnit.MILLISECONDS);
            if (message != null && message.packet().player().equals(player)) return message;
        }
        return null;
    }
    private static void require(boolean condition, String reason) { if (!condition) throw new AssertionError(reason); }
}
