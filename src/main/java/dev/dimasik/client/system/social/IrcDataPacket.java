package dev.dimasik.client.system.social;


import lombok.Generated;

public abstract class IrcDataPacket extends IrcPacket {
   private IrcPacketListener f_18996;

   public IrcDataPacket m_6352(IrcPacketListener var1) {
      IrcSession.m_9320().m_9319().m_2108().add(this);
      this.f_18996 = var1;
      return this;
   }

   @Override
   public void m_805() {
   }

   @Generated
   public IrcPacketListener m_6353() {
      return this.f_18996;
   }

   public IrcDataPacket(IrcPacketType var1) {
      super(var1);
   }
}
