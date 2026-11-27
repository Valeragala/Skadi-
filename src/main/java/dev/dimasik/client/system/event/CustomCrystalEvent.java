package dev.dimasik.client.system.event;


import lombok.Generated;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

public class CustomCrystalEvent implements ClientEvent {
   private final Entity f_484;
   private final EntityRenderState f_485;

   @Generated
   public CustomCrystalEvent(Entity var1, EntityRenderState var2) {
      this.f_484 = var1;
      this.f_485 = var2;
   }

   @Generated
   public EntityRenderState m_837() {
      return this.f_485;
   }

   @Generated
   public Entity m_838() {
      return this.f_484;
   }
}
