package dev.dimasik.client.system.doublejoin;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.EntityHitResult;

/** Translate guest actions through the host's player and authenticated connection. */
public final class MirrorInput {
    private ServerboundPlayerActionPacket mining;
    private Input held = Input.EMPTY;

    public void tick(Minecraft mc, LanSession lan) {
        for (Packet<?> packet; (packet = lan.poll()) != null;) apply(mc, lan, packet);
        var keys = mc.options;
        keys.keyUp.setDown(held.forward());
        keys.keyDown.setDown(held.backward());
        keys.keyLeft.setDown(held.left());
        keys.keyRight.setDown(held.right());
        keys.keyShift.setDown(held.shift());
        keys.keySprint.setDown(held.sprint());
        keys.keyJump.setDown(held.jump());
        keys.keyUse.setDown(mc.player.isUsingItem());
        if (mining != null) {
            if (!near(mc, mining.getPos()) || mc.level.isEmptyBlock(mining.getPos())) mining = null;
            else mc.gameMode.continueDestroyBlock(mining.getPos(), mining.getDirection());
        }
    }

    private boolean near(Minecraft mc, BlockPos pos) {
        return mc.player.getEyePosition().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 49;
    }

    private void apply(Minecraft mc, LanSession lan, Packet<?> packet) {
        var player = mc.player;
        var game = mc.gameMode;
        var menu = player.containerMenu;
        if (packet instanceof ServerboundChatPacket p) {
            if (validChat(p.message())) player.connection.sendChat(p.message());
        } else if (packet instanceof ServerboundChatCommandPacket p) {
            if (validChat(p.command())) player.connection.sendCommand(p.command());
        } else if (packet instanceof ServerboundChatCommandSignedPacket p) {
            if (validChat(p.command())) player.connection.sendCommand(p.command());
        } else if (packet instanceof ServerboundPlayerInputPacket p) held = p.input();
        else if (packet instanceof ServerboundMovePlayerPacket p) {
            float yaw = p.getYRot(player.getYRot()), pitch = p.getXRot(player.getXRot());
            if (Float.isFinite(yaw) && Float.isFinite(pitch)) {
                player.setYRot(yaw);
                player.setXRot(Math.clamp(pitch, -90f, 90f));
            }
        } else if (packet instanceof ServerboundPlayerAbilitiesPacket p && player.getAbilities().mayfly) {
            player.getAbilities().flying = p.isFlying();
            player.onUpdateAbilities();
        } else if (packet instanceof ServerboundClientCommandPacket p
                && p.getAction() == ServerboundClientCommandPacket.Action.PERFORM_RESPAWN && player.isDeadOrDying()) {
            player.respawn();
        } else if (packet instanceof ServerboundSetCarriedItemPacket p && p.getSlot() >= 0 && p.getSlot() < 9) {
            player.getInventory().setSelectedSlot(p.getSlot());
        } else if (packet instanceof ServerboundAttackPacket p) {
            var target = mc.level.getEntity(p.entityId());
            if (target != null && target != player && target.distanceToSqr(player) < 49) game.attack(player, target);
        } else if (packet instanceof ServerboundInteractPacket p) {
            var target = mc.level.getEntity(p.entityId());
            if (target != null && target != player && target.distanceToSqr(player) < 49 && p.location().lengthSqr() < 100)
                game.interact(player, target, new EntityHitResult(target, target.position().add(p.location())), p.hand());
        } else if (packet instanceof ServerboundSwingPacket p) player.swing(p.getHand());
        else if (packet instanceof ServerboundUseItemOnPacket p && near(mc, p.getHitResult().getBlockPos())) {
            game.useItemOn(player, p.getHand(), p.getHitResult());
            lan.send(new ClientboundBlockChangedAckPacket(p.getSequence()));
        } else if (packet instanceof ServerboundUseItemPacket p) {
            game.useItem(player, p.getHand());
            lan.send(new ClientboundBlockChangedAckPacket(p.getSequence()));
        } else if (packet instanceof ServerboundPlayerActionPacket p) {
            switch (p.getAction()) {
                case START_DESTROY_BLOCK -> {
                    if (near(mc, p.getPos()) && game.startDestroyBlock(p.getPos(), p.getDirection())) mining = p;
                }
                case ABORT_DESTROY_BLOCK -> { mining = null; game.stopDestroyBlock(); }
                case STOP_DESTROY_BLOCK -> {
                    if (mining != null && near(mc, p.getPos())) game.continueDestroyBlock(mining.getPos(), mining.getDirection());
                    mining = null;
                }
                case RELEASE_USE_ITEM -> game.releaseUsingItem(player);
                case DROP_ITEM -> player.drop(false);
                case DROP_ALL_ITEMS -> player.drop(true);
                case SWAP_ITEM_WITH_OFFHAND -> player.connection.send(new ServerboundPlayerActionPacket(p.getAction(), BlockPos.ZERO, net.minecraft.core.Direction.DOWN));
                default -> {}
            }
            if (p.getSequence() > 0) lan.send(new ClientboundBlockChangedAckPacket(p.getSequence()));
        } else if (packet instanceof ServerboundContainerClickPacket p && p.containerId() == menu.containerId
                && (p.slotNum() == -999 || p.slotNum() >= 0 && p.slotNum() < menu.slots.size())) {
            game.handleContainerInput(menu.containerId, p.slotNum(), p.buttonNum(), p.containerInput(), player);
        } else if (packet instanceof ServerboundContainerClosePacket p && p.getContainerId() == menu.containerId && menu.containerId != 0) {
            player.closeContainer();
        } else if (packet instanceof ServerboundContainerButtonClickPacket p && p.containerId() == menu.containerId) {
            game.handleInventoryButtonClick(menu.containerId, p.buttonId());
        }
    }

    private static boolean validChat(String text) {
        return !text.isBlank() && text.length() <= 256 && text.codePoints().allMatch(StringUtil::isAllowedChatCharacter);
    }
}
