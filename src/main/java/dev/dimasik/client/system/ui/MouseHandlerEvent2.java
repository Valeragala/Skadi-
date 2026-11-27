package dev.dimasik.client.system.ui;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;

public class MouseHandlerEvent2 implements ClientEvent {
   private final double f_31063;
   private final double f_31064;

   @Generated
   public double m_8685() {
      return this.f_31063;
   }

   @Generated
   public double m_8686() {
      return this.f_31064;
   }

   @Generated
   public MouseHandlerEvent2(double var1, double var3) {
      this.f_31063 = var1;
      this.f_31064 = var3;
   }
}
