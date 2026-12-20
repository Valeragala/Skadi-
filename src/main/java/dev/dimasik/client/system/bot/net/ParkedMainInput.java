package dev.dimasik.client.system.bot.net;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

/**
 * Ввод главного аккаунта, пока игрок «сидит» в боте.
 *
 * <p>Перенесено из Brokke ({@code brokke.cc.system.bot.net.ParkedMainInput}). Там ввод
 * ещё проходил через навигацию (baritone мог вести оставленного в фоне игрока); эта
 * часть не перенесена, поэтому аккаунт в фоне никуда не идёт сам: держатся только
 * прыжок и шифт, чтобы игрок не слетел с лестницы или края блока. Клавиши ходьбы
 * остаются у бота, которым управляет игрок.
 */
final class ParkedMainInput extends ClientInput {
   @Override
   public void tick() {
      Options options = Minecraft.getInstance().options;
      boolean jump = options != null && options.keyJump.isDown();
      boolean sneak = options != null && options.keyShift.isDown();
      this.keyPresses = new Input(false, false, false, false, jump, sneak, false);
      this.moveVector = Vec2.ZERO;
   }
}
