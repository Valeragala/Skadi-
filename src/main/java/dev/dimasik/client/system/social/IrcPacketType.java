package dev.dimasik.client.system.social;


import lombok.Generated;

public class IrcPacketType {
   private final String f_666;
   private final IrcPacketDirection f_667;
   private String f_668 = "";

   @Generated
   public void m_926(String var1) {
      this.f_668 = var1;
   }

   @Override
   public boolean equals(Object var1) {
      return !(var1 instanceof IrcPacketType var2) ? super.equals(var1) : this.f_666.equals(var2.m_927()) && this.f_667.equals(var2.m_928());
   }

   @Generated
   public String m_927() {
      return this.f_666;
   }

   @Generated
   public IrcPacketDirection m_928() {
      return this.f_667;
   }

   @Generated
   public IrcPacketType(String var1, IrcPacketDirection var2, String var3) {
      this.f_666 = var1;
      this.f_667 = var2;
      this.f_668 = var3;
   }

   @Generated
   public IrcPacketType(String var1, IrcPacketDirection var2) {
      this.f_666 = var1;
      this.f_667 = var2;
   }

   @Generated
   public String m_929() {
      return this.f_668;
   }
}
