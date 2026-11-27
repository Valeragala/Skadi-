package dev.dimasik.mixin;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.render.GuiRendererData;
import dev.dimasik.client.system.render.WingPreviewRenderer;
import dev.dimasik.client.system.ui.UiRenderUtils;
import dev.dimasik.client.system.render.GuiRenderer4;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.render.GuiRenderer;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.render.GuiRenderer2;
import dev.dimasik.client.system.render.GuiRenderer3;
import dev.dimasik.client.system.render.GuiRendererData2;
import dev.dimasik.client.system.render.GuiRendererData3;
import dev.dimasik.client.module.autobuy.history.PurchaseHistoryWidget;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.render.GuiRenderer.class)
public class GuiRendererMixin {
   @Shadow
   @Final
   @Mutable
   private Map<Class<? extends PictureInPictureRenderState>, PictureInPictureRenderer<?>> pictureInPictureRenderers;

   @Inject(method = "<init>", at = @At("TAIL"))
   private void addWingRenderer(CallbackInfo var1) {
      HashMap var2 = new HashMap<>(this.pictureInPictureRenderers);
      var2.put(GuiRendererData2.class, new WingPreviewRenderer());
      var2.put(GuiRendererData3.class, new GuiRenderer());
      var2.put(GuiRendererData.class, new GuiRenderer2());
      this.pictureInPictureRenderers = Map.copyOf(var2);
   }

   @Inject(method = "render()V", at = @At("TAIL"))
   private void renders(CallbackInfo var1) {
      if (!UiRenderUtils.m_2883()) {
         AimAssistEvent.LeCf1iKfPVPci6zr var2 = new AimAssistEvent.LeCf1iKfPVPci6zr(
            (float)Minecraft.getInstance().mouseHandler.xpos(), (float)Minecraft.getInstance().mouseHandler.ypos()
         );
         DimasikClient.m_9057().m_9051().m_9708(var2);
         GuiRenderer3.m_8060();
         GuiRenderer4.m_4695();
         PurchaseHistoryWidget.renderOverlay();
      }

      AimbotComponent5.m_4867();
   }
}
