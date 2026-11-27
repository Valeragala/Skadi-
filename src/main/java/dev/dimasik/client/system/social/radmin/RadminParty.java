package dev.dimasik.client.system.social.radmin;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.Party;
import dev.dimasik.client.system.core.ClientUserRecord;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.social.IrcComponent5;
import java.net.Inet4Address;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;

/** Main-thread bridge from authenticated VPN snapshots to the existing party-marker renderer. */
public final class RadminParty {
    private static final RadminParty INSTANCE = new RadminParty();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("skadi/radmin-party.json");
    private final ArrayBlockingQueue<Inbox> inbound = new ArrayBlockingQueue<>(256);
    private final Map<String, IrcComponent5.zTgXnNfGgpaJC7i2> markers = new LinkedHashMap<>();
    private final Map<InetSocketAddress, RadminPartyTransport.Received> presence = new LinkedHashMap<>();
    private final Map<String, Deadline> deadlines = new LinkedHashMap<>();
    private Config config = new Config();
    private RadminPartyTransport transport;
    private SecretKey key;
    private boolean initialized;
    private volatile long generation;
    private final UUID localWorldToken = UUID.randomUUID();
    private long nextStart;
    private long localDeadline;
    private long lastPlace;
    private int ticks;
    private ClientUserRecord localMarker;
    private ClientLevel previousLevel;
    private String error = "";

    private RadminParty() { }
    public static RadminParty get() { return INSTANCE; }
    public void initialize() {
        if (initialized) return;
        initialized = true;
        load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> stop());
    }
    private Party module() {
        var client = DimasikClient.m_9057();
        return client == null || client.m_9049() == null ? null : client.m_9049().m_2801().m_3573();
    }
    public boolean selected() { var party = module(); return party != null && party.radminMode(); }
    public boolean ready() { return transport != null; }
    public Map<String, IrcComponent5.zTgXnNfGgpaJC7i2> markers() { return Collections.unmodifiableMap(markers); }
    public boolean visible(ClientUserRecord marker) {
        var mc = Minecraft.getInstance();
        return mc.level != null && mc.player != null && marker.server().equals(server(mc))
                && marker.dimension().equals(mc.level.dimension().identifier().toString());
    }
    public LivingEntity entity(ClientUserRecord marker) {
        var mc = Minecraft.getInstance();
        if (marker.entityUuid() == null || !visible(marker)) return null;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && living.isAlive() && living.getUUID().equals(marker.entityUuid())) return living;
        }
        return null;
    }
    private String server(Minecraft mc) {
        if (!config.world.isEmpty()) return "radmin-world:" + config.world;
        var data = mc.getCurrentServer();
        if (data == null) return "singleplayer:" + localWorldToken;
        String name = data.ip.strip().toLowerCase(Locale.ROOT);
        return name.endsWith(":25565") ? name.substring(0, name.length() - 6) : name;
    }
    private void tick(Minecraft mc) {
        var party = module();
        if (party == null || !party.m_776() || !party.radminMode()) { if (transport != null) stop(); return; }
        long now = System.nanoTime();
        if (transport == null && key != null && now >= nextStart) start();
        if (transport == null) return;
        if (previousLevel != mc.level) {
            previousLevel = mc.level;
            localMarker = null; markers.clear(); deadlines.clear();
            publish(mc, true);
        }
        for (int i = 0; i < 128; i++) {
            var queued = inbound.poll();
            if (queued == null) break;
            if (queued.generation() != generation) continue;
            var received = queued.received();
            if (!endpoints().contains(received.source()) || now - received.receivedAt() > 5_000_000_000L) continue;
            var packet = received.packet();
            String source = RadminPartyTransport.address(received.source());
            if (packet.leaving()) { presence.remove(received.source()); markers.remove(source); deadlines.remove(source); continue; }
            presence.put(received.source(), received);
            var marker = packet.marker();
            if (marker == null) { markers.remove(source); deadlines.remove(source); continue; }
            var entry = new IrcComponent5.zTgXnNfGgpaJC7i2(source, packet.player(), marker, received.receivedAt());
            var old = deadlines.get(source);
            if (old != null && old.marker().equals(marker.id())) entry.f_13785 = Math.min(old.expires(), entry.m_4882());
            deadlines.put(source, new Deadline(marker.id(), entry.m_4882()));
            if (now < entry.m_4882()) markers.put(source, entry); else markers.remove(source);
        }
        presence.entrySet().removeIf(entry -> {
            if (now - entry.getValue().receivedAt() <= 5_000_000_000L) return false;
            markers.remove(RadminPartyTransport.address(entry.getKey())); return true;
        });
        markers.values().removeIf(entry -> now >= entry.m_4882());
        if (localMarker != null && now >= localDeadline) clear();
        if (++ticks % 5 == 0) publish(mc, false);
    }
    private void publish(Minecraft mc, boolean immediate) {
        if (transport == null) return;
        if (mc.player == null || mc.level == null) { transport.publish(RadminPartyPacket.State.EMPTY, immediate); return; }
        long now = System.nanoTime();
        if (localMarker != null) {
            if (!visible(localMarker) || now >= localDeadline) { localMarker = null; markers.remove("local"); }
            else {
                LivingEntity entity = entity(localMarker);
                if (entity != null) localMarker = localMarker.position(entity.getX(), entity.getY(), entity.getZ());
            }
        }
        ClientUserRecord marker = localMarker == null ? null : localMarker.remaining((int)Math.max(1, (localDeadline - now) / 1_000_000L));
        if (marker != null) {
            var entry = new IrcComponent5.zTgXnNfGgpaJC7i2("local", mc.player.getGameProfile().name(), marker, now);
            entry.f_13785 = localDeadline;
            markers.put("local", entry);
        }
        transport.publish(new RadminPartyPacket.State(mc.player.getGameProfile().name(), server(mc),
                mc.level.dimension().identifier().toString(), marker), immediate);
    }
    public boolean place(String name, double x, double y, double z, int lifetime, LivingEntity entity) {
        var mc = Minecraft.getInstance();
        long now = System.nanoTime();
        if (transport == null || mc.level == null || mc.player == null) { say("Спочатку .party radmin join <назва> <пароль> і додайте VPN-IP друга."); return false; }
        if (now - lastPlace < 300_000_000L) return false;
        ClientUserRecord marker;
        if (entity == null) marker = new ClientUserRecord(UUID.randomUUID(), name, server(mc), mc.level.dimension().identifier().toString(), x, y, z, lifetime);
        else {
            String entityName = entity.getName().getString().replaceAll("[\\p{Cntrl}§]", "").strip();
            if (entityName.isBlank()) entityName = "Entity";
            marker = new ClientUserRecord(UUID.randomUUID(), name, server(mc), mc.level.dimension().identifier().toString(),
                    entity.getX(), entity.getY(), entity.getZ(), lifetime, entity.getUUID(),
                    BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString(), entityName.substring(0, Math.min(64, entityName.length())));
        }
        if (!marker.valid()) return false;
        localMarker = marker; lastPlace = now; localDeadline = now + lifetime * 1_000_000L;
        publish(mc, true); return true;
    }
    public void clear() { localMarker = null; markers.remove("local"); publish(Minecraft.getInstance(), true); }
    public void stop() {
        generation++;
        if (transport != null) { transport.close(); transport = null; }
        inbound.clear(); markers.clear(); deadlines.clear(); presence.clear(); localMarker = null; previousLevel = null;
    }
    private boolean start() {
        if (transport != null) return true;
        if (key == null) return false;
        try {
            long started = ++generation;
            transport = new RadminPartyTransport(config.port, key, received -> inbound.offer(new Inbox(started, received)));
            transport.peers(endpoints());
            error = ""; previousLevel = Minecraft.getInstance().level;
            publish(Minecraft.getInstance(), true); return true;
        } catch (Exception ex) {
            String message = "Не вдалося відкрити UDP-порт " + config.port + " (" + ex.getClass().getSimpleName() + ").";
            if (!message.equals(error)) say(message);
            error = message;
            nextStart = System.nanoTime() + 5_000_000_000L;
            return false;
        }
    }
    private Set<InetSocketAddress> endpoints() {
        Set<InetSocketAddress> result = new LinkedHashSet<>();
        for (String peer : config.peers) result.add(RadminPartyTransport.endpoint(peer));
        return result;
    }
    private void select() {
        var party = module();
        if (party == null) throw new IllegalArgumentException("Party ще не готовий.");
        party.selectRadmin();
        if (!party.m_776()) party.m_792();
    }
    public int command(String text) {
        initialize();
        String[] args = text.strip().split("\\s+");
        try {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "join" -> {
                    if (args.length != 3) throw new IllegalArgumentException(".party radmin join <назва> <пароль від 8 символів>");
                    SecretKey nextKey = RadminPartyTransport.deriveKey(args[1], args[2]);
                    stop(); key = nextKey; config.group = args[1]; config.key = Base64.getEncoder().encodeToString(key.getEncoded());
                    save(); select();
                    if (!start()) return 0;
                    say("Radmin Party «" + config.group + "»: UDP " + config.port + ". .party radmin peer <VPN-IP друга>");
                }
                case "peer", "remove" -> {
                    if (args.length != 2) throw new IllegalArgumentException(".party radmin " + args[0] + " <IPv4[:порт]>");
                    String address = RadminPartyTransport.address(RadminPartyTransport.endpoint(args[1]));
                    var peers = new LinkedHashSet<>(config.peers);
                    if (args[0].equalsIgnoreCase("remove")) peers.remove(address);
                    else { if (peers.size() >= 16 && !peers.contains(address)) throw new IllegalArgumentException("Не більше 16 адрес."); peers.add(address); }
                    config.peers = new ArrayList<>(peers); save();
                    if (transport != null) transport.peers(endpoints());
                    presence.clear(); deadlines.clear(); markers.entrySet().removeIf(entry -> !entry.getKey().equals("local"));
                    say("Адреси: " + String.join(", ", config.peers));
                }
                case "port" -> {
                    if (args.length != 2) throw new IllegalArgumentException(".party radmin port <1024–65535>");
                    int port = Integer.parseInt(args[1]);
                    if (port < 1024 || port > 65535) throw new IllegalArgumentException("Порт: 1024–65535.");
                    boolean running = transport != null; stop(); config.port = port; save(); if (running) start();
                    say("Локальний UDP-порт: " + port);
                }
                case "world" -> {
                    if (args.length != 2 || args[1].length() > 64) throw new IllegalArgumentException(".party radmin world <спільний ID або auto>");
                    clear(); markers.clear(); config.world = args[1].equalsIgnoreCase("auto") ? "" : args[1]; save();
                    publish(Minecraft.getInstance(), true); say("Світ: " + (config.world.isEmpty() ? "автоматично за адресою Minecraft-сервера" : config.world));
                }
                case "leave" -> leave();
                case "clear" -> clear();
                case "mark" -> { select(); if (transport == null) start(); if (!module().placeMarker()) return 0; }
                case "status" -> status();
                default -> help();
            }
            return 1;
        } catch (Exception ex) { say(ex instanceof NumberFormatException ? "Некоректне число." : ex.getMessage()); return 0; }
    }
    public int leave() {
        stop(); var party = module(); if (party != null && party.m_776()) party.m_777(); say("Radmin Party вимкнено."); return 1;
    }
    public void status() {
        say("Radmin: " + (transport == null ? "вимкнено" : "слухає UDP " + config.port) + "; група: " + (config.group.isEmpty() ? "не задана" : config.group));
        try {
            List<String> addresses = new ArrayList<>();
            for (var nic : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                String description = (nic.getName() + " " + nic.getDisplayName()).toLowerCase(Locale.ROOT);
                if (description.contains("radmin") || description.contains("famatech")) {
                    for (var ip : Collections.list(nic.getInetAddresses())) if (ip instanceof Inet4Address) addresses.add(ip.getHostAddress());
                }
            }
            say("Мій Radmin-IP: " + (addresses.isEmpty() ? "адаптер не знайдено" : String.join(", ", addresses)));
        } catch (Exception ignored) { }
        long now = System.nanoTime();
        for (String address : config.peers) {
            var peer = presence.get(RadminPartyTransport.endpoint(address));
            say(address + (peer != null && now - peer.receivedAt() < 5_000_000_000L ? " — онлайн: " + peer.packet().player() : " — відповіді немає"));
        }
        if (!error.isEmpty()) say(error);
        if (transport != null && !transport.lastError().isEmpty()) say("Мережа: " + transport.lastError());
    }
    private void help() {
        say(".party radmin join <назва> <пароль> — однакові на обох ПК");
        say(".party radmin peer <VPN-IP[:порт]> | remove <VPN-IP[:порт]> | status | leave");
        say("Мітки: кнопки в Party або .party radmin mark / clear");
        say("Для LAN із різними адресами входу: .party radmin world <однаковий ID>");
    }
    private void load() {
        if (!Files.exists(file)) return;
        try {
            Config stored = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Config.class);
            if (stored == null || stored.port < 1024 || stored.port > 65535 || stored.peers == null || stored.peers.size() > 16
                    || stored.group == null || stored.group.length() > 64 || stored.world == null || stored.world.length() > 64) throw new IllegalArgumentException();
            Set<String> unique = new LinkedHashSet<>();
            for (String peer : stored.peers) unique.add(RadminPartyTransport.address(RadminPartyTransport.endpoint(peer)));
            stored.peers = new ArrayList<>(unique);
            if (stored.key != null && !stored.key.isEmpty()) {
                byte[] bytes = Base64.getDecoder().decode(stored.key);
                if (bytes.length != 32 || stored.group.isBlank()) throw new IllegalArgumentException();
                key = new SecretKeySpec(bytes, "AES");
            }
            config = stored;
        } catch (Exception ex) { error = "Не вдалося прочитати конфіг Radmin Party. Повторіть join і додайте адреси."; }
    }
    private void save() throws java.io.IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, GSON.toJson(config), StandardCharsets.UTF_8);
    }
    private static void say(String text) { AiTesterUtils.m_6731("[Radmin Party] " + text); }
    private record Deadline(UUID marker, long expires) { }
    private record Inbox(long generation, RadminPartyTransport.Received received) { }
    private static final class Config {
        String group = "";
        String key = "";
        String world = "";
        int port = RadminPartyTransport.DEFAULT_PORT;
        List<String> peers = new ArrayList<>();
    }
}
