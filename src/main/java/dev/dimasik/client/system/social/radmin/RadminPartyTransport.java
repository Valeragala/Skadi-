package dev.dimasik.client.system.social.radmin;

import com.google.gson.Gson;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/** UDP between explicitly configured VPN endpoints. No discovery, relay, or Minecraft plugin. */
public final class RadminPartyTransport implements AutoCloseable {
    public static final int DEFAULT_PORT = 28642;
    public static final int MAX_PEERS = 16;
    private static final int MAGIC = 0x534B5031;
    private static final int MAX_DATAGRAM = 8192;
    private static final Gson GSON = new Gson();
    private static final SecureRandom RANDOM = new SecureRandom();
    private final SecretKey key;
    private final DatagramSocket socket;
    private final UUID session = UUID.randomUUID();
    private final Consumer<Received> receiver;
    private final AtomicReference<RadminPartyPacket.State> state = new AtomicReference<>(RadminPartyPacket.State.EMPTY);
    private final Map<InetSocketAddress, Sequence> sequences = new HashMap<>();
    private final Object sendLock = new Object();
    private volatile Set<InetSocketAddress> peers = Set.of();
    private volatile boolean open = true;
    private volatile boolean urgent = true;
    private volatile String lastError = "";
    private long sequence;

    public RadminPartyTransport(int port, SecretKey key, Consumer<Received> receiver) throws IOException {
        this.key = key;
        this.receiver = receiver;
        socket = new DatagramSocket(null);
        try {
            socket.bind(new InetSocketAddress(port));
            socket.setSoTimeout(150);
        } catch (IOException ex) {
            socket.close();
            throw ex;
        }
        Thread worker = new Thread(this::run, "Skadi-Radmin-Party");
        worker.setDaemon(true);
        worker.start();
    }

    public int localPort() { return socket.getLocalPort(); }
    public String lastError() { return lastError; }
    public void peers(Set<InetSocketAddress> addresses) {
        if (addresses.size() > MAX_PEERS) throw new IllegalArgumentException("Не більше 16 адрес.");
        peers = Set.copyOf(addresses);
        urgent = true;
    }
    public void publish(RadminPartyPacket.State snapshot, boolean immediate) {
        state.set(snapshot);
        if (immediate) urgent = true;
    }

    private void run() {
        byte[] buffer = new byte[MAX_DATAGRAM + 1];
        long nextSend = 0;
        while (open) {
            long now = System.nanoTime();
            if (urgent || now >= nextSend) {
                urgent = false;
                send(false);
                nextSend = now + 1_000_000_000L;
            }
            try {
                DatagramPacket datagram = new DatagramPacket(buffer, buffer.length);
                socket.receive(datagram);
                InetSocketAddress source = (InetSocketAddress) datagram.getSocketAddress();
                if (!peers.contains(source) || datagram.getLength() > MAX_DATAGRAM) continue;
                RadminPartyPacket packet = decode(Arrays.copyOf(buffer, datagram.getLength()), key);
                if (packet == null || packet.sender().equals(session)) continue;
                if (!sequences.containsKey(source) && sequences.size() >= MAX_PEERS) sequences.clear();
                Sequence seen = sequences.computeIfAbsent(source, unused -> new Sequence());
                if (!seen.accept(packet.sender(), packet.sequence())) continue;
                receiver.accept(new Received(source, packet, System.nanoTime()));
            } catch (SocketTimeoutException ignored) {
            } catch (IOException ex) {
                if (open) lastError = ex.getClass().getSimpleName();
            } catch (RuntimeException ignored) {
                // Invalid remote input cannot stop the receive loop.
            }
        }
    }

    private void send(boolean leaving) {
        synchronized (sendLock) {
            if (!open) return;
            var current = state.get();
            var packet = new RadminPartyPacket(1, session, ++sequence, leaving, current.player(),
                    leaving ? "" : current.server(), leaving ? "" : current.dimension(), leaving ? null : current.marker());
            try {
                byte[] bytes = encode(packet, key);
                for (InetSocketAddress peer : peers) {
                    try { socket.send(new DatagramPacket(bytes, bytes.length, peer)); }
                    catch (IOException ex) { lastError = ex.getClass().getSimpleName(); }
                }
            } catch (GeneralSecurityException | IllegalArgumentException ex) {
                lastError = ex.getClass().getSimpleName();
            }
            if (leaving) open = false;
        }
    }

    @Override public void close() {
        send(true);
        open = false;
        socket.close();
    }

    public static SecretKey deriveKey(String group, String password) throws GeneralSecurityException {
        if (group == null || group.isBlank() || group.length() > 64 || password == null
                || password.length() < 8 || password.length() > 128) {
            throw new IllegalArgumentException("Назва: 1–64 символи; пароль: 8–128 символів.");
        }
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                ("skadi-radmin-v1:" + group).getBytes(StandardCharsets.UTF_8), 120_000, 256);
        try { return new SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(), "AES"); }
        finally { spec.clearPassword(); }
    }

    static byte[] encode(RadminPartyPacket packet, SecretKey key) throws GeneralSecurityException {
        if (!packet.valid()) throw new IllegalArgumentException("Invalid party snapshot");
        byte[] plaintext = GSON.toJson(packet).getBytes(StandardCharsets.UTF_8);
        if (plaintext.length > 4096) throw new IllegalArgumentException("Party snapshot too large");
        byte[] nonce = new byte[12];
        RANDOM.nextBytes(nonce);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(ByteBuffer.allocate(4).putInt(MAGIC).array());
        byte[] ciphertext = cipher.doFinal(plaintext);
        return ByteBuffer.allocate(16 + ciphertext.length).putInt(MAGIC).put(nonce).put(ciphertext).array();
    }

    static RadminPartyPacket decode(byte[] bytes, SecretKey key) {
        if (bytes.length < 32 || bytes.length > MAX_DATAGRAM) return null;
        try {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            if (buffer.getInt() != MAGIC) return null;
            byte[] nonce = new byte[12]; buffer.get(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, nonce));
            cipher.updateAAD(ByteBuffer.allocate(4).putInt(MAGIC).array());
            byte[] plaintext = cipher.doFinal(bytes, 16, bytes.length - 16);
            if (plaintext.length > 4096) return null;
            RadminPartyPacket packet = GSON.fromJson(new String(plaintext, StandardCharsets.UTF_8), RadminPartyPacket.class);
            return packet != null && packet.valid() ? packet : null;
        } catch (GeneralSecurityException | RuntimeException ex) { return null; }
    }

    public static InetSocketAddress endpoint(String address) {
        if (address == null) throw new IllegalArgumentException("Вкажіть VPN-IP[:порт].");
        String[] parts = address.strip().split(":", -1);
        if (parts.length > 2) throw new IllegalArgumentException("Вкажіть IPv4 із Radmin: IP[:порт].");
        int port = DEFAULT_PORT;
        try { if (parts.length == 2) port = Integer.parseInt(parts[1]); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException("Некоректний порт."); }
        if (port < 1024 || port > 65535) throw new IllegalArgumentException("Порт: 1024–65535.");
        String[] octets = parts[0].split("\\.", -1);
        if (octets.length != 4) throw new IllegalArgumentException("Вкажіть IPv4 із Radmin.");
        byte[] ip = new byte[4];
        for (int i = 0; i < 4; i++) {
            if (!octets[i].matches("[0-9]{1,3}")) throw new IllegalArgumentException("Некоректний IPv4.");
            int value = Integer.parseInt(octets[i]);
            if (value > 255) throw new IllegalArgumentException("Некоректний IPv4.");
            ip[i] = (byte) value;
        }
        try {
            InetAddress parsed = InetAddress.getByAddress(ip);
            if (parsed.isAnyLocalAddress() || parsed.isMulticastAddress() || parts[0].equals("255.255.255.255"))
                throw new IllegalArgumentException("Потрібна адреса іншого гравця.");
            return new InetSocketAddress(parsed, port);
        } catch (IOException ex) { throw new IllegalArgumentException("Некоректна адреса."); }
    }

    public static String address(InetSocketAddress peer) { return peer.getAddress().getHostAddress() + ":" + peer.getPort(); }
    public record Received(InetSocketAddress source, RadminPartyPacket packet, long receivedAt) { }

    private static final class Sequence {
        private UUID session;
        private long last;
        private final LinkedHashSet<UUID> retired = new LinkedHashSet<>();
        boolean accept(UUID incoming, long number) {
            if (!incoming.equals(session)) {
                if (retired.contains(incoming)) return false;
                if (session != null) retired.add(session);
                while (retired.size() > 8) retired.removeFirst();
                session = incoming; last = 0;
            }
            if (number <= last) return false;
            last = number;
            return true;
        }
    }
}
