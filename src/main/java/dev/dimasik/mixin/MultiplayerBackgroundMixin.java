package dev.dimasik.mixin;

import dev.dimasik.client.system.visual.AmbienceUtils2;
import dev.dimasik.client.ui.screen.Screen_1;
import dev.dimasik.client.ui.screen.StarGuiStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class MultiplayerBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void skadi$background(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!((Object)this instanceof JoinMultiplayerScreen)) return;
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        if (Screen_1.isStarStyle()) {
            // style 3: the menu star behind a dark glass, drawn directly so menu-style buttons sit on top
            StarGuiStyle.backdrop();
            ci.cancel();
            return;
        }
        graphics.blit(AmbienceUtils2.m_9311("mainmenu/skadi_cave_v2"), 0, 0, w, h, 0f, 1f, 0f, 1f);
        graphics.fill(0, 0, w, h, 0x99000000);
        ci.cancel();
    }
}
