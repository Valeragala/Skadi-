package dev.dimasik.client.system.render;

import dev.dimasik.client.system.hud.TotemRenderOption;
import dev.dimasik.client.system.hud.TotemRenderStrategy;


import com.mojang.blaze3d.vertex.PoseStack;

public class RenderComponent extends TotemRenderStrategy implements TotemRenderOption {
   public float f_647;
   public float f_648;
   public float f_649;

   @Override
   public void m_886(PoseStack var1) {
      var1.scale(this.f_647, this.f_648, this.f_649);
   }

   public RenderComponent(float var1, float var2, float var3) {
      this.f_647 = var1;
      this.f_648 = var2;
      this.f_649 = var3;
   }
}
