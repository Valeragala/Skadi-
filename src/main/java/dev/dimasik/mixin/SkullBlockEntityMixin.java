package dev.dimasik.mixin;

import dev.dimasik.client.module.misc.SkullFix;
import dev.dimasik.client.system.world.SkullProfileNbtFixer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntity.class)
public abstract class SkullBlockEntityMixin {
    @Inject(method = "loadStatic", at = @At("HEAD"))
    private static void dimasik$normalizeSkullOnLoad(BlockPos pos, BlockState state, CompoundTag tag, HolderLookup.Provider registries, CallbackInfoReturnable<BlockEntity> cir) {
        SkullFix fix = SkullFix.getInstance();
        if (fix != null && !fix.m_776()) {
            return;
        }
        try {
            SkullProfileNbtFixer.normalize(tag);
        } catch (Exception ignored) {
        }
    }
}
