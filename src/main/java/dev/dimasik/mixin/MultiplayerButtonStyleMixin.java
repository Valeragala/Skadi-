package dev.dimasik.mixin;

import dev.dimasik.client.ui.screen.Screen_1;
import dev.dimasik.client.ui.screen.StarGuiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class MultiplayerButtonStyleMixin {
    @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
    private void skadi$button(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!(Minecraft.getInstance().gui.screen() instanceof JoinMultiplayerScreen)) return;
        AbstractWidget button = (AbstractWidget)(Object)this;
        if (Screen_1.isStarStyle()) {
            // style 3: drawn like the main menu buttons (label included, see skadi$label)
            StarGuiStyle.menuButton(button, StarGuiStyle.isDestructive(button));
            ci.cancel();
            return;
        }
        int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
        boolean hover = button.active && button.isHoveredOrFocused();
        int border = hover ? 0x999C753B : 0x553F3F3F;
        int color = !button.active ? 0x99101010 : hover ? 0xDF302A21 : 0xD41A1A1A;
        skadi$rounded(graphics, x, y, w, h, border);
        skadi$rounded(graphics, x + 1, y + 1, w - 2, h - 2, color);
        ci.cancel();
    }

    /** Style 3 draws the label itself in the menu font, so the vanilla label is skipped. */
    @Inject(method = "extractDefaultLabel", at = @At("HEAD"), cancellable = true)
    private void skadi$label(ActiveTextCollector text, CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() instanceof JoinMultiplayerScreen && Screen_1.isStarStyle()) {
            ci.cancel();
        }
    }

    private static void skadi$rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        if (w <= 6 || h <= 6) { g.fill(x, y, x + w, y + h, color); return; }
        g.fill(x + 4, y, x + w - 4, y + h, color);
        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, color);
        g.fill(x + 1, y + 2, x + w - 1, y + h - 2, color);
        g.fill(x, y + 4, x + w, y + h - 4, color);
    }
}
