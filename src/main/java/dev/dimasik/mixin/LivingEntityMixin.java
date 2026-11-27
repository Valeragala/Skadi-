package dev.dimasik.mixin;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface LivingEntityMixin {
   @Accessor("DATA_EFFECT_PARTICLES")
   static EntityDataAccessor<List<ParticleOptions>> dimasik$getEffectParticles() {
      throw new AssertionError();
   }

   @Invoker("getEffectiveGravity")
   double dimasik$getEffectiveGravity();
}
