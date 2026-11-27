package dev.dimasik.client.system.core;


import lombok.Generated;

public abstract class CustomBase {
   private final CustomComponent f_7229;

   public abstract void m_2589();

   public CustomBase(CustomComponent var1) {
      this.f_7229 = new CustomComponent("custom_" + var1.m_6195(), var1.m_6194(), var1.m_6193());
   }

   @Generated
   public CustomComponent m_2590() {
      return this.f_7229;
   }
}
