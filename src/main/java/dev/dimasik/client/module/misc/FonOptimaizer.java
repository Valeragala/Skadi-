package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.SliderSetting;
import net.minecraft.client.Minecraft;

/** Reduces visual work in unfocused windows while keeping the world rendering. */
public final class FonOptimaizer extends Module {
   private static FonOptimaizer instance;

   private final SliderSetting backgroundFps = new SliderSetting("Фоновий FPS", 5.0F, 5.0F, 30.0F).m_828(1.0F);

   public FonOptimaizer() {
      super("fonoptimaizer", "Зменшує FPS та декоративні ефекти у фоні, зберігаючи рендер світу й роботу AutoMine", Category.MISC);
      instance = this;
      this.m_795(this.backgroundFps);
   }

   public static boolean isBackgroundOptimized(Minecraft minecraft) {
      return instance != null && instance.m_776() && minecraft != null
         && minecraft.level != null && minecraft.getWindow() != null && !minecraft.isWindowActive();
   }

   public static int limitBackgroundFps(int original) {
      Minecraft minecraft = Minecraft.getInstance();
      if (!isBackgroundOptimized(minecraft)) {
         return original;
      }
      int backgroundLimit = Math.round(instance.backgroundFps.m_8768());
      return original > 0 ? Math.min(original, backgroundLimit) : backgroundLimit;
   }
}
