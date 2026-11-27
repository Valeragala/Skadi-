package dev.dimasik.client.system.ui;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;

public class MouseHandlerEvent extends CancellableEvent implements ClientEvent {
   private final float f_3124;
   private final float f_3125;
   private final int f_3126;

   @Generated
   public float m_1610() {
      return this.f_3124;
   }

   @Generated
   public MouseHandlerEvent(float var1, float var2, int var3) {
      this.f_3124 = var1;
      this.f_3125 = var2;
      this.f_3126 = var3;
   }

   @Generated
   public float m_1611() {
      return this.f_3125;
   }

   @Generated
   public int m_1612() {
      return this.f_3126;
   }
}
