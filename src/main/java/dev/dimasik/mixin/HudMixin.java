package dev.dimasik.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.SwingAnimations;
import dev.dimasik.client.system.chat.NameProtectComponent;
import dev.dimasik.client.system.chat.NameProtectComponent2;
import dev.dimasik.client.system.ui.UiRenderUtils;
import dev.dimasik.client.system.hud.ScoreboardHudElement;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.world.LevelMixinUtils;
import dev.dimasik.client.system.world.LivingEntityMixinEvent3;
import dev.dimasik.client.system.event.ArmedEntityRenderEvent;
import dev.dimasik.client.ui.screen.Screen_3;
import dev.dimasik.client.ui.screen.Screen_4;
import dev.dimasik.client.ui.screen.Screen_5;
import dev.dimasik.client.ui.screen.Screen_6;
import dev.dimasik.client.ui.screen.Screen_8;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudMixin {
   @Shadow
   @Final
   private static Identifier POWDER_SNOW_OUTLINE_LOCATION;

   @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
   private void hideVanillaHotbar(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      if (!UiRenderUtils.m_2883()) {
         AimAssistEvent.SUSXKajFiEmtJOMn var4 = new AimAssistEvent.SUSXKajFiEmtJOMn(
            (float)Minecraft.getInstance().mouseHandler.xpos(), (float)Minecraft.getInstance().mouseHandler.ypos(), var1
         );
         DimasikClient.m_9057().m_9051().m_9708(var4);
         if (var4.m_1581()) {
            var3.cancel();
         }
      }
   }

   @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
   private void hidePowderSnowOverlay(GuiGraphicsExtractor var1, Identifier var2, float var3, CallbackInfo var4) {
      if (var2 == POWDER_SNOW_OUTLINE_LOCATION && LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.POWDER_SNOW)) {
         var4.cancel();
      }
   }

   @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
   private void hideCrosshairInClickGui(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      if (!UiRenderUtils.m_2883()) {
         if (SwingAnimations.m_7265(Minecraft.getInstance().gui.screen())) {
            var3.cancel();
         } else {
            AimAssistEvent.T0zcSk3flslBWOtw var4 = new AimAssistEvent.T0zcSk3flslBWOtw(
               (float)Minecraft.getInstance().mouseHandler.xpos(), (float)Minecraft.getInstance().mouseHandler.ypos(), var1
            );
            DimasikClient.m_9057().m_9051().m_9708(var4);
            if (var4.m_1581()) {
               var3.cancel();
            }

            if (Minecraft.getInstance().gui.screen() instanceof Screen_8
               || Minecraft.getInstance().gui.screen() instanceof Screen_4
               || Minecraft.getInstance().gui.screen() instanceof Screen_5
               || Minecraft.getInstance().gui.screen() instanceof Screen_6) {
               var3.cancel();
            }

            if (Minecraft.getInstance().gui.screen() instanceof Screen_3) {
               var3.cancel();
            }
         }
      }
   }

   @Inject(method = "extractCameraOverlays", at = @At("HEAD"))
   private void render(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      if (!UiRenderUtils.m_2883()) {
         AimAssistEvent var4 = new AimAssistEvent(
            (float)Minecraft.getInstance().mouseHandler.xpos(), (float)Minecraft.getInstance().mouseHandler.ypos(), var1
         );
         DimasikClient.m_9057().m_9051().m_9708(var4);
      }
   }

   @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true)
   private void renderVignetteOverlay(GuiGraphicsExtractor var1, Entity var2, CallbackInfo var3) {
      if (LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.VIGNETTE)) {
         var3.cancel();
      }
   }

   @Inject(method = "extractTitle", at = @At("HEAD"), cancellable = true)
   private void renderTitleAndSubtitle(GuiGraphicsExtractor var1, DeltaTracker var2, CallbackInfo var3) {
      if (LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.TITLE)) {
         var3.cancel();
      }
   }

   @Inject(
      method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void renderScoreboardSidebar(GuiGraphicsExtractor var1, Objective var2, CallbackInfo var3) {
      NameProtectComponent.m_963();
      NameProtectComponent2.m_2246();
      if (LevelMixinUtils.m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.SCOREBOARD)) {
         ScoreboardHudElement var5 = ScoreboardHudElement.m_5279();
         if (var5 != null) {
            var5.m_5286();
         }

         NameProtectComponent2.m_2251();
         NameProtectComponent.m_943();
         var3.cancel();
      } else {
         ScoreboardHudElement var4 = ScoreboardHudElement.m_5279();
         if (var4 != null) {
            var4.m_5273(var1);
         }
      }
   }

   @Inject(method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V", at = @At("RETURN"))
   private void endScoreboardSidebar(GuiGraphicsExtractor var1, Objective var2, CallbackInfo var3) {
      ScoreboardHudElement var4 = ScoreboardHudElement.m_5279();
      if (var4 != null) {
         var4.m_5276(var1);
      }

      NameProtectComponent2.m_2251();
      NameProtectComponent.m_943();
   }

   @WrapOperation(
      method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V")
   )
   private void captureScoreboardFill(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5, int var6, Operation<Void> var7) {
      ScoreboardHudElement var8 = ScoreboardHudElement.m_5279();
      if (var8 != null) {
         var8.m_5268(var2, var3, var4, var5);
         if (var8.drawStyledFill(var1, var2, var3, var4, var5)) {
            return;
         }
      }

      var7.call(new Object[]{var1, var2, var3, var4, var5, var6});
   }

   @WrapOperation(
      method = "displayScoreboardSidebar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/scores/Objective;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"
      )
   )
   private void decorateScoreboardText(GuiGraphicsExtractor var1, Font var2, Component var3, int var4, int var5, int var6, boolean var7, Operation<Void> var8) {
      Component var9 = NameProtectComponent.m_972(var3);
      NameProtectComponent2.m_2242(var1, var2, var9, var4, var5);
      Component var10 = NameProtectComponent2.m_2247(var9);
      NameProtectComponent.m_953();

      try {
         var8.call(new Object[]{var1, var2, var10, var4, var5, var6, var7});
      } finally {
         NameProtectComponent.m_934();
      }
   }

   @ModifyExpressionValue(method = "extractItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedSlot()I"))
   private int replaceRenderedHotbarSlot(int var1) {
      if (UiRenderUtils.m_2883()) {
         return var1;
      }

      ArmedEntityRenderEvent var2 = ArmedEntityRenderEvent.f_36113.m_9809(var1);
      DimasikClient.m_9057().m_9051().m_9708(var2);
      return var2.m_9821();
   }
}
