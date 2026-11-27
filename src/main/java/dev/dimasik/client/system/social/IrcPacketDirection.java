package dev.dimasik.client.system.social;


import lombok.Generated;

public enum IrcPacketDirection {
   CLIENT("cli"),
   SERVER("srv"),
   BOTH("both");

   private final String f_1650;

   @Generated
   public String m_1343() {
      return this.f_1650;
   }

   @Generated
   IrcPacketDirection(String var3) {
      this.f_1650 = var3;
   }
}
