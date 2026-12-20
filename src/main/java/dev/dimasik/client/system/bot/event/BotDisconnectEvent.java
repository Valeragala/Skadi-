package dev.dimasik.client.system.bot.event;

import dev.dimasik.client.system.bot.client.BotClient;
import net.minecraft.network.chat.Component;

public class BotDisconnectEvent implements BotEvent {
   public final BotClient botClient4;
   public final Component text2;

   public BotClient getBot() {
      return this.botClient4;
   }

   public Component ItemDebug() {
      return this.text2;
   }

   public BotDisconnectEvent(BotClient var1, Component var2) {
      this.botClient4 = var1;
      this.text2 = var2;
   }
}
