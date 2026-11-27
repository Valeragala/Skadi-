package dev.dimasik.client.system.world;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;
import net.minecraft.world.InteractionHand;

public class LivingEntityMixinEvent2 extends CancellableEvent implements ClientEvent {
   private InteractionHand f_12396;
   private int f_12397;

   @Generated
   public void m_4467(InteractionHand var1) {
      this.f_12396 = var1;
   }

   @Generated
   public LivingEntityMixinEvent2(InteractionHand var1, int var2) {
      this.f_12396 = var1;
      this.f_12397 = var2;
   }

   @Generated
   public void m_4468(int var1) {
      this.f_12397 = var1;
   }

   @Generated
   public int m_4469() {
      return this.f_12397;
   }

   @Generated
   public InteractionHand m_4470() {
      return this.f_12396;
   }
}
