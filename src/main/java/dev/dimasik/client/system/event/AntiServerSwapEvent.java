package dev.dimasik.client.system.event;


import lombok.Generated;
import net.minecraft.network.protocol.Packet;

public class AntiServerSwapEvent extends CancellableEvent implements ClientEvent {
   private final Packet<?> f_16085;

   @Generated
   public Packet<?> m_5619() {
      return this.f_16085;
   }

   @Generated
   public AntiServerSwapEvent(Packet<?> var1) {
      this.f_16085 = var1;
   }
}
