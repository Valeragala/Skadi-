package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;

import dev.dimasik.client.DimasikClient;

public class CoordinatesHudElement extends HudElement {
   private final AhEvent2<AimAssistEvent> f_26012 = this::m_7711;
   private static final String f_26013 = "Coordinates";
   private static final float f_26014 = 41.0F;
   private static final float f_26015 = 92.0F;
   private static final float f_26016 = 140.0F;
   private static final float f_26017 = 100.0F;
   private static final String f_26018 = "Координаты";
   private static final String f_26019 = "$";
   private static final float f_26020 = 16.0F;
   private static final float f_26021 = 28.0F;
   private static final float f_26022 = 14.0F;
   private static final float f_26023 = 35.0F;
   private static final float f_26024 = 12.0F;
   private static final String f_26025 = "$";
   private static final float f_26026 = 10.0F;
   private static final float f_26027 = 8.0F;
   private static final float f_26028 = 18.0F;
   private static final float f_26029 = 8.0F;
   private static final float f_26030 = 33.0F;

   public void m_7711(AimAssistEvent var1) {
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_26018)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         int x = (int) f_11537.player.getX();
         int y = (int) f_11537.player.getY();
         int z = (int) f_11537.player.getZ();
         if (this.usesAmber()) {
            this.renderAmberCoordinates(x, y, z);
            return;
         }
         String var2 = "X: " + x + "  Y: " + y + "  Z: " + z;

         float var3 = ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_26019, f_26020, 0.0F);
         float var4 = f_26021 + var3 + ArmorDurabilityUtils.m_9588().m_7383().m_2157(var2, f_26022, 0.0F);
         float var5 = this.m_3998();
         float var6 = this.m_3993();
         this.m_4013();
         ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());

         try {
            this.drawPanel(var5, var6 - 1.0F, var4, f_26023, f_26024, true);
            ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9591(), f_26025, var5 + f_26026, var6 + f_26027, 16, this.badgeIconColor(LootTrackerComponent.m_7740(3)));
            ArrowsUtils2.m_5186(
                    ArmorDurabilityUtils.m_9588(),
                    var2,
                    var5 + f_26028 + var3,
                    var6 + f_26029,
                    14,
                    this.hudColor(ThemeColorRole.WINDOW_TEXT)
            );
         } finally {
            ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
            this.m_4005();
         }

         this.m_4012(var4);
         this.m_4007(f_26030);
      }
   }

   private void renderAmberCoordinates(int x, int y, int z) {
      var font = ArmorDurabilityUtils.m_9588();
      String[] values = {Integer.toString(x), Integer.toString(y), Integer.toString(z)};
      String[] axes = {"X", "Y", "Z"};
      float[] widths = new float[axes.length];
      float width = 7.0F;
      for (int i = 0; i < axes.length; i++) {
         widths[i] = Math.max(41.0F, 24.0F + AimbotComponent5.m_4847(font, values[i], 13));
         width += widths[i];
      }
      float left = this.m_3998();
      float top = this.m_3993();
      this.m_4012(width);
      this.m_4007(28.0F);
      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         this.drawPanel(left, top, width, 28.0F, 0.0F, false);
         float column = left + 8.0F;
         for (int i = 0; i < axes.length; i++) {
            if (i > 0) {
               ArrowsUtils2.m_5199(column - 5.0F, top + 6.0F, 1.0F, 16.0F, 0.0F, HudAppearance.AMBER_TRACK);
            }
            ArrowsUtils2.m_5186(font, axes[i], column, top + 8.0F, 11, HudAppearance.AMBER_ACCENT);
            ArrowsUtils2.m_5186(font, values[i], column + 12.0F, top + 7.0F, 13, HudAppearance.AMBER_TEXT);
            column += widths[i];
         }
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   public CoordinatesHudElement() {
      super(f_26013, f_26014, f_26015, f_26016, f_26017);
   }
}
