package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.visual.HudBatch;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.graphics.ResourceComponent3;
import dev.dimasik.client.system.inventory.ArrowsUtils2;


public class HudWithoutConfigHudElement2 extends HudElement {
   private final AhEvent2<AimAssistEvent> f_30289 = new AhEvent2<AimAssistEvent>() {
      @Override
      public int m_1780() {
         return -50;
      }

      public void m_1781(AimAssistEvent var1) {
         HudWithoutConfigHudElement2.this.m_8449(var1);
      }
   };
   private static final String f_30290 = "hud_without_config";

   public void m_8449(AimAssistEvent var1) {
      HudBatch.end();
      ArrowsUtils2.m_5208();
      LootTrackerComponent.m_7739();
      ResourceComponent3.m_3120();
      AimbotComponent5.m_4844();
      AimbotComponent5.m_4871();
   }

   public HudWithoutConfigHudElement2() {
      super(f_30290, 0.0F, 0.0F, 0.0F, 0.0F);
   }
}
