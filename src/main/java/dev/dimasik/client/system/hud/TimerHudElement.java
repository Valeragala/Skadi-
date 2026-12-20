package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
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
         if (this.usesVolt()) {
            this.renderVoltTimer(var3);
            return;
         }
         if (this.usesNebula()) {
            this.renderNebulaTimer(var3);
            return;
         }
         float var4 = ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_11279, f_11280, 0.0F);
         float var5 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var3, f_11281, 0.0F);
         float var6 = f_11282 + var4 + var5 + f_11283;
         float var7 = this.m_3998();
         float var8 = this.m_3993();
         this.m_4013();
         ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9591(), ArmorDurabilityUtils.m_9588());

         try {
            if (this.appearanceStyle() != HudAppearance.Style.CLASSIC || HudAppearance.hasShader()) {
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

   private void renderNebulaTimer(String value) {
      var font = ArmorDurabilityUtils.m_9588();
      var icons = ArmorDurabilityUtils.m_9591();
      float valueWidth = Math.max(AimbotComponent5.m_4847(font, "00", 13), AimbotComponent5.m_4847(font, value, 13));
      float ring = 14.0F;
      float width = NebulaHud.CHIP + 2.0F + valueWidth + 8.0F + ring + 7.0F;
      float left = this.m_3998();
      float top = this.m_3993();
      float center = top + NebulaHud.CHIP * 0.5F;
      float progress = this.f_11270.m_9288();
      this.m_4012(width);
      this.m_4007(NebulaHud.CHIP);
      this.m_4013();
      ArrowsUtils2.m_5201(font, icons);
      try {
         float valueX = NebulaHud.chip(left, top, width, f_11286);
         ArrowsUtils2.m_5186(font, value, valueX + valueWidth - AimbotComponent5.m_4847(font, value, 13), NebulaHud.textY(center, 13), 13,
            HudAppearance.NEBULA_TEXT);
         float ringX = left + width - 7.0F - ring;
         float ringY = center - ring * 0.5F;
         int tone = progress < 0.25F ? HudAppearance.NEBULA_WARN : HudAppearance.nebulaBlend(1.0F - progress);
         ArrowsUtils2.m_5191(ringX, ringY, ring, 2.0F, 1.0F, HudAppearance.NEBULA_TRACK);
         if (progress > 0.01F) {
            ArrowsUtils2.m_5191(ringX, ringY, ring, 2.0F, progress, tone);
         }
      } finally {
         ArrowsUtils2.m_5193(font, icons);
         this.m_4005();
      }
   }

   private void renderVoltTimer(String value) {
      var font = ArmorDurabilityUtils.m_9588();
      var icons = ArmorDurabilityUtils.m_9591();
      float iconWidth = AimbotComponent5.m_4847(icons, f_11286, 12);
      float valueWidth = Math.max(AimbotComponent5.m_4847(font, "00", 13), AimbotComponent5.m_4847(font, value, 13));
      float barWidth = 28.0F;
      float width = 30.0F + iconWidth + valueWidth + barWidth;
      float height = HudAppearance.VOLT_CHIP;
      float left = this.m_3998();
      float top = this.m_3993();
      float center = top + height * 0.5F;
      float progress = this.f_11270.m_9288();
      this.m_4013();
      ArrowsUtils2.m_5201(font, icons);
      try {
         HudAppearance.drawVoltChip(left, top, width, height, 1.0F);
         ArrowsUtils2.m_5186(icons, f_11286, left + 8.0F, HudAppearance.voltTextY(center, 12), 12, HudAppearance.VOLT_ACCENT);
         float valueX = left + 14.0F + iconWidth;
         ArrowsUtils2.m_5186(font, value, valueX + valueWidth - AimbotComponent5.m_4847(font, value, 13),
            HudAppearance.voltTextY(center, 13), 13, HudAppearance.VOLT_TEXT);
         int bar = progress < 0.25F ? HudAppearance.VOLT_WARN : HudAppearance.VOLT_ACCENT;
         HudAppearance.drawVoltBar(left + width - 10.0F - barWidth, center - 1.5F, barWidth, 3.0F, progress, bar);
      } finally {
         ArrowsUtils2.m_5193(font, icons);
         this.m_4005();
      }
      this.m_4012(width);
      this.m_4007(height);
   }

   public TimerHudElement() {
      super(f_11272, f_11273, f_11274, f_11275, f_11276);
      this.f_11270 = new BoundedAnimation(0.0F, f_11277);
      this.f_11271 = this::m_3948;
   }
}
