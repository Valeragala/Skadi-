package dev.dimasik.mixin;

import dev.dimasik.client.system.visual.ChamsAccess;
import dev.dimasik.client.system.visual.SeeInvisibleMarker;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements ChamsAccess, SeeInvisibleMarker {
   @Unique
   private int dimasik$entityId;
   @Unique
   private boolean dimasik$seeInvisibleRevealed;
   private static final int f_36636 = Integer.MIN_VALUE;

   public EntityRenderStateMixin() {
      this.dimasik$entityId = f_36636;
   }

   @Override
   public int dimasik$getEntityId() {
      return this.dimasik$entityId;
   }

   @Override
   public void dimasik$setEntityId(int var1) {
      this.dimasik$entityId = var1;
   }

   @Override
   public boolean dimasik$isSeeInvisibleRevealed() {
      return this.dimasik$seeInvisibleRevealed;
   }

   @Override
   public void dimasik$setSeeInvisibleRevealed(boolean revealed) {
      this.dimasik$seeInvisibleRevealed = revealed;
   }
}
