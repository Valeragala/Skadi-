package dev.dimasik.client.system.event;


import lombok.Generated;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class AutoLeaveEvent extends CancellableEvent implements ClientEvent {
   private final Player f_17195;
   private final Entity f_17196;

   @Generated
   public Entity m_5904() {
      return this.f_17196;
   }

   @Generated
   public AutoLeaveEvent(Player var1, Entity var2) {
      this.f_17195 = var1;
      this.f_17196 = var2;
   }

   @Generated
   public Player m_5905() {
      return this.f_17195;
   }
}
