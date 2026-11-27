package dev.dimasik.client.system.network;

import dev.dimasik.client.system.social.IrcPacket;
import dev.dimasik.client.system.social.IrcPacketDirection;
import dev.dimasik.client.system.social.IrcPacketType;

public class EncryptionPacket extends IrcPacket {
   public EncryptionPacket() {
      super(new IrcPacketType("encryption", IrcPacketDirection.CLIENT, ""));
   }

   @Override
   public void m_805() {
      new InboundPacketHandler().m_1312(this);
   }
}
