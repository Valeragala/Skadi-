package dev.dimasik.client.system.render;

import dev.dimasik.client.system.animation.AnimationMath;
import dev.dimasik.client.system.animation.PositionAnimationController;


import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

public abstract class VertexRendererBase {
   public abstract void m_2482(
      PositionAnimationController var1, float var2, PoseStack var3, VertexConsumer var4, int var5, int var6, float var7, float var8, float var9, float var10
   );

   public static VertexAnimationBase m_3989(int var0, int var1) {
      return new VertexAnimationBase(64, 64, var0, var1);
   }

   public static void m_3990(VertexAnimationBase var0, VertexAnimationBase var1, Vec3 var2) {
      var1.f_10058 = var0.f_10058 = AnimationMath.m_4030((float)var2.x);
      var0.f_10059 = AnimationMath.m_4030((float)var2.y);
      var1.f_10059 = -var0.f_10059;
      var0.f_10060 = AnimationMath.m_4030((float)var2.z);
      var1.f_10060 = -var0.f_10060;
   }
}
