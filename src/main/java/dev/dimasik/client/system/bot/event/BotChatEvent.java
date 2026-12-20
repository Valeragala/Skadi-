package dev.dimasik.client.system.bot.event;

import dev.dimasik.client.system.bot.client.BotClient;
import net.minecraft.network.chat.Component;

public class BotChatEvent implements BotEvent {
   public final BotClient botClient;
   public final Component text;
   public final boolean serverMessage;

   public BotClient getBot() {
      return this.botClient;
   }

   public Component InventorySetting() {
      return this.text;
   }

   public BotChatEvent(BotClient var1, Component var2) {
      this(var1, var2, false);
   }

   public BotChatEvent(BotClient var1, Component var2, boolean serverMessage) {
      this.botClient = var1;
      this.text = var2;
      this.serverMessage = serverMessage;
   }
}
