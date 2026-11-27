package dev.dimasik.client.system.network;

import dev.dimasik.client.system.social.IrcPacket;
import dev.dimasik.client.system.social.IrcPacketDirection;
import dev.dimasik.client.system.social.IrcPacketType;

public class PingPacket extends IrcPacket {
   @Override
   public void m_805() {
      new PingPacketHandler().m_1312(this);
   }

   public PingPacket() {
      super(new IrcPacketType("ping", IrcPacketDirection.BOTH));
   }
}
