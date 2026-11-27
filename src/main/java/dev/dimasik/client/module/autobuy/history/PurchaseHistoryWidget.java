package dev.dimasik.client.module.autobuy.history;

import dev.dimasik.client.module.autobuy.AutoBuy;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Auction history drawn in Dimasik's own font and theme after the vanilla GUI pass. */
public final class PurchaseHistoryWidget extends AbstractWidget {
    private static PurchaseHistoryWidget activePanel;

    private final AutoBuy owner;
    private Screen screen;
    private float scale;
    private float scroll;
    private float targetScroll;
    private long lastFrame;

    public PurchaseHistoryWidget(int x, int y, int width, int height, AutoBuy owner) {
        super(x, y, width, height, Component.literal("История покупок"));
        this.owner = owner;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        activePanel = this;
        screen = Minecraft.getInstance().gui.screen();
    }

    public static void renderOverlay() {
        PurchaseHistoryWidget panel = activePanel;
        if (panel != null && panel.visible && panel.screen == Minecraft.getInstance().gui.screen()) {
            panel.draw();
        }
    }

    private void draw() {
        Minecraft minecraft = Minecraft.getInstance();
        scale = (float)minecraft.getWindow().getScreenWidth() / minecraft.getWindow().getGuiScaledWidth();
        Matrix4f previousMatrix = new Matrix4f(AimbotComponent5.m_4853());
        float previousAlpha = AimbotComponent5.m_4821();
        AimbotComponent5.m_4814(new Matrix4f());
        AimbotComponent5.m_4864(255);

        try {
            float x = getX(), y = getY();
            rect(x, y, width, height, 7, ThemeColorRole.BACKGROUND, 248);
            rect(x + 5, y + 5, width - 10, 22, 4, ThemeColorRole.SELECTED, 195);
            rect(x + 12, y + 11, 2, 10, 1, ThemeColorRole.MAIN, 255);
            text("История покупок", x + 20, y + 11, width - 60, 8, ThemeColorRole.TEXT);
            rightText(Integer.toString(owner.getPurchaseHistory().size()), x + width - 12, y + 11, 7, ThemeColorRole.MAIN);

            float listTop = y + 33;
            float viewHeight = Math.max(1, height - 39);
            boolean compact = width < 185;
            float rowHeight = compact ? 35 : 28;
            float step = rowHeight + 3;
            var entries = owner.getPurchaseHistory().entries();
            float contentHeight = Math.max(0, entries.size() * step - 3);
            float maxScroll = Math.max(0, contentHeight - viewHeight);
            targetScroll = Mth.clamp(targetScroll, 0, maxScroll);
            long now = System.currentTimeMillis();
            float elapsed = lastFrame == 0 ? 16 : Math.min(100, now - lastFrame);
            lastFrame = now;
            scroll += (targetScroll - scroll) * (1 - (float)Math.exp(-elapsed / 65));
            scroll = Mth.clamp(scroll, 0, maxScroll);

            AimbotComponent5.m_4860((x + 4) * scale, listTop * scale, (width - 8) * scale, viewHeight * scale);
            try {
                if (entries.isEmpty()) {
                    textCentered("Пока пусто", x + width / 2f, listTop + viewHeight / 2 - 11, 9, ThemeColorRole.TEXT);
                    textCentered("Здесь будут ваши покупки", x + width / 2f, listTop + viewHeight / 2 + 4, 6, ThemeColorRole.SUR_TEXT);
                } else {
                    for (int i = 0; i < entries.size(); i++) {
                        float rowY = listTop + i * step - scroll;
                        if (rowY + rowHeight < listTop || rowY > listTop + viewHeight) continue;
                        drawRow(entries.get(i), x, rowY, rowHeight, compact, now);
                    }
                }
            } finally {
                AimbotComponent5.m_4828();
            }

            if (maxScroll > 0) {
                float trackX = x + width - 5;
                float thumbHeight = Math.max(14, viewHeight * viewHeight / contentHeight);
                float thumbY = listTop + scroll / maxScroll * (viewHeight - thumbHeight);
                rect(trackX, listTop, 2, viewHeight, 1, ThemeColorRole.DEACTIVE_STATE, 180);
                rect(trackX, thumbY, 2, thumbHeight, 1, ThemeColorRole.MAIN, 235);
            }
        } finally {
            AimbotComponent5.m_4864(previousAlpha);
            AimbotComponent5.m_4814(previousMatrix);
        }
    }

    private void drawRow(PurchaseHistory.Entry entry, float x, float y, float rowHeight, boolean compact, long now) {
        float rowWidth = width - 13;
        rect(x + 5, y, rowWidth, rowHeight, 4, ThemeColorRole.DEACTIVE_STATE, 125);
        ItemStack icon = owner.historyIcon(entry);
        if (!icon.isEmpty()) AimbotComponent5.m_4851(icon, (x + 10) * scale, (y + (rowHeight - 16) / 2) * scale, scale, false);

        float labelX = x + 31;
        float right = x + width - 14;
        String seller = "Продавец: " + entry.seller();
        String price = entry.formattedPrice();
        String age = entry.age(now);
        if (compact) {
            text(entry.displayName(), labelX, y + 4, right - labelX, 7, ThemeColorRole.TEXT);
            text(seller, labelX, y + 15, right - labelX, 6, ThemeColorRole.SUR_TEXT);
            text(price, labelX, y + 25, right - labelX - measure(age, 5) - 5, 6, ThemeColorRole.MAIN);
            rightText(age, right, y + 25, 5, ThemeColorRole.SUR_TEXT);
        } else {
            text(entry.displayName(), labelX, y + 5, right - labelX - measure(price, 7) - 7, 8, ThemeColorRole.TEXT);
            text(seller, labelX, y + 17, right - labelX - measure(age, 6) - 7, 6, ThemeColorRole.SUR_TEXT);
            rightText(price, right, y + 5, 7, ThemeColorRole.MAIN);
            rightText(age, right, y + 17, 6, ThemeColorRole.SUR_TEXT);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!isMouseOver(x, y)) return false;
        targetScroll -= (float)vertical * (width < 185 ? 38 : 31);
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    private void rect(float x, float y, float width, float height, float radius, ThemeColorRole role, int alpha) {
        AimbotComponent5.m_4817(x * scale, y * scale, width * scale, height * scale, radius * scale, color(role, alpha));
    }

    private float measure(String value, int size) {
        return AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), value, fontSize(size)) / scale;
    }

    private int fontSize(int size) {
        return Math.max(1, Math.round(size * scale));
    }

    private void text(String value, float x, float y, float available, int size, ThemeColorRole role) {
        if (available <= 0 || measure("…", size) > available) return;
        if (measure(value, size) > available) {
            while (!value.isEmpty() && measure(value + "…", size) > available) {
                value = value.substring(0, value.offsetByCodePoints(value.length(), -1));
            }
            value += "…";
        }
        AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), value, x * scale, y * scale, fontSize(size), color(role, 255));
    }

    private void rightText(String value, float right, float y, int size, ThemeColorRole role) {
        AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), value, (right - measure(value, size)) * scale,
            y * scale, fontSize(size), color(role, 255));
    }

    private void textCentered(String value, float center, float y, int size, ThemeColorRole role) {
        AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), value, (center - measure(value, size) / 2) * scale,
            y * scale, fontSize(size), color(role, 255));
    }

    private static int color(ThemeColorRole role, int alpha) {
        return alpha << 24 | ThemeEditor.m_3820(role) & 0xFFFFFF;
    }
}
