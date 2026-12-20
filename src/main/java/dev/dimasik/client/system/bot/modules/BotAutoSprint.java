package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.world.BotPlayer;
import net.minecraft.world.entity.player.Input;

public class BotAutoSprint extends BotModule {
   public BotAutoSprint() {
      super("AutoSprint", "Автоматический спринт");
   }

   @BotEventTarget
   public void onTick(BotTickEvent event) {
      BotPlayer player = event.getPlayer();
      if (player != null && player.input != null && player.input.keyPresses.forward() && player.canSprint()) {
         Input current = player.input.keyPresses;
         player.input.keyPresses = new Input(current.forward(), current.backward(), current.left(), current.right(), current.jump(), current.shift(), true);
         player.setSprinting(true);
      }
   }
}
