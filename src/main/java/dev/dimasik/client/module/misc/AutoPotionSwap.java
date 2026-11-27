package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;

public class AutoPotionSwap extends Module {
   private int f_1170 = 0;
   private final AhEvent2<AhEvent3> f_1171 = this::m_1190;
   private static final String f_1172 = "AutoPotionSwap";

   public void m_1190(AhEvent3 var1) {
   }

   private void m_1191(int var1) {
      this.f_1170 = var1;
   }

   public AutoPotionSwap() {
      super(f_1172, "", Category.MISC);
   }
}
