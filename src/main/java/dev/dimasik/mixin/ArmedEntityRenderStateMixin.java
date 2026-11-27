package dev.dimasik.mixin;

import dev.dimasik.client.system.inventory.ItemInHandUtils2;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ArmedEntityRenderState.class)
public class ArmedEntityRenderStateMixin {
   @ModifyArg(method = "extractArmedEntityRenderState", at = @At(value = "INVOKE",
      target = "Lnet/minecraft/client/renderer/item/ItemModelResolver;updateForLiving(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/world/entity/LivingEntity;)V"),
      index = 1, require = 2)
   private static ItemStack applyHeldCosmetic(ItemStackRenderState state, ItemStack stack, ItemDisplayContext context, LivingEntity owner) {
      return owner == Minecraft.getInstance().player ? ItemInHandUtils2.m_9508(stack) : stack;
   }
}
