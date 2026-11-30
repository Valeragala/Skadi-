package dev.dimasik.client.ui.screen;

import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.joml.Vector4i;

/** Drawing helpers for screens styled after main menu style 3 (multiplayer). */
public final class StarGuiStyle {
   private static final long START = System.nanoTime();
   /** Per-button hover animation: {progress, last update nanos}. */
   private static final Map<AbstractWidget, float[]> HOVER = new WeakHashMap<>();
   private static final Map<AbstractWidget, long[]> HOVER_TIME = new WeakHashMap<>();

   private StarGuiStyle() {
   }

   private static float pixelScale() {
      return (float)Minecraft.getInstance().getWindow().getGuiScale();
   }

   /**
    * Style 3 background for vanilla screens, drawn straight to the framebuffer (like the main menu)
    * so the menu-style buttons drawn the same way end up on top of it.
    */
   public static void backdrop() {
      Minecraft mc = Minecraft.getInstance();
      float w = mc.getWindow().getScreenWidth();
      float h = mc.getWindow().getScreenHeight();
      float s = pixelScale();
      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4830();
      AimbotComponent5.m_4844();
      StarMenuBackground.INSTANCE.render(theme(), 1.0F);
      AimbotComponent5.m_4817(0.0F, 0.0F, w, h, 0.0F, 0x9E07070B);
      float top = 48.0F * s;
      float bottom = 72.0F * s;
      AimbotComponent5.m_4843(0.0F, 0.0F, w, top, 0.0F, vertical(0xC007070B, 0x0007070B));
      AimbotComponent5.m_4843(0.0F, h - bottom, w, bottom, 0.0F, vertical(0x0007070B, 0xD007070B));
   }

   /** Rect shader corner order: bottom-left, top-left, bottom-right, top-right. */
   private static Vector4i vertical(int top, int bottom) {
      return new Vector4i(bottom, top, bottom, top);
   }

   private static Vector4i horizontal(int left, int right) {
      return new Vector4i(left, left, right, right);
   }

   private static int mix(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      int alpha = Math.round((a >>> 24 & 0xFF) + ((b >>> 24 & 0xFF) - (a >>> 24 & 0xFF)) * t);
      int red = Math.round((a >>> 16 & 0xFF) + ((b >>> 16 & 0xFF) - (a >>> 16 & 0xFF)) * t);
      int green = Math.round((a >>> 8 & 0xFF) + ((b >>> 8 & 0xFF) - (a >>> 8 & 0xFF)) * t);
      int blue = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   private static int shade(int color, float brightness, float alpha) {
      return withAlpha(darken(color, brightness), Math.round(255.0F * alpha));
   }

   /** Animated theme gradient corner, same as the main menu panel. */
   private static int cornerColor(int corner) {
      float time = (System.nanoTime() - START) / 1.0E9F;
      float t = 0.5F + 0.5F * (float)Math.sin(time * 1.6F + corner * Math.PI * 0.5);
      return mix(ThemeEditor.m_3820(ThemeColorRole.MAIN) | 0xFF000000, ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO) | 0xFF000000, t);
   }

   private static float hoverProgress(AbstractWidget button, boolean hover) {
      float[] value = HOVER.computeIfAbsent(button, b -> new float[1]);
      long[] last = HOVER_TIME.computeIfAbsent(button, b -> new long[] {System.nanoTime()});
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (now - last[0]) / 1.0E9F);
      last[0] = now;
      // same easing speed as the main menu buttons
      value[0] += ((hover ? 1.0F : 0.0F) - value[0]) * (1.0F - (float)Math.pow(5.0E-4, dt));
      return Math.max(0.0F, Math.min(1.0F, value[0]));
   }

   /**
    * Draws a vanilla button exactly like a main menu style 3 button: glass, theme gradient + glow on
    * hover (red for destructive actions), label in the menu font centred on its cap height.
    */
   public static void menuButton(AbstractWidget button, boolean destructive) {
      float s = pixelScale();
      float x = button.getX() * s;
      float y = button.getY() * s;
      float w = button.getWidth() * s;
      float h = button.getHeight() * s;
      boolean active = button.active;
      float hv = active ? hoverProgress(button, button.isHoveredOrFocused()) : 0.0F;
      float radius = h * 0.29F;
      int left = destructive ? 0xFFE5484D : cornerColor(0);
      int right = destructive ? 0xFFB4232A : cornerColor(2);

      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4830();
      AimbotComponent5.m_4844();
      AimbotComponent5.m_4859(x, y + 2.0F * s, w, h, 8.0F * s, withAlpha(0, Math.round(110 * (active ? 1.0F : 0.5F))));
      if (hv > 0.01F) {
         AimbotComponent5.m_4859(x, y + s, w, h, 6.0F * s, shade(mix(left, right, 0.5F), 1.0F, 0.4F * hv));
      }
      int idle = active ? 0xD0121217 : 0x900E0E12;
      AimbotComponent5.m_4843(x, y, w, h, radius, horizontal(mix(idle, shade(left, 0.85F, 0.9F), hv), mix(idle, shade(right, 0.85F, 0.9F), hv)));
      AimbotComponent5.m_4854(x, y, w, h, Math.max(1.0F, 0.5F * s), radius, active ? mix(0x1FFFFFFF, 0x40FFFFFF, hv) : 0x12FFFFFF);

      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();
      String label = button.getMessage().getString();
      float size = h * 0.36F;
      float maxWidth = w - 8.0F * s;
      float textWidth = AimbotComponent5.m_4826(font, label, size, 1.0F);
      if (textWidth > maxWidth && textWidth > 0.0F) {
         size *= maxWidth / textWidth;
         textWidth = AimbotComponent5.m_4826(font, label, size, 1.0F);
      }
      int color = !active ? 0x59E6E6EB : mix(0xB4E6E6EB, 0xFFFFFFFF, hv);
      float textY = AimbotComponent5.m_4839(font, y + h * 0.5F, size);
      AimbotComponent5.m_4857(font, label, x + (w - textWidth) * 0.5F, textY, size, color, 0.0F, 0.5F, 1.0F);
   }

   /** True for the multiplayer "Delete" button, which turns red on hover like Exit in the menu. */
   public static boolean isDestructive(AbstractWidget button) {
      return button.getMessage().getString().equals(Component.translatable("selectServer.delete").getString());
   }

   public static int theme() {
      return ThemeEditor.m_3820(ThemeColorRole.MAIN) | 0xFF000000;
   }

   public static int withAlpha(int color, int alpha) {
      return (color & 0xFFFFFF) | (alpha & 0xFF) << 24;
   }

   public static int darken(int color, float brightness) {
      int r = Math.round((color >>> 16 & 0xFF) * brightness);
      int g = Math.round((color >>> 8 & 0xFF) * brightness);
      int b = Math.round((color & 0xFF) * brightness);
      return 0xFF000000 | r << 16 | g << 8 | b;
   }

   /** Rounded translucent box with a 1px ring; the pieces never overlap, so the alpha stays even. */
   public static void glass(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill, int border) {
      int r = x + w;
      int b = y + h;
      if (w < 8 || h < 8) {
         g.fill(x, y, r, b, fill);
         return;
      }
      // ring
      g.fill(x + 3, y, r - 3, y + 1, border);
      g.fill(x + 3, b - 1, r - 3, b, border);
      g.fill(x, y + 3, x + 1, b - 3, border);
      g.fill(r - 1, y + 3, r, b - 3, border);
      g.fill(x + 1, y + 1, x + 3, y + 2, border);
      g.fill(x + 1, y + 2, x + 2, y + 3, border);
      g.fill(r - 3, y + 1, r - 1, y + 2, border);
      g.fill(r - 2, y + 2, r - 1, y + 3, border);
      g.fill(x + 1, b - 2, x + 3, b - 1, border);
      g.fill(x + 1, b - 3, x + 2, b - 2, border);
      g.fill(r - 3, b - 2, r - 1, b - 1, border);
      g.fill(r - 2, b - 3, r - 1, b - 2, border);
      // body inside the ring
      g.fill(x + 3, y + 1, r - 3, y + 2, fill);
      g.fill(x + 2, y + 2, r - 2, y + 3, fill);
      g.fill(x + 1, y + 3, r - 1, b - 3, fill);
      g.fill(x + 2, b - 3, r - 2, b - 2, fill);
      g.fill(x + 3, b - 2, r - 3, b - 1, fill);
   }

   /** Just the rounded 1px ring (used for the selected server row). */
   public static void ring(GuiGraphicsExtractor g, int x, int y, int w, int h, int border) {
      glass(g, x, y, w, h, 0, border);
   }

   /** Style 3 button: dark glass, hover fills with the theme colour. */
   public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean active, boolean hover) {
      int theme = theme();
      int border;
      int fill;
      if (!active) {
         border = 0x14FFFFFF;
         fill = 0x8C0E0E12;
      } else if (hover) {
         border = withAlpha(theme, 0xD9);
         fill = withAlpha(darken(theme, 0.55F), 0xEB);
      } else {
         border = 0x29FFFFFF;
         fill = 0xC2111116;
      }
      glass(g, x, y, w, h, fill, border);
      if (active && w >= 8) {
         // soft top highlight for a glassy look
         g.fill(x + 4, y + 1, x + w - 4, y + 2, hover ? 0x40FFFFFF : 0x14FFFFFF);
      }
   }

   /** Style 3 server row: glass, hover tints it with the theme colour. */
   public static void serverRow(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hover, int pinnedFill) {
      int theme = theme();
      int fill = pinnedFill != 0 ? pinnedFill : hover ? withAlpha(darken(theme, 0.32F), 0xC4) : 0x9E101015;
      int border = hover ? withAlpha(theme, 0x80) : 0x1CFFFFFF;
      glass(g, x, y, w, h, fill, border);
   }
}
