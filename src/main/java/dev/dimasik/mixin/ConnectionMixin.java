package dev.dimasik.mixin;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.combat.NeuroTrain;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.AimbotEvent2;
import dev.dimasik.client.system.combat.PvEvent;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class ConnectionMixin implements dev.dimasik.client.system.doublejoin.MirrorState.Source {
   @org.spongepowered.asm.mixin.Unique
   private final dev.dimasik.client.system.doublejoin.MirrorState doubleJoinState = new dev.dimasik.client.system.doublejoin.MirrorState();

   @Override public dev.dimasik.client.system.doublejoin.MirrorState doubleJoinState() { return doubleJoinState; }

   @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
   private void doubleJoinReceive(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
      doubleJoinState.receive(packet);
   }

   @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V", at = @At("HEAD"), cancellable = true)
   private void onSend(Packet<?> var1, @Nullable ChannelFutureListener var2, boolean var3, CallbackInfo var4) {
      boolean var5 = AimbotUtils.m_1294().remove(var1);
      if (var1 instanceof ServerboundInteractPacket var8 && NeuroTrain.isTrainingTarget(var8.entityId())) {
         var4.cancel();
         return;
      }

      Minecraft var6 = Minecraft.getInstance();
      if (var6.player != null && var6.getConnection() != null) {
         if (!var5) {
            AimbotEvent2 var7 = new AimbotEvent2(var1);
            DimasikClient.m_9057().m_9051().m_9708(var7);
            if (var7.m_1581()) {
               var4.cancel();
               return;
            }
         }

         DimasikClient.m_9057().m_9051().m_9708(new PvEvent(var1));
      }
   }

   @Inject(
      method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
      at = @At(value = "FIELD", target = "Lnet/minecraft/network/Connection;packetListener:Lnet/minecraft/network/PacketListener;", opcode = 180),
      cancellable = true
   )
   private void onReceive(ChannelHandlerContext var1, Packet<?> var2, CallbackInfo var3) {
      Minecraft var4 = Minecraft.getInstance();
      if (var4.player != null && var4.getConnection() != null) {
         AntiServerSwapEvent var5 = new AntiServerSwapEvent(var2);
         DimasikClient.m_9057().m_9051().m_9708(var5);
         if (var5.m_1581()) {
            var3.cancel();
         }
      }
   }
}
