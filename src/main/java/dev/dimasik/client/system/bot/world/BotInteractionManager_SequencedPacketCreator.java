package dev.dimasik.client.system.bot.world;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerGamePacketListener;

@FunctionalInterface
public interface BotInteractionManager_SequencedPacketCreator {
   Packet<ServerGamePacketListener> predict(int var1);
}
