package dev.dimasik.client.system.social;


import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;

public class IrcOutboundHandler extends SimpleChannelInboundHandler<IrcPacket> {
   protected void channelRead0(ChannelHandlerContext var1, IrcPacket var2) throws Exception {
      if (var2.m_5463().m_928().equals(IrcPacketDirection.BOTH) || var2.m_5463().m_928().equals(IrcPacketDirection.CLIENT)) {
         var2.m_805();
         if (var2 instanceof IrcDataPacket var3) {
            for (IrcDataPacket var5 : IrcSession.m_9320().m_9319().m_2108()) {
               if (var3.m_5463().equals(var5.m_5463())) {
                  var5.m_6353().m_4111(var3.m_5463().m_929());
                  IrcSession.m_9320().m_9319().m_2108().remove(var5);
               }
            }
         }
      }
   }
}
