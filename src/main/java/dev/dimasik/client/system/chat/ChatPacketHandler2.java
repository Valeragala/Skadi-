package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.social.IrcPacketHandler;

public class ChatPacketHandler2 extends IrcPacketHandler<ChatComponent2> {
   public void m_1312(ChatComponent2 var1) {
      String var2 = var1.m_5461();
      String var3 = var1.m_5461();
      var1.m_7997(var2, var3, var1.m_5463().m_929());
   }
}
