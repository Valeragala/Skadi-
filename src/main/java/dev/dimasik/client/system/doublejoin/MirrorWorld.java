package dev.dimasik.client.system.doublejoin;

import com.mojang.datafixers.util.Pair;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.chunk.status.ChunkStatus;

public final class MirrorWorld {
    private int teleport;
    private int ticks;
    private final Deque<Long> chunks = new ArrayDeque<>();

    public boolean begin(Minecraft mc, LanSession lan) {
        var player = mc.player;
        var center = player.chunkPosition();
        if (!lan.attach()) return false;
        chunks.clear();
        lan.send(new ClientboundSetChunkCacheCenterPacket(center.x(), center.z()));
        int radius = Math.min(32, mc.options.getEffectiveRenderDistance() + 3);
        var source = mc.level.getChunkSource();
        for (int r = 0; r <= radius; r++) {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != r) continue;
                int cx = center.x() + x, cz = center.z() + z;
                if (source.getChunk(cx, cz, ChunkStatus.FULL, false) != null)
                    chunks.add(((long)cx << 32) | (cz & 0xffffffffL));
            }
        }
        streamChunks(mc, lan);
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity == player || entity.isRemoved()) continue;
            // Vanilla rejects a painting without a horizontal direction and drops the connection.
            if (entity instanceof HangingEntity hanging)
                lan.send(new ClientboundAddEntityPacket(entity, hanging.getDirection().get3DDataValue(), hanging.getPos()));
            else lan.send(new ClientboundAddEntityPacket(entity, 0, entity.blockPosition()));
            var data = entity.getEntityData().getNonDefaultValues();
            if (data != null && !data.isEmpty()) lan.send(new ClientboundSetEntityDataPacket(entity.getId(), data));
            if (entity instanceof LivingEntity living) {
                List<Pair<EquipmentSlot,ItemStack>> equipment = new ArrayList<>();
                for (var slot : EquipmentSlot.values()) {
                    var stack = living.getItemBySlot(slot);
                    if (!stack.isEmpty()) equipment.add(Pair.of(slot,stack.copy()));
                }
                if (!equipment.isEmpty()) lan.send(new ClientboundSetEquipmentPacket(entity.getId(), equipment));
            }
        }
        lan.send(new ClientboundPlayerAbilitiesPacket(player.getAbilities()));
        lan.send(new ClientboundSetHealthPacket(player.getHealth(), player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel()));
        lan.send(new ClientboundSetExperiencePacket(player.experienceProgress, player.totalExperience, player.experienceLevel));
        inventory(lan, player.inventoryMenu);
        position(lan, player);
        lan.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.LEVEL_CHUNKS_LOAD_START, 0));
        return true;
    }

    private void streamChunks(Minecraft mc, LanSession lan) {
        var source = mc.level.getChunkSource();
        for (int i = 0; i < 8 && !chunks.isEmpty() && lan.canStreamChunks(); i++) {
            long pos = chunks.removeFirst();
            var chunk = source.getChunk((int)(pos >> 32), (int)pos, ChunkStatus.FULL, false);
            if (chunk != null) lan.send(new ClientboundLevelChunkWithLightPacket(chunk, source.getLightEngine(), null, null));
        }
    }

    public void tick(Minecraft mc, LanSession lan, boolean remote) {
        ticks++;
        streamChunks(mc, lan);
        var player = mc.player;
        if (!remote) position(lan, player);
        else if (ticks % 10 == 0) {
            // Correct drift without overwriting the guest's latest mouse movement.
            var pose = new PositionMoveRotation(player.position(), player.getDeltaMovement(), 0, 0);
            lan.send(new ClientboundPlayerPositionPacket(++teleport, pose, Set.of(Relative.X_ROT, Relative.Y_ROT)));
        }
        if (ticks % 4 == 0) {
            lan.send(new ClientboundSetHeldSlotPacket(player.getInventory().getSelectedSlot()));
            inventory(lan, player.containerMenu);
        }
    }

    public void position(LanSession lan, LocalPlayer player) {
        lan.send(new ClientboundPlayerPositionPacket(++teleport, PositionMoveRotation.of(player), Set.of()));
    }

    private void inventory(LanSession lan, AbstractContainerMenu menu) {
        NonNullList<ItemStack> items = NonNullList.create();
        for (var slot : menu.slots) items.add(slot.getItem().copy());
        lan.send(new ClientboundContainerSetContentPacket(menu.containerId, menu.getStateId(), items, menu.getCarried().copy()));
    }
}
