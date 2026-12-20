package dev.dimasik.client.system.bot.client;

import net.minecraft.network.chat.Component;

public record ChatMessage(String time, Component text) {
}
