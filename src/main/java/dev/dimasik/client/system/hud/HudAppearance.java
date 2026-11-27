package dev.dimasik.client.system.hud;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.Hud;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import org.joml.Vector4f;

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

   private HudAppearance() {
   }

   public static Style resolve(MultiChoiceSetting widget, MultiChoiceSetting preset) {
      if (widget == null) {
         return Style.CLASSIC;
      }
      boolean inherit = widget.m_7568(INHERIT);
      if (widget.m_7568(AMBER) || inherit && preset.m_7568(AMBER_PRESET)) {
         return Style.AMBER;
      }
      return widget.m_7568(PRISM) || inherit && preset.m_7568(PRISM) ? Style.PRISM : Style.CLASSIC;
   }

   public enum Style {
      CLASSIC, PRISM, AMBER;

      public void drawPanel(float x, float y, float width, float height, float rounding, boolean badge) {
         drawPanel(x, y, width, height, rounding, badge, 1.0F);
      }

      public void drawPanel(float x, float y, float width, float height, float rounding, boolean badge, float opacity) {
         switch (this) {
            case AMBER -> drawAmber(x, y, width, height, AMBER_ACCENT, opacity);
            case PRISM -> HudAppearance.drawPanel(x, y, width, height, rounding, badge, opacity);
            case CLASSIC -> ArrowsUtils2.m_5188(x, y, width, height, rounding);
         }
      }

      public int color(ThemeColorRole role) {
         return switch (role) {
            case WINDOW_TEXT -> this == AMBER ? AMBER_TEXT : this == PRISM ? TEXT : ThemeEditor.m_3820(role);
            case WINDOW_SUR_TEXT -> this == AMBER ? AMBER_MUTED : this == PRISM ? SECONDARY_TEXT : ThemeEditor.m_3820(role);
            case MAIN -> this == AMBER ? AMBER_ACCENT : this == PRISM ? highlight() : ThemeEditor.m_3820(role);
            default -> ThemeEditor.m_3820(role);
         };
      }
   }

   public static void drawAmber(float x, float y, float width, float height, int accent, float opacity) {
      if (width > 2.0F && height > 2.0F && opacity > 0.0F) {
         ArrowsUtils2.drawAmberPanel(x, y, width, height, AmbienceUtils.m_2306(accent, opacity));
      }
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
      float tightCorner = wideCorner * 0.42F;
      if (!glass && hud.m_6157().m_8768()) {
         ArrowsUtils2.m_5211(x, y, width, height, Math.min(10.0F, rounding + 2.0F),
            AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.WINDOW_SHADOW), opacity));
      }
      ArrowsUtils2.drawHudGlass(x, y, width, height, blur,
         new Vector4f(wideCorner, tightCorner, wideCorner, tightCorner), AmbienceUtils.m_2306(highlight(), opacity), iconBadge);
   }
}
