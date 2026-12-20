package dev.dimasik.client.system.bot.event;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;

public class BotRespawnEvent implements BotEvent {
   public final BotClient botClient2;
   public final BotWorld botWorld;
   public final BotPlayer botPlayer;

   public BotClient getBot() {
      return this.botClient2;
   }

   public BotWorld getWorld() {
      return this.botWorld;
   }

   public BotPlayer getPlayer() {
      return this.botPlayer;
   }

   public BotRespawnEvent(BotClient var1, BotWorld var2, BotPlayer var3) {
      this.botClient2 = var1;
      this.botWorld = var2;
      this.botPlayer = var3;
   }
}
