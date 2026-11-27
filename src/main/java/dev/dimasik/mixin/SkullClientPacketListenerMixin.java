package dev.dimasik.mixin;

import dev.dimasik.client.module.misc.SkullFix;
import dev.dimasik.client.system.world.PendingBlockEntities;
import dev.dimasik.client.system.world.SkullProfileNbtFixer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class SkullClientPacketListenerMixin {
    @Inject(method = "handleBlockEntityData", at = @At("HEAD"))
    private void dimasik$normalizeSkullOnPacket(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null) {
                var pos = packet.getPos();
                if (!mc.level.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                    PendingBlockEntities.queue(pos, packet.getTag());
                }
            }
        } catch (Throwable ignored) {
        }

        SkullFix fix = SkullFix.getInstance();
        if (fix != null && !fix.m_776()) {
            return;
        }
        try {
            SkullProfileNbtFixer.normalize(packet.getTag());
        } catch (Exception ignored) {
        }
    }
}
