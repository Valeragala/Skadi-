package dev.dimasik.client.system.social;


public class PartyJoinPacket extends IrcPacket {
   @Override
   public void m_805() {
   }

   public PartyJoinPacket(String var1) {
      super(new IrcPacketType("party_join", IrcPacketDirection.SERVER, var1));
   }
}
