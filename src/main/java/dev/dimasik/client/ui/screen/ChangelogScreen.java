package dev.dimasik.client.ui.screen;

import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4i;

/**
 * Экран списка изменений. Рисуется поверх главного меню и подстраивается под его стиль:
 * 1 - классическая тёмная карточка, 2 - ледяная, 3 - стеклянная как звёздное меню,
 * 4 - терминальное окно как ASCII меню.
 */
public final class ChangelogScreen extends Screen implements MinecraftContext {
   private static final float CANVAS_WIDTH = 1920.0F;
   private static final float CANVAS_HEIGHT = 1080.0F;
   private static final int ICE_ACCENT = 0xFF9FE9FC;

   private static final float PANEL_WIDTH = 1020.0F;
   private static final float PANEL_X = (CANVAS_WIDTH - PANEL_WIDTH) / 2.0F;
   private static final float PANEL_Y = 140.0F;
   private static final float PANEL_HEIGHT = 800.0F;
   private static final float HEADER_HEIGHT = 96.0F;
   private static final float LIST_PADDING = 30.0F;
   private static final float CLOSE_SIZE = 34.0F;
   private static final float DATE_ROW_HEIGHT = 50.0F;
   private static final float LINE_ROW_HEIGHT = 34.0F;
   private static final float GROUP_GAP = 14.0F;
   private static final float SCROLL_STEP = 56.0F;
   private static final float SCROLLBAR_WIDTH = 5.0F;

   private final Screen parent;
   private final int style;
   private final long openedAt = System.nanoTime();
   private long lastFrame = System.nanoTime();
   private float frameDelta = 0.016666668F;
   private float scroll;
   private float targetScroll;
   private float maxScroll;
   private float closeHover;

   public ChangelogScreen(Screen parent) {
      super(Component.literal("Changelog"));
      this.parent = parent;
      this.style = Screen_1.menuStyle();
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   protected void extractPanorama(GuiGraphicsExtractor var1, float var2) {
   }

   @Override
   protected void extractMenuBackground(GuiGraphicsExtractor var1, int var2, int var3, int var4, int var5) {
   }

   private boolean terminal() {
      return this.style == 4;
   }

   private int accent() {
      int theme = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      return this.style == 2 ? mixColor(theme, ICE_ACCENT, 0.85F) : theme;
   }

   /** Вторая точка градиента: у звёздного стиля она живая, у остальных совпадает с основной. */
   private int accentTwo() {
      if (this.style != 3) {
         return this.accent();
      }
      float time = (float)elapsedMs(this.openedAt) / 1000.0F;
      float mix = 0.5F + 0.5F * (float)Math.sin(time * 1.6F);
      return mixColor(ThemeEditor.m_3820(ThemeColorRole.MAIN), ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO), mix);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor var1, int var2, int var3, float var4) {
      if (this.parent != null) {
         this.parent.extractRenderState(var1, var2, var3, var4);
      }

      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4830();
      AimbotComponent5.m_4844();
      this.updateClock();

      float screenWidth = this.minecraft.getWindow().getScreenWidth();
      float screenHeight = this.minecraft.getWindow().getScreenHeight();
      float appear = power3Out(clamp((float)elapsedMs(this.openedAt) / 260.0F, 0.0F, 1.0F));
      AimbotComponent5.m_4817(0.0F, 0.0F, screenWidth, screenHeight, 0.0F, applyOpacity(0xB805070B, appear));

      Vector2f mouse = this.toLayoutPosition(AimAssistUtils2.m_2693(var2, var3));
      AimbotComponent5.m_4814(this.layoutMatrix());
      this.renderPanel(mouse.x, mouse.y, appear);
      AimbotComponent5.m_4814(new Matrix4f());
   }

   private void renderPanel(float mouseX, float mouseY, float appear) {
      float x = PANEL_X;
      float y = PANEL_Y + 18.0F * (1.0F - appear);
      float w = PANEL_WIDTH;
      float h = PANEL_HEIGHT;
      float alpha = appear;
      int accent = this.accent();
      int accentRight = this.accentTwo();
      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();
      float radius = this.panelRadius();

      AimbotComponent5.m_4859(x, y + 8.0F, w, h, 32.0F, applyOpacity(0xB0000000, alpha));
      if (alpha >= 0.99F) {
         AimbotComponent5.m_4858(x, y, w, h, this.terminal() ? 10.0F : 20.0F, radius, -1);
      }

      switch (this.style) {
         case 2 -> {
            AimbotComponent5.m_4817(x, y, w, h, radius, applyOpacity(0xE60C1F35, alpha));
            AimbotComponent5.m_4854(x, y, w, h, 1.0F, radius, applyOpacity(0x8E8EC8E7, alpha));
         }
         case 3 -> {
            int fillTop = mixColor(0xC8141419, shade(accent, 0.35F, 0.8F), 0.12F);
            AimbotComponent5.m_4843(x, y, w, h, radius,
               verticalGradient(applyOpacity(fillTop, alpha), applyOpacity(0xE00A0A0E, alpha)));
            AimbotComponent5.m_4872(x, y, w, h, 1.0F, radius,
               verticalGradient(applyOpacity(0x33FFFFFF, alpha), applyOpacity(0x0AFFFFFF, alpha)));
         }
         case 4 -> {
            AimbotComponent5.m_4817(x, y, w, h, radius, applyOpacity(0xF2080A0F, alpha));
            AimbotComponent5.m_4854(x, y, w, h, 1.0F, radius, applyOpacity(mixColor(0x33FFFFFF, accent, 0.5F), alpha));
         }
         default -> {
            AimbotComponent5.m_4817(x, y, w, h, radius, applyOpacity(0xE60F1115, alpha));
            AimbotComponent5.m_4854(x, y, w, h, 1.0F, radius, applyOpacity(0x3DFFFFFF, alpha));
         }
      }

      float headerBottom = this.renderHeader(x, y, w, alpha, accent, accentRight, font, mouseX, mouseY);
      float listTop = headerBottom + 10.0F;
      float listBottom = y + h - 22.0F;
      this.renderList(x, listTop, w, listBottom - listTop, alpha, accent, font);
   }

   /** Шапка панели. Возвращает нижнюю границу шапки. */
   private float renderHeader(float x, float y, float w, float alpha, int accent, int accentRight,
                              ScreenComponent5 font, float mouseX, float mouseY) {
      float bottom = y + (this.terminal() ? 44.0F : HEADER_HEIGHT);
      if (this.terminal()) {
         AimbotComponent5.m_4817(x, y, w, 44.0F, this.panelRadius(), applyOpacity(0xFF0D1017, alpha));
         AimbotComponent5.m_4817(x, y + 43.0F, w, 1.0F, 0.0F, applyOpacity(0x1AFFFFFF, alpha));
         float dotY = y + 22.0F;
         int[] dots = {0xFFE5484D, 0xFFF2B03C, 0xFF43C06A};
         for (int i = 0; i < 3; i++) {
            AimbotComponent5.m_4817(x + 18.0F + i * 19.0F - 5.0F, dotY - 5.0F, 10.0F, 10.0F, 5.0F, applyOpacity(dots[i], alpha));
         }
         this.text(font, "skadi@recode: ~/changelog", x + 84.0F, dotY, 14.0F, applyOpacity(0xFF8A93A3, alpha));
         this.textRight(font, "cat CHANGELOG.md", x + w - 18.0F - CLOSE_SIZE - 14.0F, dotY, 13.0F,
            applyOpacity(mixColor(0xFF8A93A3, accent, 0.6F), alpha));
      } else {
         this.text(font, "CHANGELOG", x + LIST_PADDING, y + 42.0F, 30.0F, applyOpacity(0xFFFFFFFF, alpha));
         float titleWidth = this.textWidth(font, "CHANGELOG", 30.0F);
         this.text(font, "Skadi Recode / Version 26.2", x + LIST_PADDING, y + 82.0F, 13.0F,
            applyOpacity(this.style == 2 ? 0xFFBBD9EA : 0xFF9AA3B0, alpha));
         AimbotComponent5.m_4843(x + LIST_PADDING, y + 64.0F, Math.min(titleWidth, 150.0F), 3.0F, 1.5F,
            horizontalGradient(applyOpacity(accent, alpha), applyOpacity(accentRight, alpha)));
         AimbotComponent5.m_4817(x + LIST_PADDING, bottom - 1.0F, w - 2.0F * LIST_PADDING, 1.0F, 0.0F,
            applyOpacity(this.style == 2 ? 0x338EC8E7 : 0x1FFFFFFF, alpha));
      }

      float closeX = x + w - 18.0F - CLOSE_SIZE;
      float closeY = y + (this.terminal() ? 5.0F : 18.0F);
      boolean hover = contains(mouseX, mouseY, closeX, closeY, CLOSE_SIZE, CLOSE_SIZE);
      this.closeHover += ((hover ? 1.0F : 0.0F) - this.closeHover) * (1.0F - (float)Math.pow(5.0E-4F, this.frameDelta));
      float hv = clamp(this.closeHover, 0.0F, 1.0F);
      AimbotComponent5.m_4817(closeX, closeY, CLOSE_SIZE, CLOSE_SIZE, this.terminal() ? 8.0F : 10.0F,
         applyOpacity(mixColor(0x14FFFFFF, 0xFFE5484D, hv), alpha));
      AimbotComponent5.m_4854(closeX, closeY, CLOSE_SIZE, CLOSE_SIZE, 1.0F, this.terminal() ? 8.0F : 10.0F,
         applyOpacity(mixColor(0x1FFFFFFF, 0x66FFFFFF, hv), alpha));
      this.textCentered(font, "X", closeX + CLOSE_SIZE / 2.0F, closeY + CLOSE_SIZE / 2.0F,
         15.0F, applyOpacity(mixColor(0xFFBCC4D0, 0xFFFFFFFF, hv), alpha));
      return bottom;
   }

   private void renderList(float x, float top, float w, float height, float alpha, int accent, ScreenComponent5 font) {
      float viewX = x + LIST_PADDING;
      float viewWidth = w - 2.0F * LIST_PADDING - SCROLLBAR_WIDTH - 8.0F;
      float content = contentHeight();
      this.maxScroll = Math.max(0.0F, content - height);
      this.targetScroll = clamp(this.targetScroll, 0.0F, this.maxScroll);
      this.scroll += (this.targetScroll - this.scroll) * (1.0F - (float)Math.pow(2.0E-5F, this.frameDelta));
      if (Math.abs(this.targetScroll - this.scroll) < 0.4F) {
         this.scroll = this.targetScroll;
      }

      AimbotComponent5.m_4860(viewX - 8.0F, top, w - 2.0F * LIST_PADDING + 8.0F, height);
      try {
         float rowY = top - this.scroll;
         for (ChangelogData.Entry entry : ChangelogData.ENTRIES) {
            if (rowY + DATE_ROW_HEIGHT > top && rowY < top + height) {
               this.renderDate(entry.date(), viewX, rowY, viewWidth, alpha, accent, font);
            }
            rowY += DATE_ROW_HEIGHT;
            for (String line : entry.lines()) {
               if (rowY + LINE_ROW_HEIGHT > top && rowY < top + height) {
                  this.renderLine(line, viewX, rowY, alpha, accent, font);
               }
               rowY += LINE_ROW_HEIGHT;
            }
            rowY += GROUP_GAP;
         }
      } finally {
         AimbotComponent5.m_4828();
      }

      if (this.maxScroll > 0.0F) {
         float trackX = x + w - LIST_PADDING - SCROLLBAR_WIDTH;
         AimbotComponent5.m_4817(trackX, top, SCROLLBAR_WIDTH, height, SCROLLBAR_WIDTH / 2.0F,
            applyOpacity(0x1AFFFFFF, alpha));
         float thumbHeight = Math.max(40.0F, height * height / content);
         float thumbY = top + (height - thumbHeight) * clamp(this.scroll / this.maxScroll, 0.0F, 1.0F);
         AimbotComponent5.m_4843(trackX, thumbY, SCROLLBAR_WIDTH, thumbHeight, SCROLLBAR_WIDTH / 2.0F,
            verticalGradient(applyOpacity(accent, alpha), applyOpacity(this.accentTwo(), alpha)));
      }
   }

   private void renderDate(String date, float x, float y, float width, float alpha, int accent, ScreenComponent5 font) {
      float centerY = y + DATE_ROW_HEIGHT - 20.0F;
      String label = "--- " + date + " ---";
      float size = this.terminal() ? 16.0F : 17.0F;
      if (this.terminal()) {
         this.text(font, label, x + 2.0F, centerY, size, applyOpacity(accent, alpha));
         return;
      }
      this.text(font, label, x, centerY, size, applyOpacity(mixColor(accent, 0xFFFFFFFF, 0.1F), alpha));
      float labelWidth = this.textWidth(font, label, size);
      float ruleX = x + labelWidth + 14.0F;
      float ruleWidth = Math.max(0.0F, x + width - ruleX);
      AimbotComponent5.m_4843(ruleX, centerY - 1.0F, ruleWidth, 1.0F, 0.5F,
         horizontalGradient(applyOpacity(mixColor(0x00FFFFFF, accent, 0.55F), alpha), applyOpacity(0x00FFFFFF, alpha)));
   }

   private void renderLine(String line, float x, float y, float alpha, int accent, ScreenComponent5 font) {
      float centerY = y + LINE_ROW_HEIGHT / 2.0F;
      float size = 15.0F;
      if (this.terminal()) {
         this.text(font, "$ ", x + 2.0F, centerY, size, applyOpacity(mixColor(accent, 0xFF000000, 0.25F), alpha));
         this.text(font, line, x + 2.0F + this.textWidth(font, "$ ", size), centerY, size,
            applyOpacity(0xFFB4BCC8, alpha));
         return;
      }
      AimbotComponent5.m_4817(x + 4.0F, centerY - 2.5F, 5.0F, 5.0F, 2.5F, applyOpacity(accent, alpha * 0.85F));
      this.text(font, line, x + 20.0F, centerY, size,
         applyOpacity(this.style == 2 ? 0xFFDCEEF8 : 0xFFC6CDD8, alpha));
   }

   private static float contentHeight() {
      float total = 0.0F;
      for (ChangelogData.Entry entry : ChangelogData.ENTRIES) {
         total += DATE_ROW_HEIGHT + entry.lines().size() * LINE_ROW_HEIGHT + GROUP_GAP;
      }
      return Math.max(0.0F, total - GROUP_GAP);
   }

   private float panelRadius() {
      return switch (this.style) {
         case 3 -> 18.0F;
         case 4 -> 12.0F;
         default -> 16.0F;
      };
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent var1, boolean var2) {
      if (var1.button() != 0) {
         return false;
      }
      Vector2f mouse = this.toLayoutPosition(AimAssistUtils2.m_2693(var1.x(), var1.y()));
      float closeX = PANEL_X + PANEL_WIDTH - 18.0F - CLOSE_SIZE;
      float closeY = PANEL_Y + (this.terminal() ? 5.0F : 18.0F);
      if (contains(mouse.x, mouse.y, closeX, closeY, CLOSE_SIZE, CLOSE_SIZE)
         || !contains(mouse.x, mouse.y, PANEL_X, PANEL_Y, PANEL_WIDTH, PANEL_HEIGHT)) {
         this.close();
         return true;
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      double amount = var7 != 0.0 ? var7 : var5;
      this.targetScroll = clamp(this.targetScroll - (float)amount * SCROLL_STEP, 0.0F, this.maxScroll);
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent var1) {
      if (var1.key() == 256) {
         this.close();
         return true;
      }
      if (var1.key() == 264) {
         this.targetScroll = clamp(this.targetScroll + SCROLL_STEP, 0.0F, this.maxScroll);
         return true;
      }
      if (var1.key() == 265) {
         this.targetScroll = clamp(this.targetScroll - SCROLL_STEP, 0.0F, this.maxScroll);
         return true;
      }
      return true;
   }

   private void close() {
      this.minecraft.gui.setScreen(this.parent);
   }

   private void updateClock() {
      long now = System.nanoTime();
      this.frameDelta = Math.max(0.004166667F, clamp((float)(now - this.lastFrame) / 1.0E9F, 0.0F, 0.05F));
      this.lastFrame = now;
   }

   private void text(ScreenComponent5 font, String value, float x, float centerY, float size, int color) {
      AimbotComponent5.m_4857(font, value, x, AimbotComponent5.m_4839(font, centerY, size), size, color, 0.0F, 0.5F, 1.0F);
   }

   private void textCentered(ScreenComponent5 font, String value, float centerX, float centerY, float size, int color) {
      this.text(font, value, centerX - this.textWidth(font, value, size) / 2.0F, centerY, size, color);
   }

   private void textRight(ScreenComponent5 font, String value, float right, float centerY, float size, int color) {
      this.text(font, value, right - this.textWidth(font, value, size), centerY, size, color);
   }

   private float textWidth(ScreenComponent5 font, String value, float size) {
      return AimbotComponent5.m_4826(font, value, size, 1.0F);
   }

   private static long elapsedMs(long since) {
      return (System.nanoTime() - since) / 1000000L;
   }

   private static boolean contains(double px, double py, float x, float y, float w, float h) {
      return px >= x && py >= y && px <= x + w && py <= y + h;
   }

   private static Vector4i horizontalGradient(int left, int right) {
      return new Vector4i(left, left, right, right);
   }

   private static Vector4i verticalGradient(int top, int bottom) {
      return new Vector4i(bottom, top, bottom, top);
   }

   private static int shade(int color, float brightness, float alpha) {
      int r = Math.round((color >>> 16 & 0xFF) * brightness);
      int g = Math.round((color >>> 8 & 0xFF) * brightness);
      int b = Math.round((color & 0xFF) * brightness);
      int a = Math.round(255.0F * clamp(alpha, 0.0F, 1.0F));
      return a << 24 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
   }

   private static int applyOpacity(int color, float opacity) {
      int alpha = Math.round((color >>> 24 & 0xFF) * clamp(opacity, 0.0F, 1.0F));
      return color & 0xFFFFFF | alpha << 24;
   }

   private static int mixColor(int from, int to, float delta) {
      delta = clamp(delta, 0.0F, 1.0F);
      int a = Math.round((from >>> 24 & 0xFF) + ((to >>> 24 & 0xFF) - (from >>> 24 & 0xFF)) * delta);
      int r = Math.round((from >>> 16 & 0xFF) + ((to >>> 16 & 0xFF) - (from >>> 16 & 0xFF)) * delta);
      int g = Math.round((from >>> 8 & 0xFF) + ((to >>> 8 & 0xFF) - (from >>> 8 & 0xFF)) * delta);
      int b = Math.round((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * delta);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static float clamp(float value, float min, float max) {
      return Math.max(min, Math.min(max, value));
   }

   private static float power3Out(float value) {
      value = clamp(value, 0.0F, 1.0F);
      float inverted = 1.0F - value;
      return 1.0F - inverted * inverted * inverted;
   }

   private float layoutScale() {
      float width = Math.max(1.0F, this.minecraft.getWindow().getScreenWidth());
      float height = Math.max(1.0F, this.minecraft.getWindow().getScreenHeight());
      return Math.min(width / CANVAS_WIDTH, height / CANVAS_HEIGHT);
   }

   private float layoutOffsetX() {
      return (this.minecraft.getWindow().getScreenWidth() - CANVAS_WIDTH * this.layoutScale()) * 0.5F;
   }

   private float layoutOffsetY() {
      return (this.minecraft.getWindow().getScreenHeight() - CANVAS_HEIGHT * this.layoutScale()) * 0.5F;
   }

   private Vector2f toLayoutPosition(Vector2f position) {
      float scale = this.layoutScale();
      return new Vector2f((position.x - this.layoutOffsetX()) / scale, (position.y - this.layoutOffsetY()) / scale);
   }

   private Matrix4f layoutMatrix() {
      float width = Math.max(1.0F, this.minecraft.getWindow().getScreenWidth());
      float height = Math.max(1.0F, this.minecraft.getWindow().getScreenHeight());
      float scale = this.layoutScale();
      float offsetX = scale * (1.0F - CANVAS_WIDTH / width);
      float offsetY = scale * (CANVAS_HEIGHT / height - 1.0F);
      return new Matrix4f().translate(offsetX, offsetY, 0.0F).scale(scale, scale, 1.0F);
   }
}
