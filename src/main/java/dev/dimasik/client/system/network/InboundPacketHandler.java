package dev.dimasik.client.system.network;

import dev.dimasik.client.system.chat.ChatComponent4;
import dev.dimasik.client.system.social.IrcComponent6;
import dev.dimasik.client.system.social.IrcPacketHandler;
import dev.dimasik.client.system.social.IrcSession;

import javax.crypto.spec.SecretKeySpec;

public class InboundPacketHandler extends IrcPacketHandler<EncryptionPacket> {
   public void m_1312(EncryptionPacket var1) {
      String var2 = var1.m_5461();
      byte[] var3 = var1.m_5464();
      SecretKeySpec var4 = new SecretKeySpec(var3, var2);
      IrcSession.m_9320().m_9322().m_5925().addBefore("inbound", "decrypt", new IrcComponent6(var4));
      IrcSession.m_9320().m_9322().m_5925().addBefore("outbound", "encrypt", new ChatComponent4(var4));
      System.out.println("Encryption enabled!");
   }
}
