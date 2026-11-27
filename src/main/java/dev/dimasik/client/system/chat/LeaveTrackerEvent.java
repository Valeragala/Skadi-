package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.world.entity.Entity;

public class LeaveTrackerEvent implements ClientEvent {
   private Entity f_3029;

   @Generated
   public void m_1579(Entity var1) {
      this.f_3029 = var1;
   }

   @Generated
   public LeaveTrackerEvent(Entity var1) {
      this.f_3029 = var1;
   }

   @Generated
   public Entity m_1580() {
      return this.f_3029;
   }
}
