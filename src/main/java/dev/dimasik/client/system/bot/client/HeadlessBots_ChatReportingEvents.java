package dev.dimasik.client.system.bot.client;

import dev.dimasik.client.system.bot.BotLog;
import dev.dimasik.client.system.bot.net.BotAttach;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * События подключения бота. Всегда идут в лог, а в чат основного аккаунта — только если в модуле
 * Bots включено дублирование чата. Причина отключения запоминается для панели ботов.
 */
final class HeadlessBots_ChatReportingEvents implements BotClientEvents {
   public HeadlessBots_ChatReportingEvents() {
   }

   @Override
   public void onPhaseChanged(BotClient var1, BotPhase var2, BotPhase var3) {
      info("[бот " + var1.getName() + "] фаза: " + var3);
   }

   @Override
   public void onJoined(BotClient var1) {
      info("[бот " + var1.getName() + "] зашёл в мир");
   }

   @Override
   public void onDisconnected(BotClient var1, Component var2) {
      HeadlessBots.LAST_DISCONNECTS.put(HeadlessBots.key(var1.getName()), var2.getString());
      HeadlessBots.BOTS.remove(var1.getName().toLowerCase(Locale.ROOT), var1);
      info("[бот " + var1.getName() + "] отключён: " + var2.getString());
   }

   public static void info(String var0) {
      BotLog.info("{}", var0);
      if (!BotAttach.isMirrorChat()) {
         return;
      }

      Minecraft minecraftclient = Minecraft.getInstance();
      if (minecraftclient != null) {
         minecraftclient.execute(() -> {
            if (minecraftclient.player != null) {
               minecraftclient.player.sendSystemMessage(Component.literal("§7[§bБот§7] §f" + var0));
            }
         });
      }
   }
}
