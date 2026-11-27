package dev.dimasik.client.system.command;

import dev.dimasik.client.system.core.MinecraftContext;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.concurrent.CompletableFuture;

public class CommandComponent implements MinecraftContext, ArgumentType<Integer> {
   private final CommandComponent.L8l4X9BRIyc3YbU9 f_489;

   public <S> CompletableFuture<Suggestions> listSuggestions(CommandContext<S> var1, SuggestionsBuilder var2) {
      if (this.f_489 == CommandComponent.L8l4X9BRIyc3YbU9.f_486) {
         var2.suggest((int)Math.round(f_11537.player.getX()));
      } else if (this.f_489 == CommandComponent.L8l4X9BRIyc3YbU9.f_487) {
         var2.suggest((int)Math.round(f_11537.player.getY()));
      } else {
         var2.suggest((int)Math.round(f_11537.player.getZ()));
      }

      return var2.buildFuture();
   }

   public CommandComponent(CommandComponent.L8l4X9BRIyc3YbU9 var1) {
      this.f_489 = var1;
   }

   public Integer parse(StringReader var1) throws CommandSyntaxException {
      return var1.readInt();
   }

   public static CommandComponent coordinate(CommandComponent.L8l4X9BRIyc3YbU9 var0) {
      return new CommandComponent(var0);
   }

   public enum L8l4X9BRIyc3YbU9 {
      f_486,
      f_487,
      f_488;
   }
}
