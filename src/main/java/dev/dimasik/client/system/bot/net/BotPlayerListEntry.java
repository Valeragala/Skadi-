package dev.dimasik.client.system.bot.net;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.level.GameType;

final class BotPlayerListEntry extends PlayerInfo {
   BotPlayerListEntry(GameProfile var1, boolean var2) {
      super(var1, var2);
   }

   void resetBotSession(boolean var1) {
      super.clearChatSession(var1);
   }

   void setBotGameMode(GameType var1) {
      super.setGameMode(var1);
   }

   void setBotLatency(int var1) {
      super.setLatency(var1);
   }
}
