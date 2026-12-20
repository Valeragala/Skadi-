package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.setting.ModeSetting;
import dev.dimasik.client.system.bot.setting.NumberSetting;
import dev.dimasik.client.system.bot.modules.api.BotModule;

public final class BotFullBright extends BotModule {
   public final ModeSetting mode = new ModeSetting("Режим", "Обычный", "Обычный", "Адаптированный");
   public final NumberSetting brightness = new NumberSetting("Сила света", 5.0, 1.0, 10.0, 0.5);

   public BotFullBright() {
      super("FullBright", "Освещение мира бота");
      this.addSettings(this.mode, this.brightness);
   }

   public double gamma(double base, double darkness) {
      double t = Math.clamp((this.brightness.getValue() - this.brightness.min()) / (this.brightness.max() - this.brightness.min()), 0.0, 1.0);
      double target = 1.0 + 14.0 * Math.pow(t, 2.3);
      return this.mode.is("Адаптированный") ? base + (target - base) * darkness : target;
   }
}
