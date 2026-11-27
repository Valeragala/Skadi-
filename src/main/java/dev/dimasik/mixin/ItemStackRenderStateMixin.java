package dev.dimasik.mixin;

import dev.dimasik.client.system.render.FeatureRenderDispatcherUtils;
import dev.dimasik.client.system.render.FeatureRenderDispatcherUtils2;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.class)
public class ItemStackRenderStateMixin {
   @Inject(method = "clear", at = @At("HEAD"))
   private void hmiClear(CallbackInfo var1) {
      FeatureRenderDispatcherUtils2.m_7472();
      FeatureRenderDispatcherUtils.m_2452();
   }
}
