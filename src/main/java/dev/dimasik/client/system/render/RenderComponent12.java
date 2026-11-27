package dev.dimasik.client.system.render;

import dev.dimasik.client.system.hud.TotemRenderOption;
import dev.dimasik.client.system.hud.TotemRenderStrategy;


import com.mojang.blaze3d.vertex.PoseStack;

public class RenderComponent12 extends TotemRenderStrategy implements TotemRenderOption {
   public float f_33137;

   public RenderComponent12(float var1) {
      this.f_33137 = var1;
   }

   @Override
   public void m_886(PoseStack var1) {
      var1.translate(0.0F, 0.0F, this.f_33137);
   }
}
