package dev.dimasik.client.system.render;

import dev.dimasik.client.system.hud.TotemRenderOption;
import dev.dimasik.client.system.hud.TotemRenderStrategy;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public class RenderComponent10 extends TotemRenderStrategy implements TotemRenderOption {
   private float f_30491;
   private float f_30492;
   private float f_30493;
   private float f_30494;

   public RenderComponent10(float var1, float var2, float var3, float var4) {
      this.f_30494 = var1;
      this.f_30491 = var2;
      this.f_30492 = var3;
      this.f_30493 = var4;
   }

   @Override
   public void m_886(PoseStack var1) {
      var1.rotateAround(Axis.ZP.rotationDegrees(this.f_30494), this.f_30491, this.f_30492, this.f_30493);
   }
}
