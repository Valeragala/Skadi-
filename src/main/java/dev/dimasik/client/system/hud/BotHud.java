package dev.dimasik.client.system.hud;

import com.mojang.blaze3d.textures.GpuTextureView;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.graphics.TextureUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;

/** Supplies the viewed player's data to Skadi widgets without changing Minecraft's local player. */
public final class BotHud {
   private static final ThreadLocal<BotPlayer> VIEWED_PLAYER = new ThreadLocal<>();

   private BotHud() {
   }

   public static Player player() {
      BotPlayer bot = VIEWED_PLAYER.get();
      return bot != null ? bot : Minecraft.getInstance().player;
   }

   public static boolean viewingBot() {
      return VIEWED_PLAYER.get() != null;
   }

   public static boolean hasConnection() {
      return viewingBot() || Minecraft.getInstance().getConnection() != null;
   }

   public static int latency() {
      BotPlayer bot = VIEWED_PLAYER.get();
      var localConnection = bot == null ? Minecraft.getInstance().getConnection() : null;
      Player player = player();
      if (player == null) return 0;
      var info = bot != null ? bot.connection.getPlayerInfo(bot.getUUID())
         : localConnection == null ? null : localConnection.getPlayerInfo(player.getUUID());
      return info == null ? 0 : info.getLatency();
   }

   public static GpuTextureView playerSkin() {
      BotPlayer bot = VIEWED_PLAYER.get();
      if (bot != null) return Minecraft.getInstance().getTextureManager().getTexture(bot.getSkin().body().texturePath()).getTextureView();
      Player player = player();
      return player == null ? null : TextureUtils.m_1608(player);
   }

   public static void render(GuiGraphicsExtractor graphics, BotPlayer player) {
      Minecraft mc = Minecraft.getInstance();
      var managers = DimasikClient.m_9057().m_9049();
      var hud = managers.m_2801().m_3433();
      if (!hud.m_776() || mc.gui.hud.isHidden()) return;

      VIEWED_PLAYER.set(player);
      try {
         AimAssistEvent frame = new AimAssistEvent((float)mc.mouseHandler.xpos(), (float)mc.mouseHandler.ypos(), graphics);
         for (HudElement widget : managers.m_2808()) {
            switch (widget) {
               case WaterMarkHudElement watermark -> watermark.m_1339(frame);
               case CoordinatesHudElement coordinates -> coordinates.m_7711(frame);
               case SpeedHudElement speed -> speed.m_8784(frame);
               case InventoryHudElement inventory -> inventory.m_5634(frame);
               case ItemIndicatorHudElement items -> items.m_8633(frame);
               case PotionsHudElement potions -> potions.m_9206(frame);
               case CooldownsHudElement cooldowns -> cooldowns.m_7152(frame);
               default -> { }
            }
         }
         hud.m_6176(frame);
      } finally {
         VIEWED_PLAYER.remove();
      }
   }
}
