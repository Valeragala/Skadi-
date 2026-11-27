package dev.dimasik.client.module.render;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.SliderSetting;

public class SeeInvisible extends Module {
   private final SliderSetting transparency;
   private static final String f_15459 = "SeeInvisible";
   private static final String f_15460 = "Показывает невидимых игроков";

   public SeeInvisible() {
      super(f_15459, f_15460, Category.RENDER);
      this.transparency = new SliderSetting("Прозрачность", 0.5F, 0.1F, 1.0F).m_828(0.1F);
      this.m_795(this.transparency);
   }

   public float getTransparency() {
      return this.transparency.m_8768();
   }
}
