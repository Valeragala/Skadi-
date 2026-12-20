package dev.dimasik.client.system.hud;

import dev.dimasik.client.module.misc.PvPSell;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;
import java.util.Locale;

public final class PvPSellHudElement extends HudElement {
    private final AhEvent2<AimAssistEvent> render = this::render;
    public PvPSellHudElement() { super("PvP Sell", 7, 100, 120, 48); }
    private void renderVolt(String earned, String time) {
        var font = ArmorDurabilityUtils.m_9588();
        float header = HudAppearance.VOLT_HEADER;
        float width = Math.max(150.0F, font.m_7383().m_2157(earned, 18.0F, 0.0F) + 24.0F);
        float height = header + 30.0F;
        float x = m_3998(), y = m_3993();
        float timeWidth = font.m_7383().m_2157(time, 12.0F, 0.0F);
        m_4013();
        ArrowsUtils2.m_5201(font);
        try {
            HudAppearance.drawVolt(x, y, width, height, header, 1.0F);
            ArrowsUtils2.m_5199(x + 11, y + header * 0.5F - 2.5F, 5, 5, 2.5F, HudAppearance.VOLT_ACCENT);
            ArrowsUtils2.m_5186(font, "PvP Sell", x + 22, HudAppearance.voltTextY(y + header * 0.5F, 13), 13, HudAppearance.VOLT_TEXT);
            ArrowsUtils2.m_5186(font, time, x + width - 11 - timeWidth, HudAppearance.voltTextY(y + header * 0.5F, 12), 12,
                HudAppearance.VOLT_MUTED);
            ArrowsUtils2.m_5186(font, earned, x + 11, HudAppearance.voltTextY(y + header + 15.0F, 18), 18, HudAppearance.VOLT_ACCENT);
        } finally { ArrowsUtils2.m_5193(font); m_4005(); }
        m_4012(width); m_4007(height);
    }

    private void renderNebula(String earned, String time) {
        var font = ArmorDurabilityUtils.m_9588();
        var icons = ArmorDurabilityUtils.m_9591();
        float bodyHeight = 32.0F;
        float width = Math.max(156.0F, font.m_7383().m_2157(earned, 18.0F, 0.0F) + 24.0F);
        float height = NebulaHud.HEADER + NebulaHud.GAP + bodyHeight;
        float x = m_3998(), y = m_3993();
        float body = NebulaHud.bodyTop(y);
        m_4012(width); m_4007(height);
        m_4013();
        ArrowsUtils2.m_5201(font, icons);
        try {
            NebulaHud.header(x, y, width, "$", font, "PvP Sell", time);
            NebulaHud.body(x, body, width, bodyHeight);
            float center = body + bodyHeight * 0.5F;
            ArrowsUtils2.m_5186(font, earned, x + 11.0F, NebulaHud.textY(center, 18), 18, HudAppearance.nebulaPrimary());
        } finally { ArrowsUtils2.m_5193(font, icons); m_4005(); }
    }

    private void render(AimAssistEvent event) {
        PvPSell module = PvPSell.getInstance();
        if (module == null || !module.showHud()) { m_4012(0); m_4007(0); return; }
        long seconds = Math.max(0, (System.currentTimeMillis() - module.getStartTime()) / 1000);
        String earned = String.format(Locale.ROOT, "%,d", module.getTotalEarned()).replace(',', ' ') + " $";
        String time = String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
        boolean amber = this.usesAmber();
        if (this.usesVolt()) { renderVolt(earned, time); return; }
        if (this.usesNebula()) { renderNebula(earned, time); return; }
        var font = ArmorDurabilityUtils.m_9588();
        float timeWidth = font.m_7383().m_2157(time, 12.0F, 0.0F);
        float width = amber ? Math.max(161.0F, font.m_7383().m_2157(earned, 17.0F, 0.0F) + timeWidth + 32.0F) : 132.0F;
        float x = m_3998(), y = m_3993();
        m_4013();
        ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588());
        try {
            this.drawPanel(x, y, width, 48, 8, false);
            if (amber) {
                ArrowsUtils2.m_5186(font, "PVP SELL", x + 9, y + 7, 11, HudAppearance.AMBER_MUTED);
                ArrowsUtils2.m_5186(font, "ELAPSED", x + width - 9 - timeWidth, y + 7, 10, HudAppearance.AMBER_MUTED);
                ArrowsUtils2.m_5186(font, earned, x + 9, y + 22, 17, HudAppearance.AMBER_ACCENT);
                ArrowsUtils2.m_5186(font, time, x + width - 9 - timeWidth, y + 25, 12, HudAppearance.AMBER_TEXT);
            } else {
                int color = this.hudColor(ThemeColorRole.WINDOW_TEXT);
                ArrowsUtils2.m_5186(font, "PvP Sell", x + 7, y + 5, 11, color);
                ArrowsUtils2.m_5186(font, "Заработано: " + earned, x + 7, y + 20, 9, color);
                ArrowsUtils2.m_5186(font, "Время: " + time, x + 7, y + 33, 9, color);
            }
        } finally { ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588()); m_4005(); }
        m_4012(width); m_4007(48);
    }
}
