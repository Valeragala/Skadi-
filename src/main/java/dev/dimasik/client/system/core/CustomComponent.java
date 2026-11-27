package dev.dimasik.client.system.core;

import dev.dimasik.client.system.social.IrcMode;

import lombok.Generated;

public class CustomComponent {
   private final String f_18290;
   private final IrcMode f_18291;
   private String f_18292;

   @Generated
   public void m_6192(String var1) {
      this.f_18292 = var1;
   }

   @Generated
   public String m_6193() {
      return this.f_18292;
   }

   @Generated
   public CustomComponent(String var1, IrcMode var2, String var3) {
      this.f_18290 = var1;
      this.f_18291 = var2;
      this.f_18292 = var3;
   }

   @Generated
   public IrcMode m_6194() {
      return this.f_18291;
   }

   @Generated
   public String m_6195() {
      return this.f_18290;
   }
}
