package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.social.IrcDataPacket;
import dev.dimasik.client.system.social.IrcPacketDirection;
import dev.dimasik.client.system.social.IrcPacketRegistry;
import dev.dimasik.client.system.social.IrcPacketType;

public class ChatComponent2 extends IrcDataPacket implements IrcPacketRegistry {
   @Override
   public void m_805() {
      new ChatPacketHandler2().m_1312(this);
   }

   public ChatComponent2(String var1) {
      super(new IrcPacketType("message", IrcPacketDirection.BOTH, var1));
   }
}
