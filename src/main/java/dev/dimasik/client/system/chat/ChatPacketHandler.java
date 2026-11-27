package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.social.IrcPacketHandler;
import dev.dimasik.client.system.social.IrcSession;

public class ChatPacketHandler extends IrcPacketHandler<ChatComponent> {
   public void m_1312(ChatComponent var1) {
      String[] var2 = var1.m_5463().m_929().split(":");
      var1.m_7997(var2[0], IrcSession.m_9320().m_9319().m_2106().m_2646().getOrDefault(var2[1], var2[1]));
   }
}
