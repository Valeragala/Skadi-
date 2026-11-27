package dev.dimasik.client.system.feature;


import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

public record HolyWorldData(Item item, Vec3 position, String world, int anarchy, long expiresAt) {
}
