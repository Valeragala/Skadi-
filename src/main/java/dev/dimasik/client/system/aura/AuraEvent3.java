package dev.dimasik.client.system.aura;

import dev.dimasik.client.system.event.ClientEvent;


import lombok.Generated;
import org.joml.Vector2f;

public class AuraEvent3 implements ClientEvent {
   private final Vector2f f_16083;

   @Generated
   public Vector2f m_5615() {
      return this.f_16083;
   }

   @Generated
   public AuraEvent3(Vector2f var1) {
      this.f_16083 = var1;
   }
}
