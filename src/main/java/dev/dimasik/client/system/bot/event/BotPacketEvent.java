package dev.dimasik.client.system.bot.event;

import dev.dimasik.client.system.bot.client.BotClient;
import net.minecraft.network.protocol.Packet;

public class BotPacketEvent implements BotEvent {
   public final Packet<?> packet;
   public final BotClient botClient5;

   public BotClient getBot() {
      return this.botClient5;
   }

   public Packet<?> ItemScroller() {
      return this.packet;
   }

   public BotPacketEvent(BotClient var1, Packet<?> var2) {
      this.botClient5 = var1;
      this.packet = var2;
   }
}
