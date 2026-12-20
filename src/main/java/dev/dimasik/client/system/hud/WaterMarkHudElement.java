package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.chat.NameProtectComponent;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.graphics.TextureComponent;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.visual.AmbienceUtils2;
import dev.dimasik.client.system.world.EntityComponent14;

import com.mojang.blaze3d.textures.GpuTextureView;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.Hud;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.joml.Vector4i;

public class WaterMarkHudElement extends HudElement implements HudRenderOption {
   private static final Identifier ANIMATED_S = AmbienceUtils2.m_9311("hud/watermark/skadi_spin.png");
   private static final Identifier PRISM_ICONS = AmbienceUtils2.m_9311("hud/watermark/prism_icons.png");
   private static final int VOLT_VALUE = 13;
   private static final int VOLT_UNIT = 11;
   private static final int NEBULA_VALUE = 13;
   private static final int NEBULA_UNIT = 10;
   private static final int PRISM_TITLE_SIZE = 16;
   private static final int PRISM_NAME_SIZE = 12;
   private static final int PRISM_VALUE_SIZE = 15;
   private static final int PRISM_UNIT_SIZE = 10;
   private static final long f_1483 = 190000000L;
   private final BoundedAnimation f_1484;
   private final List<WaterMarkHudElement.aGgsZIm1HUDTBk04> f_1485;
   private String f_1486;
   private int f_1487;
   private final AhEvent2<AimAssistEvent> f_1488;
   private final EntityComponent14 settingsMenu;
   private static final String f_1489 = "WaterMark";
   private static final float f_1490 = 41.0F;
   private static final float f_1491 = 44.0F;
   private static final float f_1492 = 120.0F;
   private static final float f_1493 = 35.0F;
   private static final float f_1494 = 12.0F;
   private static final String f_1495 = "Логотип";
   private static final float f_1496 = 160.0F;
   private static final String f_1497 = "P";
   private static final float f_1498 = 17.0F;
   private static final String f_1499 = "U";
   private static final float f_1500 = 13.0F;
   private static final String f_1501 = "|";
   private static final float f_1502 = 13.0F;
   private static final float f_1503 = 13.0F;
   private static final float f_1504 = 13.0F;
   private static final float f_1505 = 34.0F;
   private static final float f_1506 = 34.0F;
   private static final float f_1507 = 12.0F;
   private static final String f_1508 = "P";
   private static final float f_1509 = 10.0F;
   private static final float f_1510 = 6.0F;
   private static final float f_1511 = 18.0F;
   private static final String f_1512 = "P";
   private static final float f_1513 = 17.0F;
   private static final float f_1514 = 17.0F;
   private static final float f_1515 = 3.0F;
   private static final float f_1516 = 6.0F;
   private static final float f_1517 = 6.0F;
   private static final float f_1518 = 2.5F;
   private static final float f_1519 = 14.0F;
   private static final float f_1520 = 17.0F;
   private static final float f_1521 = 11.0F;
   private static final float f_1522 = 20.0F;
   private static final float f_1523 = 20.0F;
   private static final float f_1524 = 9.0F;
   private static final float f_1525 = 0.125F;
   private static final float f_1526 = 28.0F;
   private static final float f_1527 = 9.0F;
   private static final float f_1528 = 13.0F;
   private static final float f_1529 = 36.0F;
   private static final float f_1530 = 17.0F;
   private static final float f_1531 = 3.0F;
   private static final float f_1532 = 6.0F;
   private static final float f_1533 = 6.0F;
   private static final float f_1534 = 2.5F;
   private static final float f_1535 = 14.0F;
   private static final String f_1536 = "U";
   private static final float f_1537 = 9.0F;
   private static final String f_1538 = "U";
   private static final float f_1539 = 13.0F;
   private static final float f_1540 = 8.0F;
   private static final float f_1541 = 16.0F;
   private static final String f_1542 = "U";
   private static final float f_1543 = 13.0F;
   private static final float f_1544 = 17.0F;
   private static final float f_1545 = 3.0F;
   private static final float f_1546 = 6.0F;
   private static final float f_1547 = 6.0F;
   private static final float f_1548 = 2.5F;
   private static final float f_1549 = 14.0F;
   private static final String f_1550 = "|";
   private static final float f_1551 = 9.0F;
   private static final String f_1552 = "|";
   private static final float f_1553 = 13.0F;
   private static final float f_1554 = 8.0F;
   private static final float f_1555 = 9.0F;
   private static final String f_1556 = " ms";
   private static final float f_1557 = 13.0F;
   private static final String f_1558 = "|";
   private static final float f_1559 = 13.0F;
   private static final float f_1560 = 8.0F;
   private static final float f_1561 = 9.0F;
   private static final float f_1562 = 9.0F;
   private static final float f_1563 = 13.0F;
   private static final double f_1564 = 3.0;
   private static final float f_1565 = 6.0F;
   private static final double f_1566 = Math.PI;
   private static final float f_1567 = 0.28F;
   private static final float f_1568 = 6.0F;
   private static final float f_1569 = 6.0F;
   private static final float f_1570 = 13.0F;
   private static final String f_1571 = " fps";
   private static final float f_1572 = 13.0F;

   public WaterMarkHudElement() {
      super(f_1489, f_1490, f_1491, f_1492, f_1493);
      this.f_1484 = new BoundedAnimation(0.0F, f_1494, ArrowsUtils.f_19100);
      this.f_1485 = new ArrayList<>();
      this.f_1486 = "";
      this.f_1487 = -1;
      this.f_1488 = this::m_1339;
      this.settingsMenu = new EntityComponent14("Watermark", "Вид",
         () -> DimasikClient.m_9057().m_9049().m_2801().m_3433().watermarkStyle());
   }

   @Override
   public void m_1333() {
      this.settingsMenu.m_9093();
   }

   @Override
   public void m_3992() {
      this.settingsMenu.m_9082();
   }

   public EntityComponent14 settingsMenu() {
      return this.settingsMenu;
   }

   private void m_1334(float var1) {
      int var2 = ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT);
      int var3 = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      float var4 = this.m_3993() + f_1562;
      long var5 = System.nanoTime();

      for (int var7 = 0; var7 < this.f_1485.size(); var7++) {
         WaterMarkHudElement.aGgsZIm1HUDTBk04 var8 = this.f_1485.get(var7);
         float var9 = var1 + ArmorDurabilityUtils.m_9588().m_7383().m_2157(this.f_1486.substring(0, var7), f_1563, 0.0F);
         float var10 = var8.m_1331(var5);
         float var11 = 1.0F - (float)Math.pow(1.0F - var10, f_1564);
         if (var10 < 1.0F) {
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9588(), var8.f_1479, var9, var4 - var11 * f_1565, 13, AmbienceUtils.m_2306(var2, 1.0F - var11)
            );
            float var12 = (float)Math.sin(var10 * f_1566);
            int var13 = AmbienceUtils.m_2312(var2, var3, var12 * f_1567);
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9588(), var8.f_1480, var9, var4 + f_1568 - var11 * f_1569, 13, AmbienceUtils.m_2306(var13, var11)
            );
         } else {
            ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), var8.f_1480, var9, var4, 13, var2);
         }
      }

      float var14 = var1 + ArmorDurabilityUtils.m_9588().m_7383().m_2157(this.f_1486, f_1570, 0.0F);
      ArrowsUtils2.m_5186(
         ArmorDurabilityUtils.m_9588(), f_1571, var14, var4, 13, ThemeEditor.m_3820(ThemeColorRole.WINDOW_SUR_TEXT)
      );
   }

   private boolean m_1335() {
      long var1 = System.nanoTime();

      for (WaterMarkHudElement.aGgsZIm1HUDTBk04 var4 : this.f_1485) {
         if (var4.m_1331(var1) < 1.0F) {
            return true;
         }
      }

      return false;
   }

   private void m_1336(String var1) {
      this.f_1485.clear();

      for (int var2 = 0; var2 < var1.length(); var2++) {
         this.f_1485.add(new WaterMarkHudElement.aGgsZIm1HUDTBk04(var1.charAt(var2)));
      }
   }

   private float m_1337() {
      return ArmorDurabilityUtils.m_9588().m_7383().m_2157(this.f_1486 + "", f_1572, 0.0F);
   }

   private void m_1338(String var1) {
      if (var1.length() != this.f_1485.size()) {
         this.f_1486 = var1;
         this.m_1336(var1);
      } else {
         long var2 = System.nanoTime();

         for (int var4 = 0; var4 < var1.length(); var4++) {
            this.f_1485.get(var4).m_1332(var1.charAt(var4), var2);
         }

         this.f_1486 = var1;
      }
   }

   public void m_1339(AimAssistEvent var1) {
      Hud hud = DimasikClient.m_9057().m_9049().m_2801().m_3433();
      if (!hud.m_6177().m_7145(f_1495)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         AimbotComponent5.m_4814(new Matrix4f());
         MultiChoiceSetting style = hud.watermarkStyle();
         HudAppearance.Style appearance = HudAppearance.resolve(style, hud.hudAppearance());
         if (appearance == HudAppearance.Style.AMBER) {
            this.renderAmberWatermark();
            return;
         }
         if (appearance == HudAppearance.Style.VOLT) {
            this.renderVoltWatermark();
            return;
         }
         if (appearance == HudAppearance.Style.NEBULA) {
            this.renderNebulaWatermark();
            return;
         }
         if (appearance == HudAppearance.Style.PRISM) {
            this.renderPrismWatermark(hud);
            return;
         }

         this.m_1341();
         if (style.m_7568("2")) {
            this.renderCompactWatermark();
            return;
         }
         if (style.m_7568("3")) {
            this.renderStripeWatermark();
            return;
         }
         float var10001 = f_1496
            + ArmorDurabilityUtils.logoFont().m_7383().m_2157(f_1497, f_1498, 0.0F)
            + ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_1499, f_1500, 0.0F)
            + ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_1501, f_1502, 0.0F)
            + this.f_1484.m_9288()
            + ArmorDurabilityUtils.m_9588().m_7383().m_2157(BotHud.latency() + "", f_1503, 0.0F);
         TextureComponent var10002 = ArmorDurabilityUtils.m_9588().m_7383();
         Object var10003 = null;
         var10003 = null;
         this.m_4012(var10001 + var10002.m_2157("Skadi Recode", f_1504, 0.0F));
         this.m_4007(f_1505);
         float var2 = this.m_3998();
         float var3 = this.m_3993();
         this.m_4013();
         ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591(), ArmorDurabilityUtils.logoFont());

         try {
            HudAppearance.drawClassic(var2, var3 - 1.0F, this.f_11520, f_1506, f_1507);
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.logoFont(), f_1508, var2 + f_1509, var3 + f_1510, 17, ThemeEditor.m_3820(ThemeColorRole.MAIN)
            );
            var2 += f_1511 + ArmorDurabilityUtils.logoFont().m_7383().m_2157(f_1512, f_1513, 0.0F);
            ArrowsUtils2.m_5199(var2, var3 + f_1514 - f_1515, f_1516, f_1517, f_1518, AmbienceUtils.m_2310(108, 108, 108));
            var2 += f_1519;
            GpuTextureView var4 = BotHud.playerSkin();
            ArrowsUtils2.m_5209(var2, var3 + f_1520 - f_1521, f_1522, f_1523, new Vector4f(f_1524), new Vector4f(f_1525), new Vector4i(-1), var4);
            ScreenComponent5 var10000 = ArmorDurabilityUtils.m_9588();
            // nulls removed
            ArrowsUtils2.m_5186(
               var10000,
               "Skadi Recode",
               var2 + f_1526,
            var3 + f_1527,
               13,
               ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT)
            );
            TextureComponent var16 = ArmorDurabilityUtils.m_9588().m_7383();
            Object var17 = null;
            var17 = null;
            var2 += var16.m_2157("Skadi Recode", f_1528, 0.0F) + f_1529;
            ArrowsUtils2.m_5199(var2, var3 + f_1530 - f_1531, f_1532, f_1533, f_1534, AmbienceUtils.m_2310(80, 80, 80));
            var2 += f_1535;
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9591(), f_1536, var2, var3 + f_1537, 13, ThemeEditor.m_3820(ThemeColorRole.MAIN)
            );
            this.m_1334(var2 + ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_1538, f_1539, 0.0F) + f_1540);
            var2 += this.f_1484.m_9288() + f_1541 + ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_1542, f_1543, 0.0F);
            ArrowsUtils2.m_5199(var2, var3 + f_1544 - f_1545, f_1546, f_1547, f_1548, AmbienceUtils.m_2310(108, 108, 108));
            var2 += f_1549;
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9591(), f_1550, var2, var3 + f_1551, 13, ThemeEditor.m_3820(ThemeColorRole.MAIN)
            );
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9588(),
               BotHud.latency() + "",
               var2 + ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_1552, f_1553, 0.0F) + f_1554,
               var3 + f_1555,
               13,
               ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT)
            );
            ArrowsUtils2.m_5186(
               ArmorDurabilityUtils.m_9588(),
               f_1556,
               var2
                  + ArmorDurabilityUtils.m_9588().m_7383().m_2157(BotHud.latency() + "", f_1557, 0.0F)
                  + ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_1558, f_1559, 0.0F)
                  + f_1560,
               var3 + f_1561,
               13,
               ThemeEditor.m_3820(ThemeColorRole.WINDOW_SUR_TEXT)
            );
         } finally {
            ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591(), ArmorDurabilityUtils.logoFont());
            this.m_4005();
         }
      }
   }

   private void renderCompactWatermark() {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      TextureComponent metrics = font.m_7383();
      String fps = Integer.toString(f_11537.getFps());
      String ping = BotHud.player() != null && BotHud.hasConnection()
         ? Integer.toString(BotHud.latency()) : "0";
      float brandWidth = Math.max(135.0F, 56.0F + metrics.m_2157("RECODE", 10.0F, 0.0F));
      float fpsWidth = Math.max(68.0F, 28.0F + metrics.m_2157(fps, 13.0F, 0.0F) + metrics.m_2157("FPS", 10.0F, 0.0F));
      float pingWidth = Math.max(62.0F, 28.0F + metrics.m_2157(ping, 13.0F, 0.0F) + metrics.m_2157("MS", 10.0F, 0.0F));
      this.m_4012(brandWidth + fpsWidth + pingWidth + 8.0F);
      this.m_4007(38.0F);
      float x = this.m_3998();
      float y = this.m_3993();
      float fpsX = x + brandWidth + 4.0F;
      float pingX = fpsX + fpsWidth + 4.0F;
      int accent = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      int text = ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT);
      int secondary = ThemeEditor.m_3820(ThemeColorRole.WINDOW_SUR_TEXT);
      int frame = (int)((System.nanoTime() / 62_500_000L) % 80L);
      float u = (frame % 10 * 64 + 0.5F) / 640.0F;
      float v = (frame / 10 * 64 + 0.5F) / 512.0F;

      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.drawClassic(x, y, brandWidth, 38.0F, 8.0F);
         HudAppearance.drawClassic(fpsX, y, fpsWidth, 38.0F, 8.0F);
         HudAppearance.drawClassic(pingX, y, pingWidth, 38.0F, 8.0F);
         ArrowsUtils2.m_5184(x + 4.0F, y + 4.0F, 30.0F, 30.0F, new Vector4f(6.0F),
            new Vector4f(u, v, 63.0F / 640.0F, 63.0F / 512.0F), new Vector4i(-1), ANIMATED_S);
         ArrowsUtils2.m_5186(font, "SKADI", x + 42.0F, y + 5.0F, 14, text);
         ArrowsUtils2.m_5186(font, "RECODE", x + 42.0F, y + 21.0F, 10, secondary);
         ArrowsUtils2.m_5199(x + brandWidth - 13.0F, y + 11.0F, 3.0F, 16.0F, 1.5F, accent);
         this.renderCompactMetric(font, metrics, fpsX, y, fps, "FPS", accent, text, secondary);
         this.renderCompactMetric(font, metrics, pingX, y, ping, "MS", accent, text, secondary);
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   private void renderStripeWatermark() {
      float scale = 1.25F; // Масштаб

      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      TextureComponent metrics = font.m_7383();

      // ── ДАНІ ──
      String brand = "SKADI RECODE";
      String nick = BotHud.player() != null ? BotHud.player().getGameProfile().name() : "RECODE";
      String fps = f_11537.getFps() + " fps";
      String ping = (BotHud.player() != null && BotHud.hasConnection()
              ? BotHud.latency() : 0) + " ms";

      // ── РОЗМІРИ ──
      float textSize = 13.0F * scale;
      float height = 28.0F * scale;     // Висота текстового бару
      float logoSize = 38.0F * scale;   // Висота лого (більша за бар!)

      float padOuter = 8.0F * scale;    // ЗМЕНШЕНО: відступ з країв бару (було 12)
      float padInner = 6.0F * scale;    // ЗМЕНШЕНО: відступ між елементами (було 9)
      float gap = 5.0F * scale;         // Відступ між лого і баром

      float radius = 7.0F * scale;
      float iconInset = 4.0F * scale;
      float iconSize = logoSize - (iconInset * 2); // Іконка автоматично підлаштовується під нове лого

      // ── ШИРИНА ЕЛЕМЕНТІВ ──
      float brandWidth = metrics.m_2157(brand, textSize, 0.0F);
      float nickWidth = metrics.m_2157(nick, textSize, 0.0F);
      float fpsWidth = metrics.m_2157(fps, textSize, 0.0F);
      float pingWidth = metrics.m_2157(ping, textSize, 0.0F);
      float separatorWidth = metrics.m_2157("|", textSize, 0.0F);

      // ── ЗАГАЛЬНА ШИРИНА ФОНУ (з новими зменшеними відступами) ──
      float barWidth = padOuter + brandWidth + padInner + separatorWidth + padInner
              + nickWidth + padInner + separatorWidth + padInner
              + fpsWidth + padInner + separatorWidth + padInner
              + pingWidth + padOuter;

      // Загальний розмір компонента (висота тепер дорівнює logoSize, бо воно найбільше)
      this.m_4012(logoSize + gap + barWidth);
      this.m_4007(logoSize);

      float x = this.m_3998();
      float y = this.m_3993();

      // Зсуваємо бар вправо (на розмір лого + відступ) і ВНИЗ (щоб відцентрувати)
      float barX = x + logoSize + gap;
      float barY = y + (logoSize - height) / 2.0F;

      int accent = ThemeEditor.m_3820(ThemeColorRole.MAIN);
      int text = ThemeEditor.m_3820(ThemeColorRole.WINDOW_TEXT);
      int separator = AmbienceUtils.m_2310(120, 120, 120);

      int fontSize = Math.round(13.0F * scale);

      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         // ── 1. Іконка (ЗБІЛЬШЕНИЙ КВАДРАТ) ──
         HudAppearance.drawClassic(x, y, logoSize, logoSize, radius);
         drawAnimatedLogo(x + iconInset, y + iconInset, iconSize, iconInset);

         // ── 2. Фон тексту (менший за лого, відцентрований) ──
         HudAppearance.drawClassic(barX, barY, barWidth, height, radius);

         // ── 3. Текст ──
         float cursor = barX + padOuter;
         float textY = barY + (height - textSize) / 2.0F + 1.0F; // Центрування тексту по вертикалі

         ArrowsUtils2.m_5186(font, brand, cursor, textY, fontSize, accent);
         cursor += brandWidth + padInner;

         ArrowsUtils2.m_5186(font, "|", cursor, textY, fontSize, separator);
         cursor += separatorWidth + padInner;

         ArrowsUtils2.m_5186(font, nick, cursor, textY, fontSize, text);
         cursor += nickWidth + padInner;

         ArrowsUtils2.m_5186(font, "|", cursor, textY, fontSize, separator);
         cursor += separatorWidth + padInner;

         ArrowsUtils2.m_5186(font, fps, cursor, textY, fontSize, text);
         cursor += fpsWidth + padInner;

         ArrowsUtils2.m_5186(font, "|", cursor, textY, fontSize, separator);
         cursor += separatorWidth + padInner;

         ArrowsUtils2.m_5186(font, ping, cursor, textY, fontSize, text);
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }
   private static void drawAnimatedLogo(float x, float y, float size, float rounding) {
      int frame = (int) Math.floorMod(System.nanoTime() / 62_500_000L, 80L);
      float u = (frame % 10 * 64 + 0.5F) / 640.0F;
      float v = (frame / 10 * 64 + 0.5F) / 512.0F;
      ArrowsUtils2.m_5184(x, y, size, size, new Vector4f(rounding),
         new Vector4f(u, v, 63.0F / 640.0F, 63.0F / 512.0F), new Vector4i(-1), ANIMATED_S);
   }

   private void renderAmberWatermark() {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      String player = BotHud.player() == null ? "—" : NameProtectComponent.m_997(BotHud.player());
      String fps = Integer.toString(f_11537.getFps());
      String ping = BotHud.player() == null || !BotHud.hasConnection()
         ? "—" : Integer.toString(BotHud.latency());
      float brandEnd = 53.0F + Math.max(54.0F, AimbotComponent5.m_4847(font, "SKADI", 18));
      float fpsEnd = brandEnd + Math.max(47.0F, AimbotComponent5.m_4847(font, fps, 15) + 20.0F);
      float pingEnd = fpsEnd + Math.max(43.0F, AimbotComponent5.m_4847(font, ping, 15) + 20.0F);
      float width = pingEnd + Math.max(48.0F, AimbotComponent5.m_4847(font, player, 13) + 20.0F);
      float x = this.m_3998();
      float y = this.m_3993();
      this.m_4012(width);
      this.m_4007(49.0F);
      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.Style.AMBER.drawPanel(x, y, width, 49.0F, 0.0F, false);
         ArrowsUtils2.m_5199(x + 8.0F, y + 7.0F, 35.0F, 35.0F, 3.0F, 0xFF292720);
         drawAnimatedLogo(x + 8.0F, y + 7.0F, 35.0F, 3.0F);
         ArrowsUtils2.m_5186(font, "SKADI", x + 50.0F, y + 8.0F, 18, HudAppearance.AMBER_TEXT);
         ArrowsUtils2.m_5186(font, "RECODE", x + 50.0F, y + 29.0F, 10, HudAppearance.AMBER_MUTED);
         drawAmberMetric(font, x + brandEnd, y, "FPS", fps, 15);
         drawAmberMetric(font, x + fpsEnd, y, "MS", ping, 15);
         drawAmberMetric(font, x + pingEnd, y, "PLAYER", player, 13);
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   private static void drawAmberMetric(ScreenComponent5 font, float x, float y, String label, String value, int size) {
      ArrowsUtils2.m_5199(x, y + 8.0F, 1.0F, 33.0F, 0.0F, HudAppearance.AMBER_TRACK);
      ArrowsUtils2.m_5186(font, label, x + 9.0F, y + 9.0F, 10, HudAppearance.AMBER_ACCENT);
      ArrowsUtils2.m_5186(font, value, x + 9.0F, y + 24.0F, size, HudAppearance.AMBER_TEXT);
   }

   private void renderVoltWatermark() {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      String brand = "skadi";
      String fps = Integer.toString(f_11537.getFps());
      String ping = BotHud.player() == null || !BotHud.hasConnection()
         ? "—" : Integer.toString(BotHud.latency());
      String player = BotHud.player() == null ? "—" : NameProtectComponent.m_997(BotHud.player());
      float height = HudAppearance.VOLT_CHIP;
      float gap = 3.0F;
      float brandWidth = 20.0F + AimbotComponent5.m_4847(font, brand, VOLT_VALUE);
      // Reserve three digits so the strip does not twitch while FPS changes.
      float fpsValue = Math.max(AimbotComponent5.m_4847(font, "000", VOLT_VALUE), AimbotComponent5.m_4847(font, fps, VOLT_VALUE));
      float fpsWidth = 22.0F + fpsValue + AimbotComponent5.m_4847(font, "fps", VOLT_UNIT);
      float pingValue = Math.max(AimbotComponent5.m_4847(font, "00", VOLT_VALUE), AimbotComponent5.m_4847(font, ping, VOLT_VALUE));
      float pingWidth = 22.0F + pingValue + AimbotComponent5.m_4847(font, "ms", VOLT_UNIT);
      float playerWidth = 29.0F + AimbotComponent5.m_4847(font, player, VOLT_VALUE);
      float width = brandWidth + fpsWidth + pingWidth + playerWidth + gap * 3.0F;
      float x = this.m_3998();
      float y = this.m_3993();
      float center = y + height * 0.5F;
      this.m_4012(width);
      this.m_4007(height);
      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         float left = x;
         ArrowsUtils2.m_5199(left, y, brandWidth, height, HudAppearance.VOLT_RADIUS + 2.0F, HudAppearance.VOLT_ACCENT);
         ArrowsUtils2.m_5186(font, brand, left + 10.0F, HudAppearance.voltTextY(center, VOLT_VALUE), VOLT_VALUE, HudAppearance.VOLT_INK);
         left += brandWidth + gap;
         drawVoltMetric(font, left, y, fpsWidth, fps, fpsValue, "fps");
         left += fpsWidth + gap;
         drawVoltMetric(font, left, y, pingWidth, ping, pingValue, "ms");
         left += pingWidth + gap;
         HudAppearance.drawVoltChip(left, y, playerWidth, height, 1.0F);
         ArrowsUtils2.m_5199(left + 10.0F, center - 2.5F, 5.0F, 5.0F, 2.5F, HudAppearance.VOLT_ACCENT);
         ArrowsUtils2.m_5186(font, player, left + 19.0F, HudAppearance.voltTextY(center, VOLT_VALUE), VOLT_VALUE, HudAppearance.VOLT_TEXT);
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   private static void drawVoltMetric(ScreenComponent5 font, float x, float y, float width, String value, float valueSlot, String unit) {
      float height = HudAppearance.VOLT_CHIP;
      float center = y + height * 0.5F;
      HudAppearance.drawVoltChip(x, y, width, height, 1.0F);
      float valueWidth = AimbotComponent5.m_4847(font, value, VOLT_VALUE);
      // Right-align digits inside their slot so the unit stays put.
      ArrowsUtils2.m_5186(font, value, x + 10.0F + valueSlot - valueWidth, HudAppearance.voltTextY(center, VOLT_VALUE), VOLT_VALUE,
         HudAppearance.VOLT_TEXT);
      ArrowsUtils2.m_5186(font, unit, x + 13.0F + valueSlot, HudAppearance.voltTextY(center, VOLT_UNIT) + 0.5F, VOLT_UNIT,
         HudAppearance.VOLT_MUTED);
   }

   private void renderNebulaWatermark() {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      String fps = Integer.toString(f_11537.getFps());
      String ping = BotHud.player() == null || !BotHud.hasConnection()
         ? "—" : Integer.toString(BotHud.latency());
      String player = BotHud.player() == null ? "—" : NameProtectComponent.m_997(BotHud.player());
      float height = 34.0F;
      float logo = 24.0F;
      float separator = 17.0F;
      float brandWidth = Math.max(AimbotComponent5.m_4847(font, "SKADI", 14), AimbotComponent5.m_4847(font, "recode", 9));
      // Reserve digit slots so the panel does not twitch while the numbers change.
      float fpsValue = Math.max(AimbotComponent5.m_4847(font, "000", NEBULA_VALUE), AimbotComponent5.m_4847(font, fps, NEBULA_VALUE));
      float fpsWidth = 10.0F + fpsValue + 3.0F + AimbotComponent5.m_4847(font, "fps", NEBULA_UNIT);
      float pingValue = Math.max(AimbotComponent5.m_4847(font, "00", NEBULA_VALUE), AimbotComponent5.m_4847(font, ping, NEBULA_VALUE));
      float pingWidth = 10.0F + pingValue + 3.0F + AimbotComponent5.m_4847(font, "ms", NEBULA_UNIT);
      float playerWidth = 10.0F + AimbotComponent5.m_4847(font, player, NEBULA_VALUE);
      float width = 5.0F + logo + 8.0F + brandWidth + separator * 3.0F + fpsWidth + pingWidth + playerWidth + 11.0F;
      float x = this.m_3998();
      float y = this.m_3993();
      float center = y + height * 0.5F;
      this.m_4012(width);
      this.m_4007(height);
      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         HudAppearance.drawNebula(x, y, width, height, 10.0F, 1.0F);
         float logoX = x + 5.0F;
         float logoY = y + (height - logo) * 0.5F;
         ArrowsUtils2.m_5199(logoX, logoY, logo, logo, 7.0F, 0x55000000);
         drawAnimatedLogo(logoX + 2.0F, logoY + 2.0F, logo - 4.0F, 5.0F);
         float cursor = logoX + logo + 8.0F;
         ArrowsUtils2.m_5186(font, "SKADI", cursor, y + 5.0F, 14, HudAppearance.nebulaPrimary());
         ArrowsUtils2.m_5186(font, "recode", cursor, y + 20.0F, 9, HudAppearance.NEBULA_MUTED);
         cursor += brandWidth;
         cursor = drawNebulaSeparator(cursor, y, height, separator);
         drawNebulaMetric(font, cursor, center, fps, fpsValue, "fps", 0.0F);
         cursor = drawNebulaSeparator(cursor + fpsWidth, y, height, separator);
         drawNebulaMetric(font, cursor, center, ping, pingValue, "ms", 0.5F);
         cursor = drawNebulaSeparator(cursor + pingWidth, y, height, separator);
         ArrowsUtils2.m_5199(cursor, center - 2.0F, 4.0F, 4.0F, 2.0F, HudAppearance.nebulaSecondary());
         ArrowsUtils2.m_5186(font, player, cursor + 10.0F, HudAppearance.voltTextY(center, NEBULA_VALUE), NEBULA_VALUE,
            HudAppearance.NEBULA_TEXT);
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   private static float drawNebulaSeparator(float x, float y, float height, float width) {
      ArrowsUtils2.m_5199(x + width * 0.5F - 0.5F, y + 9.0F, 1.0F, height - 18.0F, 0.0F, HudAppearance.NEBULA_TRACK);
      return x + width;
   }

   private static void drawNebulaMetric(ScreenComponent5 font, float x, float center, String value, float valueSlot, String unit,
                                        float tone) {
      ArrowsUtils2.m_5199(x, center - 2.0F, 4.0F, 4.0F, 2.0F, HudAppearance.nebulaBlend(tone));
      float valueWidth = AimbotComponent5.m_4847(font, value, NEBULA_VALUE);
      // Right-align digits inside their slot so the unit stays put.
      ArrowsUtils2.m_5186(font, value, x + 10.0F + valueSlot - valueWidth, HudAppearance.voltTextY(center, NEBULA_VALUE), NEBULA_VALUE,
         HudAppearance.NEBULA_TEXT);
      ArrowsUtils2.m_5186(font, unit, x + 13.0F + valueSlot, HudAppearance.voltTextY(center, NEBULA_UNIT) + 0.5F, NEBULA_UNIT,
         HudAppearance.NEBULA_MUTED);
   }

   private void renderPrismWatermark(Hud hud) {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      TextureComponent metrics = font.m_7383();
      String title = "SKADI RECODE";
      String name = BotHud.player() == null ? "" : BotHud.player().getGameProfile().name();
      String fps = Integer.toString(f_11537.getFps());
      String ping = BotHud.player() != null && (BotHud.viewingBot() || f_11537.getCurrentServer() != null) && BotHud.hasConnection()
         ? Integer.toString(BotHud.latency()) : "—";

      float nameWidth = metrics.m_2157(NameProtectComponent.m_988(name), PRISM_NAME_SIZE, 0.0F);
      float titleWidth = metrics.m_2157(title, PRISM_TITLE_SIZE, 0.0F);
      float fpsWidth = metrics.m_2157(fps, PRISM_VALUE_SIZE, 0.0F);
      float pingWidth = metrics.m_2157(ping, PRISM_VALUE_SIZE, 0.0F);
      float fpsGroup = 28.0F + fpsWidth + metrics.m_2157("FPS", PRISM_UNIT_SIZE, 0.0F);
      float pingGroup = 28.0F + pingWidth + metrics.m_2157("MS", PRISM_UNIT_SIZE, 0.0F);
      float contentWidth = Math.max(158.0F, Math.max(titleWidth + 14.0F + nameWidth, 2.0F * Math.max(fpsGroup, pingGroup)));
      float contentInset = 61.0F;
      float width = contentInset + contentWidth + 13.0F;
      float height = 58.0F;
      this.m_4012(width);
      this.m_4007(height);

      float x = this.m_3998();
      float y = this.m_3993();
      float contentX = x + contentInset;
      float middleX = contentX + contentWidth / 2.0F;
      int highlight = HudAppearance.highlight();
      boolean glass = LootTrackerComponent.m_7743();
      float blur = glass || hud.m_6185().m_8768() ? 5.5F : 0.0F;

      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         boolean custom = HudAppearance.drawShader(x, y, width, height, 10.0F, 1.0F);
         if (!custom) {
            if (!glass && hud.m_6157().m_8768()) {
               ArrowsUtils2.m_5211(x, y, width, height, 10.0F, ThemeEditor.m_3820(ThemeColorRole.WINDOW_SHADOW));
            }
            ArrowsUtils2.drawWatermarkGlass(x, y, width, height, blur, new Vector4f(14.0F, 6.0F, 14.0F, 6.0F), highlight);
         }
         drawPrismIcon(0, x + 7.0F, y + 13.5F, 31.0F, custom ? HudAppearance.TEXT : HudAppearance.BADGE_ICON);

         ArrowsUtils2.m_5186(font, title, contentX, y + 8.0F, PRISM_TITLE_SIZE, HudAppearance.TEXT);
         ArrowsUtils2.m_5186(font, name, contentX + contentWidth - nameWidth, y + 11.0F, PRISM_NAME_SIZE, HudAppearance.SECONDARY_TEXT);
         ArrowsUtils2.m_5199(contentX, y + 29.0F, contentWidth, 1.0F, 0.0F, 0x48BBD1EE);
         ArrowsUtils2.m_5199(middleX, y + 36.0F, 1.0F, 15.0F, 0.0F, 0x48BBD1EE);
         drawPrismMetric(font, contentX, y, fps, fpsWidth, "FPS", 1, highlight);
         drawPrismMetric(font, middleX + 10.0F, y, ping, pingWidth, "MS", 2, highlight);
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   private static void drawPrismMetric(ScreenComponent5 font, float x, float y, String value, float valueWidth,
                                       String unit, int icon, int highlight) {
      drawPrismIcon(icon, x, y + 35.5F, 15.0F, highlight);
      ArrowsUtils2.m_5186(font, value, x + 20.0F, y + 35.5F, PRISM_VALUE_SIZE, HudAppearance.TEXT);
      ArrowsUtils2.m_5186(font, unit, x + 24.0F + valueWidth, y + 40.0F, PRISM_UNIT_SIZE, HudAppearance.SECONDARY_TEXT);
   }

   private static void drawPrismIcon(int cell, float x, float y, float size, int color) {
      // Three 64-pixel cells with a half-texel inset to keep atlas filtering inside the selected cell.
      Vector4f uv = new Vector4f((cell * 64.0F + 0.5F) / 192.0F, 0.5F / 64.0F, 63.0F / 192.0F, 63.0F / 64.0F);
      ArrowsUtils2.m_5184(x, y, size, size, new Vector4f(), uv, new Vector4i(color), PRISM_ICONS);
   }

   private void renderCompactMetric(ScreenComponent5 font, TextureComponent metrics, float x, float y,
                                    String value, String unit, int accent, int text, int secondary) {
      ArrowsUtils2.m_5199(x + 8.0F, y + 17.0F, 4.0F, 4.0F, 2.0F, accent);
      ArrowsUtils2.m_5186(font, value, x + 17.0F, y + 11.0F, 13, text);
      ArrowsUtils2.m_5186(font, unit, x + 21.0F + metrics.m_2157(value, 13.0F, 0.0F), y + 13.0F, 10, secondary);
   }

   @Override
   public boolean m_1340(float var1, float var2, int var3) {
      if (var3 == 1 && this.m_4011() && AimAssistUtils2.m_2697(var1, var2, this.m_3998(), this.m_3993(), this.m_1757(), this.m_1758())) {
         this.settingsMenu.m_9060(var1, var2);
         return true;
      }
      return this.settingsMenu.m_9070(var1, var2, var3);
   }

   private void m_1341() {
      int var1 = f_11537.getFps();
      if (this.f_1486.isEmpty()) {
         this.f_1486 = Integer.toString(var1);
         this.m_1336(this.f_1486);
         this.f_1484.m_9281(this.m_1337());
      } else {
         this.f_1487 = !this.f_1486.equals(Integer.toString(var1)) ? var1 : -1;
      }

      if (!this.m_1335() && this.f_1487 >= 0) {
         String var2 = Integer.toString(this.f_1487);
         this.f_1487 = -1;
         this.m_1338(var2);
      }

      this.f_1484.m_9283(this.m_1337());
   }

   private static final class aGgsZIm1HUDTBk04 {
      public String f_1479;
      public String f_1480;
      public long f_1481;
      public static final float f_1482 = 1.9E8F;

      public aGgsZIm1HUDTBk04(char var1) {
         this.f_1479 = Character.toString(var1);
         this.f_1480 = this.f_1479;
         this.f_1481 = 0L;
      }

      public float m_1331(long var1) {
         return this.f_1481 == 0L ? 1.0F : Math.clamp((float)(var1 - this.f_1481) / f_1482, 0.0F, 1.0F);
      }

      public void m_1332(char var1, long var2) {
         String var4 = Character.toString(var1);
         if (!this.f_1480.equals(var4)) {
            this.f_1479 = this.f_1480;
            this.f_1480 = var4;
            this.f_1481 = var2;
         }
      }
   }
}
