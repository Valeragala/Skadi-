package dev.dimasik.client.system.doublejoin;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.configuration.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.handshake.*;
import net.minecraft.network.protocol.login.*;
import net.minecraft.network.protocol.status.*;
import net.minecraft.network.protocol.ping.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Input;
import org.slf4j.LoggerFactory;

/** Vanilla offline LAN endpoint. No upstream credentials, signed messages or raw client packets are relayed.
 *  Platform threads on purpose: on Windows a virtual reader can sleep through incoming data (until SO_TIMEOUT)
 *  once another virtual thread has blocked writing to the same socket. */
public final class LanSession implements AutoCloseable {
    private final ServerSocket listener;
    private final boolean radmin;
    private final String network;
    private final GameProfile profile;
    private volatile Binding target;
    private volatile Guest guest;
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("DoubleJoin");
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();
    private volatile String lastAttempt = "Підключень ще не було";
    private final java.util.concurrent.atomic.AtomicReference<String> notice = new java.util.concurrent.atomic.AtomicReference<>();

    // Every codec pair belongs to the registries of exactly one upstream login.
    private record Binding(MirrorState state, ClientboundLoginPacket login, RegistryAccess registries,
                           List<Packet<?>> config) {}

    public LanSession(InetAddress address, MirrorState state, GameProfile profile, RegistryAccess registries) throws IOException {
        this.profile = profile;
        var nic = NetworkInterface.getByInetAddress(address);
        radmin = nic != null && isRadmin(nic) && isVpnIp(address);
        if (!radmin && !address.isSiteLocalAddress() && !address.isLoopbackAddress())
            throw new SocketException("Потрібна адреса локальної мережі або Radmin VPN");
        network = radmin ? "Radmin VPN" : nic == null ? "LAN" : nic.getDisplayName();
        listener = new ServerSocket(0, 4, address);
        bind(state, registries);
        Thread.ofPlatform().daemon().name("DoubleJoin-LAN").start(this::listen);
    }

    public boolean bind(MirrorState state, RegistryAccess registries) {
        Binding old = target;
        var login = state.currentLogin();
        if (login == null) return false;
        if (old != null && old.state == state && old.login == login) return true;
        suspendWorld();
        if (old != null) old.state.detach(this);
        synchronized (state) {
            if (state.currentLogin() != login) return false;
            target = new Binding(state, login, registries, state.config());
        }
        return true;
    }

    public void suspendWorld() {
        target = null;
        var g = guest;
        if (g != null) {
            synchronized (g) {
                g.attached = false;
                g.loaded = false;
                g.driving = false;
                g.latestInput = Input.EMPTY;
                g.input.clear();
                g.outgoing.clear();
            }
        }
    }

    public void pause() {
        var old = target;
        if (old != null) {
            suspendWorld();
            old.state.detach(this);
        }
    }

    public String network() { return network; }
    public boolean boundTo(InetAddress ip) { return listener.getInetAddress().equals(ip); }
    public String invite() { return listener.getInetAddress().getHostAddress() + ":" + listener.getLocalPort(); }
    public Object guestIdentity() { return guest; }
    public String name() { var g = guest; return g == null ? null : g.name; }
    public String error() { return notice.getAndSet(null); }
    public boolean closed() { return listener.isClosed(); }
    public boolean ready() {
        var g = guest;
        return g != null && g.configured != null && g.configured == target && !g.attached && !closed();
    }
    public boolean connected() { var g = guest; return g != null && g.attached && g.configured == target && !closed(); }
    public boolean loaded() { var g = guest; return g != null && g.loaded; }
    public boolean inputStalled() {
        var g = guest;
        return g == null || System.nanoTime() - g.lastRead > TimeUnit.SECONDS.toNanos(5);
    }
    public boolean canStreamChunks() { var g = guest; return g != null && g.outgoing.size() < 96; }
    public void control(boolean value) {
        var g = guest;
        if (g != null) {
            synchronized (g) {
                g.input.clear();
                g.driving = value && g.loaded && g.attached && g.configured == target;
                // Vanilla only sends a new input packet when the keys change. If
                // W was already held at handoff, seed the new controller with it.
                if (g.driving) g.input.offer(new ServerboundPlayerInputPacket(g.latestInput));
            }
        }
    }
    public Packet<?> poll() { var g = guest; return g == null ? null : g.input.poll(); }
    public boolean attach() {
        var g = guest;
        var binding = target;
        if (g == null || binding == null || g.configured != binding) return false;
        synchronized (binding.state) {
            if (guest != g || target != binding) return false;
            g.attached = true;
            if (binding.state.attach(this, binding.login)) return true;
            g.attached = false;
            return false;
        }
    }
    public void send(Packet<?> packet) {
        var g = guest;
        if (g != null && g.attached && g.configured == target && !g.outgoing.offer(packet)) {
            g.fail(new IOException("Переповнення черги LAN"));
        }
    }

    public String status() {
        var g = guest;
        if (g == null) return lastAttempt;
        if (g.loaded && connected()) return "У світі " + g.name;
        if (g.attached) return "Завантаження світу " + g.name;
        if (g.configured != null) return "Синхронізація " + g.name;
        return "Вхід " + g.name;
    }

    // A server-list ping, stalled handshake or busy guest must not block the next accept.
    private void listen() {
        while (!closed()) {
            try {
                var socket = listener.accept();
                if (clients.size() >= 8) { socket.close(); continue; }
                clients.add(socket);
                Thread.ofPlatform().daemon().name("DoubleJoin-rx").start(() -> handle(socket));
            } catch (IOException e) {
                if (!closed()) LOG.warn("LAN accept failed", e);
            }
        }
    }

    private void handle(Socket socket) {
        Guest current = null;
        var ip = socket.getInetAddress();
        try (socket) {
            if (closed()) return;
            if (radmin ? !isVpnIp(ip) : (!ip.isSiteLocalAddress() && !ip.isLoopbackAddress())) {
                LOG.info("Rejected non-LAN peer {}", ip);
                return;
            }
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(7000);
            var in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            var out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
            var hello = (ClientIntentionPacket)read(in, HandshakeProtocols.SERVERBOUND);
            LOG.info("{} from {}, protocol {}", hello.intention(), ip, hello.protocolVersion());
            if (hello.intention() == ClientIntent.STATUS) {
                lastAttempt = "Перевірка адреси з " + ip.getHostAddress();
                if (!(read(in, StatusProtocols.SERVERBOUND) instanceof ServerboundStatusRequestPacket)) return;
                var info = new ServerStatus(Component.literal("Minecraft 26.2"), Optional.empty(),
                        Optional.of(ServerStatus.Version.current()), Optional.empty(), false);
                write(out, StatusProtocols.CLIENTBOUND, new ClientboundStatusResponsePacket(info));
                out.flush();
                if (read(in, StatusProtocols.SERVERBOUND) instanceof ServerboundPingRequestPacket ping) {
                    write(out, StatusProtocols.CLIENTBOUND, new ClientboundPongResponsePacket(ping.getTime()));
                    out.flush();
                }
                return;
            }
            if (hello.intention() != ClientIntent.LOGIN) return;
            lastAttempt = "Спроба входу з " + ip.getHostAddress();
            if (hello.protocolVersion() != SharedConstants.getProtocolVersion()) {
                lastAttempt = "Інша версія Minecraft на " + ip.getHostAddress();
                write(out, LoginProtocols.CLIENTBOUND, new ClientboundLoginDisconnectPacket(Component.literal("Minecraft Java 26.2")));
                out.flush();
                return;
            }
            if (!(read(in, LoginProtocols.SERVERBOUND) instanceof ServerboundHelloPacket user)) return;
            synchronized (this) {
                if (guest == null && !closed()) {
                    current = new Guest(socket, in, out, user.name() + " (" + ip.getHostAddress() + ")");
                    guest = current;
                }
            }
            if (current == null) {
                write(out, LoginProtocols.CLIENTBOUND, new ClientboundLoginDisconnectPacket(Component.translatable("multiplayer.disconnect.server_full")));
                out.flush();
                return;
            }
            current.run();
        } catch (Exception e) {
            if (current != null && !closed()) current.fail(e);
            else if (!closed() && !(e instanceof EOFException)) LOG.info("Handshake failed for {}: {}", ip, e.toString());
        } finally {
            clients.remove(socket);
            if (current != null) {
                var binding = current.configured;
                if (binding != null) binding.state.detach(this);
                current.done.completeExceptionally(new EOFException());
                guest = null;
            }
        }
    }

    private final class Guest {
        final Socket socket;
        final DataInputStream in;
        final DataOutputStream out;
        final String name;
        final BlockingQueue<Packet<?>> outgoing = new ArrayBlockingQueue<>(4096);
        final BlockingQueue<Packet<?>> input = new ArrayBlockingQueue<>(256);
        volatile boolean attached, driving, loaded;
        Input latestInput = Input.EMPTY; // guarded by this guest's monitor
        volatile Binding configured, requested;
        volatile long lastRead = System.nanoTime();
        volatile CompletableFuture<Void> done = new CompletableFuture<>();

        Guest(Socket socket, DataInputStream in, DataOutputStream out, String name) {
            this.socket = socket;
            this.in = in;
            this.out = out;
            this.name = name;
        }

        void run() throws Exception {
            socket.setSoTimeout(60000);
            write(out, LoginProtocols.CLIENTBOUND, new ClientboundLoginFinishedPacket(profile, UUID.randomUUID()));
            out.flush();
            if (!(read(in, LoginProtocols.SERVERBOUND) instanceof ServerboundLoginAcknowledgedPacket)) return;
            var initial = target;
            for (int i = 0; initial == null && i < 200 && !closed(); i++) {
                Thread.sleep(50);
                initial = target;
            }
            if (initial == null) throw new IOException("Світ ще не готовий");
            var serverbound = configure(initial);
            Thread.ofPlatform().daemon().name("DoubleJoin-tx").start(this::transmit);
            while (!socket.isClosed()) {
                Packet<?> packet = read(in, serverbound);
                lastRead = System.nanoTime();
                if (packet instanceof ServerboundConfigurationAcknowledgedPacket) {
                    var next = requested;
                    if (next == null) throw new IOException("Unexpected configuration acknowledgement");
                    serverbound = configure(next);
                    requested = null;
                    done.complete(null);
                } else if (attached && configured == target) {
                    synchronized (this) {
                        if (attached && configured == target) {
                            if (!loaded && packet instanceof ServerboundPlayerLoadedPacket) {
                                loaded = true;
                                socket.setSoTimeout(45000);
                            }
                            if (packet instanceof ServerboundPlayerInputPacket inputPacket)
                                latestInput = inputPacket.input();
                            if (driving && !input.offer(packet)) throw new IOException("Забагато дій");
                        }
                    }
                }
            }
        }

        // Only the reader writes during configuration. The play writer waits for the final ACK.
        ProtocolInfo<?> configure(Binding binding) throws IOException {
            socket.setSoTimeout(60000);
            loaded = false;
            for (var packet : binding.config) write(out, ConfigurationProtocols.CLIENTBOUND, packet);
            write(out, ConfigurationProtocols.CLIENTBOUND, ClientboundFinishConfigurationPacket.INSTANCE);
            out.flush();
            for (int i = 0; ; i++) {
                if (i > 128) throw new IOException("Configuration");
                if (read(in, ConfigurationProtocols.SERVERBOUND) instanceof ServerboundFinishConfigurationPacket) break;
            }
            var decoder = GameProtocols.SERVERBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(binding.registries), () -> false);
            lastRead = System.nanoTime();
            configured = binding;
            return decoder;
        }

        void transmit() {
            try {
                long heartbeat = System.nanoTime();
                var active = configured;
                var protocol = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(active.registries));
                while (!socket.isClosed()) {
                    var next = target;
                    if (next != null && next != active) {
                        var ack = new CompletableFuture<Void>();
                        done = ack;
                        requested = next;
                        LOG.info("World changed, reconfiguring the guest");
                        write(out, protocol, ClientboundStartConfigurationPacket.INSTANCE);
                        out.flush();
                        ack.get(60, TimeUnit.SECONDS);
                        active = next;
                        protocol = GameProtocols.CLIENTBOUND_TEMPLATE.bind(RegistryFriendlyByteBuf.decorator(active.registries));
                        LOG.info("Guest reconfigured, waiting for the world");
                        continue;
                    }
                    var packet = outgoing.poll(100, TimeUnit.MILLISECONDS);
                    if (packet != null && target == active) {
                        write(out, protocol, packet);
                    }
                    long now = System.nanoTime();
                    // Also before the world login: the host may load longer than the guest's 30 s read timeout.
                    if (now - heartbeat >= TimeUnit.SECONDS.toNanos(2)) {
                        write(out, protocol, new net.minecraft.network.protocol.common.ClientboundKeepAlivePacket(now));
                        heartbeat = now;
                    }
                    out.flush();
                }
            } catch (Exception e) { fail(e); }
        }

        synchronized void fail(Exception e) {
            if (guest != this || closed() || failed) return;
            failed = true;
            notice.set(e instanceof EOFException ? "ПК 2 відключився" : "ПК 2: " + e);
            if (!(e instanceof EOFException)) LoggerFactory.getLogger("DoubleJoin").warn("Guest disconnected", e);
            try { socket.close(); } catch (IOException ignored) {}
        }
        private boolean failed;
    }

    public void close() {
        try { listener.close(); } catch (IOException ignored) {}
        for (var socket : clients) {
            try { socket.close(); } catch (IOException ignored) {}
        }
        pause();
    }

    private static Packet<?> read(DataInputStream in, ProtocolInfo<?> protocol) throws IOException {
        int length = 0;
        for (int shift = 0; ; shift += 7) {
            if (shift > 14) throw new IOException("VarInt");
            int b = in.readUnsignedByte();
            length |= (b & 127) << shift;
            if (b < 128) break;
        }
        if (length < 1 || length > 131072) throw new IOException("Packet length");
        byte[] bytes = new byte[length];
        in.readFully(bytes);
        ByteBuf buf = Unpooled.wrappedBuffer(bytes);
        try { return protocol.codec().decode(buf); }
        finally { buf.release(); }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void write(DataOutputStream out, ProtocolInfo<?> protocol, Packet<?> packet) throws IOException {
        ByteBuf buf = Unpooled.buffer();
        try {
            ((StreamCodec)protocol.codec()).encode(buf, packet);
            int length = buf.readableBytes();
            if (length > 2097151) throw new IOException("Packet too large");
            while (length >= 128) {
                out.writeByte((length & 127) | 128);
                length >>>= 7;
            }
            out.writeByte(length);
            buf.readBytes(out, buf.readableBytes());
        } finally { buf.release(); }
    }

    private static boolean isRadmin(NetworkInterface nic) {
        String name = (nic.getName() + " " + nic.getDisplayName()).toLowerCase(Locale.ROOT);
        return name.contains("radmin") || name.contains("famatech");
    }

    private static boolean isVpnIp(InetAddress ip) {
        return ip instanceof Inet4Address && ip.getAddress()[0] == 26;
    }

    public static Inet4Address address(boolean vpn) throws SocketException {
        Inet4Address candidate = null;
        int priority = -1;
        for (NetworkInterface nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!nic.isUp() || nic.isLoopback() || isRadmin(nic) != vpn) continue;
            for (InetAddress ip : Collections.list(nic.getInetAddresses())) {
                if (!(ip instanceof Inet4Address v4)) continue;
                if (vpn && isVpnIp(ip)) return v4;
                if (vpn || nic.isVirtual() || !ip.isSiteLocalAddress()) continue;
                String name = String.valueOf(nic.getDisplayName()).toLowerCase(Locale.ROOT);
                if (name.matches(".*(wi-fi|wifi|wlan|wireless|802[.]11).*")) return v4;
                if (name.matches(".*(virtual|vpn|hyper-v|vmware|tap-|wintun).*")) continue;
                int rank = name.matches(".*(rndis|remote ndis|tether).*") ? 0 : 1;
                if (rank > priority) {
                    candidate = v4;
                    priority = rank;
                }
            }
        }
        if (candidate == null) throw new SocketException(vpn ? "Увімкни Radmin VPN" : "Немає локальної IPv4-адреси");
        return candidate;
    }


}
