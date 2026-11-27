package dev.dimasik.client.system.hud;


import com.mojang.blaze3d.vertex.PoseStack;

public class TotemRenderStrategy implements TotemRenderOption {
   public static int f_23509 = 0;
   public int f_23510 = 0;
   public int f_23511 = f_23509;

   public void m_886(PoseStack var1) {
   }

   public int m_7200() {
      return this.f_23511;
   }

   public void m_7201(int var1) {
      this.f_23511 = var1;
   }

   protected TotemRenderStrategy() {
   }
}
