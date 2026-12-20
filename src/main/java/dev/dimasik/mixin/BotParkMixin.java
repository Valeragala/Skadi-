package dev.dimasik.mixin;

import dev.dimasik.client.system.bot.net.BotAttach;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Обслуживание «припаркованного» соединения главного аккаунта, пока игрок сидит в боте.
 *
 * <p>Перенесено из Brokke ({@code brokke.cc.mixin.client.ConnectionParkMixin}): пакеты
 * оставленного в фоне аккаунта не идут обычным путём (его мира и игрока в клиенте в этот
 * момент нет), а складываются в очередь {@link BotAttach} и разбираются в его тике.
 * Когда ботов нет, {@link BotAttach#isParked} всегда false и миксин ничего не делает.
 */
@Mixin(Connection.class)
public class BotParkMixin {
   @Inject(
      method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void skadi$parkMainConnection(ChannelHandlerContext context, Packet<?> packet, CallbackInfo info) {
      Connection self = (Connection)(Object)this;
      if (BotAttach.isParked(self) && BotAttach.onParkedPacket(self, packet)) {
         info.cancel();
      }
   }
}
