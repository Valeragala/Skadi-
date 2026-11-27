package dev.dimasik.client.system.social;


public class PartyCreatePacket extends IrcPacket {
   @Override
   public void m_805() {
   }

   public PartyCreatePacket(String var1) {
      super(new IrcPacketType("party_create", IrcPacketDirection.SERVER, var1));
   }
}
