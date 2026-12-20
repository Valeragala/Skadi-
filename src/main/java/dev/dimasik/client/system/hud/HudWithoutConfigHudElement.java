package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.visual.HudBatch;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.config.ConfigUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.graphics.ResourceComponent3;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;


public class HudWithoutConfigHudElement extends HudElement {
   private final AhEvent2<AimAssistEvent> f_8077 = new AhEvent2<AimAssistEvent>() {
      @Override
      public int m_1780() {
         return 200;
      }

      public void m_1781(AimAssistEvent var1) {
         HudWithoutConfigHudElement.this.m_2869(var1);
      }
   };
   private static final String f_8078 = "hud_without_config";

   public HudWithoutConfigHudElement() {
      super(f_8078, 0.0F, 0.0F, 0.0F, 0.0F);
   }

   public void m_2869(AimAssistEvent var1) {
      ConfigUtils.m_9301();
      ArrowsUtils2.m_5207();
      LootTrackerComponent.m_7737();
      ResourceComponent3.m_3122();
      AimbotComponent5.m_4844();
      AimbotComponent5.m_4871();
      ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
      HudBatch.begin();
   }
}
