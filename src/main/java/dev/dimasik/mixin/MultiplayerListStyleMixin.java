package dev.dimasik.mixin;

import dev.dimasik.client.ui.screen.Screen_1;
import dev.dimasik.client.ui.screen.StarGuiStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
public abstract class MultiplayerListStyleMixin {
    @Inject(method = {"extractListBackground", "extractListSeparators"}, at = @At("HEAD"), cancellable = true)
    private void skadi$transparentList(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object)this instanceof ServerSelectionList) ci.cancel();
    }

    /** Style 3: the selected server gets a rounded theme-coloured ring instead of vanilla's white box. */
    @Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
    private void skadi$starSelection(GuiGraphicsExtractor graphics, @Coerce LayoutElement entry, int color, CallbackInfo ci) {
        if (!((Object)this instanceof ServerSelectionList) || !Screen_1.isStarStyle()) return;
        StarGuiStyle.ring(graphics, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(),
                StarGuiStyle.withAlpha(StarGuiStyle.theme(), 0xE6));
        ci.cancel();
    }
}
