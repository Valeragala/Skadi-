package dev.dimasik.client.system.bot.net;

import dev.dimasik.client.system.bot.world.BotPlayer;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.SharedSuggestionProvider.ElementSuggestionType;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ClientboundCustomChatCompletionsPacket.Action;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;

public final class BotCommandSource implements SharedSuggestionProvider {
   public final BotPlayHandler handler;
   public int completionId = -1;
   public CompletableFuture<Suggestions> pendingCommandCompletion;
   public final Set<String> chatSuggestions = new HashSet<>();
   public Consumer<Suggestions> onSuggestionsReceived;

   BotCommandSource(BotPlayHandler var1) {
      this.handler = var1;
   }

   @Override
   public Collection<String> getOnlinePlayerNames() {
      Collection<String> arraylist = new ArrayList<>();

      for (PlayerInfo playerlistentry : this.handler.getOnlinePlayers()) {
         arraylist.add(playerlistentry.getProfile().name());
      }

      return arraylist;
   }

   @Override
   public synchronized Collection<String> getCustomTabSuggestions() {
      if (this.chatSuggestions.isEmpty()) {
         return this.getOnlinePlayerNames();
      } else {
         HashSet<String> hashset = new HashSet<>(this.getOnlinePlayerNames());
         hashset.addAll(this.chatSuggestions);
         return hashset;
      }
   }

   @Override
   public Collection<String> getAllTeams() {
      return this.handler.getScoreboard().getTeamNames();
   }

   @Override
   public Stream<Identifier> getAvailableSounds() {
      return BuiltInRegistries.SOUND_EVENT.keySet().stream();
   }

   public boolean hasPermissionLevel(int level) {
      BotPlayer botplayer = this.handler.getPlayer();
      return botplayer != null ? botplayer.getPermissionLevel() >= level : level == 0;
   }

   @Override
   public PermissionSet permissions() {
      BotPlayer player = this.handler.getPlayer();
      return player == null ? PermissionSet.NO_PERMISSIONS : player.permissions();
   }

   @Override
   public CompletableFuture<Suggestions> suggestRegistryElements(
      ResourceKey<? extends Registry<?>> registryRef, ElementSuggestionType suggestedIdType, SuggestionsBuilder builder, CommandContext<?> context
   ) {
      return this.registryAccess()
         .lookup(registryRef)
         .map(lookup -> {
            this.suggestRegistryElements(lookup, suggestedIdType, builder);
            return builder.buildFuture();
         })
         .orElseGet(() -> this.customSuggestion(context));
   }

   @Override
   public synchronized CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
      if (this.pendingCommandCompletion != null) {
         this.pendingCommandCompletion.cancel(false);
      }

      CompletableFuture<Suggestions> completablefuture = new CompletableFuture<>();
      this.pendingCommandCompletion = completablefuture;
      int i = ++this.completionId;
      this.handler.send(new ServerboundCommandSuggestionPacket(i, context.getInput()));
      return completablefuture;
   }

   @Override
   public Set<ResourceKey<Level>> levels() {
      return this.handler.getWorldKeys();
   }

   @Override
   public RegistryAccess registryAccess() {
      return this.handler.getRegistryAccess();
   }

   @Override
   public FeatureFlagSet enabledFeatures() {
      return this.handler.getEnabledFeatures();
   }

   public synchronized void requestSuggestions(String input) {
      int i = ++this.completionId;
      this.handler.send(new ServerboundCommandSuggestionPacket(i, input));
   }

   synchronized void onCommandSuggestions(int var1, Suggestions var2) {
      if (this.onSuggestionsReceived != null) {
         this.onSuggestionsReceived.accept(var2);
      }

      if (var1 == this.completionId && this.pendingCommandCompletion != null) {
         this.pendingCommandCompletion.complete(var2);
         this.pendingCommandCompletion = null;
         this.completionId = -1;
      }
   }

   synchronized void onChatSuggestions(Action var1, List<String> var2) {
      switch (var1) {
         case ADD:
            this.chatSuggestions.addAll(var2);
            break;
         case REMOVE:
            var2.forEach(this.chatSuggestions::remove);
            break;
         case SET:
            this.chatSuggestions.clear();
            this.chatSuggestions.addAll(var2);
      }
   }
}
