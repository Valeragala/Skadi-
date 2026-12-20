package dev.dimasik.client.system.render;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils;
import dev.dimasik.client.system.ui.ClickGuiUtils;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;


import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.autobuy.AutoBuy;
import dev.dimasik.client.system.chat.NameProtectComponent;
import dev.dimasik.client.module.autobuy.holyworld.AutoBuyCatalog;
import dev.dimasik.client.ui.screen.ClickGuiHost;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class GuiRenderer3 {
   private static final float f_28195 = 74.0F;
   private static final float f_28196 = 8.0F;
   private static final float f_28197 = 11.0F;
   private static final float f_28198 = 48.0F;
   private static final float f_28199 = 42.0F;
   private static final float f_28200 = 6.0F;
   private static final float f_28201 = 54.0F;
   private static final float f_28202 = 7.0F;
   private static final float f_28203 = 92.0F;
   private static final float f_28204 = 25.0F;
   private static GuiRenderer3 f_28205;
   private static boolean f_28206;
   private static String f_28207;
   private static String f_28208;
   private static float f_28209;
   private static float f_28210;
   private static float f_28211;
   private static float f_28212;
   private final ClickGuiHost f_28213;
   private final BoundedAnimation f_28214;
   private final Map<AutoBuy.EfEV0McZpW4GEOT8, BoundedAnimation> f_28215;
   private final Map<AutoBuy.EfEV0McZpW4GEOT8, BoundedAnimation> f_28216;
   private final Map<AutoBuy.EfEV0McZpW4GEOT8, BoundedAnimation> f_28217;
   private final Map<AutoBuy.EfEV0McZpW4GEOT8, BoundedAnimation> f_28218;
   private final List<AutoBuy.EfEV0McZpW4GEOT8> f_28219;
   private long f_28220;
   private float f_28221;
   private float f_28222;
   private float f_28223;
   private float f_28224;
   private AutoBuy.EfEV0McZpW4GEOT8 f_28225;
   private AutoBuy.EfEV0McZpW4GEOT8 f_28226;
   private String f_28227;
   /** Height of lowercase letters and middle of capitals of the "medium" font, in font sizes. */
   private static final float X_HEIGHT = 0.5234F;
   private static final float CAP_MIDDLE = 0.597F;
   private static final int TEXT_SIZE = 12;
   private static final int SETTINGS_TEXT_SIZE = 13;
   private static final float TAB_GAP = 4.0F;
   private static final String[] TAB_TITLES = {"Покупки", "Настройки", "История", "Бан-лист", "Телеграм"};
   private int autoBuyTab;
   private String displayedCatalog;
   private boolean editingBanNick;
   private String banNick = "";
   private float banScroll;
   private float historyScroll;
   private int settingsSlider = -1;
   private static final int[] SETTINGS_SLIDER_Y = {6, 47, 184, 225, 88, 266};
   private static final float f_28228 = 8.0F;
   private static final float f_28229 = 20.0F;
   private static final float f_28230 = 8.0F;
   private static final float f_28231 = 270.0F;
   private static final float f_28232 = 602.0F;
   private static final float f_28233 = 8.0F;
   private static final float f_28234 = 24.0F;
   private static final float f_28235 = 6.0F;
   private static final float f_28236 = 48.0F;
   private static final float f_28237 = 10.0F;
   private static final float f_28238 = 74.0F;
   private static final float f_28239 = 8.0F;
   private static final float f_28240 = 48.0F;
   private static final float f_28241 = 48.0F;
   private static final float f_28242 = 10.0F;
   private static final float f_28243 = 98.0F;
   private static final float f_28244 = 12.0F;
   private static final float f_28245 = 10.0F;
   private static final long f_28246 = 150L;
   private static final String f_28247 = "Каталог";
   private static final String f_28248 = "Все доступные предметы";
   private static final String f_28249 = "К покупке · ";
   private static final String f_28250 = "Выбранные предметы";
   private static final String f_28251 = "Ожидает парсер · ПКМ удалить";
   private static final String f_28252 = " · ПКМ удалить";
   private static final String f_28253 = "Уже добавлен";
   private static final String f_28254 = "ЛКМ — добавить";
   private static final float f_28255 = 10.0F;
   private static final float f_28256 = 0.015F;
   private static final float f_28257 = 0.18F;
   private static final float f_28258 = 0.18F;
   private static final float f_28259 = 255.0F;
   private static final float f_28260 = 16.0F;
   private static final float f_28261 = 0.38F;
   private static final float f_28262 = 20.0F;
   private static final float f_28263 = 11.0F;
   private static final float f_28264 = 0.22F;
   private static final float f_28265 = 11.0F;
   private static final float f_28266 = 0.18F;
   private static final float f_28267 = 0.3F;
   private static final float f_28268 = 13.0F;
   private static final float f_28269 = 11.0F;
   private static final float f_28270 = 18.0F;
   private static final float f_28271 = 7.0F;
   private static final float f_28272 = 0.25F;
   private static final float f_28273 = 13.0F;
   private static final float f_28274 = 11.0F;
   private static final float f_28275 = 18.0F;
   private static final float f_28276 = 0.86F;
   private static final float f_28277 = 22.0F;
   private static final float f_28278 = 7.0F;
   private static final float f_28279 = 0.94F;
   private static final float f_28280 = 22.0F;
   private static final float f_28281 = 24.0F;
   private static final float f_28282 = 0.72F;
   private static final float f_28283 = 22.0F;
   private static final float f_28284 = 12.0F;
   private static final float f_28285 = 0.5F;
   private static final float f_28286 = 12.0F;
   private static final float f_28287 = 12.0F;
   private static final float f_28288 = 0.88F;
   private static final float f_28289 = 12.0F;
   private static final float f_28290 = 40.0F;
   private static final float f_28291 = 24.0F;
   private static final float f_28292 = 0.12F;
   private static final double f_28293 = 98.0;
   private static final double f_28294 = 25.0;
   private static final float f_28295 = 98.0F;
   private static final float f_28296 = 25.0F;
   private static final float f_28297 = 7.0F;
   private static final float f_28298 = 0.52F;
   private static final float f_28299 = 0.12F;
   private static final String f_28300 = "AutoBuy: ВКЛ";
   private static final String f_28301 = "AutoBuy: ВЫКЛ";
   private static final float f_28302 = 49.0F;
   private static final float f_28303 = 12.5F - CAP_MIDDLE * TEXT_SIZE;
   private static final float f_28304 = 0.5F;
   private static final float f_28305 = 0.94F;
   private static final float f_28306 = 42.0F;
   private static final float f_28307 = 6.0F;
   private static final float f_28308 = 0.5F;
   private static final float f_28309 = 5.0F;
   private static final float f_28310 = 10.0F;
   private static final float f_28311 = 48.0F;
   private static final float f_28312 = 48.0F;
   private static final float f_28313 = 42.0F;
   private static final double f_28314 = 42.0;
   private static final double f_28315 = 42.0;
   private static final float f_28316 = 42.0F;
   private static final float f_28317 = 42.0F;
   private static final float f_28318 = 14.0F;
   private static final float f_28319 = 11.0F;
   private static final float f_28320 = 0.45F;
   private static final float f_28321 = 0.32F;
   private static final float f_28322 = 0.42F;
   private static final float f_28323 = 0.42F;
   private static final float f_28324 = 0.3F;
   private static final float f_28325 = 0.18F;
   private static final float f_28326 = 0.06F;
   private static final float f_28327 = 1.2F;
   private static final float f_28328 = 0.8F;
   private static final float f_28329 = 0.01F;
   private static final float f_28330 = 42.0F;
   private static final float f_28331 = 42.0F;
   private static final float f_28332 = 8.0F;
   private static final float f_28333 = 0.26F;
   private static final float f_28334 = 42.0F;
   private static final float f_28335 = 42.0F;
   private static final float f_28336 = 8.0F;
   private static final float f_28337 = 25.0F;
   private static final float f_28338 = 2.5F;
   private static final float f_28339 = 1.5F;
   private static final float f_28340 = 42.0F;
   private static final float f_28341 = 0.5F;
   private static final float f_28342 = 42.0F;
   private static final float f_28343 = 0.5F;
   private static final float f_28344 = 0.72F;
   private static final float f_28345 = 0.28F;
   private static final double f_28346 = 260.0;
   private static final float f_28347 = 42.0F;
   private static final float f_28348 = 9.0F;
   private static final float f_28349 = 4.0F;
   private static final float f_28350 = 5.0F;
   private static final float f_28351 = 5.0F;
   private static final float f_28352 = 2.5F;
   private static final float f_28353 = 5.0F;
   private static final float f_28354 = 10.0F;
   private static final float f_28355 = 20.0F;
   private static final float f_28356 = 5.0F;
   private static final float f_28357 = 10.0F;
   private static final float f_28358 = 61.0F;
   private static final float f_28359 = 54.0F;
   private static final float f_28360 = 0.01F;
   private static final double f_28361 = 54.0;
   private static final float f_28362 = 54.0F;
   private static final float f_28363 = 14.0F;
   private static final float f_28364 = 18.0F;
   private static final float f_28365 = 1.5F;
   private static final float f_28366 = 8.0F;
   private static final float f_28367 = 0.78F;
   private static final float f_28368 = 0.34F;
   private static final float f_28369 = 0.46F;
   private static final float f_28370 = 0.46F;
   private static final float f_28371 = 0.31F;
   private static final float f_28372 = 0.17F;
   private static final float f_28373 = 0.01F;
   private static final float f_28374 = 0.01F;
   private static final float f_28375 = 54.0F;
   private static final float f_28376 = 10.0F;
   private static final float f_28377 = 0.16F;
   private static final float f_28378 = 0.2F;
   private static final float f_28379 = 54.0F;
   private static final float f_28380 = 9.0F;
   private static final float f_28381 = 32.0F;
   private static final float f_28382 = 10.0F;
   private static final float f_28383 = 54.0F;
   private static final float f_28384 = 0.5F;
   private static final float f_28385 = 120.0F;
   private static final float f_28386 = 52.0F;
   private static final float f_28387 = 8.0F;
   private static final float f_28388 = 0.94F;
   private static final float f_28389 = 52.0F;
   private static final float f_28390 = 27.0F;
   private static final float f_28391 = 84.0F;
   private static final float f_28392 = 20.0F;
   private static final float f_28393 = 5.0F;
   private static final float f_28394 = 0.62F;
   private static final float f_28395 = 0.62F;
   private static final long f_28396 = 900L;
   private static final long f_28397 = 450L;
   private static final String f_28398 = "|";
   private static final String f_28399 = "Цена: ";
   private static final float f_28400 = 7.0F;
   private static final float f_28401 = 3.0F;
   private static final float f_28402 = 0.96F;
   private static final String f_28403 = "Ожидает парсер";
   private static final float f_28404 = 52.0F;
   private static final float f_28405 = 29.0F;
   private static final String f_28406 = "×";
   private static final float f_28407 = 20.0F;
   private static final float f_28408 = 18.0F;
   private static final float f_28409 = 0.55F;
   private static final float f_28410 = 0.45F;
   private static final float f_28411 = 5.0F;
   private static final float f_28412 = 0.5F;
   private static final float f_28413 = 0.5F;
   private static final float f_28414 = 20.0F;
   private static final float f_28415 = 40.0F;
   private static final float f_28416 = 40.0F;
   private static final float f_28417 = 40.0F;
   private static final float f_28418 = 12.0F;
   private static final float f_28419 = 0.12F;
   private static final float f_28420 = 0.06F;
   private static final String f_28421 = "+";
   private static final float f_28422 = 31.0F;
   private static final float f_28423 = 0.86F;
   private static final String f_28424 = "Список покупок пуст";
   private static final float f_28425 = 12.0F;
   private static final float f_28426 = 0.9F;
   private static final String f_28427 = "Нажми на предмет в каталоге";
   private static final float f_28428 = 30.0F;
   private static final float f_28429 = 0.68F;
   private static final float f_28430 = 0.66F;
   private static final float f_28431 = 0.34F;
   private static final double f_28432 = 420.0;
   private static final float f_28433 = 28.0F;
   private static final float f_28434 = 0.48F;
   private static final float f_28435 = 48.0F;
   private static final float f_28436 = 6.0F;
   private static final float f_28437 = 61.0F;
   private static final float f_28438 = 7.0F;
   private static final float f_28439 = 16.0F;
   private static final float f_28440 = 0.5F;
   private static final float f_28441 = 10.0F;
   private static final float f_28442 = 10.0F;
   private static final float f_28443 = 24.0F;
   private static final float f_28444 = 42.0F;
   private static final float f_28445 = 14.0F;
   private static final float f_28446 = 14.0F;
   private static final float f_28447 = 10.0F;
   private static final float f_28448 = 255.0F;
   private static final float f_28449 = 0.32F;
   private static final float f_28450 = 22.0F;
   private static final float f_28451 = 8.0F;
   private static final float f_28452 = 0.2F;
   private static final float f_28453 = 0.45F;
   private static final float f_28454 = 0.55F;
   private static final float f_28455 = 0.45F;
   private static final float f_28456 = 255.0F;
   private static final float f_28457 = 8.0F;
   private static final float f_28458 = 0.86F;
   private static final float f_28459 = 12.0F;
   private static final float f_28460 = 8.0F;
   private static final float f_28461 = 255.0F;
   private static final float f_28462 = 0.94F;
   private static final float f_28463 = 12.0F;
   private static final float f_28464 = 24.0F;
   private static final float f_28465 = 255.0F;
   private static final float f_28466 = 0.76F;
   private static final double f_28467 = 98.0;
   private static final double f_28468 = 25.0;
   private static final float f_28469 = 42.0F;
   private static final float f_28470 = 6.0F;
   private static final float f_28471 = 0.5F;
   private static final float f_28472 = 48.0F;
   private static final float f_28473 = 48.0F;
   private static final double f_28474 = 42.0;
   private static final double f_28475 = 42.0;
   private static final float f_28476 = 42.0F;
   private static final float f_28477 = 42.0F;
   private static final float f_28478 = 10.0F;
   private static final float f_28479 = 20.0F;
   private static final float f_28480 = 61.0F;
   private static final double f_28481 = 54.0;
   private static final float f_28482 = 54.0F;
   private static final long f_28483 = 1000000000L;
   private static final float f_28484 = 42.0F;
   private static final float f_28485 = 42.0F;
   private static final float f_28486 = 0.5F;
   private static final float f_28487 = 10.0F;

   private void m_8055() {
      if (this.f_28226 != null) {
         try {
            long var1 = this.f_28227.isBlank() ? 1L : Long.parseLong(this.f_28227);
            this.f_28226.setting().m_818((float)Math.clamp(var1, 1L, f_28483));
            saveAutoBuySettings();
         } catch (NumberFormatException var3) {
         }

         this.f_28226 = null;
         this.f_28227 = "";
      }
   }

   private float m_8056(Map<AutoBuy.EfEV0McZpW4GEOT8, BoundedAnimation> var1, AutoBuy.EfEV0McZpW4GEOT8 var2, boolean var3, float var4) {
      BoundedAnimation var5 = var1.computeIfAbsent(var2, var2x -> new BoundedAnimation(var3 ? 1.0F : 0.0F, var4, ArrowsUtils.f_19100));
      var5.m_9283(var3 ? 1.0F : 0.0F);
      return Mth.clamp(var5.m_9288(), 0.0F, 1.0F);
   }

   private void m_8057(String var1, float var2, float var3, int var4, int var5) {
      this.drawText(var1, var2 - this.textWidth(var1, var4) * f_28440, var3, var4, var5);
   }

   private void m_8058(List<AutoBuy.EfEV0McZpW4GEOT8> var1) {
      for (AutoBuy.EfEV0McZpW4GEOT8 var3 : var1) {
         if (var3.enabled() && !this.f_28219.contains(var3)) {
            this.f_28219.add(var3);
            this.f_28218.put(var3, new BoundedAnimation(0.0F, f_28255, ArrowsUtils.f_19100));
         }
      }

      Iterator var5 = this.f_28219.iterator();

      while (var5.hasNext()) {
         AutoBuy.EfEV0McZpW4GEOT8 var6 = (AutoBuy.EfEV0McZpW4GEOT8)var5.next();
         BoundedAnimation var4 = this.f_28218
            .computeIfAbsent(var6, var1x -> new BoundedAnimation(var6.enabled() ? 1.0F : 0.0F, f_28487, ArrowsUtils.f_19100));
         var4.m_9283(var6.enabled() ? 1.0F : 0.0F);
         if (!var6.enabled() && var4.m_9288() < f_28256) {
            var5.remove();
            this.f_28218.remove(var6);
            this.f_28217.remove(var6);
         }
      }

      if (this.f_28225 != null && !this.f_28225.enabled()) {
         this.f_28225 = null;
      }

      if (this.f_28226 != null && !this.f_28226.enabled()) {
         this.m_8087();
      }
   }

   private float m_8059() {
      return this.m_8101() + this.m_8096() - f_28243 - f_28244;
   }

   public static void m_8060() {
      if (f_28206 && f_28207 != null) {
         float scale = f_28205 == null ? 0.0F : f_28205.f_28213.getTextScale();
         float var0 = Math.max(
               textWidth(f_28207, 13, scale),
               textWidth(f_28208, 12, scale)
            )
            + f_28443;
         float var1 = f_28444;
         float var2 = Math.min(f_28209 + f_28445, f_28211 - var0);
         float var3 = Math.min(f_28210 + f_28446, f_28212 - var1);
         AimbotComponent5.m_4859(
            var2,
            var3,
            var0,
            var1,
            f_28447,
            AmbienceUtils.m_2306(
               ThemeEditor.m_3820(ThemeColorRole.SHADOW), ThemeEditor.m_3852(ThemeColorRole.SHADOW) / f_28448 * f_28449
            )
         );
         AimbotComponent5.m_4858(
            var2,
            var3,
            var0,
            var1,
            f_28450,
            f_28451,
            AmbienceUtils.m_2303(255, 255, 255, Math.min(60, (int)(ThemeEditor.m_3852(ThemeColorRole.BACKGROUND) * f_28452)))
         );
         int var4 = AmbienceUtils.m_2302(
            ThemeEditor.m_3820(ThemeColorRole.BACKGROUND), ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_STATE), f_28453
         );
         float var5 = (
               ThemeEditor.m_3852(ThemeColorRole.BACKGROUND) * f_28454
                  + ThemeEditor.m_3852(ThemeColorRole.DEACTIVE_STATE) * f_28455
            )
            / f_28456;
         AimbotComponent5.m_4817(var2, var3, var0, var1, f_28457, AmbienceUtils.m_2306(var4, var5 * f_28458));
         drawText(
            f_28207,
            var2 + f_28459,
            var3 + f_28460 - 2.0F,
            13,
            AmbienceUtils.m_2306(
               ThemeEditor.m_3820(ThemeColorRole.TEXT), ThemeEditor.m_3852(ThemeColorRole.TEXT) / f_28461 * f_28462
            ),
            scale
         );
         drawText(
            f_28208,
            var2 + f_28463,
            var3 + f_28464 - 1.0F,
            12,
            AmbienceUtils.m_2306(
               ThemeEditor.m_3820(ThemeColorRole.SUR_TEXT),
               ThemeEditor.m_3852(ThemeColorRole.SUR_TEXT) / f_28465 * f_28466
            ),
            scale
         );
         f_28206 = false;
         f_28205 = null;
      }
   }

   private AutoBuy.EfEV0McZpW4GEOT8 m_8061(float var1, float var2) {
      if (!m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         return null;
      }

      float var3 = this.m_8101() + f_28478;
      float var4 = this.m_8096() - f_28479;
      float var5 = this.m_8069() + this.f_28223;
      float var6 = 0.0F;

      for (int var7 = 0; var7 < this.f_28219.size(); var7++) {
         AutoBuy.EfEV0McZpW4GEOT8 var8 = this.f_28219.get(var7);
         float var9 = this.f_28218.get(var8) == null ? 1.0F : this.f_28218.get(var8).m_9288();
         float var10 = var5 + var6;
         var6 += f_28480 * var9;
         if (var8.enabled() && m_8065(var1, var2, var3, var10, var4, f_28481) && !this.m_8074(var3, var10, var4, f_28482)) {
            return var8;
         }
      }

      return null;
   }

   public boolean m_8062(float var1, float var2, int var3) {
      AutoBuy var4 = this.m_8071();
      if (var4 == null) {
         return false;
      }

      this.syncCatalog(var4);
      if (var3 == 0 && m_8065(var1, var2, this.m_8082() + this.m_8103() - 110, this.m_8081(), 108, 35)) {
         this.m_8055();
         var4.toggleServerMode();
         this.syncCatalog(var4);
         saveAutoBuySettings();
         return true;
      }
      float[] tabs = this.tabEdges(this.tabTextSize());
      if (var3 == 0 && m_8065(var1, var2, tabs[0], this.m_8083(), tabs[tabs.length - 1] - TAB_GAP - tabs[0], 25)) {
         this.m_8055();
         this.editingBanNick = false;
         int tab = 0;
         while (tab < TAB_TITLES.length - 1 && var1 >= tabs[tab + 1]) tab++;
         this.autoBuyTab = tab;
         releaseSettingsSlider();
         return true;
      }
      if (this.autoBuyTab == 4 && m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         if (var3 == 0) clickTelegram(var4.getTelegram(), var1, var2);
         return true;
      }
      if (this.autoBuyTab == 3 && m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         if (var3 == 0 && var4.isHolyWorld()) {
            float x = this.m_8101() + 12, y = this.m_8069(), w = this.m_8096() - 24;
            editingBanNick = m_8065(var1, var2, x, y + 35, w - 74, 22);
            if (m_8065(var1, var2, x, y + 5, w - 75, 23)) var4.setHolyBanListEnabled(!var4.isHolyBanListEnabled());
            else if (m_8065(var1, var2, x + w - 70, y + 5, 70, 23)) { var4.clearHolyBannedSellers(); banScroll = 0; }
            else if (m_8065(var1, var2, x + w - 70, y + 35, 70, 22)) { var4.addHolyBannedSeller(banNick); banNick = ""; }
            else if (m_8065(var1, var2, x, y + 62, w, 22)) var4.downloadHolyStaff();
            else if (m_8065(var1, var2, x, y + 120, w, 22)) var4.copyStaffImportDebug();
            else if (m_8065(var1, var2, x, y + 149, w, 22)) var4.importHolyStaffClipboard();
            else if (var2 >= y + 178 && var2 <= y + this.m_8099()) {
               int index = (int)((var2 - y - 178 - banScroll) / 25);
               if (index >= 0 && index < var4.holyBannedSellers().size()) var4.removeHolyBannedSeller(var4.holyBannedSellers().get(index));
            }
            saveAutoBuySettings();
         }
         return true;
      }
      if (this.autoBuyTab == 2 && m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         if (var3 == 0 && m_8065(var1, var2, this.m_8101() + this.m_8096() - 86, this.m_8069() + 3, 74, 21)) {
            var4.getPurchaseHistory().clear();
            historyScroll = 0;
         }
         return true;
      }
      if (this.autoBuyTab == 1 && m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         if (var3 == 0) {
            float y = this.m_8069();
            float optionWidth = (this.m_8096() - 32) / 2;
            if (m_8065(var1, var2, this.m_8101() + 12, y + 126, optionWidth, 24)) {
               var4.setAutoSellEnabled(!var4.isAutoSellEnabled());
               saveAutoBuySettings();
            } else if (m_8065(var1, var2, this.m_8101() + 12, y + 152, optionWidth, 24)) {
               var4.setAutoSellV2Enabled(!var4.isAutoSellV2Enabled());
               saveAutoBuySettings();
            } else if (m_8065(var1, var2, this.m_8101() + 16 + optionWidth, y + 126, optionWidth, 24)) {
               if (!var4.m_776()) var4.m_792();
               var4.m_3939();
            } else if (m_8065(var1, var2, this.m_8101() + 16 + optionWidth, y + 152, optionWidth, 24)) {
               var4.setAutoResellEnabled(!var4.isAutoResellEnabled());
               saveAutoBuySettings();
            } else {
               for (int i = 0; i < SETTINGS_SLIDER_Y.length; i++) {
                  float barY = y + SETTINGS_SLIDER_Y[i] + 24;
                  if (m_8065(var1, var2, this.m_8101() + 14, barY - 8, this.m_8096() - 28, 18)) {
                     this.settingsSlider = i;
                     updateSettingsSlider(var1);
                     break;
                  }
               }
            }
         }
         return true;
      }

      if (var3 == 0 && m_8065(var1, var2, this.m_8059(), this.m_8083(), f_28467, f_28468)) {
         if (var4.m_3942()) {
            var4.m_3941(false);
            if (var4.m_776()) var4.m_777();
         } else {
            if (!var4.m_776()) var4.m_792();
            var4.m_3941(true);
         }
         saveAutoBuySettings();
         return true;
      } else {
         List var5 = var4.m_3908();
         AutoBuy.EfEV0McZpW4GEOT8 var6 = this.m_8068(var5, var1, var2);
         if (var6 != null && var3 == 0) {
            this.m_8055();
            this.f_28225 = var6;
            if (!var6.enabled()) {
               var6.setting().m_818(1.0F);
               saveAutoBuySettings();
            }

            return true;
         } else {
            AutoBuy.EfEV0McZpW4GEOT8 var7 = this.m_8061(var1, var2);
            if (var7 != null) {
               if (var3 == 1) {
                  if (this.f_28226 == var7) {
                     this.m_8087();
                  }

                  var7.setting().m_818(0.0F);
                  saveAutoBuySettings();
                  if (this.f_28225 == var7) {
                     this.f_28225 = null;
                  }
               } else if (var3 == 0) {
                  this.f_28225 = var7;
                  this.m_8078(var7);
               }

               return true;
            } else {
               if (var3 == 0) {
                  this.m_8055();
               }

               return false;
            }
         }
      }
   }

   private void m_8063(float var1, float var2, String var3, String var4, String var5) {
      float var6 = this.m_8081();
      AimbotComponent5.m_4859(var1 + f_28268, var6 + f_28269, 2.0F, f_28270, f_28271, this.m_8104(ThemeColorRole.MAIN, f_28272));
      AimbotComponent5.m_4817(var1 + f_28273, var6 + f_28274, 2.0F, f_28275, 1.0F, this.m_8104(ThemeColorRole.MAIN, f_28276));
      this.drawText(
         var3, var1 + f_28277, var6 + f_28278, 14, this.m_8104(ThemeColorRole.TEXT, f_28279)
      );
      float badgeWidth = var4.isEmpty() ? 0.0F : Math.max(f_28283, this.textWidth(var4, TEXT_SIZE) + f_28284);
      this.drawText(
         this.m_8092(var5, var2 - f_28280 - badgeWidth - f_28286, TEXT_SIZE), var1 + f_28280, var6 + f_28281, TEXT_SIZE, this.m_8104(ThemeColorRole.SUR_TEXT, f_28282)
      );
      if (!var4.isEmpty()) {
         this.m_8057(var4, var1 + var2 - badgeWidth * f_28285 - f_28286, var6 + f_28287, TEXT_SIZE, this.m_8104(ThemeColorRole.MAIN, f_28288));
      }

      AimbotComponent5.m_4817(var1 + f_28289, var6 + f_28290, var2 - f_28291, 1.0F, 0.0F, this.m_8104(ThemeColorRole.LINE, f_28292));
   }

   private int m_8064() {
      return Math.max(1, (int)((this.m_8103() - f_28234 + f_28235) / f_28236));
   }

   private static boolean m_8065(double var0, double var2, double var4, double var6, double var8, double var10) {
      return var0 >= var4 && var0 <= var4 + var8 && var2 >= var6 && var2 <= var6 + var10;
   }

   private float m_8066() {
      return f_28430 + f_28431 * (float)Math.sin(System.currentTimeMillis() / f_28432);
   }

   private void m_8067(String var1, String var2, float var3, float var4) {
      f_28205 = this;
      f_28206 = true;
      f_28207 = var1;
      f_28208 = var2;
      f_28209 = var3;
      f_28210 = var4;
      f_28211 = this.f_28213.getGuiX() + this.f_28213.getGuiWidth() - f_28441;
      f_28212 = this.f_28213.getGuiY() + this.f_28213.getGuiHeight() - f_28442;
   }

   private AutoBuy.EfEV0McZpW4GEOT8 m_8068(List<AutoBuy.EfEV0McZpW4GEOT8> var1, float var2, float var3) {
      if (!m_8065(var2, var3, this.m_8082(), this.m_8069(), this.m_8103(), this.m_8099())) {
         return null;
      }

      float var4 = this.m_8064() * f_28469 + (this.m_8064() - 1) * f_28470;
      float var5 = this.m_8082() + (this.m_8103() - var4) * f_28471;
      float var6 = this.m_8069() + this.f_28221;
      int[] cells = catalogCells(var1, this.m_8064());

      for (int var7 = 0; var7 < var1.size(); var7++) {
         int cell = cells[var7];
         float var8 = var5 + (cell & 0xFFFF) * f_28472;
         float var9 = var6 + (cell >>> 16) * f_28473;
         if (m_8065(var2, var3, var8, var9, f_28474, f_28475) && !this.m_8074(var8, var9, f_28476, f_28477)) {
            return (AutoBuy.EfEV0McZpW4GEOT8)var1.get(var7);
         }
      }

      return null;
   }

   private float m_8069() {
      return this.m_8081() + f_28240;
   }

   private void m_8070(float var1, float var2, float var3, float var4) {
      AimbotComponent5.m_4859(var1, var2, var3, var4, f_28260, this.m_8104(ThemeColorRole.SHADOW, f_28261));
      AimbotComponent5.m_4858(
         var1,
         var2,
         var3,
         var4,
         f_28262,
         f_28263,
         AmbienceUtils.m_2303(255, 255, 255, Math.min(64, (int)(ThemeEditor.m_3852(ThemeColorRole.BACKGROUND) * f_28264)))
      );
      AimbotComponent5.m_4817(var1, var2, var3, var4, f_28265, this.m_8102(f_28266, f_28267));
   }

   private AutoBuy m_8071() {
      return DimasikClient.m_9057().m_9049().m_2801().m_3503();
   }

   private void m_8072() {
      float var1 = this.m_8101() + this.m_8096() * f_28412;
      float var2 = this.m_8069() + this.m_8099() * f_28413;
      float var3 = this.m_8066();
      AimbotComponent5.m_4817(
         var1 - f_28414, var2 - f_28415, f_28416, f_28417, f_28418, this.m_8104(ThemeColorRole.SELECTED, f_28419 + var3 * f_28420)
      );
      this.m_8057(f_28421, var1, var2 - f_28422, 18, this.m_8104(ThemeColorRole.MAIN, f_28423));
      this.m_8057(ClickGuiUtils.m_801(f_28424), var1, var2 + f_28425 - 2.0F, 14, this.m_8104(ThemeColorRole.TEXT, f_28426));
      this.m_8057(ClickGuiUtils.m_801(f_28427), var1, var2 + f_28428, TEXT_SIZE, this.m_8104(ThemeColorRole.SUR_TEXT, f_28429));
   }

   private boolean m_8074(float var1, float var2, float var3, float var4) {
      return this.f_28213.getSearchOverlayAlpha() > f_28486 && this.f_28213.isUnderSearch(var1, var2, var3, var4);
   }

   private float m_8075(ThemeColorRole var1) {
      return Mth.clamp(ThemeEditor.m_3852(var1) / f_28259, 0.0F, 1.0F);
   }

   private float m_8076(int var1) {
      return Math.max(0.0F, var1 * f_28437 - (var1 > 0 ? f_28438 : 0.0F));
   }

   public static void m_8077(String var0, String var1, float var2, float var3, float var4, float var5) {
      f_28205 = null;
      f_28206 = true;
      f_28207 = var0;
      f_28208 = var1;
      f_28209 = var2;
      f_28210 = var3;
      f_28211 = var4;
      f_28212 = var5;
   }

   private void m_8078(AutoBuy.EfEV0McZpW4GEOT8 var1) {
      if (this.f_28226 != null && this.f_28226 != var1) {
         this.m_8055();
      }

      this.f_28226 = var1;
      this.f_28227 = var1.price() <= 1L ? "" : Long.toString(var1.price());
   }

   private int m_8079(ThemeColorRole var1) {
      return ThemeEditor.m_3820(var1);
   }

   private void m_8080(float var1, float var2, float var3, float var4) {
      if (!(var3 <= var4)) {
         float var5 = Math.max(f_28433, var4 * var4 / var3);
         float var6 = Mth.clamp(-var2 / (var3 - var4), 0.0F, 1.0F);
         AimbotComponent5.m_4817(var1, this.m_8069() + (var4 - var5) * var6, 2.0F, var5, 1.0F, this.m_8104(ThemeColorRole.SCROLL, f_28434));
      }
   }

   private float m_8081() {
      return this.f_28213.getGuiY() + f_28238;
   }

   private float m_8082() {
      return this.m_8098();
   }

   private float m_8083() {
      return this.m_8081() + f_28245;
   }

   private void m_8084(ItemStack var1, float var2, float var3, float var4) {
      AimbotComponent5.m_4851(var1, var2, var3, var4 / f_28439, false);
   }

   public boolean m_8085(float var1, float var2, float var3) {
      if (this.autoBuyTab != 0 && m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         if (autoBuyTab == 2) historyScroll += var3 * 62;
         if (autoBuyTab == 3) banScroll += var3 * 40;
         return true;
      }
      if (m_8065(var1, var2, this.m_8082(), this.m_8069(), this.m_8103(), this.m_8099())) {
         this.f_28222 = this.f_28222 + var3 * f_28484;
         return true;
      } else if (m_8065(var1, var2, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())) {
         this.f_28224 = this.f_28224 + var3 * f_28485;
         return true;
      } else {
         return false;
      }
   }

   private void m_8086(AutoBuy var1, float var2, float var3) {
      float var4 = this.m_8059();
      float var5 = this.m_8083();
      boolean var6 = m_8065(var2, var3, var4, var5, f_28293, f_28294);
      float var7 = var1.m_3942() ? 1.0F : 0.0F;
      int var8 = AmbienceUtils.m_2302(this.m_8079(ThemeColorRole.DEACTIVE_STATE), this.m_8079(ThemeColorRole.SELECTED), var7);
      AimbotComponent5.m_4817(var4, var5, f_28295, f_28296, f_28297, AmbienceUtils.m_2306(var8, f_28298 + (var6 ? f_28299 : 0.0F)));
      this.m_8057(
         var1.m_3942() ? ClickGuiUtils.m_801(f_28300) : ClickGuiUtils.m_801(f_28301),
         var4 + f_28302,
         var5 + f_28303,
         TEXT_SIZE,
         this.m_8104(var7 > f_28304 ? ThemeColorRole.TEXT : ThemeColorRole.SUR_TEXT, f_28305)
      );
   }

   private void m_8087() {
      this.f_28226 = null;
      this.f_28227 = "";
   }

   private void syncCatalog(AutoBuy buy) {
      String name = buy.catalogName();
      if (name.equals(this.displayedCatalog)) return;
      this.displayedCatalog = name;
      this.m_8087();
      this.f_28225 = null;
      this.f_28219.clear();
      this.f_28218.clear();
      this.f_28217.clear();
      this.f_28221 = 0;
   }

   public void m_8088(GuiGraphicsExtractor var1, float var2, float var3, float var4) {
      AutoBuy var5 = this.m_8071();
      if (var5 != null) {
         this.syncCatalog(var5);
         long var6 = System.currentTimeMillis();
         if (var6 - this.f_28220 > f_28246) {
            this.f_28214.m_9281(0.0F);
         }

         this.f_28220 = var6;
         this.f_28214.m_9283(1.0F);
         float var8 = AimbotComponent5.m_4821();
         AimbotComponent5.m_4864(var8 * this.f_28214.m_9288() * this.f_28213.getLayoutContentAlpha(0));
         List var9 = var5.m_3908();
         this.m_8058(var9);
         this.m_8106(var9, this.f_28219.size());
         this.m_8070(this.m_8082(), this.m_8081(), this.m_8103(), this.m_8107());
         this.m_8070(this.m_8101(), this.m_8081(), this.m_8096(), this.m_8107());
         this.m_8063(this.m_8082(), this.m_8103(), ClickGuiUtils.m_801(f_28247), var5.catalogName(), "Нажмите на режим для переключения");
         this.drawAutoBuyTabs();
         this.m_8086(var5, var2, var3);
         AutoBuy.EfEV0McZpW4GEOT8 var10 = this.m_8097(var9, var2, var3);
         AutoBuy.EfEV0McZpW4GEOT8 var11 = null;
         if (this.autoBuyTab == 1) this.drawAutoBuySettings(var5, var2);
         else if (this.autoBuyTab == 2) this.drawPurchaseHistory(var5);
         else if (this.autoBuyTab == 3) this.drawBanList(var5);
         else if (this.autoBuyTab == 4) this.drawTelegram(var5.getTelegram());
         else var11 = this.m_8093(this.f_28219, var2, var3, var5);
         if (var11 != null) {
            String var12 = var11.price() <= 1L ? ClickGuiUtils.m_801(f_28251) : var5.m_3901(var11.price()) + ClickGuiUtils.m_801(f_28252);
            this.m_8067(ClickGuiUtils.m_801(var11.name()), var12, var2, var3);
         } else if (var10 != null) {
            String var13 = var10.enabled() ? ClickGuiUtils.m_801(f_28253) : ClickGuiUtils.m_801(f_28254);
            this.m_8067(ClickGuiUtils.m_801(var10.name()), var13, var2, var3);
         } else if (f_28205 == this) {
            f_28205 = null;
            f_28206 = false;
         }

         AimbotComponent5.m_4864(var8);
      }
   }

   private float m_8090(ThemeColorRole var1, ThemeColorRole var2, float var3) {
      float var4 = Mth.clamp(var3, 0.0F, 1.0F);
      return this.m_8075(var1) + (this.m_8075(var2) - this.m_8075(var1)) * var4;
   }

   private float m_8091() {
      return this.f_28213.getGuiWidth() - this.f_28213.getSidebarWidth() - f_28229;
   }

   private String m_8092(String var1, float var2, int var3) {
      if (this.textWidth(var1, var3) <= var2) {
         return var1;
      }

      String var4 = var1;

      while (var4.length() > 1 && this.textWidth(var4 + "…", var3) > var2) {
         var4 = var4.substring(0, var4.length() - 1);
      }

      return var4 + "…";
   }

   private AutoBuy.EfEV0McZpW4GEOT8 m_8093(List<AutoBuy.EfEV0McZpW4GEOT8> var1, float var2, float var3, AutoBuy var4) {
      float var5 = this.m_8101() + f_28354;
      float var6 = this.m_8096() - f_28355;
      float var7 = this.m_8069() + this.f_28223;
      float var8 = this.m_8069() + this.m_8099();
      AutoBuy.EfEV0McZpW4GEOT8 var9 = null;
      AimbotComponent5.m_4860(this.m_8101() + f_28356, this.m_8069(), this.m_8096() - f_28357, this.m_8099());
      if (var1.isEmpty()) {
         this.m_8072();
      }

      float var10 = 0.0F;

      for (int var11 = 0; var11 < var1.size(); var11++) {
         AutoBuy.EfEV0McZpW4GEOT8 var12 = (AutoBuy.EfEV0McZpW4GEOT8)var1.get(var11);
         float var13 = this.f_28218.get(var12) == null ? 1.0F : this.f_28218.get(var12).m_9288();
         float var14 = var7 + var10;
         var10 += f_28358 * var13;
         if (!(var14 + f_28359 < this.m_8069()) && !(var14 > var8) && !(var13 <= f_28360)) {
            boolean var15 = var12.enabled();
            boolean var16 = var15
               && m_8065(var2, var3, var5, var14, var6, f_28361)
               && m_8065(var2, var3, this.m_8101(), this.m_8069(), this.m_8096(), this.m_8099())
               && !this.m_8074(var5, var14, var6, f_28362);
            float var17 = this.m_8056(this.f_28217, var12, var16, f_28363);
            float var18 = var12 == this.f_28225 ? 1.0F : 0.0F;
            float var19 = var5 + (1.0F - var13) * f_28364 - var17 * f_28365;
            float var20 = var6 - (1.0F - var13) * f_28366;
            float var21 = var13;
            float var22 = Math.max(var18 * f_28367, var17 * f_28368);
            int var23 = AmbienceUtils.m_2302(
               AmbienceUtils.m_2302(this.m_8079(ThemeColorRole.BACKGROUND), this.m_8079(ThemeColorRole.DEACTIVE_STATE), f_28369),
               this.m_8079(ThemeColorRole.SELECTED),
               var22
            );
            float var24 = this.m_8090(ThemeColorRole.BACKGROUND, ThemeColorRole.DEACTIVE_STATE, f_28370);
            var24 += (this.m_8075(ThemeColorRole.SELECTED) - var24) * var22;
            int var25 = AmbienceUtils.m_2306(var23, var24 * (f_28371 + var22 * f_28372) * var13);
            float var26 = AimbotComponent5.m_4821();
            AimbotComponent5.m_4864(var26 * var13);
            if (var17 > f_28373 || var18 > f_28374) {
               AimbotComponent5.m_4859(
                  var19,
                  var14,
                  var20,
                  f_28375,
                  f_28376,
                  var18 > var17 ? this.m_8104(ThemeColorRole.MAIN, var18 * f_28377) : this.m_8104(ThemeColorRole.SHADOW, var17 * f_28378)
               );
            }

            AimbotComponent5.m_4817(var19, var14, var20, f_28379, f_28380, var25);
            float var27 = f_28381 + var17 * 2.0F;
            this.m_8084(var12.stack(), var19 + f_28382, var14 + (f_28383 - var27) * f_28384, var27);
            this.drawText(
               this.m_8092(ClickGuiUtils.m_801(var12.name()), var20 - f_28385, 13),
               var19 + f_28386,
               var14 + f_28387,
               13,
               this.m_8104(ThemeColorRole.TEXT, var21 * f_28388)
            );
            if (var12 == this.f_28226) {
               float var28 = var19 + f_28389;
               float var29 = var14 + f_28390;
               float var30 = var20 - f_28391;
               AimbotComponent5.m_4817(var28, var29, var30, f_28392, f_28393, this.m_8102(f_28394, f_28395));
               String var31 = System.currentTimeMillis() % f_28396 < f_28397 ? f_28398 : "";
               this.drawText(
                  ClickGuiUtils.m_801(f_28399) + this.f_28227 + var31,
                  var28 + f_28400,
                  var29 + f_28401,
                  TEXT_SIZE,
                  this.m_8104(ThemeColorRole.TEXT, f_28402)
               );
            } else {
               boolean var33 = var12.price() <= 1L;
               String var34 = var33 ? ClickGuiUtils.m_801(f_28403) : var4.m_3901(var12.price());
               int var35 = var33 ? this.m_8079(ThemeColorRole.SUR_TEXT) : this.m_8079(ThemeColorRole.MAIN);
               this.drawText(
                  var34,
                  var19 + f_28404,
                  var14 + f_28405,
                  TEXT_SIZE,
                  AmbienceUtils.m_2306(
                     var35, this.m_8075(var33 ? ThemeColorRole.SUR_TEXT : ThemeColorRole.MAIN) * var21 * (var33 ? this.m_8066() : 1.0F)
                  )
               );
            }

            this.drawText(
               f_28406,
               var19 + var20 - f_28407,
               var14 + f_28408 - 1.0F,
               15,
               this.m_8104(ThemeColorRole.SUR_TEXT, var21 * (f_28409 + var17 * f_28410))
            );
            AimbotComponent5.m_4864(var26);
            if (var16) {
               var9 = var12;
            }
         }
      }

      AimbotComponent5.m_4828();
      this.m_8080(this.m_8101() + this.m_8096() - f_28411, this.f_28223, this.m_8076(var1.size()), this.m_8099());
      return var9;
   }

   public boolean m_8094(String var1) {
      if (editingBanNick && var1 != null) {
         for (char c : var1.toCharArray()) if (banNick.length() < 32 && (c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_')) banNick += c;
         return true;
      }
      if (this.f_28226 != null && var1 != null) {
         int var2 = 0;

         while (var2 < var1.length()) {
            int var3 = var1.codePointAt(var2);
            var2 += Character.charCount(var3);
            if (var3 >= 48 && var3 <= 57 && this.f_28227.length() < 10) {
               this.f_28227 = this.f_28227 + (char)var3;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public float m_8095() {
      return this.m_8107();
   }

   private float m_8096() {
      return this.m_8091() - f_28233 - this.m_8103();
   }

   /** Catalog category of an entry, used to keep spheres, swords, armor... in separate rows. */
   private static int catalogGroup(AutoBuy.EfEV0McZpW4GEOT8 item) {
      if (item == null) {
         return -1;
      }
      if (item.holyEntry() != null) {
         return AutoBuyCatalog.group(item.holyEntry());
      }
      return AutoBuyCatalog.group(null, item.name());
   }

   /** Packed {@code row << 16 | column} position for every catalog entry. */
   private static int[] catalogCells(List<AutoBuy.EfEV0McZpW4GEOT8> items, int columns) {
      int[] cells = new int[items.size()];
      int row = 0, column = 0, previousGroup = Integer.MIN_VALUE;
      for (int i = 0; i < items.size(); i++) {
         int group = catalogGroup(items.get(i));
         if (i > 0 && (group != previousGroup || column >= columns)) {
            row++;
            column = 0;
         }
         cells[i] = row << 16 | column;
         column++;
         previousGroup = group;
      }
      return cells;
   }

   private static int catalogRows(List<AutoBuy.EfEV0McZpW4GEOT8> items, int columns) {
      int[] cells = catalogCells(items, columns);
      return cells.length == 0 ? 0 : (cells[cells.length - 1] >>> 16) + 1;
   }

   private AutoBuy.EfEV0McZpW4GEOT8 m_8097(List<AutoBuy.EfEV0McZpW4GEOT8> var1, float var2, float var3) {
      float var4 = this.m_8064() * f_28306 + (this.m_8064() - 1) * f_28307;
      float var5 = this.m_8082() + (this.m_8103() - var4) * f_28308;
      float var6 = this.m_8069() + this.f_28221;
      float var7 = this.m_8069() + this.m_8099();
      AutoBuy.EfEV0McZpW4GEOT8 var8 = null;
      AimbotComponent5.m_4860(this.m_8082() + f_28309, this.m_8069(), this.m_8103() - f_28310, this.m_8099());
      int[] cells = catalogCells(var1, this.m_8064());

      for (int var9 = 0; var9 < var1.size(); var9++) {
         AutoBuy.EfEV0McZpW4GEOT8 var10 = (AutoBuy.EfEV0McZpW4GEOT8)var1.get(var9);
         int cell = cells[var9];
         float var11 = var5 + (cell & 0xFFFF) * f_28311;
         float var12 = var6 + (cell >>> 16) * f_28312;
         if (!(var12 + f_28313 < this.m_8069()) && !(var12 > var7)) {
            boolean var13 = m_8065(var2, var3, var11, var12, f_28314, f_28315)
               && m_8065(var2, var3, this.m_8082(), this.m_8069(), this.m_8103(), this.m_8099())
               && !this.m_8074(var11, var12, f_28316, f_28317);
            float var14 = this.m_8056(this.f_28215, var10, var13, f_28318);
            float var15 = this.m_8056(this.f_28216, var10, var10 == this.f_28225, f_28319);
            float var16 = var10.enabled() ? 1.0F : 0.0F;
            float var17 = Math.max(var15, var16 * f_28320);
            float var18 = Math.max(var17, var14 * f_28321);
            int var19 = AmbienceUtils.m_2302(
               AmbienceUtils.m_2302(this.m_8079(ThemeColorRole.BACKGROUND), this.m_8079(ThemeColorRole.DEACTIVE_STATE), f_28322),
               this.m_8079(ThemeColorRole.SELECTED),
               var18
            );
            float var20 = this.m_8090(ThemeColorRole.BACKGROUND, ThemeColorRole.DEACTIVE_STATE, f_28323);
            var20 += (this.m_8075(ThemeColorRole.SELECTED) - var20) * var18;
            int var21 = AmbienceUtils.m_2306(var19, var20 * (f_28324 + var18 * f_28325 + var14 * f_28326));
            float var22 = var14 * f_28327 + var15 * f_28328;
            if (var14 > f_28329) {
               AimbotComponent5.m_4859(var11, var12 - var22, f_28330, f_28331, f_28332, this.m_8104(ThemeColorRole.SHADOW, var14 * f_28333));
            }

            AimbotComponent5.m_4817(var11, var12 - var22, f_28334, f_28335, f_28336, var21);
            float var23 = f_28337 + var14 * f_28338 + var15 * f_28339;
            this.m_8084(var10.stack(), var11 + (f_28340 - var23) * f_28341, var12 - var22 + (f_28342 - var23) * f_28343, var23);
            if (var10.enabled()) {
               float var24 = f_28344 + f_28345 * (float)Math.sin(System.currentTimeMillis() / f_28346 + var9);
               AimbotComponent5.m_4817(
                  var11 + f_28347 - f_28348, var12 - var22 + f_28349, f_28350, f_28351, f_28352, this.m_8104(ThemeColorRole.MAIN, var24)
               );
            }

            if (var13) {
               var8 = var10;
            }
         }
      }

      AimbotComponent5.m_4828();
      this.m_8080(this.m_8082() + this.m_8103() - f_28353, this.f_28221, this.m_8105(var1), this.m_8099());
      return var8;
   }

   private float m_8098() {
      return this.f_28213.getGuiX() + this.f_28213.getSidebarWidth() + f_28237;
   }

   private float m_8099() {
      return this.m_8107() - f_28241 - f_28242;
   }

   public GuiRenderer3(ClickGuiHost var1) {
      this.f_28214 = new BoundedAnimation(0.0F, f_28228, ArrowsUtils.f_19100);
      this.f_28215 = new HashMap<>();
      this.f_28216 = new HashMap<>();
      this.f_28217 = new HashMap<>();
      this.f_28218 = new HashMap<>();
      this.f_28219 = new ArrayList<>();
      this.f_28227 = "";
      this.f_28213 = var1;
   }

   public boolean isEditingText() {
      return this.editingBanNick || this.f_28226 != null;
   }

   public boolean m_8100(int var1) {
      if (editingBanNick) {
         if (var1 == 257 || var1 == 335) { m_8071().addHolyBannedSeller(banNick); banNick = ""; saveAutoBuySettings(); }
         else if (var1 == 256) editingBanNick = false;
         else if (var1 == 259 && !banNick.isEmpty()) banNick = banNick.substring(0, banNick.length() - 1);
         else if (var1 == 261) banNick = "";
         return true;
      }
      if (this.f_28226 == null) {
         return false;
      }

      if (var1 == 257 || var1 == 335) {
         this.m_8055();
      } else if (var1 == 256) {
         this.m_8087();
      } else if (var1 == 259) {
         if (!this.f_28227.isEmpty()) {
            this.f_28227 = this.f_28227.substring(0, this.f_28227.length() - 1);
         }
      } else if (var1 == 261) {
         this.f_28227 = "";
      }

      return true;
   }

   private float m_8101() {
      return this.m_8082() + this.m_8103() + f_28239;
   }

   private int m_8102(float var1, float var2) {
      int var3 = AmbienceUtils.m_2302(this.m_8079(ThemeColorRole.BACKGROUND), this.m_8079(ThemeColorRole.DEACTIVE_STATE), var1);
      return AmbienceUtils.m_2306(var3, this.m_8090(ThemeColorRole.BACKGROUND, ThemeColorRole.DEACTIVE_STATE, var1) * var2);
   }

   private float m_8103() {
      return (this.m_8091() - f_28230) * f_28231 / f_28232;
   }

   private int m_8104(ThemeColorRole var1, float var2) {
      if (var1 == ThemeColorRole.SUR_TEXT) {
         // The plain secondary colour is lost on the translucent panel.
         int readable = AmbienceUtils.m_2302(this.m_8079(var1), this.m_8079(ThemeColorRole.TEXT), 0.5F);
         return AmbienceUtils.m_2306(readable, this.m_8090(var1, ThemeColorRole.TEXT, 0.5F) * var2);
      }
      return AmbienceUtils.m_2306(this.m_8079(var1), this.m_8075(var1) * var2);
   }

   private float m_8105(List<AutoBuy.EfEV0McZpW4GEOT8> var1) {
      return Math.max(0.0F, catalogRows(var1, this.m_8064()) * f_28435 - f_28436);
   }

   private void m_8106(List<AutoBuy.EfEV0McZpW4GEOT8> catalog, int var2) {
      float var3 = Math.max(0.0F, this.m_8105(catalog) - this.m_8099());
      this.f_28222 = Math.clamp(this.f_28222, -var3, 0.0F);
      this.f_28221 = Math.clamp(this.f_28221 + (this.f_28222 - this.f_28221) * f_28257, -var3, 0.0F);
      float var4 = Math.max(0.0F, this.m_8076(var2) - this.m_8099());
      this.f_28224 = Math.clamp(this.f_28224, -var4, 0.0F);
      this.f_28223 = Math.clamp(this.f_28223 + (this.f_28224 - this.f_28223) * f_28258, -var4, 0.0F);
   }

   private float m_8107() {
      return this.f_28213.getModuleViewportHeight();
   }

   /** Largest tab text size at which every title fits next to the AutoBuy button. */
   private int tabTextSize() {
      int size = TEXT_SIZE;
      while (size > 8 && this.tabPadding(size) < 3.0F) size--;
      return size;
   }

   /** Free space inside one tab, shared equally so that longer titles get wider tabs. */
   private float tabPadding(int size) {
      float free = this.m_8059() - this.m_8101() - 8.0F - TAB_GAP * TAB_TITLES.length;
      for (String title : TAB_TITLES) free -= this.textWidth(title, size);
      return free / TAB_TITLES.length;
   }

   /** Left edge of every tab, followed by the left edge of the AutoBuy button. */
   private float[] tabEdges(int size) {
      float[] edges = new float[TAB_TITLES.length + 1];
      float padding = Math.max(0.0F, this.tabPadding(size));
      edges[0] = this.m_8101() + 8.0F;
      for (int i = 0; i < TAB_TITLES.length; i++) {
         edges[i + 1] = edges[i] + this.textWidth(TAB_TITLES[i], size) + padding + TAB_GAP;
      }
      return edges;
   }

   private void drawAutoBuyTabs() {
      float y = this.m_8083();
      int size = this.tabTextSize();
      float[] edges = this.tabEdges(size);
      for (int i = 0; i < TAB_TITLES.length; i++) {
         boolean selected = this.autoBuyTab == i;
         float w = edges[i + 1] - edges[i] - TAB_GAP;
         AimbotComponent5.m_4817(edges[i], y, w, 25, 6,
            this.m_8104(selected ? ThemeColorRole.SELECTED : ThemeColorRole.DEACTIVE_STATE, selected ? 0.55F : 0.2F));
         this.m_8057(TAB_TITLES[i], edges[i] + w / 2, centeredTextY(y, 25, size), size,
            this.m_8104(selected ? ThemeColorRole.TEXT : ThemeColorRole.SUR_TEXT, 0.95F));
      }
   }

   private static float centeredTextY(float y, float height, int size) {
      return y + height / 2 - CAP_MIDDLE * size;
   }

   /**
    * Font size whose lowercase letters are a whole number of screen pixels tall at the menu scale.
    * Otherwise the top edge of the letters falls between two pixels and small text looks blurry.
    */
   private static float sharpSize(int size, float scale) {
      if (scale <= 0.0F) return size;
      float pixels = X_HEIGHT * size * scale;
      return (float)Math.max(1.0, Math.floor(pixels + 0.4F)) / (X_HEIGHT * scale);
   }

   private static float textWidth(String text, int size, float scale) {
      return ArmorDurabilityUtils.m_9588().m_7383().m_2157(NameProtectComponent.m_988(text), sharpSize(size, scale), 0.0F);
   }

   private float textWidth(String text, int size) {
      return textWidth(text, size, this.f_28213.getTextScale());
   }

   /** Draws text with its baseline on the pixel grid. */
   private static void drawText(String text, float x, float y, int size, int color, float scale) {
      float ascender = ArmorDurabilityUtils.m_9588().m_7383().m_2151().m_4106();
      float height = Minecraft.getInstance().getWindow().getScreenHeight();
      Matrix4f matrix = AimbotComponent5.m_4853();
      float baseline = y + ascender * size;
      float pixel = (1.0F - matrix.m11() * (1.0F - baseline * 2.0F / height) - matrix.m31()) * height / 2.0F;
      if (matrix.m11() > 0.0F) baseline += (Math.round(pixel) - pixel) / matrix.m11();
      float sharp = sharpSize(size, scale);
      AimbotComponent5.m_4857(ArmorDurabilityUtils.m_9588(), text, x, baseline - ascender * sharp, sharp, color, 0.0F, 0.5F, 1.0F);
   }

   private void drawText(String text, float x, float y, int size, int color) {
      drawText(text, x, y, size, color, this.f_28213.getTextScale());
   }

   private void settingsText(String text, float x, float y, int size, ThemeColorRole color) {
      this.drawText(text, x, y, size, this.m_8104(color, 0.95F));
   }

   private void drawTelegram(dev.dimasik.client.module.autobuy.telegram.TelegramBot bot) {
      float x = this.m_8101() + 12, y = this.m_8069(), w = this.m_8096() - 24;
      AimbotComponent5.m_4860(x, y, w, this.m_8099());
      telegramButton("Telegram-бот: " + (bot.isEnabled() ? "ВКЛ" : "ВЫКЛ"), x, y + 5, w,
         bot.isEnabled() ? ThemeColorRole.MAIN : ThemeColorRole.DEACTIVE_STATE);
      telegramButton("Вставить токен из буфера", x, y + 35, w, ThemeColorRole.DEACTIVE_STATE);
      settingsText(this.m_8092("Токен: " + bot.maskedToken(), w, TEXT_SIZE), x + 2, y + 66, TEXT_SIZE, ThemeColorRole.TEXT);
      settingsText(this.m_8092(bot.status(), w, TEXT_SIZE), x + 2, y + 82, TEXT_SIZE, ThemeColorRole.TEXT);
      if (bot.isPaired()) {
         settingsText("Чат привязан", x + 2, y + 99, TEXT_SIZE, ThemeColorRole.MAIN);
         telegramButton("Отвязать чат", x, y + 118, w, ThemeColorRole.DEACTIVE_STATE);
      } else if (bot.isEnabled() && bot.hasToken()) {
         settingsText("Отправьте боту код: " + bot.pairingCode(), x + 2, y + 101, 14, ThemeColorRole.MAIN);
      }
      String[] help = {"1. Создайте бота у @BotFather", "2. Скопируйте токен и вставьте", "3. Включите бота",
         "4. Напишите ему код с экрана"};
      for (int i = 0; i < help.length; i++) {
         settingsText(this.m_8092(help[i], w, TEXT_SIZE), x + 2, y + 150 + i * 18, TEXT_SIZE, ThemeColorRole.TEXT);
      }
      AimbotComponent5.m_4828();
   }

   private void telegramButton(String label, float x, float y, float w, ThemeColorRole color) {
      AimbotComponent5.m_4817(x, y, w, 23, 5, this.m_8104(color, 0.4F));
      this.m_8057(this.m_8092(label, w - 8, TEXT_SIZE), x + w / 2, centeredTextY(y, 23, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.TEXT, 0.95F));
   }

   private void clickTelegram(dev.dimasik.client.module.autobuy.telegram.TelegramBot bot, float mouseX, float mouseY) {
      float x = this.m_8101() + 12, y = this.m_8069(), w = this.m_8096() - 24;
      if (m_8065(mouseX, mouseY, x, y + 5, w, 23)) bot.setEnabled(!bot.isEnabled());
      else if (m_8065(mouseX, mouseY, x, y + 35, w, 23)) {
         bot.setToken(net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard());
      } else if (bot.isPaired() && m_8065(mouseX, mouseY, x, y + 118, w, 23)) bot.unpair();
   }

   private void drawBanList(AutoBuy owner) {
      float x = this.m_8101() + 12, y = this.m_8069(), w = this.m_8096() - 24;
      if (!owner.isHolyWorld()) { settingsText("Бан-лист доступен в HolyWorld", x, y + 9, TEXT_SIZE, ThemeColorRole.SUR_TEXT); return; }
      AimbotComponent5.m_4817(x, y + 5, w - 75, 23, 5, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.3F));
      settingsText("Бан-лист: " + (owner.isHolyBanListEnabled() ? "ВКЛ" : "ВЫКЛ"), x + 7, centeredTextY(y + 5, 23, TEXT_SIZE), TEXT_SIZE, ThemeColorRole.TEXT);
      AimbotComponent5.m_4817(x + w - 70, y + 5, 70, 23, 5, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.3F));
      this.m_8057("Очистить", x + w - 35, centeredTextY(y + 5, 23, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.TEXT, 0.95F));
      AimbotComponent5.m_4817(x, y + 35, w - 74, 22, 5, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.3F));
      settingsText(this.m_8092(banNick.isEmpty() && !editingBanNick ? "Ник продавца..." : banNick + (editingBanNick ? "_" : ""), w - 88, TEXT_SIZE), x + 7, centeredTextY(y + 35, 22, TEXT_SIZE), TEXT_SIZE, ThemeColorRole.TEXT);
      AimbotComponent5.m_4817(x + w - 70, y + 35, 70, 22, 5, this.m_8104(ThemeColorRole.MAIN, 0.5F));
      this.m_8057("Добавить", x + w - 35, centeredTextY(y + 35, 22, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.TEXT, 0.95F));
      AimbotComponent5.m_4817(x, y + 62, w, 22, 5, this.m_8104(ThemeColorRole.MAIN, 0.45F));
      this.m_8057(owner.isStaffDownloading() ? "Загрузка..." : "Выкачать модераторов", x + w / 2, centeredTextY(y + 62, 22, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.TEXT, 0.95F));
      settingsText(this.m_8092(owner.getStaffImportStatus(), w, TEXT_SIZE), x + 2, y + 86, TEXT_SIZE, ThemeColorRole.SUR_TEXT);
      settingsText(this.m_8092(owner.getStaffApiStatus(), w - 4, TEXT_SIZE), x + 2, y + 102, TEXT_SIZE, ThemeColorRole.SUR_TEXT);
      AimbotComponent5.m_4817(x, y + 120, w, 22, 5, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.3F));
      this.m_8057("Копировать debug", x + w / 2, centeredTextY(y + 120, 22, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.TEXT, 0.95F));
      AimbotComponent5.m_4817(x, y + 149, w, 22, 5, this.m_8104(ThemeColorRole.MAIN, 0.35F));
      this.m_8057("Импорт JSON из буфера", x + w / 2, centeredTextY(y + 149, 22, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.TEXT, 0.95F));
      float height = Math.max(1, this.m_8099() - 178), content = owner.holyBannedSellers().size() * 25F;
      banScroll = Mth.clamp(banScroll, -Math.max(0, content - height), 0);
      AimbotComponent5.m_4860(x, y + 178, w, height);
      if (owner.holyBannedSellers().isEmpty()) settingsText("Список пуст", x + 4, y + 182, TEXT_SIZE, ThemeColorRole.SUR_TEXT);
      for (int i = 0; i < owner.holyBannedSellers().size(); i++) {
         float row = y + 178 + banScroll + i * 25;
         if (row + 23 < y + 178 || row > y + this.m_8099()) continue;
         AimbotComponent5.m_4817(x, row, w, 23, 5, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.2F));
         settingsText(this.m_8092(owner.holyBannedSellers().get(i), w - 34, TEXT_SIZE), x + 7, centeredTextY(row, 23, TEXT_SIZE), TEXT_SIZE, ThemeColorRole.TEXT);
         settingsText("×", x + w - 17, centeredTextY(row, 23, 14), 14, ThemeColorRole.TEXT);
      }
      AimbotComponent5.m_4828();
   }

   private void drawPurchaseHistory(AutoBuy owner) {
      var entries = owner.getPurchaseHistory().entries();
      float x = this.m_8101() + 12;
      float y = this.m_8069();
      float width = this.m_8096() - 24;
      settingsText("За сеанс · " + entries.size(), x + 2, centeredTextY(y + 3, 21, TEXT_SIZE), TEXT_SIZE, ThemeColorRole.SUR_TEXT);
      AimbotComponent5.m_4817(x + width - 74, y + 3, 74, 21, 5, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.3F));
      this.m_8057("Очистить", x + width - 37, centeredTextY(y + 3, 21, TEXT_SIZE), TEXT_SIZE, this.m_8104(ThemeColorRole.SUR_TEXT, 0.95F));
      float top = y + 33;
      float height = Math.max(1, this.m_8099() - 33);
      float content = entries.size() * 66F;
      historyScroll = Mth.clamp(historyScroll, -Math.max(0, content - height), 0);
      AimbotComponent5.m_4860(x, top, width, height);
      if (entries.isEmpty()) {
         this.m_8057("Покупок пока нет", x + width / 2, top + 34, 14, this.m_8104(ThemeColorRole.TEXT, 0.95F));
         this.m_8057("Здесь появятся успешные покупки", x + width / 2, top + 56, TEXT_SIZE, this.m_8104(ThemeColorRole.SUR_TEXT, 0.8F));
      }
      long now = System.currentTimeMillis();
      for (int i = 0; i < entries.size(); i++) {
         var entry = entries.get(i);
         float row = top + historyScroll + i * 66;
         if (row + 62 < top || row > top + height) continue;
         AimbotComponent5.m_4817(x, row, width - 5, 61, 7, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.22F));
         ItemStack icon = owner.historyIcon(entry);
         this.m_8084(icon, x + 8, row + 10, 25);
         settingsText(this.m_8092(entry.displayName(), width - 52, 13), x + 42, row + 5, 13, ThemeColorRole.TEXT);
         settingsText(entry.formattedPrice(), x + 42, row + 23, TEXT_SIZE, ThemeColorRole.MAIN);
         String age = entry.age(now);
         float ageWidth = this.textWidth(age, TEXT_SIZE);
         settingsText(this.m_8092("Продавец: " + entry.seller(), width - ageWidth - 30, TEXT_SIZE), x + 8, row + 42, TEXT_SIZE, ThemeColorRole.SUR_TEXT);
         settingsText(age, x + width - ageWidth - 12, row + 42, TEXT_SIZE, ThemeColorRole.SUR_TEXT);
      }
      AimbotComponent5.m_4828();
      if (content > height) {
         float thumb = Math.max(18, height * height / content);
         float offset = -historyScroll / (content - height) * (height - thumb);
         AimbotComponent5.m_4817(x + width - 2, top + offset, 2, thumb, 1, this.m_8104(ThemeColorRole.MAIN, 0.7F));
      }
   }

   private void drawSettingsSlider(String title, String value, float y, float fraction) {
      float x = this.m_8101() + 16;
      float w = this.m_8096() - 32;
      settingsText(title, x, y, SETTINGS_TEXT_SIZE, ThemeColorRole.TEXT);
      float textWidth = this.textWidth(value, SETTINGS_TEXT_SIZE);
      settingsText(value, x + w - textWidth, y, SETTINGS_TEXT_SIZE, ThemeColorRole.MAIN);
      float filled = w * Mth.clamp(fraction, 0, 1);
      AimbotComponent5.m_4817(x, y + 24, w, 4, 2, this.m_8104(ThemeColorRole.DEACTIVE_STATE, 0.8F));
      AimbotComponent5.m_4817(x, y + 24, Math.max(4, filled), 4, 2, this.m_8104(ThemeColorRole.MAIN, 0.85F));
      AimbotComponent5.m_4817(x + filled - 4, y + 21, 8, 10, 4, this.m_8104(ThemeColorRole.TEXT, 1));
   }

   private void drawAutoBuySettings(AutoBuy owner, float mouseX) {
      if (settingsSlider >= 0) updateSettingsSlider(mouseX);
      float x = this.m_8101() + 16;
      float y = this.m_8069();
      AimbotComponent5.m_4860(this.m_8101() + 5, y, this.m_8096() - 10, this.m_8099());
      drawSettingsSlider("Обновление", owner.getRefreshDelayMillis() + " мс", y + SETTINGS_SLIDER_Y[0], (owner.getRefreshDelayMillis() - 100) / 4900F);
      drawSettingsSlider("Скидка парсера", owner.m_3935() + "%", y + SETTINGS_SLIDER_Y[1], owner.m_3935() / 100F);
      int reparseMinutes = owner.getReparseIntervalMinutes();
      drawSettingsSlider("Авто-ReParse", reparseMinutes == 0 ? "Выкл" : reparseMinutes + " мин", y + SETTINGS_SLIDER_Y[4],
         (float)reparseMinutes / AutoBuy.MAX_REPARSE_MINUTES);
      AimbotComponent5.m_4817(x, y + 130, 16, 16, 4,
         this.m_8104(owner.isAutoSellEnabled() ? ThemeColorRole.MAIN : ThemeColorRole.DEACTIVE_STATE, 0.9F));
      if (owner.isAutoSellEnabled()) settingsText("✓", x + 3, y + 132, 11, ThemeColorRole.TEXT);
      settingsText("Автопродажа", x + 25, centeredTextY(y + 130, 16, SETTINGS_TEXT_SIZE), SETTINGS_TEXT_SIZE, ThemeColorRole.TEXT);
      float parserX = x + (this.m_8096() - 32) / 2;
      AimbotComponent5.m_4817(parserX, y + 130, 16, 16, 4,
         this.m_8104(owner.m_3943() ? ThemeColorRole.MAIN : ThemeColorRole.DEACTIVE_STATE, 0.9F));
      if (owner.m_3943()) settingsText("✓", parserX + 3, y + 132, 11, ThemeColorRole.TEXT);
      String parserLabel = owner.m_3943() ? "Парсер " + owner.getParserProgress() : "Парсер";
      settingsText(this.m_8092(parserLabel, Math.max(20, (this.m_8096() - 32) / 2 - 27), SETTINGS_TEXT_SIZE), parserX + 25, centeredTextY(y + 130, 16, SETTINGS_TEXT_SIZE), SETTINGS_TEXT_SIZE, ThemeColorRole.TEXT);
      AimbotComponent5.m_4817(x, y + 156, 16, 16, 4,
         this.m_8104(owner.isAutoSellV2Enabled() ? ThemeColorRole.MAIN : ThemeColorRole.DEACTIVE_STATE, 0.9F));
      if (owner.isAutoSellV2Enabled()) settingsText("✓", x + 3, y + 158, 11, ThemeColorRole.TEXT);
      settingsText("Авто продажа в2", x + 25, centeredTextY(y + 156, 16, SETTINGS_TEXT_SIZE), SETTINGS_TEXT_SIZE, ThemeColorRole.TEXT);
      AimbotComponent5.m_4817(parserX, y + 156, 16, 16, 4,
         this.m_8104(owner.isAutoResellEnabled() ? ThemeColorRole.MAIN : ThemeColorRole.DEACTIVE_STATE, 0.9F));
      if (owner.isAutoResellEnabled()) settingsText("✓", parserX + 3, y + 158, 11, ThemeColorRole.TEXT);
      settingsText("Авто-реселл", parserX + 25, centeredTextY(y + 156, 16, SETTINGS_TEXT_SIZE), SETTINGS_TEXT_SIZE, ThemeColorRole.TEXT);
      drawSettingsSlider("Наценка", owner.getSellMarkupPercent() + "%", y + SETTINGS_SLIDER_Y[2], owner.getSellMarkupPercent() / 100F);
      drawSettingsSlider("Мин. прочность", owner.getMinDurabilityPercent() + "%", y + SETTINGS_SLIDER_Y[3], owner.getMinDurabilityPercent() / 100F);
      int saleDelay = owner.getSaleDelaySeconds();
      drawSettingsSlider("Интервал продаж", saleDelay + " с", y + SETTINGS_SLIDER_Y[5],
         (float)(saleDelay - AutoBuy.MIN_SALE_DELAY_SECONDS) / (AutoBuy.MAX_SALE_DELAY_SECONDS - AutoBuy.MIN_SALE_DELAY_SECONDS));
      settingsText(this.m_8092(owner.getAutoSellStatus(), this.m_8096() - 32, TEXT_SIZE), x, y + 303, TEXT_SIZE, ThemeColorRole.SUR_TEXT);
      AimbotComponent5.m_4828();
   }

   private void updateSettingsSlider(float mouseX) {
      float amount = Mth.clamp((mouseX - this.m_8101() - 16) / (this.m_8096() - 32), 0, 1);
      AutoBuy owner = this.m_8071();
      if (settingsSlider == 0) owner.setRefreshDelayMillis(100 + Math.round(amount * 98) * 50);
      if (settingsSlider == 1) owner.m_3919(Math.round(amount * 100));
      if (settingsSlider == 2) owner.setSellMarkupPercent(Math.round(amount * 100));
      if (settingsSlider == 3) owner.setMinDurabilityPercent(Math.round(amount * 100));
      if (settingsSlider == 4) owner.setReparseIntervalMinutes(Math.round(amount * AutoBuy.MAX_REPARSE_MINUTES));
      if (settingsSlider == 5) owner.setSaleDelaySeconds(AutoBuy.MIN_SALE_DELAY_SECONDS
         + Math.round(amount * (AutoBuy.MAX_SALE_DELAY_SECONDS - AutoBuy.MIN_SALE_DELAY_SECONDS)));
   }

   public void releaseSettingsSlider() {
      if (settingsSlider >= 0) saveAutoBuySettings();
      settingsSlider = -1;
   }

   public void finishEditing() {
      this.editingBanNick = false;
      this.m_8055();
      this.releaseSettingsSlider();
   }

   private void saveAutoBuySettings() {
      DimasikClient.m_9057().m_9049().m_2802().saveModuleSettings();
   }
}
