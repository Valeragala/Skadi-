package dev.dimasik.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeMixin {
   @Accessor("destroyBlockPos")
   BlockPos skadi$getDestroyBlockPos();

   @Invoker("ensureHasSentCarriedItem")
   void syncSelectedSlot$drug();

   @Invoker("startPrediction")
   void startPrediction$skadi(ClientLevel level, PredictiveAction packetCreator);

   @Accessor("destroyProgress")
   float getCurrentBreakingProgress();

   @Accessor("destroyProgress")
   void setCurrentBreakingProgress(float var1);

   @Accessor("destroyDelay")
   int getBlockBreakingCooldown();

   @Accessor("destroyDelay")
   void setBlockBreakingCooldown(int var1);

   @Accessor("destroyingItem")
   ItemStack getDestroyingItem();

   @Accessor("destroyingItem")
   void setDestroyingItem(ItemStack stack);
}
