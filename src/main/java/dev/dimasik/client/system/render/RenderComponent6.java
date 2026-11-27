package dev.dimasik.client.system.render;

import dev.dimasik.client.system.animation.PositionAnimation;
import dev.dimasik.client.system.animation.PositionAnimationController;
import dev.dimasik.client.system.core.VectorComponent2;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public final class RenderComponent6 extends VertexRendererBase {
   private final VertexAnimationBase f_24562 = m_3989(0, 0);
   private final VertexAnimationBase f_24563;
   private final VertexAnimationBase f_24564;
   private static final float f_24565 = -8.0F;
   private static final float f_24566 = 0.5F;
   private static final float f_24567 = -16.0F;
   private static final float f_24568 = -8.0F;
   private static final float f_24569 = -0.5F;

   public RenderComponent6() {
      this.f_24563 = VectorComponent2.m_8864(0.0F, f_24565, 0.0F, 16, 16, 0, 0, 64, 64);
      this.f_24563.m_3361(f_24566, 1.0F, 2.0F);
      this.f_24564 = VectorComponent2.m_8864(f_24567, f_24568, 0.0F, 16, 16, 16, 0, 64, 64);
      this.f_24564.m_3361(f_24569, 1.0F, 2.0F);
      this.f_24562.m_3360(this.f_24563);
      this.f_24562.m_3360(this.f_24564);
   }

   @Override
   public void m_2482(
      PositionAnimationController var1, float var2, PoseStack var3, VertexConsumer var4, int var5, int var6, float var7, float var8, float var9, float var10
   ) {
      PositionAnimation var11 = (PositionAnimation)var1;
      m_3990(this.f_24563, this.f_24564, var11.m_2842(0, var2));
      this.f_24562.m_3358(var3, var4, var5, var6, var7, var8, var9, var10);
   }
}
