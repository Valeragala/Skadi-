package dev.dimasik.client.system.social;


public class PartyLeavePacket extends IrcPacket {
   public PartyLeavePacket() {
      super(new IrcPacketType("party_leave", IrcPacketDirection.SERVER));
   }

   @Override
   public void m_805() {
   }
}
