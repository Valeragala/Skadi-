package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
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

   private void renderNebulaSpeed(String value) {
      var font = ArmorDurabilityUtils.m_9588();
      var icons = ArmorDurabilityUtils.m_9591();
      float valueWidth = Math.max(AimbotComponent5.m_4847(font, "00.0", 13), AimbotComponent5.m_4847(font, value, 13));
      float unitWidth = AimbotComponent5.m_4847(font, "b/s", 10);
      float meter = 26.0F;
      float width = NebulaHud.CHIP + 2.0F + valueWidth + 4.0F + unitWidth + 8.0F + meter + 9.0F;
      float left = this.m_3998();
      float top = this.m_3993();
      float center = top + NebulaHud.CHIP * 0.5F;
      float speed;
      try {
         speed = Float.parseFloat(value.replace(',', '.'));
      } catch (NumberFormatException exception) {
         speed = 0.0F;
      }
      this.m_4012(width);
      this.m_4007(NebulaHud.CHIP);
      this.m_4013();
      ArrowsUtils2.m_5201(font, icons);
      try {
         float valueX = NebulaHud.chip(left, top, width, f_31539);
         ArrowsUtils2.m_5186(font, value, valueX + valueWidth - AimbotComponent5.m_4847(font, value, 13), NebulaHud.textY(center, 13), 13,
            HudAppearance.NEBULA_TEXT);
         ArrowsUtils2.m_5186(font, "b/s", valueX + valueWidth + 4.0F, NebulaHud.textY(center, 10) + 0.5F, 10, HudAppearance.NEBULA_MUTED);
         // Sprint is ~5.6 b/s; the meter fills up to roughly elytra/boosted speeds.
         HudAppearance.drawNebulaBar(left + width - 9.0F - meter, center - 1.5F, meter, 3.0F, speed / 20.0F);
      } finally {
         ArrowsUtils2.m_5193(font, icons);
         this.m_4005();
      }
   }

   private void renderVoltSpeed(String value) {
      var font = ArmorDurabilityUtils.m_9588();
      var icons = ArmorDurabilityUtils.m_9591();
      float iconWidth = AimbotComponent5.m_4847(icons, f_31539, 12);
      float valueWidth = Math.max(AimbotComponent5.m_4847(font, "00.0", 13), AimbotComponent5.m_4847(font, value, 13));
      float width = 26.0F + iconWidth + valueWidth + AimbotComponent5.m_4847(font, "b/s", 11);
      float height = HudAppearance.VOLT_CHIP;
      float left = this.m_3998();
      float top = this.m_3993();
      float center = top + height * 0.5F;
      this.m_4013();
      ArrowsUtils2.m_5201(font, icons);
      try {
         HudAppearance.drawVoltChip(left, top, width, height, 1.0F);
         ArrowsUtils2.m_5186(icons, f_31539, left + 8.0F, HudAppearance.voltTextY(center, 12), 12, HudAppearance.VOLT_ACCENT);
         float valueX = left + 14.0F + iconWidth;
         ArrowsUtils2.m_5186(font, value, valueX + valueWidth - AimbotComponent5.m_4847(font, value, 13),
            HudAppearance.voltTextY(center, 13), 13, HudAppearance.VOLT_TEXT);
         ArrowsUtils2.m_5186(font, "b/s", valueX + valueWidth + 3.0F, HudAppearance.voltTextY(center, 11) + 0.5F, 11, HudAppearance.VOLT_MUTED);
      } finally {
         ArrowsUtils2.m_5193(font, icons);
         this.m_4005();
      }
      this.m_4012(width);
      this.m_4007(height);
   }

   public void m_8784(AimAssistEvent var1) {
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_31532)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         String var2 = EntityUtils2.speed(BotHud.player());
         if (this.usesVolt()) {
            this.renderVoltSpeed(var2);
            return;
         }
         if (this.usesNebula()) {
            this.renderNebulaSpeed(var2);
            return;
         }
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
