package dev.dimasik.client.system.network;

import dev.dimasik.client.system.core.UpdateComponent;
import dev.dimasik.client.system.social.IrcPacketHandler;
import dev.dimasik.client.system.social.IrcSession;

public class UpdatePacketHandler extends IrcPacketHandler<UpdatePacket> {
   public void m_1312(UpdatePacket var1) {
      String[] var2 = var1.m_5463().m_929().split(":");
      IrcSession.m_9320().m_9319().m_2109().clear();

      for (String var6 : var2) {
         IrcSession.m_9320().m_9319().m_2109().add(new UpdateComponent(var6));
      }
   }
}
