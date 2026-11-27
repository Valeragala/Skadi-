package dev.dimasik.client.module.autobuy;

import java.util.Objects;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;

/** Matches the bought stack after inventory synchronization, without substituting another variant. */
final class SaleInventory {
    private SaleInventory() {}

    static boolean tradableSlot(int slot) { return slot >= 0 && slot < 36 || slot == 40; }

    static int menuSlot(int inventorySlot) {
        if (!tradableSlot(inventorySlot)) throw new IllegalArgumentException("Not a sale inventory slot");
        return inventorySlot == 40 ? 45 : inventorySlot < 9 ? inventorySlot + 36 : inventorySlot;
    }

    static int find(IntFunction<ItemStack> inventory, ItemStack item, int count, int selected) {
        int largerStack = -1;
        if (selected >= 0 && selected < 9) {
            ItemStack held = inventory.apply(selected);
            if (held.getCount() >= count && same(held, item)) {
                if (held.getCount() == count) return selected;
                largerStack = selected;
            }
        }
        for (int i = 0; i <= 40; i++) {
            if ((i == selected && i < 9) || !tradableSlot(i)) continue;
            ItemStack stack = inventory.apply(i);
            if (stack.getCount() < count || !same(stack, item)) continue;
            if (stack.getCount() == count) return i;
            if (largerStack < 0) largerStack = i;
        }
        return largerStack;
    }

    static boolean same(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return a.isEmpty() && b.isEmpty();
        if (ItemStack.isSameItemSameComponents(a, b)) return true;
        ResolvableProfile first = a.get(DataComponents.PROFILE);
        ResolvableProfile second = b.get(DataComponents.PROFILE);
        if (first == null || second == null || !Objects.equals(first.skinPatch(), second.skinPatch())) return false;
        var textures = first.partialProfile().properties().get("textures").stream()
                .map(com.mojang.authlib.properties.Property::value).collect(Collectors.toSet());
        var otherTextures = second.partialProfile().properties().get("textures").stream()
                .map(com.mojang.authlib.properties.Property::value).collect(Collectors.toSet());
        // Some servers recreate a skull's profile UUID on each inventory sync. Texture and all
        // gameplay components (name, lore, attributes, custom data) must still match exactly.
        if (textures.isEmpty() || !textures.equals(otherTextures)) return false;
        ItemStack left = a.copy();
        ItemStack right = b.copy();
        left.remove(DataComponents.PROFILE);
        right.remove(DataComponents.PROFILE);
        return ItemStack.isSameItemSameComponents(left, right);
    }
}
