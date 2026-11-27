package dev.dimasik.client.system.render;

import dev.dimasik.client.system.hud.TotemRenderOption;
import dev.dimasik.client.system.hud.TotemRenderStrategy;


import com.mojang.blaze3d.vertex.PoseStack;

public class RenderComponent2 extends TotemRenderStrategy implements TotemRenderOption {
   public float f_6116;

   public RenderComponent2(float var1) {
      this.f_6116 = var1;
   }

   @Override
   public void m_886(PoseStack var1) {
      var1.translate(this.f_6116, 0.0F, 0.0F);
   }
}
