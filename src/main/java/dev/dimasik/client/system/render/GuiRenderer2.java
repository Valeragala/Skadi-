package dev.dimasik.client.system.render;

import dev.dimasik.client.system.visual.CosmeticCategory;


import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class GuiRenderer2 extends PictureInPictureRenderer<GuiRendererData> {
   private TransformingVertexConsumer f_17913;
   private static final float f_17914 = 0.5F;
   private static final float f_17915 = 15.0F;
   private static final float f_17916 = 205.0F;
   private static final float f_17917 = 15.0F;
   private static final float f_17918 = 205.0F;
   private static final int f_17919 = 15728880;
   private static final int f_17920 = 15728880;
   private static final String f_17921 = "backpack preview";
   private static final int f_17922 = 15728880;
   private static final int f_17923 = 15728880;

   protected void renderToTexture(GuiRendererData var1, PoseStack var2, SubmitNodeCollector var3) {
      Minecraft.getInstance().gameRenderer.lighting().setupFor(Entry.ENTITY_IN_UI);
      float var4 = (var1.m_2420() - var1.m_2421()) * f_17914;

      for (GuiRendererData.FmHMh8tB8MnHgILT var6 : var1.previews()) {
         var2.pushPose();
         if (this.f_17913 == null) {
            this.f_17913 = this.measure(var6.variant());
         }

         this.f_17913.fit(var2, var6.x() - var4, var6.y(), var6.width(), var6.height());
         TransformingVertexConsumer.orient(var2, f_17915, f_17916, false);
         var3.submitCustomGeometry(var2, RenderTypes.entityTranslucent(RenderComponent14.f_34714), (var1x, var2x) -> {
            PoseStack var3x = new PoseStack();
            var3x.last().set(var1x);
            RenderComponent14.m_9447(var3x, var2x, f_17923, OverlayTexture.NO_OVERLAY, var6.variant(), var6.alpha());
         });
         var3.submitCustomGeometry(var2, RenderTypes.entityTranslucent(RenderComponent14.f_34715), (var1x, var2x) -> {
            PoseStack var3x = new PoseStack();
            var3x.last().set(var1x);
            RenderComponent14.m_9451(var3x, var2x, f_17922, OverlayTexture.NO_OVERLAY, var6.alpha());
         });
         var2.popPose();
      }
   }

   protected float getTranslateY(int var1, int var2) {
      return 0.0F;
   }

   public Class<GuiRendererData> getRenderStateClass() {
      return GuiRendererData.class;
   }

   private TransformingVertexConsumer measure(CosmeticCategory var1) {
      TransformingVertexConsumer var2 = new TransformingVertexConsumer();
      PoseStack var3 = new PoseStack();
      TransformingVertexConsumer.orient(var3, f_17917, f_17918, false);
      RenderComponent14.m_9447(var3, var2, f_17919, OverlayTexture.NO_OVERLAY, var1, 1.0F);
      RenderComponent14.m_9451(var3, var2, f_17920, OverlayTexture.NO_OVERLAY, 1.0F);
      return var2;
   }

   protected String getTextureLabel() {
      return f_17921;
   }
}
