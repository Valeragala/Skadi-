package dev.dimasik.client.system.core;

import dev.dimasik.client.system.command.ClientCommand;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.dimasik.client.DimasikClient;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public final class UnhookCommand extends ClientCommand {
   private static final String f_12238 = "unhook";

   @Override
   public void build(LiteralArgumentBuilder<ClientSuggestionProvider> var1) {
      var1.executes(var0 -> {
         DimasikClient.m_9057().m_9049().m_2805().m_1648();
         return 1;
      });
   }

   public UnhookCommand() {
      super(f_12238);
   }
}
