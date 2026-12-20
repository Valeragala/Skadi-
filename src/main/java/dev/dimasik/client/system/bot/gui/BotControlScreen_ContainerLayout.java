package dev.dimasik.client.system.bot.gui;

import net.minecraft.resources.Identifier;

record BotControlScreen_ContainerLayout(Identifier texture, int width, int height, int chestRows, int titleX, boolean centerTitle, boolean playerInventoryLabel) {
}
