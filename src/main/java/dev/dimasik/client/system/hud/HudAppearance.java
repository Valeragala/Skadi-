package dev.dimasik.client.system.hud;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.Hud;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import org.joml.Vector4f;
import org.joml.Vector4i;

public final class HudAppearance {
   public static final String INHERIT = "По HUD";
   public static final String CLASSIC = "1";
   public static final String PRISM = "4";
   public static final String AMBER = "5";
   public static final String AMBER_PRESET = "Amber";
   public static final String AMBER_TARGET = "4";
   public static final String AMBER_POTIONS = "3";
   public static final int TEXT = 0xFFF4F8FF;
   public static final int SECONDARY_TEXT = 0xFFB9C6D8;
   public static final int BADGE_ICON = 0xFF0D1627;
   public static final int AMBER_TEXT = 0xFFF4EFE6;
   public static final int AMBER_MUTED = 0xFFB7B5AE;
   public static final int AMBER_ACCENT = 0xFFFFBE69;
   public static final int AMBER_TRACK = 0xFF2C3033;
   public static final int AMBER_MINT = 0xFF91D6B8;
   public static final int AMBER_CORAL = 0xFFF69B80;
   public static final String VOLT = "Volt";
   public static final int VOLT_TEXT = 0xFFECEFE8;
   public static final int VOLT_MUTED = 0xFF878D84;
   public static final int VOLT_ACCENT = 0xFFC9F04D;
   public static final int VOLT_INK = 0xFF0F110F;
   public static final int VOLT_WARN = 0xFFFF6B57;
   public static final int VOLT_TRACK = 0xFF2A2E2B;
   public static final int VOLT_KEY = 0x16FFFFFF;
   public static final float VOLT_RADIUS = 5.0F;
   public static final float VOLT_HEADER = 30.0F;
   public static final float VOLT_CHIP = 22.0F;
   public static final String NEBULA = "Nebula";
   public static final int NEBULA_TEXT = 0xFFF4F2FF;
   public static final int NEBULA_MUTED = 0xFFA8A6C2;
   public static final int NEBULA_TRACK = 0x33FFFFFF;
   public static final int NEBULA_WARN = 0xFFFF6B7A;
   public static final float NEBULA_RADIUS = 7.0F;

   private static final String OFF = "Без шейдера";
   private static final String AURORA = "Небула";
   private static final String GLASS = "Стекло";
   private static final String WAVES = "Волны";
   private static final String TOPO = "Рельеф";

   public static MultiChoiceSetting createShaderSetting() {
      return new MultiChoiceSetting("Шейдер HUD", new ModuleEntry(OFF), new ModuleEntry(AURORA),
         new ModuleEntry(GLASS), new ModuleEntry(WAVES), new ModuleEntry(TOPO));
   }

   private static String shader() {
      ModuleEntry selected = DimasikClient.m_9057().m_9049().m_2801().m_3433().hudShader().m_7564();
      return selected == null ? OFF : selected.m_1181();
   }

   public static boolean hasShader() {
      return !OFF.equals(shader());
   }

   // Only replace the panel background. Layout, text and indicators belong to the widget style.
   static boolean drawShader(float x, float y, float width, float height, float radius, float opacity) {
      String effect = shader();
      if (OFF.equals(effect)) return false;
      if (width <= 1.0F || height <= 1.0F || opacity <= 0.0F) return true;
      float side = Math.min(width, height);
      float corner = Math.min(radius, side * 0.5F);
      switch (effect) {
         case AURORA -> ArrowsUtils2.drawNebulaPanel(x, y, width, height, corner, false,
            AmbienceUtils.m_2306(nebulaPrimary(), opacity), nebulaSecondary());
         case GLASS -> ArrowsUtils2.drawLiquidGlass(x, y, width, height, corner, Math.min(14.0F, side * 0.24F),
            Math.min(22.0F, side * 0.25F), Math.min(26.0F, side * 0.2F), 100.0F,
            AmbienceUtils.m_2306(0xFF0B0D12, opacity));
         case WAVES, TOPO -> ArrowsUtils2.drawMenuPattern(x, y, width, height, corner, TOPO.equals(effect),
            AmbienceUtils.m_2306(nebulaPrimary(), opacity));
         default -> { return false; }
      }
      return true;
   }

   static void drawClassic(float x, float y, float width, float height, float radius) {
      drawClassic(x, y, width, height, radius, 1.0F);
   }

   private static void drawClassic(float x, float y, float width, float height, float radius, float opacity) {
      if (!drawShader(x, y, width, height, radius, opacity)) {
         ArrowsUtils2.m_5188(x, y, width, height, radius);
      }
   }

   private HudAppearance() {
   }

   public static Style resolve(MultiChoiceSetting widget, MultiChoiceSetting preset) {
      if (widget == null) {
         return Style.CLASSIC;
      }
      boolean inherit = widget.m_7568(INHERIT);
      if (widget.m_7568(NEBULA) || inherit && preset != null && preset.m_7568(NEBULA)) {
         return Style.NEBULA;
      }
      if (widget.m_7568(VOLT) || inherit && preset != null && preset.m_7568(VOLT)) {
         return Style.VOLT;
      }
      if (widget.m_7568(AMBER) || inherit && preset.m_7568(AMBER_PRESET)) {
         return Style.AMBER;
      }
      return widget.m_7568(PRISM) || inherit && preset.m_7568(PRISM) ? Style.PRISM : Style.CLASSIC;
   }

   public enum Style {
      CLASSIC, PRISM, AMBER, VOLT, NEBULA;

      public void drawPanel(float x, float y, float width, float height, float rounding, boolean badge) {
         drawPanel(x, y, width, height, rounding, badge, 1.0F);
      }

      public void drawPanel(float x, float y, float width, float height, float rounding, boolean badge, float opacity) {
         switch (this) {
            case AMBER -> drawAmber(x, y, width, height, AMBER_ACCENT, opacity);
            case VOLT -> drawVolt(x, y, width, height, badge && height > VOLT_HEADER + 8.0F ? VOLT_HEADER : 0.0F, opacity);
            case NEBULA -> drawNebula(x, y, width, height, Math.max(rounding, NEBULA_RADIUS), opacity);
            case PRISM -> HudAppearance.drawPanel(x, y, width, height, rounding, badge, opacity);
            case CLASSIC -> drawClassic(x, y, width, height, rounding, opacity);
         }
      }

      public int color(ThemeColorRole role) {
         return switch (role) {
            case WINDOW_TEXT -> this == NEBULA ? NEBULA_TEXT : this == VOLT ? VOLT_TEXT : this == AMBER ? AMBER_TEXT : this == PRISM ? TEXT : ThemeEditor.m_3820(role);
            case WINDOW_SUR_TEXT -> this == NEBULA ? NEBULA_MUTED : this == VOLT ? VOLT_MUTED : this == AMBER ? AMBER_MUTED : this == PRISM ? SECONDARY_TEXT : ThemeEditor.m_3820(role);
            case MAIN_TWO -> this == NEBULA ? nebulaSecondary() : this == VOLT ? VOLT_ACCENT : ThemeEditor.m_3820(role);
            case MAIN -> this == NEBULA ? nebulaPrimary() : this == VOLT ? VOLT_ACCENT : this == AMBER ? AMBER_ACCENT : this == PRISM ? highlight() : ThemeEditor.m_3820(role);
            default -> ThemeEditor.m_3820(role);
         };
      }
   }

   public static void drawAmber(float x, float y, float width, float height, int accent, float opacity) {
      if (width > 2.0F && height > 2.0F && opacity > 0.0F) {
         if (drawShader(x, y, width, height, 4.0F, opacity)) return;
         ArrowsUtils2.drawAmberPanel(x, y, width, height, AmbienceUtils.m_2306(accent, opacity));
      }
   }

   /** Flat charcoal panel; {@code band} > 0 adds a lighter header strip of that height. */
   public static void drawVolt(float x, float y, float width, float height, float band, float opacity) {
      if (width > 2.0F && height > 2.0F && opacity > 0.0F) {
         if (drawShader(x, y, width, height, VOLT_RADIUS, opacity)) return;
         ArrowsUtils2.drawVoltPanel(x, y, width, height, VOLT_RADIUS, band, AmbienceUtils.m_2306(-1, opacity));
      }
   }

   /** First theme colour, always opaque. */
   public static int nebulaPrimary() {
      return ThemeEditor.m_3820(ThemeColorRole.MAIN) | 0xFF000000;
   }

   /** Second theme colour, always opaque. */
   public static int nebulaSecondary() {
      return ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO) | 0xFF000000;
   }

   /** Theme colour {@code t} of the way from the first to the second theme colour. */
   public static int nebulaBlend(float t) {
      return AmbienceUtils.m_2312(nebulaPrimary(), nebulaSecondary(), Math.clamp(t, 0.0F, 1.0F));
   }

   /** Nebula is a layout. Its default background is a plain dark card. */
   public static void drawNebula(float x, float y, float width, float height, float radius, float opacity) {
      if (width <= 2.0F || height <= 2.0F || opacity <= 0.0F) {
         return;
      }
      if (drawShader(x, y, width, height, radius, opacity)) return;
      Hud hud = DimasikClient.m_9057().m_9049().m_2801().m_3433();
      if (hud.m_6157().m_8768()) {
         ArrowsUtils2.m_5211(x, y, width, height, Math.min(10.0F, radius + 3.0F),
            AmbienceUtils.m_2306(nebulaBlend(0.5F), 0.35F * opacity));
      }
      ArrowsUtils2.m_5199(x, y, width, height, Math.min(radius, Math.min(width, height) * 0.5F),
         AmbienceUtils.m_2306(0xFF10101C, opacity * 0.93F));
   }

   public static void drawNebulaChip(float x, float y, float width, float height, float opacity) {
      drawNebula(x, y, width, height, Math.min(NEBULA_RADIUS, height * 0.5F), opacity);
   }

   /** Track with a left-to-right theme gradient fill. */
   public static void drawNebulaBar(float x, float y, float width, float height, float progress) {
      drawNebulaBar(x, y, width, height, progress, nebulaPrimary(), nebulaSecondary());
   }

   public static void drawNebulaBar(float x, float y, float width, float height, float progress, int from, int to) {
      if (width <= 0.0F || height <= 0.0F) {
         return;
      }
      float radius = height * 0.5F;
      ArrowsUtils2.m_5199(x, y, width, height, radius, NEBULA_TRACK);
      float filled = width * Math.clamp(progress, 0.0F, 1.0F);
      if (filled > 0.25F) {
         float visible = Math.max(filled, Math.min(width, height));
         int end = AmbienceUtils.m_2312(from, to, Math.clamp(progress, 0.0F, 1.0F));
         // Corner order is bottom-left, bottom-right, top-right, top-left.
         ArrowsUtils2.m_5220(x, y, visible, height, new Vector4f(radius), new Vector4i(from, end, end, from));
      }
   }

   public static void drawVoltChip(float x, float y, float width, float height, float opacity) {
      if (width > 2.0F && height > 2.0F && opacity > 0.0F) {
         if (drawShader(x, y, width, height, VOLT_RADIUS + 2.0F, opacity)) return;
         ArrowsUtils2.drawVoltPanel(x, y, width, height, Math.min(VOLT_RADIUS + 2.0F, height * 0.5F), 0.0F, AmbienceUtils.m_2306(-1, opacity));
      }
   }

   public static void drawVoltBar(float x, float y, float width, float height, float progress, int color) {
      if (width <= 0.0F || height <= 0.0F) {
         return;
      }
      float radius = height * 0.5F;
      ArrowsUtils2.m_5199(x, y, width, height, radius, VOLT_TRACK);
      float filled = width * Math.clamp(progress, 0.0F, 1.0F);
      if (filled > 0.25F) {
         ArrowsUtils2.m_5199(x, y, Math.max(filled, Math.min(width, height)), height, radius, color);
      }
   }

   /** Y for text of {@code size} so that it sits centred on {@code centerY}. */
   public static float voltTextY(float centerY, int size) {
      return centerY - size * 0.5F - 0.5F;
   }

   public static void drawAmberSegments(float x, float y, float width, float height, float progress, int count, int color) {
      float gap = Math.min(2.0F, width / (count * 3.0F));
      float segment = (width - gap * (count - 1)) / count;
      float filled = Math.clamp(progress, 0.0F, 1.0F) * count;
      for (int i = 0; i < count; i++) {
         float start = x + i * (segment + gap);
         ArrowsUtils2.m_5199(start, y, segment, height, 0.5F, AMBER_TRACK);
         if (filled > i) {
            ArrowsUtils2.m_5199(start, y, segment * Math.min(1.0F, filled - i), height, 0.5F, color);
         }
      }
   }

   public static int highlight() {
      return AmbienceUtils.m_2312(ThemeEditor.m_3820(ThemeColorRole.MAIN) | 0xFF000000, 0xFFECF8FF, 0.52F);
   }

   public static void drawPanel(float x, float y, float width, float height, float rounding, boolean iconBadge) {
      drawPanel(x, y, width, height, rounding, iconBadge, 1.0F);
   }

   public static void drawPanel(float x, float y, float width, float height, float rounding, boolean iconBadge, float opacity) {
      if (width <= 1.0F || height <= 1.0F || opacity <= 0.0F) {
         return;
      }

      Hud hud = DimasikClient.m_9057().m_9049().m_2801().m_3433();
      boolean glass = hud.m_6162().m_8768();
      float blur = glass || hud.m_6185().m_8768() ? 5.5F : 0.0F;
      float wideCorner = Math.min(rounding + 2.0F, Math.min(width, height) * 0.42F);
      if (drawShader(x, y, width, height, wideCorner, opacity)) return;
      float tightCorner = wideCorner * 0.42F;
      if (!glass && hud.m_6157().m_8768()) {
         ArrowsUtils2.m_5211(x, y, width, height, Math.min(10.0F, rounding + 2.0F),
            AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.WINDOW_SHADOW), opacity));
      }
      ArrowsUtils2.drawHudGlass(x, y, width, height, blur,
         new Vector4f(wideCorner, tightCorner, wideCorner, tightCorner), AmbienceUtils.m_2306(highlight(), opacity), iconBadge);
   }
}
