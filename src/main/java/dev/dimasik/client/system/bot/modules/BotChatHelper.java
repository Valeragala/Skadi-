package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.module.misc.ChatHelper;
import dev.dimasik.client.system.bot.setting.BooleanSetting;
import dev.dimasik.client.system.bot.setting.Setting;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotAttach;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.world.WaypointManager;
import net.minecraft.core.BlockPos;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class BotChatHelper extends BotModule {
   public final BooleanSetting autoEventGps = new BooleanSetting("Авто-метка (/event)", true);
   public final BooleanSetting ahCalculator = new BooleanSetting("Калькулятор (/ah sell)", true);
   public final BooleanSetting russianLayout = new BooleanSetting("Печать по русский", true);
   public final BooleanSetting hideChat = new BooleanSetting("Скрывать чат", false);
   private String lastEventKey = "";
   private long lastEventTime;

   public BotChatHelper() {
      super("ChatHelper", "Помощник для чата");
      this.addSettings(this.autoEventGps, this.ahCalculator, this.russianLayout, this.hideChat);
   }

   private boolean active() {
      return BotAttach.botModuleEnabled(this.bot, this.getName());
   }

   /**
    * Значение настройки. В Brokke, когда клиент «пересаживался» в бота, вместо
    * настройки бота читалась одноимённая настройка модуля ChatHelper главного клиента.
    * Пересадка не перенесена ({@link BotAttach}), поэтому у бота всегда свои значения.
    */
   private boolean value(BooleanSetting setting) {
      return setting.getValue();
   }

   public String command(String command) {
      if (!this.active()) {
         return command;
      } else {
         if (this.value(this.russianLayout)) {
            command = ChatHelper.processRussianCommand(command);
         }

         if (this.value(this.ahCalculator)) {
            command = ChatHelper.processCalculator(command);
         }

         return command;
      }
   }

   public String message(String message) {
      if (this.active() && this.value(this.russianLayout) && message.startsWith(".")) {
         int end = message.indexOf(32);
         if (end < 0) {
            end = message.length();
         }

         return "." + ChatHelper.fixRussianLayout(message.substring(1, end)) + message.substring(end);
      } else {
         return message;
      }
   }

   public Long salePricePreview(String text) {
      if (this.active() && this.value(this.ahCalculator) && text.startsWith("/")) {
         String command = text.substring(1).trim();
         if (this.value(this.russianLayout)) {
            command = ChatHelper.processRussianCommand(command);
         }

         Matcher match = Pattern.compile("(?i)^ah (?:sell|dsell|bsell)\\s+(.+)$").matcher(command);
         return match.matches() ? ChatHelper.evaluateMath(match.group(1)) : null;
      } else {
         return null;
      }
   }

   public boolean incoming(Component text, boolean playerMessage) {
      if (!this.active()) {
         return false;
      } else {
         if (this.value(this.autoEventGps)) {
            ChatHelper.parseEventMessage(text.getString(), this::addWaypoint);
         }

         return this.value(this.hideChat) && ChatHelper.isPlayerChatMessage(text, playerMessage, this.bot.getName(), name -> {
            BotPlayHandler handler = this.bot.getPlayHandler();
            return handler != null && handler.getOnlinePlayers().stream().anyMatch(entry -> entry.getProfile().name().equalsIgnoreCase(name));
         });
      }
   }

   private void addWaypoint(ChatHelper.EventLocation location) {
      try {
         int x = Integer.parseInt(location.x());
         int y = Integer.parseInt(location.y());
         int z = Integer.parseInt(location.z());
         BotWorld world = this.bot.getWorld();
         if (world == null) {
            return;
         }

         String server = this.bot.getConnection() != null && this.bot.getConnection().address != null
            ? this.bot.getConnection().address.toString().toLowerCase(Locale.ROOT)
            : this.bot.config.host().toLowerCase(Locale.ROOT) + ":" + this.bot.config.port();
         String dim = world.dimension().identifier().getPath();
         String key = server + ":" + dim + ":" + location.name() + ":" + x + ":" + y + ":" + z;
         long now = System.currentTimeMillis();
         if (key.equals(this.lastEventKey) && now - this.lastEventTime < 2500L) {
            return;
         }

         this.lastEventKey = key;
         this.lastEventTime = now;
         Minecraft.getInstance().execute(() -> {
            WaypointManager.m_1271().m_1262(location.name(), new BlockPos(x, y, z));
            this.bot.systemMessage("[ChatHelper] Метка «" + location.name() + "»: " + x + " " + y + " " + z);
         });
      } catch (NumberFormatException var11) {
      }
   }
}
