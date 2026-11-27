package dev.dimasik.client.system.social;


public class PartyDisbandPacket extends IrcPacket {
   @Override
   public void m_805() {
   }

   public PartyDisbandPacket() {
      super(new IrcPacketType("party_disband", IrcPacketDirection.SERVER));
   }
}
