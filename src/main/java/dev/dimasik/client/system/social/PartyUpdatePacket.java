package dev.dimasik.client.system.social;


public class PartyUpdatePacket extends IrcPacket {
   @Override
   public void m_805() {
      new PartyUpdatePacketHandler().m_1312(this);
   }

   public PartyUpdatePacket() {
      super(new IrcPacketType("party_update", IrcPacketDirection.CLIENT));
   }
}
