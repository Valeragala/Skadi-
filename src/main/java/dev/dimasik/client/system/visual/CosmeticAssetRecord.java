package dev.dimasik.client.system.visual;

import dev.dimasik.client.system.config.JsonComponent7;

import net.minecraft.resources.Identifier;

public record CosmeticAssetRecord(String key, String displayName, Identifier texture, JsonComponent7 model) {
}
