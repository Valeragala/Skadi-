package dev.dimasik.client.system.network;

import dev.dimasik.client.system.social.IrcPacketHandler;
import dev.dimasik.client.system.social.IrcSession;

public class SignedDataPacketHandler extends IrcPacketHandler<AuthPacket> {
   public void m_1312(AuthPacket var1) {
      try {
         byte[] var2 = var1.m_5464();
         byte[] var3 = PublicKeyLoader.m_3970(var2);
         if (var3 == null) {
            System.out.println("Signed data is null!");
            return;
         }

         var1.m_5462(IrcSession.m_9320().m_9322().m_5924());
         var1.m_5462(IrcSession.m_9320().m_9322().m_5923());
         var1.m_5460(var2);
         var1.m_5460(var3);
         PacketUtils.m_3889(var1);
      } catch (Exception var4) {
         System.out.println(var4.getMessage());
      }
   }
}
