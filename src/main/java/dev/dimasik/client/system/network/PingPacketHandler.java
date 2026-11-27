package dev.dimasik.client.system.network;

import dev.dimasik.client.system.social.IrcPacketHandler;

public class PingPacketHandler extends IrcPacketHandler<PingPacket> {
   public void m_1312(PingPacket var1) {
      PacketUtils.m_3889(var1);
   }
}
