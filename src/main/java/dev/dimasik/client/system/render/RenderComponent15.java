package dev.dimasik.client.system.render;

import dev.dimasik.client.system.hud.TotemRenderOption;
import dev.dimasik.client.system.hud.TotemRenderStrategy;


import com.mojang.blaze3d.vertex.PoseStack;

public class RenderComponent15 extends TotemRenderStrategy implements TotemRenderOption {
   public float f_36016;

   public RenderComponent15(float var1) {
      this.f_36016 = var1;
   }

   @Override
   public void m_886(PoseStack var1) {
      var1.translate(0.0F, this.f_36016, 0.0F);
   }
}
