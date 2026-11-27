package dev.dimasik.client.system.render;

import dev.dimasik.client.system.config.JsonComponent7;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

public final class RenderUtils {
   private static final JsonComponent7 f_17215 = m_5908();
   private static final float f_17216 = -5.0F;
   private static final float f_17217 = -1.0F;
   private static final float f_17218 = -5.0F;
   private static final float f_17219 = 10.0F;
   private static final float f_17220 = 10.0F;
   private static final float f_17221 = 10.0F;
   private static final float f_17222 = -0.4F;
   private static final float f_17223 = -0.4F;
   private static final float f_17224 = -0.4F;

   private RenderUtils() {
   }

   public static void m_5907(PoseStack var0, VertexConsumer var1, int var2, int var3, float var4) {
      RenderUtils2.m_8461(var0, var1, f_17215, var2, var3, 1.0F, 1.0F, 1.0F, var4);
   }

   private static JsonComponent7 m_5908() {
      JsonComponent7 var0 = new JsonComponent7();
      JsonComponent7.Class_35mRGIE8PAfJVyZl var1 = new JsonComponent7.Class_35mRGIE8PAfJVyZl();
      JsonComponent7.OEWgHNBow2JGSUTl var2 = new JsonComponent7.OEWgHNBow2JGSUTl();
      var2.f_26046 = f_17216;
      var2.f_26047 = f_17217;
      var2.f_26048 = f_17218;
      var2.f_26049 = f_17219;
      var2.f_26050 = f_17220;
      var2.f_26051 = f_17221;
      var2.f_26060 = f_17222;
      var2.f_26061 = f_17223;
      var2.f_26062 = f_17224;
      var1.f_26043.add(var2);
      var0.f_26068.add(var1);
      return var0;
   }
}
