package dev.dimasik.client.system.render;

import dev.dimasik.client.system.hud.TotemRenderStrategy;
import dev.dimasik.client.system.scripting.LuaExposed;


import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;

public class RenderComponent7 {
   private final ArrayList<TotemRenderStrategy> f_10566 = new ArrayList<>();

   @LuaExposed("rotateZ")
   public void m_3609(int var1, int var2, float var3) {
      for (int var4 = var1; var4 <= var2; var4++) {
         this.m_3618(var4, new RenderComponent10(var3, 0.0F, 0.0F, 0.0F));
      }
   }

   @LuaExposed("moveY")
   public void m_3610(int var1, int var2, float var3) {
      for (int var4 = var1; var4 <= var2; var4++) {
         this.m_3618(var4, new RenderComponent15(var3));
      }
   }

   @LuaExposed("rotateX")
   public void m_3611(int var1, int var2, float var3, float var4, float var5, float var6) {
      for (int var7 = var1; var7 <= var2; var7++) {
         this.m_3618(var7, new RenderComponent9(var3, var4, var5, var6));
      }
   }

   public void m_3612() {
      this.f_10566.clear();
   }

   @LuaExposed("moveZ")
   public void m_3613(int var1, int var2, float var3) {
      for (int var4 = var1; var4 <= var2; var4++) {
         this.m_3618(var4, new RenderComponent12(var3));
      }
   }

   @LuaExposed("rotateY")
   public void m_3614(int var1, int var2, float var3, float var4, float var5, float var6) {
      for (int var7 = var1; var7 <= var2; var7++) {
         this.m_3618(var7, new RenderComponent8(var3, var4, var5, var6));
      }
   }

   @LuaExposed("rotateX")
   public void m_3615(int var1, int var2, float var3) {
      for (int var4 = var1; var4 <= var2; var4++) {
         this.m_3618(var4, new RenderComponent9(var3, 0.0F, 0.0F, 0.0F));
      }
   }

   @LuaExposed("scale")
   public void m_3616(int var1, int var2, float var3, float var4, float var5) {
      for (int var6 = var1; var6 <= var2; var6++) {
         this.m_3618(var6, new RenderComponent(var3, var4, var5));
      }
   }

   public void m_3617(int var1, PoseStack var2) {
      this.f_10566.reversed().forEach(var2x -> {
         if (var2x.f_23510 == var1) {
            var2x.m_886(var2);
         }
      });
   }

   private void m_3618(int var1, TotemRenderStrategy var2) {
      var2.f_23510 = var1;
      this.f_10566.add(var2);
   }

   @LuaExposed("rotateZ")
   public void m_3619(int var1, int var2, float var3, float var4, float var5, float var6) {
      for (int var7 = var1; var7 <= var2; var7++) {
         this.m_3618(var7, new RenderComponent10(var3, var4, var5, var6));
      }
   }

   @LuaExposed("rotateY")
   public void m_3620(int var1, int var2, float var3) {
      for (int var4 = var1; var4 <= var2; var4++) {
         this.m_3618(var4, new RenderComponent8(var3, 0.0F, 0.0F, 0.0F));
      }
   }

   @LuaExposed("moveX")
   public void m_3621(int var1, int var2, float var3) {
      for (int var4 = var1; var4 <= var2; var4++) {
         this.m_3618(var4, new RenderComponent2(var3));
      }
   }
}
