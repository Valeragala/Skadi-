package dev.dimasik.client.system.event;


import lombok.Generated;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class AutoShiftEvent implements ClientEvent {
   private final Player f_34487;
   private final Entity f_34488;
   private final AutoShiftEvent.Class_327mRdjAqNoPaemJ f_34489;

   @Generated
   public AutoShiftEvent(Player var1, Entity var2, AutoShiftEvent.Class_327mRdjAqNoPaemJ var3) {
      this.f_34487 = var1;
      this.f_34488 = var2;
      this.f_34489 = var3;
   }

   @Generated
   public Entity m_9370() {
      return this.f_34488;
   }

   @Generated
   public Player m_9371() {
      return this.f_34487;
   }

   @Generated
   public AutoShiftEvent.Class_327mRdjAqNoPaemJ m_9372() {
      return this.f_34489;
   }

   public enum Class_327mRdjAqNoPaemJ {
      PRE,
      POST;
   }
}
