package dev.dimasik.client.system.network;

import dev.dimasik.client.system.social.IrcPacket;
import dev.dimasik.client.system.social.IrcPacketDirection;
import dev.dimasik.client.system.social.IrcPacketType;

public class AuthPacket extends IrcPacket {
   public AuthPacket(String var1) {
      super(new IrcPacketType("auth", IrcPacketDirection.BOTH, var1));
   }

   @Override
   public void m_805() {
      new SignedDataPacketHandler().m_1312(this);
   }
}
