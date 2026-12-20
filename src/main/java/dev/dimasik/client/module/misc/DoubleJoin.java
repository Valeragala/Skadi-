package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.system.doublejoin.*;
import dev.dimasik.client.system.feature.AiTesterUtils;
import java.io.IOException;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class DoubleJoin extends Module {
    private static LanSession session;
    private static Object connection;
    private static MirrorWorld world;
    private static MirrorInput controller;
    private static Object pilot, lastPlayer;
    private static long missingSince, retryAt;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("DoubleJoin");

    public DoubleJoin() {
        super("DoubleJoin", "Два Minecraft, один персонаж через Wi-Fi", Category.MISC);
        m_795(button("Показати IP", DoubleJoin::show), button("Змінити керуючого", DoubleJoin::swap),
                button("Через Radmin VPN", () -> open(true)), button("Через LAN / Wi-Fi", () -> open(false)));
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> stop());
        ClientTickEvents.START_CLIENT_TICK.register(this::tick);
    }

    private CheckboxSetting button(String title, Runnable action) {
        var button = new CheckboxSetting(title, false);
        return button.onChange(value -> {
            if (Boolean.TRUE.equals(value)) {
                button.m_823(false);
                if (m_776()) action.run();
                else tell("Увімкни DoubleJoin.");
            }
        });
    }

    @Override public void m_732() { stop(); }
    private static void tell(String text) { AiTesterUtils.m_6731("[DoubleJoin] " + text); }

    @Override public void m_778() {
        if (session == null) open(false);
    }

    private static void open(boolean vpn) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getConnection() == null) return;
        try {
            var state = ((MirrorState.Source)mc.getConnection().getConnection()).doubleJoinState();
            var address = LanSession.address(vpn);
            if (session != null && session.boundTo(address)) { show(); return; }
            if (session != null && session.guestIdentity() != null) {
                tell("Для зміни мережі відключи ПК 2.");
                return;
            }
            var next = new LanSession(address, state, mc.player.getGameProfile(), mc.level.registryAccess());
            stop();
            session = next;
            connection = mc.getConnection();
            world = new MirrorWorld();
            show();
        } catch (IOException e) {
            tell("Не вдалося відкрити з’єднання. " + e.getMessage());
        }
    }

    private static void show() {
        if (session != null) {
            tell("Minecraft 26.2 • " + session.invite());
            tell("Мережа • " + session.network());
            tell(session.status());
        }
    }

    private static void stop() {
        if (session == null) return;
        reclaim();
        session.close();
        session = null;
        connection = null;
        lastPlayer = pilot = null;
        missingSince = retryAt = 0;
        world = null;
    }

    private static void swap() {
        if (pilot != null) { reclaim(); return; }
        if (session == null || !session.connected() || !session.loaded() || session.inputStalled()) {
            tell("Очікую підключення другого Minecraft.");
            return;
        }
        Minecraft.getInstance().gui.setScreen(null);
        KeyMapping.releaseAll();
        pilot = session.guestIdentity();
        controller = new MirrorInput();
        session.control(true);
        tell("Керує ПК 2. Натисни F8, щоб повернути керування.");
    }

    public static void reclaim() {
        if (pilot == null) return;
        pilot = null;
        session.control(false);
        controller = null;
        KeyMapping.releaseAll();
        var mc = Minecraft.getInstance();
        if (mc.player != null && mc.player == lastPlayer && mc.gameMode != null) {
            mc.gameMode.stopDestroyBlock();
            if (mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
        }
        tell("Керує ПК 1.");
    }

    public static boolean blockLocal() { return pilot != null; }

    /** Mirror messages already accepted and formatted by the host chat listener. */
    public static void forwardChat(net.minecraft.network.chat.Component message) {
        if (session != null && session.connected())
            session.send(new net.minecraft.network.protocol.game.ClientboundSystemChatPacket(message, false));
    }

    private static void pauseInput() {
        if (controller != null) {
            session.control(false);
            controller = null;
            KeyMapping.releaseAll();
        }
    }

    private void tick(Minecraft mc) {
        if (!m_776()) return;
        if (session == null || session.closed()) {
            m_777();
            return;
        }
        if (pilot != null && pilot != session.guestIdentity()) reclaim();
        String event = session.error();
        if (event != null) tell(event + ". Адреса для повторного входу " + session.invite());
        var listener = mc.getConnection();
        long now = System.nanoTime();
        if (mc.player == null || mc.level == null || listener == null || listener.getLevel() != mc.level) {
            pauseInput();
            session.pause();
            if (missingSince == 0) {
                missingSince = now;
                LOG.info("Waiting for the next world, keeping LAN open");
            }
            if (now - missingSince > 90_000_000_000L) {
                LOG.info("Closing LAN after 90 seconds outside a world");
                m_777();
            }
            return;
        }
        missingSince = 0;
        if (now < retryAt) return;
        try {
            var state = ((MirrorState.Source)listener.getConnection()).doubleJoinState();
            if (!session.bind(state, mc.level.registryAccess())) {
                pauseInput();
                return;
            }
            if (connection != listener || lastPlayer != mc.player) {
                pauseInput();
                world = new MirrorWorld();
                lastPlayer = mc.player;
                connection = listener;
            }
            if (session.ready()) {
                pauseInput();
                if (!world.begin(mc, session)) return;
                tell("Підключено " + session.name() + ". Світ синхронізовано.");
            }
            if (!session.connected()) {
                pauseInput();
                return;
            }
            if (pilot != null && !session.loaded()) pauseInput();
            if (pilot != null && session.loaded()) {
                if (session.inputStalled()) reclaim();
                else if (controller == null && pilot == session.guestIdentity()) {
                    controller = new MirrorInput();
                    session.control(true);
                }
            }
            if (controller != null) controller.tick(mc, session);
            world.tick(mc, session, controller != null);
        } catch (RuntimeException e) {
            LOG.warn("Resynchronizing guest after world update failure", e);
            pauseInput();
            session.pause();
            retryAt = now + 2_000_000_000L;
        }
    }
}
