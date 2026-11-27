package dev.dimasik.client.system.aura;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import dev.dimasik.client.system.core.MinecraftContext;
import java.util.function.BooleanSupplier;

/** Executes swap, attack and restore on the client thread in packet order. */
public final class MaxDamageManager implements MinecraftContext {
    private final BooleanSupplier enabled;
    private final MaxDamageSelection selection;
    private boolean attacking;

    public MaxDamageManager(BooleanSupplier enabled, MaxDamageSelection selection) {
        this.enabled = enabled;
        this.selection = selection;
    }

    public void attack(Runnable action) {
        if (!enabled.getAsBoolean() || attacking || !canSwap()) {
            action.run();
            return;
        }
        int source = findSlot();
        if (source < 0) {
            action.run();
            return;
        }
        var player = f_11537.player;
        var level = f_11537.level;
        var menu = player.inventoryMenu;
        int menuSlot = source < 9 ? source + 36 : source;
        ItemStack original = player.getOffhandItem().copy();
        ItemStack damageItem = player.getInventory().getItem(source).copy();
        attacking = true;
        try {
            swap(menuSlot);
            action.run();
        } finally {
            try {
                // An attack event may disconnect, consume a totem or change the inventory.
                // Do not overwrite a newer inventory state with a blind second swap.
                if (f_11537.player == player && f_11537.level == level && f_11537.gameMode != null
                        && player.containerMenu == menu && menu.getCarried().isEmpty()
                        && ItemStack.matches(player.getOffhandItem(), damageItem)
                        && ItemStack.matches(player.getInventory().getItem(source), original)) {
                    swap(menuSlot);
                }
            } finally {
                attacking = false;
            }
        }
    }

    private boolean canSwap() {
        return f_11537.player != null && f_11537.level != null && f_11537.gameMode != null
                && f_11537.player.isAlive() && !f_11537.player.isUsingItem()
                && f_11537.player.containerMenu == f_11537.player.inventoryMenu
                && f_11537.player.inventoryMenu.getCarried().isEmpty();
    }

    /** -1 also means the selected item is already in the offhand. */
    private int findSlot() {
        String needle = MaxDamageText.normalize(selection.filter());
        double baseDamage = Math.max(1, f_11537.player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
        ItemAttributeModifiers weapon = f_11537.player.getMainHandItem().get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (weapon != null) baseDamage = Math.max(1, weapon.compute(Attributes.ATTACK_DAMAGE, baseDamage, EquipmentSlot.MAINHAND));

        ItemStack offhand = f_11537.player.getOffhandItem();
        int bestRank = rank(offhand, needle);
        double bestDamage = bestRank > 0 || !selection.hasSelection() ? score(offhand, baseDamage) : 0;
        int bestSlot = -1;
        for (int slot = 0; slot < 36; slot++) {
            // Never move the weapon currently used for this attack.
            if (slot == f_11537.player.getInventory().selected) continue;
            ItemStack stack = f_11537.player.getInventory().getItem(slot);
            if (stack.isEmpty()) continue;
            int rank = rank(stack, needle);
            if (selection.hasSelection() && rank == 0) continue;
            double damage = score(stack, baseDamage);
            if (rank > bestRank || (rank == bestRank && damage > bestDamage)) {
                bestRank = rank;
                bestDamage = damage;
                bestSlot = slot;
            }
        }
        return bestSlot;
    }

    private int rank(ItemStack stack, String needle) {
        if (stack.isEmpty()) return 0;
        // Items captured from a hand must match their full display name, never just PLAYER_HEAD.
        if (!selection.names().isEmpty()) return selection.matches(stack.getHoverName().getString()) ? 3 : 0;
        if (needle.isEmpty()) return 0;
        int nameRank = MaxDamageText.nameRank(stack.getHoverName().getString(), needle);
        if (nameRank > 0) return nameRank;
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null && lore.lines().stream().anyMatch(line -> MaxDamageText.normalize(line.getString()).contains(needle))) return 1;
        return 0;
    }

    private double score(ItemStack stack, double baseDamage) {
        if (stack.isEmpty()) return 0;
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            boolean hasOffhandDamage = modifiers.modifiers().stream().anyMatch(entry ->
                    entry.attribute().equals(Attributes.ATTACK_DAMAGE) && entry.slot().test(EquipmentSlot.OFFHAND));
            if (hasOffhandDamage) {
                return Math.max(0, modifiers.compute(Attributes.ATTACK_DAMAGE, baseDamage, EquipmentSlot.OFFHAND) - baseDamage);
            }
            // Ordinary weapons do not grant their main-hand damage from the offhand.
            if (modifiers.modifiers().stream().anyMatch(entry -> entry.attribute().equals(Attributes.ATTACK_DAMAGE))) return 0;
        }
        ItemLore lore = stack.get(DataComponents.LORE);
        double damage = 0;
        if (lore != null) {
            for (var line : lore.lines()) damage = Math.max(damage, MaxDamageText.damageBonus(line.getString(), baseDamage));
        }
        return damage;
    }

    private void swap(int menuSlot) {
        f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
                menuSlot, 40, ContainerInput.SWAP, f_11537.player);
    }
}
