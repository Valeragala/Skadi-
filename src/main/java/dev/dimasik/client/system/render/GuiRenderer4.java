package dev.dimasik.client.system.render;

import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.graphics.ShaderComponent11;
import dev.dimasik.client.system.graphics.Texture;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;


import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.ui.screen.AsciiMenuBackground;
import dev.dimasik.client.ui.screen.Screen_1;
import dev.dimasik.client.ui.screen.StarMenuBackground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector4i;

public final class GuiRenderer4 {
   public static final Identifier f_13241 = Identifier.fromNamespaceAndPath(GuiRenderer4.f_13292, GuiRenderer4.f_13293);
   private static final Identifier f_13242 = Identifier.fromNamespaceAndPath(GuiRenderer4.f_13294, GuiRenderer4.f_13295);
   private static final Identifier LOADING_S_FONT = Identifier.fromNamespaceAndPath("dimasik", "fonts/loading_s.png");
   private static long starSession = Long.MIN_VALUE;
   private static final Identifier MENU_FONT = Identifier.fromNamespaceAndPath("dimasik", "fonts/mainmenu_inter.png");
   private static final int f_13243 = -2580225;
   private static final int f_13244 = -4690198;
   private static GuiRenderer4.tlOLVkvj4RHiarzV f_13245;
   private static long f_13246 = GuiRenderer4.f_13296;
   private static long f_13247;
   private static float f_13248;
   private static final float f_13249 = 0.001F;
   private static final float f_13250 = 0.5F;
   private static final float f_13251 = 0.46F;
   private static final float f_13252 = 68.0F;
   private static final float f_13253 = 1000.0F;
   private static final float f_13254 = 0.1F;
   private static final float f_13255 = -10.0F;
   private static final float f_13256 = 0.001F;
   private static final float f_13257 = 0.5F;
   private static final int f_13259 = -2580225;
   private static final int f_13260 = -4690198;
   private static final float f_13261 = 90.0F;
   private static final float f_13262 = 1050.0F;
   private static final float f_13263 = 860.0F;
   private static final float f_13264 = 620.0F;
   private static final float f_13265 = 1530.0F;
   private static final float f_13266 = 850.0F;
   private static final float f_13267 = 720.0F;
   private static final float f_13268 = 420.0F;
   private static final float f_13269 = 0.001F;
   private static final float f_13270 = 224.0F;
   private static final float f_13271 = 8.0F;
   private static final float f_13272 = 0.5F;
   private static final float f_13273 = 0.5F;
   private static final float f_13274 = 43.0F;
   private static final float f_13275 = 0.5F;
   private static final int f_13276 = -2580225;
   private static final int f_13277 = -4690198;
   private static final int f_13278 = 587202559;
   private static final int f_13279 = 1242567450;
   private static final float f_13280 = 1.5F;
   private static final float f_13281 = 0.35F;
   private static final float f_13282 = 0.5F;
   private static final float f_13283 = 0.5F;
   private static final float f_13284 = 0.96F;
   private static final float f_13285 = 0.96F;
   private static final int f_13286 = -16777216;
   private static final float f_13287 = 3.0F;
   private static final float f_13288 = 6.0F;
   private static final float f_13289 = 15.0F;
   private static final float f_13290 = 10.0F;
   private static final int f_13291 = 16777215;
   private static final String f_13292 = "dimasik";
   private static final String f_13293 = "images/mainmenu/gavs_loading_background.png";
   private static final String f_13294 = "dimasik";
   private static final String f_13295 = "fonts/icons.png";
   private static final long f_13296 = Long.MIN_VALUE;

   private static float m_4691(float var0) {
      float var1 = Mth.clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * (f_13287 - 2.0F * var1);
   }

   private static float m_4692(float var0) {
      float var1 = Mth.clamp(var0, 0.0F, 1.0F);
      return var1 * var1 * var1 * (var1 * (var1 * f_13288 - f_13289) + f_13290);
   }

   private static void m_4693(float var0, float var1, float var2, long var3, float var5) {
      ScreenComponent5 var6 = ArmorDurabilityUtils.logoFont();
      float var7 = var6.m_7383().m_2150(80, var2);
      float var8 = var0 - var7 * f_13257;
      float var9 = AimbotComponent5.m_4863(var6, "P", var1, var2);
      int var10 = m_4700(ThemeColorRole.MAIN, f_13259);
      int var11 = m_4700(ThemeColorRole.MAIN_TWO, f_13260);
      AimbotComponent5.m_4856(var6, 80, var8, var9, var2, m_4694(var10, var5), var11, 1.0F, 1.0F, 1.0F);
   }

   private GuiRenderer4() {
   }

   private static int m_4694(int var0, float var1) {
      int var2 = Math.round((var0 >>> 24 & 0xFF) * Mth.clamp(var1, 0.0F, 1.0F));
      return var0 & f_13291 | var2 << 24;
   }

   public static void m_4695() {
      GuiRenderer4.tlOLVkvj4RHiarzV var0 = f_13245;
      f_13245 = null;
      if (var0 != null) {
         Minecraft var1 = Minecraft.getInstance();
         int var2 = var1.getWindow().getScreenWidth();
         int var3 = var1.getWindow().getScreenHeight();
         if (var2 > 0 && var3 > 0) {
            m_4697(var0);
            if (!(var0.alpha <= f_13249)) {
               float var4 = (float)var2 / var0.scaledWidth;
               float var5 = (float)var3 / var0.scaledHeight;
               float var6 = Math.min(var4, var5);
               float var7 = var2 * f_13250;
               float var8 = var3 * f_13251;
               float var9 = f_13252 * var6;
               long var10 = Math.max(0L, var0.now - var0.session);
               AimbotComponent5.m_4814(new Matrix4f());
               AimbotComponent5.m_4830();
               AimbotComponent5.m_4844();
               if (Screen_1.isAsciiStyle()) {
                  renderAsciiLoading(var2, var3, var10, var0.alpha);
               } else if (Screen_1.isStarStyle()) {
                  renderStarLoading(var0.session, var2, var3, var10, var0.alpha);
               } else {
                  m_4693(var7, var8, var9, var10, var0.alpha);
                  m_4699(var7, var8, var9, var4, var5, var10, var0.alpha);
               }
               AimbotComponent5.m_4830();
               AimbotComponent5.m_4844();
               AimbotComponent5.m_4814(new Matrix4f());
            }
         }
      }
   }

   public static void m_4696(TextureManager var0) {
      var0.registerAndLoad(f_13241, new Texture(f_13241));
      var0.registerAndLoad(f_13242, new Texture(f_13242, true));
      var0.registerAndLoad(LOADING_S_FONT, new Texture(LOADING_S_FONT, true));
      // resource pack first, jar fallback while vanilla resources are still loading
      var0.registerAndLoad(MENU_FONT, new Texture(MENU_FONT));
      AimbotComponent5.m_4799(ShaderComponent11.m_8698());
      StarMenuBackground.INSTANCE.precompile(ShaderComponent11.m_8698());
   }

   /**
    * Loading screen for main menu style 3: the same star as the menu (shared clock, so the hand-over
    * to the menu is seamless), the SKADI RECODE title and accent bar exactly where the menu panel puts
    * them, and a slim themed progress bar with a moving sheen.
    */
   private static void renderStarLoading(long session, int width, int height, long elapsed, float alpha) {
      int left = m_4700(ThemeColorRole.MAIN, f_13259);
      int right = m_4700(ThemeColorRole.MAIN_TWO, f_13260);
      StarMenuBackground star = StarMenuBackground.INSTANCE;
      if (starSession != session) {
         starSession = session;
         star.snapToLoading();
      }
      if (f_13248 >= 0.999F) {
         star.flyToMenu();
      }
      star.render(left, alpha);
      // the title rides up with the star and lands exactly on the menu panel title
      float pose = star.menuPose();
      float drop = 310.0F * (1.0F - pose);

      // same 1920x1080 layout as Screen_1
      float s = Math.min(width / 1920.0F, height / 1080.0F);
      float ox = (width - 1920.0F * s) * 0.5F;
      float oy = (height - 1080.0F * s) * 0.5F;
      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();

      // title (fades in and rises)
      float titleIn = m_4692(Mth.clamp((elapsed - 150.0F) / 650.0F, 0.0F, 1.0F));
      float titleAlpha = alpha * titleIn;
      if (titleAlpha > 0.001F) {
         float rise = (12.0F * (1.0F - titleIn) + drop) * s;
         float size = 22.0F * s;
         String first = "SKADI ";
         String second = "RECODE";
         float titleWidth = AimbotComponent5.m_4826(font, first + second, size, 1.0F);
         float titleX = ox + 960.0F * s - titleWidth * 0.5F;
         float titleY = AimbotComponent5.m_4839(font, oy + 447.0F * s + rise, size);
         AimbotComponent5.m_4857(font, first, titleX, titleY, size, m_4694(-1, titleAlpha), 0.0F, 0.5F, 1.0F);
         AimbotComponent5.m_4857(font, second, titleX + AimbotComponent5.m_4826(font, first, size, 1.0F), titleY, size,
            m_4694(starMix(left, 0xFFFFFFFF, 0.15F), titleAlpha), 0.0F, 0.5F, 1.0F);
         float accent = 40.0F * s * titleIn;
         AimbotComponent5.m_4843(ox + 960.0F * s - accent * 0.5F, oy + 470.0F * s + rise, accent, 3.0F * s, 1.5F * s,
            new Vector4i(m_4694(left, titleAlpha), m_4694(left, titleAlpha), m_4694(right, titleAlpha), m_4694(right, titleAlpha)));
      }

      // progress bar
      float barIn = m_4691(Mth.clamp((elapsed - 400.0F) / 500.0F, 0.0F, 1.0F));
      float barAlpha = alpha * barIn * Mth.clamp(1.0F - pose * 2.5F, 0.0F, 1.0F);
      if (barAlpha <= 0.001F) {
         return;
      }
      float barW = 248.0F * s;
      float barH = 6.0F * s;
      float barX = ox + 960.0F * s - barW * 0.5F;
      float barY = oy + (520.0F + drop) * s;
      float radius = barH * 0.5F;
      float progress = Mth.clamp(f_13248, 0.0F, 1.0F);
      AimbotComponent5.m_4817(barX, barY, barW, barH, radius, m_4694(0x1FFFFFFF, barAlpha));
      float fill = Math.max(barH, barW * progress);
      int glow = starMix(left, right, 0.5F);
      AimbotComponent5.m_4859(barX, barY, fill, barH, 8.0F * s, m_4694(glow, 0.45F * barAlpha));
      Vector4i gradient = new Vector4i(m_4694(left, barAlpha), m_4694(left, barAlpha), m_4694(right, barAlpha), m_4694(right, barAlpha));
      AimbotComponent5.m_4843(barX, barY, fill, barH, radius, gradient);
      // sheen sweeping over the filled part
      float half = 28.0F * s;
      float cycle = (elapsed % 1600L) / 1600.0F;
      float center = barX - half + (fill + 2.0F * half) * cycle;
      int bright = m_4694(0x70FFFFFF, barAlpha);
      drawSheenHalf(center - half, half, barX, barX + fill, barY, barH, 0x00FFFFFF, bright);
      drawSheenHalf(center, half, barX, barX + fill, barY, barH, bright, 0x00FFFFFF);

      // status row
      float textSize = 12.0F * s;
      float textCenterY = barY + barH + 18.0F * s;
      float textY = AimbotComponent5.m_4839(font, textCenterY, textSize);
      int dots = (int)(elapsed / 400L % 4L);
      String status = progress >= 1.0F ? "Ready" : "Loading" + ".".repeat(dots);
      AimbotComponent5.m_4857(font, status, barX, textY, textSize, m_4694(0x99E6E6EB, barAlpha), 0.0F, 0.5F, 1.0F);
      String percent = Math.round(progress * 100.0F) + "%";
      float percentX = barX + barW - AimbotComponent5.m_4826(font, percent, textSize, 1.0F);
      AimbotComponent5.m_4857(font, percent, percentX, textY, textSize, m_4694(0xFFFFFFFF, barAlpha), 0.0F, 0.5F, 1.0F);
   }

   /**
    * Loading screen for main menu style 4 (ascii menu): the same streaming-ascii background as the
    * menu, the SKADI word-mark materialising with load progress, and a bracketed terminal progress bar.
    */
   private static void renderAsciiLoading(int width, int height, long elapsed, float alpha) {
      int left = m_4700(ThemeColorRole.MAIN, f_13259);
      int right = m_4700(ThemeColorRole.MAIN_TWO, f_13260);
      float progress = Mth.clamp(f_13248, 0.0F, 1.0F);
      float reveal = m_4692(Mth.clamp(progress * 1.15F, 0.0F, 1.0F));
      AsciiMenuBackground.INSTANCE.render(width, height, left, alpha, reveal);

      float s = Math.min(width / 1920.0F, height / 1080.0F);
      float ox = (width - 1920.0F * s) * 0.5F;
      float oy = (height - 1080.0F * s) * 0.5F;
      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();

      float barIn = m_4691(Mth.clamp((elapsed - 250.0F) / 500.0F, 0.0F, 1.0F));
      float barAlpha = alpha * barIn;
      if (barAlpha <= 0.001F) {
         return;
      }

      int cells = 28;
      int filled = Math.round(progress * cells);
      StringBuilder bar = new StringBuilder("[");
      for (int i = 0; i < cells; i++) {
         bar.append(i < filled ? '#' : '-');
      }
      bar.append(']');
      float cx = ox + 960.0F * s;
      float size = 16.0F * s;
      float barW = AimbotComponent5.m_4826(font, bar.toString(), size, 1.0F);
      float barY = oy + 560.0F * s;
      AimbotComponent5.m_4857(font, bar.toString(), cx - barW * 0.5F, AimbotComponent5.m_4839(font, barY, size), size,
         m_4694(starMix(left, right, progress), barAlpha), 0.0F, 0.5F, 1.0F);

      float textSize = 13.0F * s;
      int dots = (int)(elapsed / 400L % 4L);
      String status = progress >= 1.0F ? "> ready" : "> loading modules" + ".".repeat(dots);
      String percent = Math.round(progress * 100.0F) + "%";
      float lineY = barY + 28.0F * s;
      float statusW = AimbotComponent5.m_4826(font, status, textSize, 1.0F);
      float gap = 24.0F * s;
      float pctW = AimbotComponent5.m_4826(font, percent, textSize, 1.0F);
      float lx = cx - (statusW + gap + pctW) * 0.5F;
      AimbotComponent5.m_4857(font, status, lx, AimbotComponent5.m_4839(font, lineY, textSize), textSize,
         m_4694(0xFF9AA4B2, barAlpha), 0.0F, 0.5F, 1.0F);
      AimbotComponent5.m_4857(font, percent, lx + statusW + gap, AimbotComponent5.m_4839(font, lineY, textSize), textSize,
         m_4694(0xFFFFFFFF, barAlpha), 0.0F, 0.5F, 1.0F);
   }

   /** One half of the sheen: a horizontal gradient from {@code from} to {@code to}, clipped to [minX, maxX]. */
   private static void drawSheenHalf(float x, float w, float minX, float maxX, float y, float h, int from, int to) {
      // keep clear of the bar's rounded caps so the square sheen never pokes out
      float x0 = Math.max(x, minX + h * 0.5F);
      float x1 = Math.min(x + w, maxX - h * 0.5F);
      if (x1 - x0 < 0.5F) {
         return;
      }
      int c0 = starMix(from, to, (x0 - x) / w);
      int c1 = starMix(from, to, (x1 - x) / w);
      AimbotComponent5.m_4843(x0, y, x1 - x0, h, 0.0F, new Vector4i(c0, c0, c1, c1));
   }

   private static int starMix(int a, int b, float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      int alpha = Math.round((a >>> 24 & 0xFF) + ((b >>> 24 & 0xFF) - (a >>> 24 & 0xFF)) * t);
      int red = Math.round((a >>> 16 & 0xFF) + ((b >>> 16 & 0xFF) - (a >>> 16 & 0xFF)) * t);
      int green = Math.round((a >>> 8 & 0xFF) + ((b >>> 8 & 0xFF) - (a >>> 8 & 0xFF)) * t);
      int blue = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   private static void m_4697(GuiRenderer4.tlOLVkvj4RHiarzV var0) {
      if (f_13246 != var0.session) {
         f_13246 = var0.session;
         f_13247 = var0.now;
         f_13248 = 0.0F;
      }

      float var1 = Mth.clamp((float)(var0.now - f_13247) / f_13253, 0.0F, f_13254);
      f_13247 = var0.now;
      float var2 = 1.0F - (float)Math.exp(f_13255 * var1);
      f_13248 = f_13248 + (var0.progress - f_13248) * var2;
      if (var0.progress >= 1.0F && 1.0F - f_13248 < f_13256) {
         f_13248 = 1.0F;
      }
   }

   public static void m_4698(long var0, long var2, int var4, int var5, float var6, float var7) {
      f_13245 = new GuiRenderer4.tlOLVkvj4RHiarzV(
         var0, var2, Math.max(1, var4), Math.max(1, var5), Mth.clamp(var6, 0.0F, 1.0F), Mth.clamp(var7, 0.0F, 1.0F)
      );
   }

   private static void m_4699(float var0, float var1, float var2, float var3, float var4, long var5, float var7) {
      float var8 = m_4691(Mth.clamp(((float)var5 - f_13267) / f_13268, 0.0F, 1.0F));
      float var9 = var7 * var8;
      if (!(var9 <= f_13269)) {
         float var10 = f_13270 * var3;
         float var11 = f_13271 * var4;
         float var12 = var0 - var10 * f_13272;
         float var13 = var1 + var2 * f_13273 + f_13274 * var4;
         float var14 = Math.max(1.0F, 1.0F * Math.min(var3, var4));
         float var15 = var11 * f_13275;
         int var16 = m_4700(ThemeColorRole.MAIN, f_13276);
         int var17 = m_4700(ThemeColorRole.MAIN_TWO, f_13277);
         AimbotComponent5.m_4817(var12 - var14, var13 - var14, var10 + var14 * 2.0F, var11 + var14 * 2.0F, var15 + var14, m_4694(f_13278, var9));
         AimbotComponent5.m_4817(var12, var13, var10, var11, var15, m_4694(f_13279, var9));
         float var18 = Math.max(1.0F, f_13280 * Math.min(var3, var4));
         float var19 = Math.max(0.0F, var10 - var18 * 2.0F);
         float var20 = Math.max(1.0F, var11 - var18 * 2.0F);
         float var21 = var19 * Mth.clamp(f_13248, 0.0F, 1.0F);
         if (var21 > f_13281) {
            float var22 = Math.min(var20 * f_13282, var21 * f_13283);
            int var23 = m_4694(var16, var9 * f_13284);
            int var24 = m_4694(var17, var9 * f_13285);
            AimbotComponent5.m_4843(var12 + var18, var13 + var18, var21, var20, var22, new Vector4i(var23, var24, var23, var24));
         }
      }
   }

   private static int m_4700(ThemeColorRole var0, int var1) {
      try {
         DimasikClient var2 = DimasikClient.m_9057();
         if (var2 != null && var2.m_9049() != null && var2.m_9049().m_2812() != null) {
            return ThemeEditor.m_3820(var0) | f_13286;
         }
      } catch (RuntimeException var3) {
      }

      return var1;
   }

   private record tlOLVkvj4RHiarzV(long session, long now, int scaledWidth, int scaledHeight, float alpha, float progress) {
   }
}
