package dev.dimasik.client.system.event;


import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.HumanoidArm;

public class SwingAnimationsEvent extends CancellableEvent implements ClientEvent {
   public final PoseStack f_10271;
   public final HumanoidArm f_10272;
   public final float f_10273;

   public SwingAnimationsEvent(PoseStack var1, HumanoidArm var2, float var3) {
      this.f_10271 = var1;
      this.f_10272 = var2;
      this.f_10273 = var3;
   }
}
