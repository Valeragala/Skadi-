package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BotModuleManager {
   public final BotClient client;
   public final Map<String, BotModule> modules = new LinkedHashMap<>();

   public BotModuleManager(BotClient var1) {
      this.client = var1;
      this.register(new BotAutoRegister());
      this.register(new BotAutoSprint());
      this.register(new BotChatHelper());
      this.register(new BotFullBright());
      this.register(new BotAutoCase());
      this.register(new BotAutoMine());
      this.register(new BotKTLeave());
      this.register(new BotPvPFarm());
      this.register(new BotPvPSell());
   }

   public static List<String> supportedModuleNames() {
      return List.of("AutoCase", "AutoMine", "AutoRegister", "AutoSprint", "ChatHelper", "FullBright", "KTLeave", "PvPFarm", "PvPSell");
   }

   public void register(BotModule var1) {
      var1.bind(this.client);
      if (var1.eventBus != null) {
         var1.eventBus.prepare(var1);
      }

      this.modules.put(var1.getNameLower(), var1);
   }

   public Collection<BotModule> getModules() {
      return this.modules.values().stream().sorted(Comparator.comparing(BotModule::getName, String.CASE_INSENSITIVE_ORDER)).toList();
   }

   public BotModule getModule(String var1) {
      return this.modules.get(var1.toLowerCase(Locale.ROOT));
   }

   public <T extends BotModule> T getModule(Class<T> var1) {
      for (BotModule botmodule : this.modules.values()) {
         if (var1.isInstance(botmodule)) {
            return (T)botmodule;
         }
      }

      return null;
   }

   public boolean setEnabled(String var1, boolean var2) {
      BotModule botmodule = this.getModule(var1);
      if (botmodule != null) {
         botmodule.setToggled(var2);
         return true;
      } else {
         return false;
      }
   }

   public void disableAll() {
      for (BotModule botmodule : this.modules.values()) {
         botmodule.setToggled(false);
      }
   }
}
