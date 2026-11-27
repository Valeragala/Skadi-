package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.world.EntityUtils2;


import dev.dimasik.client.DimasikClient;

public class SpeedHudElement extends HudElement {
   private final AhEvent2<AimAssistEvent> f_31526 = this::m_8784;
   private static final String f_31527 = "Speed";
   private static final float f_31528 = 40.0F;
   private static final float f_31529 = 133.0F;
   private static final float f_31530 = 100.0F;
   private static final float f_31531 = 100.0F;
   private static final String f_31532 = "Скорость";
   private static final String f_31533 = "c";
   private static final float f_31534 = 16.0F;
   private static final float f_31535 = 28.0F;
   private static final float f_31536 = 14.0F;
   private static final float f_31537 = 35.0F;
   private static final float f_31538 = 12.0F;
   private static final String f_31539 = "c";
   private static final float f_31540 = 10.0F;
   private static final float f_31541 = 8.0F;
   private static final float f_31542 = 18.0F;
   private static final float f_31543 = 8.0F;
   private static final float f_31544 = 33.0F;

   public SpeedHudElement() {
      super(f_31527, f_31528, f_31529, f_31530, f_31531);
   }

   public void m_8784(AimAssistEvent var1) {
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_31532)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         String var2 = EntityUtils2.m_7350() + "";
         float var3 = ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_31533, f_31534, 0.0F);
         float var4 = f_31535 + var3 + ArmorDurabilityUtils.m_9588().m_7383().m_2157(var2, f_31536, 0.0F);
         if (this.usesAmber()) {
            var4 += 27.0F;
         }
         float var5 = this.m_3998();
         float var6 = this.m_3993();
         this.m_4013();
         ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());

         try {
            this.drawPanel(var5, var6 - 1.0F, var4, f_31537, f_31538, true);
            int icon = this.usesAmber() ? HudAppearance.AMBER_ACCENT : this.badgeIconColor(LootTrackerComponent.m_7740(11));
            ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9591(), f_31539, var5 + f_31540, var6 + f_31541, 16, icon);
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9588(),
               var2,
               var5 + f_31542 + var3,
               var6 + f_31543,
               14,
               this.hudColor(ThemeColorRole.WINDOW_TEXT)
            );
            if (this.usesAmber()) {
               ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), "B/S", var5 + var4 - 25.0F, var6 + f_31543 + 2.0F,
                  10, HudAppearance.AMBER_MUTED);
            }
         } finally {
            ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
            this.m_4005();
         }

         this.m_4012(var4);
         this.m_4007(f_31544);
      }
   }
}
