package dev.dimasik.client.system.doublejoin;

import java.util.*;
import dev.dimasik.mixin.DoubleJoinRosterAccessor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Entry;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.*;
import net.minecraft.network.protocol.configuration.*;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.waypoints.TrackedWaypointManager;

/** Configuration and player-list state are private to each Minecraft connection. */
public final class MirrorState {
    public interface Source { MirrorState doubleJoinState(); }
    private final List<Packet<?>> config = new ArrayList<>();
    private final Map<UUID, Entry> roster = new LinkedHashMap<>();
    private final Bars bars = new Bars();
    private final Waypoints waypoints = new Waypoints();
    private ClientboundLoginPacket login;
    private CommonPlayerSpawnInfo spawn;
    private LanSession sink;
    private boolean configuring;
    private Packet<?> pendingWorld;
    private List<Packet<?>> previousConfig = List.of();

    // Netty can receive the new login or respawn before Minecraft has replaced the level.
    public synchronized void applied(Packet<?> packet) {
        if (pendingWorld == packet) pendingWorld = null;
    }

    synchronized ClientboundLoginPacket currentLogin() {
        return configuring || pendingWorld != null ? null : login;
    }

    private void pause() {
        if (sink != null) sink.suspendWorld();
        sink = null;
    }

    public synchronized void receive(Packet<?> packet) {
        if (packet instanceof ClientboundBundlePacket bundle) {
            for (var child : bundle.subPackets()) receive(child);
            return;
        }
        if (packet instanceof ClientboundLoginFinishedPacket || packet instanceof ClientboundStartConfigurationPacket) {
            pause();
            if (packet instanceof ClientboundStartConfigurationPacket && !config.isEmpty())
                previousConfig = List.copyOf(config);
            configuring = true;
            config.clear();
            roster.clear();
            bars.live.clear();
            waypoints.live.clear();
            login = null;
            pendingWorld = null;
        } else if (packet instanceof ClientboundSelectKnownPacks || packet instanceof ClientboundRegistryDataPacket
                || packet instanceof ClientboundUpdateEnabledFeaturesPacket || packet instanceof ClientboundUpdateTagsPacket) {
            if (config.size() < 512) config.add(packet);
        } else if (packet instanceof ClientboundLoginPacket start) {
            pause();
            pendingWorld = start;
            // Some proxy hops reuse the preceding registries and only send new tags.
            if (!previousConfig.isEmpty() && config.stream().noneMatch(ClientboundRegistryDataPacket.class::isInstance)) {
                var updates = List.copyOf(config);
                config.clear();
                for (var old : previousConfig) {
                    if (updates.stream().noneMatch(p -> p.getClass() == old.getClass())) config.add(old);
                }
                config.addAll(updates);
            }
            previousConfig = List.of();
            configuring = false;
            login = start;
            spawn = start.commonPlayerSpawnInfo();
        } else if (packet instanceof ClientboundRespawnPacket respawn) {
            pendingWorld = respawn;
            spawn = respawn.commonPlayerSpawnInfo();
        } else if (packet instanceof ClientboundPlayerInfoRemovePacket remove) {
            remove.profileIds().forEach(roster::remove);
        } else if (packet instanceof ClientboundPlayerInfoUpdatePacket update) {
            var actions = update.actions();
            for (var entry : update.entries()) {
                var old = roster.get(entry.profileId());
                if (old == null && !actions.contains(Action.ADD_PLAYER)) continue;
                if (old == null) old = entry;
                roster.put(entry.profileId(), new Entry(entry.profileId(),
                        actions.contains(Action.ADD_PLAYER) ? entry.profile() : old.profile(),
                        actions.contains(Action.UPDATE_LISTED) ? entry.listed() : old.listed(),
                        actions.contains(Action.UPDATE_LATENCY) ? entry.latency() : old.latency(),
                        actions.contains(Action.UPDATE_GAME_MODE) ? entry.gameMode() : old.gameMode(),
                        actions.contains(Action.UPDATE_DISPLAY_NAME) ? entry.displayName() : old.displayName(),
                        actions.contains(Action.UPDATE_HAT) ? entry.showHat() : old.showHat(),
                        actions.contains(Action.UPDATE_LIST_ORDER) ? entry.listOrder() : old.listOrder(), null));
            }
            if (sink == null) return;
            var known = update.entries().stream().filter(e -> roster.containsKey(e.profileId())).toList();
            if (known.isEmpty()) return;
            if (known.size() != update.entries().size()) packet = info(actions, known);
        } else if (packet instanceof ClientboundBossEventPacket boss) {
            bars.known = true;
            boss.dispatch(bars);
            if (!bars.known) return;
        } else if (packet instanceof ClientboundTrackedWaypointPacket waypoint) {
            waypoints.packet = waypoint;
            waypoints.known = true;
            waypoint.apply(waypoints);
            if (!waypoints.known) return;
        }
        if (sink == null || configuring || login == null) return;
        if (packet instanceof ClientboundDisconnectPacket || packet instanceof ClientboundPlayerChatPacket
                || packet instanceof ClientboundKeepAlivePacket || packet instanceof ClientboundPingPacket
                || packet instanceof ClientboundCustomPayloadPacket || packet instanceof ClientboundResourcePackPushPacket
                || packet instanceof ClientboundResourcePackPopPacket || packet instanceof ClientboundTransferPacket
                || packet instanceof ClientboundDeleteChatPacket || packet instanceof ClientboundCommandsPacket
                || packet instanceof ClientboundServerDataPacket || packet instanceof ClientboundLoginPacket
                || packet instanceof ClientboundPlayerPositionPacket || packet instanceof ClientboundPlayerRotationPacket) {
            // Signed player chat is mirrored after host validation; signatures and position acknowledgements belong to separate sessions.
        } else sink.send(packet);
    }

    synchronized List<Packet<?>> config() { return List.copyOf(config); }
    synchronized void detach(LanSession owner) { if (sink == owner) sink = null; }
    synchronized boolean attach(LanSession owner, ClientboundLoginPacket expected) {
        if (expected == null || currentLogin() != expected) return false;
        sink = owner;
        owner.send(new ClientboundLoginPacket(login.playerId(), login.hardcore(), login.levels(), login.maxPlayers(),
                login.chunkRadius(), login.simulationDistance(), login.reducedDebugInfo(), login.showDeathScreen(),
                login.doLimitedCrafting(), spawn, false, false));
        // Send current profiles before entities. An update-only history can lose ADD_PLAYER on busy servers.
        var entries = List.copyOf(roster.values());
        for (int i = 0; i < entries.size(); i += 64) {
            owner.send(info(EnumSet.complementOf(EnumSet.of(Action.INITIALIZE_CHAT)),
                    entries.subList(i, Math.min(i + 64, entries.size()))));
        }
        for (var bar : bars.live.values()) owner.send(ClientboundBossEventPacket.createAddPacket(bar));
        for (var history : waypoints.live.values()) history.forEach(owner::send);
        return true;
    }

    private static ClientboundPlayerInfoUpdatePacket info(EnumSet<Action> actions, List<Entry> entries) {
        var packet = new ClientboundPlayerInfoUpdatePacket(actions, List.of());
        ((DoubleJoinRosterAccessor)packet).doubleJoinEntries(entries);
        return packet;
    }

    // Vanilla disconnects on an update for a bar or waypoint it never received, so a late guest needs the ADD first.
    private static final class Bars implements ClientboundBossEventPacket.Handler {
        final Map<UUID, Bar> live = new LinkedHashMap<>();
        boolean known;

        private Bar get(UUID id) {
            var bar = live.get(id);
            known = bar != null;
            return bar;
        }

        @Override public void add(UUID id, Component name, float progress, BossEvent.BossBarColor color,
                                  BossEvent.BossBarOverlay overlay, boolean darken, boolean music, boolean fog) {
            var bar = new Bar(id, name, color, overlay);
            bar.setProgress(progress);
            live.put(id, bar);
            updateProperties(id, darken, music, fog);
        }
        @Override public void remove(UUID id) { live.remove(id); }
        @Override public void updateProgress(UUID id, float progress) {
            var bar = get(id);
            if (bar != null) bar.setProgress(progress);
        }
        @Override public void updateName(UUID id, Component name) {
            var bar = get(id);
            if (bar != null) bar.setName(name);
        }
        @Override public void updateStyle(UUID id, BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay) {
            var bar = get(id);
            if (bar == null) return;
            bar.setColor(color);
            bar.setOverlay(overlay);
        }
        @Override public void updateProperties(UUID id, boolean darken, boolean music, boolean fog) {
            var bar = get(id);
            if (bar != null) bar.setDarkenScreen(darken).setPlayBossMusic(music).setCreateWorldFog(fog);
        }
    }

    private static final class Bar extends BossEvent {
        Bar(UUID id, Component name, BossBarColor color, BossBarOverlay overlay) { super(id, name, color, overlay); }
    }

    /** Keeps the original track packet and the latest update of every waypoint. */
    private static final class Waypoints implements TrackedWaypointManager {
        final Map<Object, List<Packet<?>>> live = new LinkedHashMap<>();
        Packet<?> packet;
        boolean known;

        @Override public void trackWaypoint(TrackedWaypoint waypoint) { live.put(waypoint.id(), List.of(packet)); }
        @Override public void untrackWaypoint(TrackedWaypoint waypoint) { live.remove(waypoint.id()); }
        @Override public void updateWaypoint(TrackedWaypoint waypoint) {
            known = live.computeIfPresent(waypoint.id(), (id, history) -> List.of(history.getFirst(), packet)) != null;
        }
    }
}
