package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class AimAssistEvent extends CancellableEvent implements ClientEvent {
   private final float f_17743;
   private final float f_17744;
   private final GuiGraphicsExtractor f_17745;

   @Generated
   public float m_6082() {
      return this.f_17743;
   }

   @Generated
   public GuiGraphicsExtractor m_6083() {
      return this.f_17745;
   }

   @Generated
   public float m_6084() {
      return this.f_17744;
   }

   @Generated
   public AimAssistEvent(float var1, float var2, GuiGraphicsExtractor var3) {
      this.f_17743 = var1;
      this.f_17744 = var2;
      this.f_17745 = var3;
   }

   public static class LeCf1iKfPVPci6zr extends AimAssistEvent {
      public LeCf1iKfPVPci6zr(float var1, float var2) {
         super(var1, var2, null);
      }
   }

   public static class SUSXKajFiEmtJOMn extends AimAssistEvent {
      public SUSXKajFiEmtJOMn(float var1, float var2, GuiGraphicsExtractor var3) {
         super(var1, var2, var3);
      }
   }

   public static class T0zcSk3flslBWOtw extends AimAssistEvent {
      public T0zcSk3flslBWOtw(float var1, float var2, GuiGraphicsExtractor var3) {
         super(var1, var2, var3);
      }
   }
}
