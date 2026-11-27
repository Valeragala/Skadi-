package dev.dimasik.mixin;

import dev.dimasik.client.system.world.LevelMixinUtils;
import dev.dimasik.client.system.world.LivingEntityMixinEvent3;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.client.gui.Hud$HeartType")
public class HudHeartTypeMixin {
   @Shadow
   @Final
   public static HudHeartTypeMixin NORMAL;

   @Inject(method = "forPlayer", at = @At("RETURN"), cancellable = true)
   private static void dimasik$removeHealthEffects(Player player, CallbackInfoReturnable<HudHeartTypeMixin> cir) {
      if (LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.HEALTH)) {
         cir.setReturnValue(NORMAL);
      }
   }
}
