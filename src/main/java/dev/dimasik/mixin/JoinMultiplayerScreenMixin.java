package dev.dimasik.mixin;

import dev.dimasik.client.system.network.proxy.ProxyManager;
import dev.dimasik.client.ui.screen.ProxyScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JoinMultiplayerScreen.class)
public abstract class JoinMultiplayerScreenMixin extends Screen {
    @Unique private Button skadi$proxyButton;

    protected JoinMultiplayerScreenMixin(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void skadi$addProxyButton(CallbackInfo ci) {
        skadi$proxyButton = addRenderableWidget(Button.builder(Component.literal(
                ProxyManager.settings().enabled() ? "Proxy: ON" : "Proxy: OFF"),
                button -> minecraft.gui.setScreen(new ProxyScreen(this)))
                .bounds(width - 104, 6, 98, 20).build());
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void skadi$positionProxyButton(CallbackInfo ci) {
        if (skadi$proxyButton != null) skadi$proxyButton.setX(width - 104);
    }
}
