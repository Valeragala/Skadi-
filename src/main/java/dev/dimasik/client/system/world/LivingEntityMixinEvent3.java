package dev.dimasik.client.system.world;

import dev.dimasik.client.system.event.CancellableEvent;
import dev.dimasik.client.system.event.ClientEvent;

import lombok.Generated;

public class LivingEntityMixinEvent3 extends CancellableEvent implements ClientEvent {
   private final LivingEntityMixinEvent3.QfQnMomAbf3hjvZP f_35087;

   @Generated
   public LivingEntityMixinEvent3.QfQnMomAbf3hjvZP m_9502() {
      return this.f_35087;
   }

   @Generated
   public LivingEntityMixinEvent3(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP var1) {
      this.f_35087 = var1;
   }

   public enum QfQnMomAbf3hjvZP {
      FIRE,
      BOSSBAR,
      SCOREBOARD,
      TITLE,
      TOTEM,
      HURT_TIME,
      DESTROY_PARTICLES,
      RAIN,
      CAMERA_CLIP,
      SHADOWS,
      SMOKE,
      VIGNETTE,
      HOLOGRAMS,
      GRASS,
      HEALTH,
      BAD_EFFECTS,
      GLOWING,
      UNDERWATER_BLUR,
      DYNAMIC_FOV,
      POWDER_SNOW;
   }
}
