package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.social.IrcDataPacket;
import dev.dimasik.client.system.social.IrcPacketDirection;
import dev.dimasik.client.system.social.IrcPacketRegistry;
import dev.dimasik.client.system.social.IrcPacketType;

public class ChatComponent extends IrcDataPacket implements IrcPacketRegistry {
   public ChatComponent() {
      super(new IrcPacketType("debug_message", IrcPacketDirection.CLIENT));
   }

   @Override
   public void m_805() {
      new ChatPacketHandler().m_1312(this);
   }
}
