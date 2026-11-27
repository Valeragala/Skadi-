package dev.dimasik.client.system.chat;

import dev.dimasik.client.system.command.ClientCommand;
import dev.dimasik.client.system.command.CommandArgument;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.world.EntityComponent8;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.dimasik.client.DimasikClient;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;

public class FriendCommand extends ClientCommand {
   private final CommandArgument f_24720 = new CommandArgument();
   private final AhEvent2<ChatScreenEvent> f_24721 = this::m_7375;
   private static final String f_24722 = "friend";
   private static final String f_24723 = "add";
   private static final String f_24724 = "name";
   private static final String f_24725 = "fakeName";
   private static final String f_24726 = "remove";
   private static final String f_24727 = "name";
   private static final String f_24728 = "list";
   private static final String f_24729 = "clear";
   private static final String f_24730 = "name";
   private static final String f_24731 = "Очистил список друзей.";
   private static final String f_24732 = " -> ";
   private static final String f_24733 = "Protected";
   private static final String f_24734 = ", ";
   private static final String f_24735 = "Список друзей пуст.";
   private static final String f_24736 = "name";
   private static final String f_24737 = "fakeName";

   private void m_7369() {
      DimasikClient.m_9057().m_9049().m_2802().m_8843().m_5559();
   }

   @Override
   public void build(LiteralArgumentBuilder<ClientSuggestionProvider> var1) {
      ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)var1.then(
                  this.m_7628(f_24723)
                     .then(
                        ((RequiredArgumentBuilder)this.m_7624(f_24724, EntityComponent8.players(EntityComponent8.MSZdeeOsK03SSTKV.ALL))
                              .executes(var1x -> this.m_7377(var1x, null)))
                           .then(
                              this.m_7624(f_24725, StringArgumentType.greedyString())
                                 .executes(var1x -> this.m_7377(var1x, StringArgumentType.getString(var1x, f_24737)))
                           )
                     )
               ))
               .then(this.m_7628(f_24726).then(this.m_7624(f_24727, this.f_24720).executes(var1x -> {
                  String var2 = (String)var1x.getArgument(f_24736, String.class);
                  DimasikClient.m_9057().m_9049().m_2804().removeIf(var1xx -> var1xx.m_2795().equalsIgnoreCase(var2));
                  this.m_7369();
                  AiTesterUtils.m_6731(var2 + "");
                  return 1;
               }))))
            .then(this.m_7628(f_24728).executes(var0 -> {
               StringBuilder var1x = new StringBuilder();

               for (NameProtectionState var3 : DimasikClient.m_9057().m_9049().m_2804()) {
                  var1x.append(var3.m_2795()).append(f_24732).append(var3.m_2796() ? var3.m_2797() : f_24733);
                  if (var3 != DimasikClient.m_9057().m_9049().m_2804().getLast()) {
                     var1x.append(f_24734);
                  }
               }

               if (var1x.isEmpty()) {
                  AiTesterUtils.m_6731(f_24735);
               } else {
                  AiTesterUtils.m_6731(var1x.toString());
               }

               return 1;
            })))
         .then(this.m_7628(f_24729).executes(var1x -> {
            DimasikClient.m_9057().m_9049().m_2804().clear();
            this.m_7369();
            AiTesterUtils.m_6731(f_24731);
            return 1;
         }));
   }

   public FriendCommand() {
      super(f_24722);
   }

   public void m_7375(ChatScreenEvent var1) {
      this.f_24720.setList(DimasikClient.m_9057().m_9049().m_2804().m_2876());
   }

   private int m_7377(CommandContext<ClientSuggestionProvider> var1, String var2) {
      String var3 = (String)var1.getArgument(f_24730, String.class);
      DimasikClient.m_9057().m_9049().m_2804().m_2873(var3, var2);
      this.m_7369();
      if (var2 != null && !var2.isBlank()) {
         AiTesterUtils.m_6731(var3 + var2);
      } else {
         AiTesterUtils.m_6731(var3 + "");
      }

      return 1;
   }
}
