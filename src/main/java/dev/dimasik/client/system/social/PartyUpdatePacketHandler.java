package dev.dimasik.client.system.social;


public class PartyUpdatePacketHandler extends IrcPacketHandler<PartyUpdatePacket> {
   public void m_1312(PartyUpdatePacket var1) {
      String[] var2 = var1.m_5463().m_929().split(":");
      IrcSession.m_9320().m_9319().m_2105().clear();

      for (String var6 : var2) {
         IrcSession.m_9320().m_9319().m_2105().add(new IrcComponent9(var6));
      }
   }
}
