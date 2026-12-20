package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.ktleave.KTLeaveController;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.world.InteractionHand;

public final class BotKTLeave extends BotModule {
   private final KTLeaveController controller = new KTLeaveController("Тепающий");

   public BotKTLeave() {
      super("KTLeave", "КТ-лив: бот нажимает на люк по бинду игрока");
      this.addSettings(this.controller.settings());
   }

   @Override
   public void onEnable() {
      this.controller.activate();
      super.onEnable();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.controller.deactivate();
   }

   @BotEventTarget
   public void onTick(BotTickEvent event) {
      BotPlayHandler handler = this.bot.getPlayHandler();
      if (handler != null && handler.gameMode != null) {
         BotPlayer player = event.getPlayer();
         this.controller.tick(player, event.getWorld(), hit -> {
            handler.send(new Rot(player.getYRot(), player.getXRot(), player.onGround(), player.horizontalCollision));
            handler.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            player.swing(InteractionHand.MAIN_HAND);
         }, this.bot::systemMessage);
      } else {
         this.controller.reset();
      }
   }
}
