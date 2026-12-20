package dev.dimasik.client.system.ui;

import dev.dimasik.client.setting.impl.PreviewSetting;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.graphics.skadi.TargetEspPreview;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.ui.screen.Screen_8;
import net.minecraft.client.Minecraft;

/** The TargetESP preview box in the ClickGui: the dummy with the picked effect, dragged with the mouse to turn it. */
public class TargetPreviewControl extends SettingControl<PreviewSetting> {
   private static final float LABEL_HEIGHT = 16.0F;
   private static final float LABEL_TEXT_X = 2.0F;
   private static final float LABEL_TEXT_Y = 4.0F;
   private static final int LABEL_TEXT_SIZE = 12;
   private static final float BOX_RADIUS = 7.0F;
   private static final float BOX_INSET = 1.0F;
   private static final float BOTTOM_GAP = 4.0F;
   private static final float BACKGROUND_ALPHA = 0.55F;
   private static final float BLOCK_SIZE_FACTOR = 0.3F;

   private boolean dragging;
   private float lastMouseX;
   private float lastMouseY;

   public TargetPreviewControl(PreviewSetting var1) {
      super(var1, LABEL_HEIGHT + var1.boxHeight() + BOTTOM_GAP);
   }

   @Override
   public void m_694() {
      this.m_2322();
   }

   @Override
   public void m_2322() {
      this.dragging = false;
      TargetEspPreview.get().endDrag();
   }

   @Override
   public void m_700(float var1, float var2, int var3) {
      if (var3 == 0 && AimAssistUtils2.m_2697(var1, var2, this.f_18143, this.boxY(), this.f_18145, this.boxHeight())) {
         this.dragging = true;
         this.lastMouseX = var1;
         this.lastMouseY = var2;
         TargetEspPreview.get().beginDrag();
      }
   }

   @Override
   public void m_2083(float var1, float var2, int var3) {
      this.dragging = false;
      TargetEspPreview.get().endDrag();
   }

   @Override
   public void m_701(float var1, float var2, float var3) {
      this.f_18146 = LABEL_HEIGHT + this.boxHeight() + BOTTOM_GAP;
      float boxY = this.boxY();
      float boxHeight = this.boxHeight();
      if (this.dragging) {
         TargetEspPreview.get().drag(var1 - this.lastMouseX, var2 - this.lastMouseY);
         this.lastMouseX = var1;
         this.lastMouseY = var2;
      }

      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(this.f_18147.m_8764()),
         this.f_18143 + LABEL_TEXT_X,
         this.f_18144 + LABEL_TEXT_Y,
         LABEL_TEXT_SIZE,
         ThemeEditor.m_3820(ThemeColorRole.TEXT)
      );
      AimbotComponent5.m_4817(
         this.f_18143,
         boxY,
         this.f_18145,
         boxHeight,
         BOX_RADIUS,
         AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.BACKGROUND), BACKGROUND_ALPHA)
      );
      AimbotComponent5.m_4854(
         this.f_18143, boxY, this.f_18145, boxHeight, 1.0F, BOX_RADIUS, ThemeEditor.m_3820(ThemeColorRole.OUTLINE)
      );

      Minecraft mc = Minecraft.getInstance();
      net.minecraft.client.gui.GuiGraphicsExtractor frame = mc.gui.screen() instanceof Screen_8 var8
         ? var8.getFrameContext()
         : mc.gui.screen() instanceof dev.dimasik.client.ui.screen.NeoClickGuiScreen neo ? neo.getFrameContext() : null;
      if (frame != null) {
         TargetEspPreview.get()
            .submit(
               frame,
               this.f_18143 + BOX_INSET,
               boxY + BOX_INSET,
               this.f_18145 - BOX_INSET * 2.0F,
               boxHeight - BOX_INSET * 2.0F,
               boxHeight * BLOCK_SIZE_FACTOR,
               mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)
            );
      }
   }

   private float boxY() {
      return this.f_18144 + LABEL_HEIGHT;
   }

   private float boxHeight() {
      return this.f_18147.boxHeight();
   }
}
