package dev.dimasik.mixin;

import dev.dimasik.client.system.network.proxy.ProxyManager;
import io.netty.channel.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The legacy status fallback uses its own channel instead of Connection. */
@Mixin(targets = "net.minecraft.client.multiplayer.ServerStatusPinger$2")
public abstract class LegacyPingProxyMixin {
    @Inject(method = "initChannel", at = @At("TAIL"))
    private void skadi$proxyLegacyPing(Channel channel, CallbackInfo ci) {
        ProxyManager.configure(channel.pipeline());
    }
}
