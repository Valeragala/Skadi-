package dev.dimasik.client.system.chat;


import lombok.Generated;

public class NameProtectionState {
   private final String f_7757;
   private final String f_7758;

   @Generated
   public String m_2795() {
      return this.f_7757;
   }

   public NameProtectionState(String var1, String var2) {
      this.f_7757 = var1;
      this.f_7758 = var2 != null && !var2.isBlank() ? var2 : null;
   }

   public boolean m_2796() {
      return this.f_7758 != null;
   }

   public NameProtectionState(String var1) {
      this(var1, null);
   }

   @Generated
   public String m_2797() {
      return this.f_7758;
   }
}
