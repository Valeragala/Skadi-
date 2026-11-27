package dev.dimasik.mixin;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.Ambience;
import dev.dimasik.client.module.render.Rain;
import dev.dimasik.client.module.misc.FonOptimaizer;
import dev.dimasik.client.system.world.LevelMixinUtils;
import dev.dimasik.client.system.world.LivingEntityMixinEvent3;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherEffectRendererMixin {
   @Inject(method = "render", at = @At("HEAD"), cancellable = true)
   private void cancelVanillaPrecipitation(CallbackInfo var1) {
      if (FonOptimaizer.isBackgroundOptimized(Minecraft.getInstance()) || shouldSuppressVanillaWeather()) {
         var1.cancel();
      }
   }

   private static boolean shouldSuppressVanillaWeather() {
      if (DimasikClient.m_9057() == null) {
         return false;
      }

      Ambience var0 = DimasikClient.m_9057().m_9049().m_2801().m_3511();
      return Rain.m_6679() || LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.RAIN) || var0 != null && var0.m_3012();
   }
}
