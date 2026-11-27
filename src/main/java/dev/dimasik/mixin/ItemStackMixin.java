package dev.dimasik.mixin;

import dev.dimasik.client.module.misc.AhHelper;
import dev.dimasik.client.system.inventory.ItemInHandAccess;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public class ItemStackMixin implements ItemInHandAccess {
   @Unique
   private int transform = -1;
   @Unique
   private int swingSpeed = 10;
   @Unique
   private int shouldRenderAsBlock = -1;

   @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
   private void formatAuctionPriceTooltip(CallbackInfoReturnable<List<Component>> cir) {
      List<Component> lines = cir.getReturnValue();
      List<Component> formatted = AhHelper.formatAuctionTooltip(lines);
      if (formatted != lines) cir.setReturnValue(formatted);
   }

   @Override
   public void hMI5_0$setTransform(boolean var1) {
      this.transform = var1 ? 1 : 0;
   }

   @Override
   public void hMI5_0$setTransform(int var1) {
      this.transform = var1;
   }

   @Override
   public int hMI5_0$getTransform() {
      return this.transform;
   }

   @Override
   public void hMI5_0$setSwingSpeed(int var1) {
      this.swingSpeed = var1;
   }

   @Override
   public int hMI5_0$getSwingSpeed() {
      return this.swingSpeed;
   }

   @Override
   public void hMI5_0$setRenderAsBlock(boolean var1) {
      this.shouldRenderAsBlock = var1 ? 1 : 0;
   }

   @Override
   public int hMI5_0$getRenderAsBlock() {
      return 0;
   }
}
