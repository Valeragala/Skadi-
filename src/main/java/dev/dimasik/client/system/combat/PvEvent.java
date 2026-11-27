package dev.dimasik.client.system.combat;

import dev.dimasik.client.system.event.ClientEvent;

import net.minecraft.network.protocol.Packet;

public record PvEvent(Packet<?> packet) implements ClientEvent {
}
