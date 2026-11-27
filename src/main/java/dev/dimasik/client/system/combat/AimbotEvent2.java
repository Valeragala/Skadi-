package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.network.protocol.Packet;

public class AimbotEvent2 extends CancellableEvent implements ClientEvent {
   private final Packet<?> f_25283;

   @Generated
   public Packet<?> m_7532() {
      return this.f_25283;
   }

   @Generated
   public AimbotEvent2(Packet<?> var1) {
      this.f_25283 = var1;
   }
}
