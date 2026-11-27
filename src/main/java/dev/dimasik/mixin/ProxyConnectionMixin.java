package dev.dimasik.mixin;

import dev.dimasik.client.system.network.proxy.ProxyManager;
import io.netty.channel.ChannelPipeline;
import net.minecraft.network.BandwidthDebugMonitor;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ProxyConnectionMixin {
    @Inject(method = "configureSerialization", at = @At("RETURN"))
    private static void skadi$configureProxy(ChannelPipeline pipeline, PacketFlow flow, boolean local,
                                             BandwidthDebugMonitor monitor, CallbackInfo ci) {
        if (flow == PacketFlow.CLIENTBOUND && !local) ProxyManager.configure(pipeline);
    }
}
