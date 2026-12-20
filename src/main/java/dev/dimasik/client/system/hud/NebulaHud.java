package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.graphics.TextureComponent;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.render.RenderComponent11;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.visual.AmbienceUtils;
import org.joml.Vector4f;
import org.joml.Vector4i;

/**
 * Building blocks of the Nebula element kit: a floating header pill with a gradient badge, a separate body panel for rows,
 * compact chips and value capsules. Callers open the text font ({@link ArmorDurabilityUtils#m_9588()}) and the icon font
 * ({@link ArmorDurabilityUtils#m_9591()}) batch before drawing.
 */
final class NebulaHud {
   static final float HEADER = 28.0F;
   static final float GAP = 4.0F;
   static final float ROW = 20.0F;
   static final float PAD = 5.0F;
   static final float CHIP = 26.0F;
   static final int INK = 0xFF0B0A14;
   static final int CAPSULE = 0x24FFFFFF;

   private NebulaHud() {
   }

   static float textY(float center, int size) {
      return center - size * 0.5F - 0.5F;
   }

   static float listHeight(int rows, float rowHeight) {
      return rows <= 0 ? HEADER : HEADER + GAP + PAD * 2.0F + rows * rowHeight;
   }

   static float bodyTop(float y) {
      return y + HEADER + GAP;
   }

   static float rowTop(float y, int index, float rowHeight) {
      return bodyTop(y) + PAD + index * rowHeight;
   }

   /** Round badge filled with the theme gradient and a dark glyph from the icon font. */
   static void badge(float x, float y, float size, String glyph) {
      badge(x, y, size, glyph, ArmorDurabilityUtils.m_9591());
   }

   static void badge(float x, float y, float size, String glyph, ScreenComponent5 icons) {
      int primary = HudAppearance.nebulaPrimary();
      int secondary = HudAppearance.nebulaSecondary();
      // Corner order is bottom-left, bottom-right, top-right, top-left: diagonal sweep from primary to secondary.
      ArrowsUtils2.m_5220(x, y, size, size, new Vector4f(size * 0.5F),
         new Vector4i(HudAppearance.nebulaBlend(0.5F), secondary, HudAppearance.nebulaBlend(0.5F), primary));
      int glyphSize = Math.max(8, Math.round(size * 0.58F));
      drawCenteredGlyph(icons, glyph, x + size * 0.5F, y + size * 0.5F, glyphSize, INK);
   }

   /**
    * Draws a single glyph so that its visible ink box (not its advance/line box) is centred on the given point. Icon glyphs
    * carry uneven bearings, so centring by text width leaves them visibly off-centre inside small badges.
    */
   static void drawCenteredGlyph(ScreenComponent5 font, String glyph, float centerX, float centerY, int size, int color) {
      TextureComponent metrics = font.m_7383();
      RenderComponent11 shape = glyph.length() == 1 ? metrics.glyph(glyph.charAt(0)) : null;
      if (shape == null || shape.m_8769() <= 0.0F) {
         float width = AimbotComponent5.m_4847(font, glyph, size);
         ArrowsUtils2.m_5186(font, glyph, centerX - width * 0.5F, textY(centerY, size) + 0.5F, size, color);
         return;
      }
      // The renderer places the quad at x, with its top at baseline - top * size, baseline = y + (lineHeight + descender) * size.
      float inkWidth = shape.m_8771(size);
      float inkHeight = shape.m_8769() * size;
      float inkTop = (metrics.m_2151().m_4106() - shape.m_8777()) * size;
      ArrowsUtils2.m_5186(font, glyph, centerX - inkWidth * 0.5F, centerY - inkHeight * 0.5F - inkTop, size, color);
   }

   /** Header pill: gradient badge, title and an optional counter capsule on the right. */
   static void header(float x, float y, float width, String glyph, String title, String counter) {
      header(x, y, width, glyph, ArmorDurabilityUtils.m_9591(), title, counter);
   }

   /** Same as {@link #header(float, float, float, String, String, String)} with the badge glyph taken from {@code glyphFont}. */
   static void header(float x, float y, float width, String glyph, ScreenComponent5 glyphFont, String title, String counter) {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      float center = y + HEADER * 0.5F;
      HudAppearance.drawNebula(x, y, width, HEADER, 11.0F, 1.0F);
      badge(x + 5.0F, y + 4.0F, HEADER - 8.0F, glyph, glyphFont);
      ArrowsUtils2.m_5186(font, title, x + HEADER + 3.0F, textY(center, 13), 13, HudAppearance.NEBULA_TEXT);
      if (counter != null && !counter.isEmpty()) {
         capsule(font, counter, x + width - 7.0F, center, 10, HudAppearance.NEBULA_TEXT,
            AmbienceUtils.m_2306(HudAppearance.nebulaPrimary(), 0.30F));
      }
   }

   static void body(float x, float y, float width, float height) {
      if (height > 6.0F) {
         HudAppearance.drawNebula(x, y, width, height, 10.0F, 1.0F);
      }
   }

   /** Right-aligned capsule around {@code text}; returns its width. */
   static float capsule(ScreenComponent5 font, String text, float right, float center, int size, int textColor, int fill) {
      float textWidth = AimbotComponent5.m_4847(font, text, size);
      float height = size + 5.0F;
      float width = textWidth + 10.0F;
      ArrowsUtils2.m_5199(right - width, center - height * 0.5F, width, height, height * 0.5F, fill);
      ArrowsUtils2.m_5186(font, text, right - width + 5.0F, textY(center, size) + 0.5F, size, textColor);
      return width;
   }

   static float capsuleWidth(ScreenComponent5 font, String text, int size) {
      return AimbotComponent5.m_4847(font, text, size) + 10.0F;
   }

   /** Compact chip: gradient badge on the left; returns the x where content starts. */
   static float chip(float x, float y, float width, String glyph) {
      HudAppearance.drawNebula(x, y, width, CHIP, CHIP * 0.5F, 1.0F);
      badge(x + 4.0F, y + 4.0F, CHIP - 8.0F, glyph);
      return x + CHIP + 2.0F;
   }

   /** Colour along the theme gradient for row {@code index} of {@code count}. */
   static int rowTone(int index, int count) {
      return HudAppearance.nebulaBlend(count <= 1 ? 0.0F : (float) index / (count - 1));
   }

   static String fit(ScreenComponent5 font, String text, int size, float maxWidth) {
      if (maxWidth <= 0.0F) {
         return "";
      }
      if (AimbotComponent5.m_4847(font, text, size) <= maxWidth) {
         return text;
      }
      String ellipsis = "...";
      int end = text.length();
      while (end > 0 && AimbotComponent5.m_4847(font, text.substring(0, end) + ellipsis, size) > maxWidth) {
         end--;
      }
      return end == 0 ? "" : text.substring(0, end) + ellipsis;
   }
}
