package dev.dimasik.client.system.network;

import dev.dimasik.client.system.social.IrcPacket;
import dev.dimasik.client.system.social.IrcPacketDirection;
import dev.dimasik.client.system.social.IrcPacketType;

public class UpdatePacket extends IrcPacket {
   @Override
   public void m_805() {
      new UpdatePacketHandler().m_1312(this);
   }

   public UpdatePacket() {
      super(new IrcPacketType("client_update", IrcPacketDirection.CLIENT));
   }
}
