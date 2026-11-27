package dev.dimasik.client.system.graphics.skadi;
import java.awt.Color;
import net.minecraft.util.Mth;
public final class ColorUtil {
   public static int reAlphaInt(int color, int alpha) {
      return Mth.clamp(alpha, 0, 255) << 24 | color & 16777215;
   }
   public static int getAlpha(int packedColor) {
      return packedColor >>> 24;
   }
   public static int fadeBetween(float speed, int offset, int color1, int color2) {
      long time = System.currentTimeMillis() + offset;
      double factor = (Math.sin(time * 0.001 * speed) + 1.0) / 2.0;
      int r1 = color1 >> 16 & 0xFF;
      int g1 = color1 >> 8 & 0xFF;
      int b1 = color1 & 0xFF;
      int r2 = color2 >> 16 & 0xFF;
      int g2 = color2 >> 8 & 0xFF;
      int b2 = color2 & 0xFF;
      int r = (int)(r1 + (r2 - r1) * factor);
      int g = (int)(g1 + (g2 - g1) * factor);
      int b = (int)(b1 + (b2 - b1) * factor);
      return r << 16 | g << 8 | b;
   }
   public static int fadeBetween(int from, int to, float fraction) {
      fraction = clamp01(fraction);
      int a1 = from >> 24 & 0xFF;
      int r1 = from >> 16 & 0xFF;
      int g1 = from >> 8 & 0xFF;
      int b1 = from & 0xFF;
      int a2 = to >> 24 & 0xFF;
      int r2 = to >> 16 & 0xFF;
      int g2 = to >> 8 & 0xFF;
      int b2 = to & 0xFF;
      int a = (int)(a1 + (a2 - a1) * fraction);
      int r = (int)(r1 + (r2 - r1) * fraction);
      int g = (int)(g1 + (g2 - g1) * fraction);
      int b = (int)(b1 + (b2 - b1) * fraction);
      return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF;
   }
   private static float clamp01(float v) {
      if (v < 0.0F) {
         return 0.0F;
      } else {
         return v > 1.0F ? 1.0F : v;
      }
   }
   public static float[] rgba(int color) {
      return new float[]{(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >> 24 & 0xFF) / 255.0F};
   }
   public static int red(int c) {
      return c >> 16 & 0xFF;
   }
   public static int green(int c) {
      return c >> 8 & 0xFF;
   }
   public static int blue(int c) {
      return c & 0xFF;
   }
   public static int alpha(int c) {
      return c >> 24 & 0xFF;
   }
   public static int getColor(float red, float green, float blue, float alpha) {
      return getColor(Math.round(red * 255.0F), Math.round(green * 255.0F), Math.round(blue * 255.0F), Math.round(alpha * 255.0F));
   }
   public static int getColor(int red, int green, int blue, float alpha) {
      return getColor(red, green, blue, Math.round(alpha * 255.0F));
   }
   public static int getColor(float red, float green, float blue) {
      return getColor(red, green, blue, 1.0F);
   }
   public static int getColor(int brightness, int alpha) {
      return getColor(brightness, brightness, brightness, alpha);
   }
   public static int getColor(int brightness, float alpha) {
      return getColor(brightness, Math.round(alpha * 255.0F));
   }
   public static int getColor(int brightness) {
      return getColor(brightness, brightness, brightness);
   }
   public static int replAlpha(int color, int alpha) {
      return getColor(red(color), green(color), blue(color), alpha);
   }
   public static int replAlpha(int color, float alpha) {
      return getColor(red(color), green(color), blue(color), alpha);
   }
   public static int multAlpha(int color, float percent01) {
      return getColor(red(color), green(color), blue(color), Math.round(alpha(color) * percent01));
   }
   public static int multDark(int color, float percent01) {
      return getColor(Math.round(red(color) * percent01), Math.round(green(color) * percent01), Math.round(blue(color) * percent01), alpha(color));
   }
   public static int overCol(int color1, int color2, float percent01) {
      float percent = Mth.clamp(percent01, 0.0F, 1.0F);
      return getColor(
         Interpolator.lerp(red(color1), red(color2), percent),
         Interpolator.lerp(green(color1), green(color2), percent),
         Interpolator.lerp(blue(color1), blue(color2), percent),
         Interpolator.lerp(alpha(color1), alpha(color2), percent)
      );
   }
   public static int overCol(int color1, int color2) {
      return overCol(color1, color2, 0.5F);
   }
   public static int interpolate(int color1, int color2, double amount) {
      amount = (float)Mth.clamp(amount, 0.0, 1.0);
      return getColor(
         Interpolator.lerp(red(color1), red(color2), amount),
         Interpolator.lerp(green(color1), green(color2), amount),
         Interpolator.lerp(blue(color1), blue(color2), amount),
         Interpolator.lerp(alpha(color1), alpha(color2), amount)
      );
   }
   public static int rainbow(int speed, int index, float saturation, float brightness, float opacity) {
      int angle = (int)((System.currentTimeMillis() / speed + index) % 360L);
      float hue = angle / 360.0F;
      int color = Color.HSBtoRGB(hue, saturation, brightness);
      return getColor(red(color), green(color), blue(color), Math.round(opacity * 255.0F));
   }
   public static int fade(int speed, int index, int first, int second) {
      int angle = (int)((System.currentTimeMillis() / speed + index) % 360L);
      angle = angle >= 180 ? 360 - angle : angle;
      return overCol(first, second, angle / 180.0F);
   }
   public static int gradient(int start, int end, int index, int speed) {
      int angle = (int)((System.currentTimeMillis() / speed + index) % 360L);
      angle = (angle > 180 ? 360 - angle : angle) + 180;
      int color = interpolate(start, end, Mth.clamp(angle / 180.0F - 1.0F, 0.0F, 1.0F));
      float[] hs = rgba(color);
      float[] hsb = Color.RGBtoHSB((int)(hs[0] * 255.0F), (int)(hs[1] * 255.0F), (int)(hs[2] * 255.0F), null);
      hsb[1] *= 1.5F;
      hsb[1] = Math.min(hsb[1], 1.0F);
      return Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]);
   }
   public static int getColor(int red, int green, int blue, int alpha) {
      return Mth.clamp(alpha, 0, 255) << 24
         | Mth.clamp(red, 0, 255) << 16
         | Mth.clamp(green, 0, 255) << 8
         | Mth.clamp(blue, 0, 255);
   }
   public static int getColor(int red, int green, int blue) {
      return getColor(red, green, blue, 255);
   }
}
