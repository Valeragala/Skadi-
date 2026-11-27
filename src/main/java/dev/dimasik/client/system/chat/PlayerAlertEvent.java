package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.world.entity.LivingEntity;

public class PlayerAlertEvent implements ClientEvent {
   private final LivingEntity f_9659;
   private final float f_9660;

   @Generated
   public PlayerAlertEvent(LivingEntity var1, float var2) {
      this.f_9659 = var1;
      this.f_9660 = var2;
   }

   @Generated
   public LivingEntity m_3261() {
      return this.f_9659;
   }

   @Generated
   public float m_3262() {
      return this.f_9660;
   }
}
