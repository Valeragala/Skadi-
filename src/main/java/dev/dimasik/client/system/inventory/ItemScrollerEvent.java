package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

public class ItemScrollerEvent implements ClientEvent {
   private final AbstractContainerScreen<?> f_36110;
   private final Slot f_36111;
   private final Runnable f_36112;

   @Generated
   public Slot m_9806() {
      return this.f_36111;
   }

   @Generated
   public AbstractContainerScreen<?> m_9807() {
      return this.f_36110;
   }

   @Generated
   public ItemScrollerEvent(AbstractContainerScreen<?> var1, Slot var2, Runnable var3) {
      this.f_36110 = var1;
      this.f_36111 = var2;
      this.f_36112 = var3;
   }

   public void m_9808() {
      this.f_36112.run();
   }
}
