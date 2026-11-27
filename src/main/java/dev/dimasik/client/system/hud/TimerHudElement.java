package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.visual.AmbienceUtils;


import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.movement.Timer;
import net.minecraft.util.Mth;

public class TimerHudElement extends HudElement {
   private static final float f_11268 = 35.0F;
   private static final float f_11269 = 13.5F;
   private final BoundedAnimation f_11270;
   private final AhEvent2<AimAssistEvent> f_11271;
   private static final String f_11272 = "Timer";
   private static final float f_11273 = 65.0F;
   private static final float f_11274 = 427.0F;
   private static final float f_11275 = 100.0F;
   private static final float f_11276 = 33.0F;
   private static final float f_11277 = 18.0F;
   private static final String f_11278 = "Таймер";
   private static final String f_11279 = "T";
   private static final float f_11280 = 16.0F;
   private static final float f_11281 = 14.0F;
   private static final float f_11282 = 28.0F;
   private static final float f_11283 = 22.0F;
   private static final float f_11284 = 35.0F;
   private static final float f_11285 = 12.0F;
   private static final String f_11286 = "T";
   private static final float f_11287 = 10.0F;
   private static final float f_11288 = 8.0F;
   private static final float f_11289 = 18.0F;
   private static final float f_11290 = 8.0F;
   private static final float f_11291 = 17.0F;
   private static final float f_11292 = 14.5F;
   private static final float f_11293 = 5.75F;
   private static final float f_11294 = 5.75F;
   private static final float f_11295 = 13.5F;
   private static final float f_11296 = 1.65F;
   private static final float f_11297 = 0.28F;
   private static final float f_11298 = 0.001F;
   private static final float f_11299 = 5.75F;
   private static final float f_11300 = 5.75F;
   private static final float f_11301 = 13.5F;
   private static final float f_11302 = 1.65F;
   private static final float f_11303 = 33.0F;

   public void m_3948(AimAssistEvent var1) {
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_11278)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         float var2 = Mth.clamp(Timer.f_20820 / Timer.f_20819, 0.0F, 1.0F);
         this.f_11270.m_9283(var2);
         String var3 = (int)Timer.f_20820 + "";
         float var4 = ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_11279, f_11280, 0.0F);
         float var5 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var3, f_11281, 0.0F);
         float var6 = f_11282 + var4 + var5 + f_11283;
         float var7 = this.m_3998();
         float var8 = this.m_3993();
         this.m_4013();
         ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9591(), ArmorDurabilityUtils.m_9588());

         try {
            if (this.appearanceStyle() != HudAppearance.Style.CLASSIC) {
               this.drawPanel(var7, var8 - 1.0F, var6, f_11284, f_11285, true);
            } else {
               ArrowsUtils2.m_5185(var7, var8 - 1.0F, var6, f_11284, f_11285);
            }
            int var9 = LootTrackerComponent.m_7740(9);
            int var10 = this.hudColor(ThemeColorRole.WINDOW_TEXT);
            int var11 = this.hudColor(ThemeColorRole.WINDOW_SUR_TEXT);
            ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9591(), f_11286, var7 + f_11287, var8 + f_11288, 16, this.badgeIconColor(var9));
            ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), var3, var7 + f_11289 + var4, var8 + f_11290, 14, var10);
            float var12 = var7 + var6 - f_11291;
            float var13 = var8 + f_11292;
            float var14 = this.f_11270.m_9288();
            if (this.usesAmber()) {
               HudAppearance.drawAmberSegments(var12 - 6.0F, var13 - 1.0F, 15.0F, 3.0F, var14, 5, HudAppearance.AMBER_ACCENT);
            } else {
               ArrowsUtils2.m_5191(var12 - f_11293, var13 - f_11294, f_11295, f_11296, 1.0F, AmbienceUtils.m_2306(var11, f_11297));
            }
            if (!this.usesAmber() && var14 > f_11298) {
               ArrowsUtils2.m_5191(
                  var12 - f_11299, var13 - f_11300, f_11301, f_11302, var14, this.hudColor(ThemeColorRole.MAIN)
               );
            }
         } finally {
            ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9591(), ArmorDurabilityUtils.m_9588());
            this.m_4005();
         }

         this.m_4012(var6);
         this.m_4007(f_11303);
      }
   }

   public TimerHudElement() {
      super(f_11272, f_11273, f_11274, f_11275, f_11276);
      this.f_11270 = new BoundedAnimation(0.0F, f_11277);
      this.f_11271 = this::m_3948;
   }
}
