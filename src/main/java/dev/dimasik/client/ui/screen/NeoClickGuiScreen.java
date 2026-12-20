package dev.dimasik.client.ui.screen;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.KeybindMode;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.misc.ClientSounds;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.BooleanSetting;
import dev.dimasik.client.module.render.EntityESP;
import dev.dimasik.client.system.world.EntityComponent3;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.ModeSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.PositionSetting;
import dev.dimasik.client.module.render.TargetESP;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.StringSetting;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.hud.HudAppearance;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.BooleanSettingControl;
import dev.dimasik.client.system.ui.CheckboxSettingControl;
import dev.dimasik.client.system.render.GuiRenderer3;
import dev.dimasik.client.system.ui.ClickGuiComponent;
import dev.dimasik.client.system.ui.ClickGuiHologram;
import dev.dimasik.client.system.ui.ClickGuiUtils;
import dev.dimasik.client.system.visual.ColorSettingControl;
import dev.dimasik.client.system.ui.IntegerSettingControl;
import dev.dimasik.client.system.ui.ModeSettingControl;
import dev.dimasik.client.system.ui.MouseButtonNames;
import dev.dimasik.client.system.inventory.ItemUtils;
import dev.dimasik.client.system.ui.PositionSettingControl;
import dev.dimasik.client.system.ui.ScreenComponent;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ScreenUtils;
import dev.dimasik.client.system.ui.SettingControl;
import dev.dimasik.client.system.ui.StringSettingControl;
import dev.dimasik.client.system.graphics.skadi.TargetEspPreview;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.CosmeticComponent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import com.mojang.blaze3d.textures.FilterMode;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;
import org.joml.Vector4i;

/**
 * Новый ClickGUI: плотный трёхколоночный интерфейс.
 * Рельс категорий -> список модулей -> инспектор настроек, снизу статус-строка.
 * Рисуется в собственной системе координат 1020x650 и масштабируется под экран.
 */
public final class NeoClickGuiScreen extends Screen implements MinecraftContext, ClickGuiHost {

   /* ---------------- геометрия макета (единицы макета, не пиксели) ---------------- */
   private static final float W = 1020.0F;
   private static final float H = 650.0F;
   private static final float TOP_H = 50.0F;
   private static final float STATUS_H = 26.0F;
   private static final float RAIL_W = 196.0F;
   private static final float INSP_W = 300.0F;
   private static final float LIST_X = RAIL_W;
   private static final float LIST_W = W - RAIL_W - INSP_W;
   private static final float INSP_X = W - INSP_W;
   private static final float BODY_Y = TOP_H;
   private static final float BODY_H = H - TOP_H - STATUS_H;
   private static final float LIST_HEAD_H = 34.0F;
   private static final float ROW_H = 31.0F;
   private static final float RAIL_ITEM_H = 30.0F;
   private static final float RAIL_FOOT_H = 46.0F;
   private static final float SCROLL_STEP = 62.0F;
   /** Ширина правого блока верхней панели (конфиг + переключатель стиля) + отступы. */
   private static final float TOP_RIGHT_W = 248.0F;
   /** Классическое меню кладёт содержимое на guiY + 74 и режет его по guiHeight - 108. */
   private static final float HOST_TOP_PAD = 74.0F;
   /** Корпус для панелей: верх поднят так, что guiY + 74 совпадает с началом рабочей области. */
   private static final float HOST_GUI_Y = BODY_Y - HOST_TOP_PAD;
   private static final float HOST_GUI_H = H - HOST_GUI_Y;
   /** Косметика считает свои отступы от собственной шапки — её корпус сдвинут отдельно. */
   private static final float COSMETIC_GUI_Y = 42.0F;
   private static final float COSMETIC_GUI_H = 598.0F;
   /** Своя колонка категорий косметики справа от рельса меню (рельс остаётся для навигации). */
   private static final float COSMETIC_SIDEBAR_W = 164.0F;
   /** Всплывающая карточка профиля над подвалом рельса. */
   private static final float PROF_W = 352.0F;
   private static final float PROF_H = 376.0F;

   /* ---------------- палитра (см. спецификацию макета) ---------------- */
   private static final int BG_TOP = 0xFF0E1014;
   private static final int BG_BOTTOM = 0xFF08090B;
   private static final int RAIL_BG = 0x38000000;
   private static final int STATUS_BG = 0x4D000000;
   private static final int BORDER = 0x16FFFFFF;
   private static final int LINE = 0x0EFFFFFF;
   private static final int LINE_2 = 0x1AFFFFFF;
   private static final int T0 = 0xFFEDEFF2;
   private static final int T1 = 0xFF99A0AB;
   private static final int T2 = 0xFF5B616C;
   private static final int T3 = 0xFF454A54;
   private static final int T4 = 0xFF33373F;
   private static final int ROW_HOVER = 0x09FFFFFF;
   private static final int ROW_SELECTED = 0x0EFFFFFF;
   private static final int TRACK_OFF = 0x14FFFFFF;

   private static final String[] RAIL_GROUPS = {"ГЛАВНОЕ", "ОБЩЕЕ", "ПРОЧЕЕ"};
   private static final String[] RAIL_GROUPS_EN = {"MAIN", "GENERAL", "OTHER"};
   /** Индекс группы для каждой категории в порядке Category.values(). */
   private static final int[] CATEGORY_GROUP = {0, 0, 1, 1, 2, 2, 2, 2, 2};

   /* ---------------- состояние ---------------- */
   private static final float SEARCH_W = 210.0F;
   private static final float SEARCH_H = 22.0F;
   private static Category lastCategory = Category.RENDER;

   private final Map<Module, Map<Setting<?>, SettingControl<?>>> controls = new HashMap<>();
   private final Map<String, Float> animations = new HashMap<>();
   private final List<Module> visible = new ArrayList<>();

   private Category category = lastCategory;
   private Module selected;
   private int filter;
   private String query = "";
   private boolean searchFocused;
   private boolean searchSelected;

   private float listScroll;
   private float listTarget;
   private float listMax;
   private float inspectorScroll;
   private float inspectorTarget;
   private float inspectorMax;

   private float originX;
   private float originY;
   private float scale = 1.0F;
   private float mouseX;
   private float mouseY;

   /** Модуль, для которого сейчас ждём клавишу или кнопку мыши. */
   private Module binding;
   /* плашки BIND и MODE в инспекторе: по ним кликают */
   private float bindTagX;
   private float bindTagW;
   private float modeTagX;
   private float modeTagW;
   private float bindTagY;

   private SliderSetting dragged;
   private float dragTrackX;
   private float dragTrackW;

   /* всплывающая карточка профиля (масштаб, язык, стиль, шейдер) */
   private boolean profileOpen;
   private boolean profileScaleDrag;
   private float profileScaleTrackX;
   private float profileScaleTrackW;

   /* встроенные панели AutoBuy / Cosmetics / Themes / Bots */
   private GuiRenderer3 autoBuyPanel;
   private CosmeticComponent cosmeticsPanel;
   private boolean showingTargetPreview;
   private ThemeEditor themePanel;
   private final EntityComponent3 espEditor = new EntityComponent3(this);

   @Override
   public void openEntityEsp1Editor(EntityESP module) {
      this.searchFocused = false;
      this.profileOpen = false;
      this.espEditor.m_1961(module);
   }

   private boolean hoverEspBack() {
      return hover(this.originX + 16, this.originY + 16, 138, 32);
   }
   private BotsPanel botsPanel;
   private BaseFinderPanel baseFinderPanel;
   private GuiGraphicsExtractor extractor;
   /** Прокрутка встроенной панели: 0 — верх, отрицательные значения — ниже. */
   private float panelScroll;
   private float panelTarget;
   private float panelContentH;

   /* анимация открытия / закрытия */
   private static final float OPEN_MS = 560.0F;
   private static final float CLOSE_MS = 260.0F;
   /** Задержки появления секций окна: верхняя панель, рельс, список, инспектор, статус. */
   private static final float[] SECTION_DELAY_MS = {40.0F, 90.0F, 150.0F, 210.0F, 260.0F};
   private static final float SECTION_MS = 300.0F;
   private static final int SEC_TOP = 0;
   private static final int SEC_RAIL = 1;
   private static final int SEC_LIST = 2;
   private static final int SEC_INSPECTOR = 3;
   private static final int SEC_STATUS = 4;

   private long openedAt = System.nanoTime();
   private long closingAt;
   private boolean closing;
   /** Следующий кадр — последний: окно снимается в текстуру, закрытие доигрывает {@link ClickGuiHologram}. */
   private boolean leavingHologram;
   /** Общая прозрачность окна в текущем кадре — секции умножают на неё свою. */
   private float windowAlpha = 1.0F;
   private long lastFrame = System.nanoTime();
   private float frameDelta = 1.0F / 60.0F;
   private boolean opened;

   public NeoClickGuiScreen() {
      super(Component.literal("Skadi"));
   }

   /* ================================================================== */
   /*                             жизненный цикл                          */
   /* ================================================================== */

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   @Override
   protected void extractPanorama(GuiGraphicsExtractor extractor, float partial) {
   }

   @Override
   protected void extractMenuBackground(GuiGraphicsExtractor extractor, int x, int y, int w, int h) {
   }

   /**
    * Меню рисуется сразу, а ванильное размытие — позже, перед отложенными элементами: вместе с миром
    * оно размывало бы и само меню, как только в кадре появляется живой экран бота или превью.
    */
   @Override
   protected void extractBlurredBackground(GuiGraphicsExtractor extractor) {
   }

   @Override
   protected void init() {
      if (!this.opened) {
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.OPEN);
         this.openedAt = System.nanoTime();
         ClickGuiHologram.get().clear();
      }
      this.opened = true;
      this.closing = false;
      this.leavingHologram = false;
      this.searchFocused = false;
      this.searchSelected = false;
      this.query = "";
      this.binding = null;
      this.dragged = null;
      this.profileOpen = false;
      this.profileScaleDrag = false;
      this.resetPanelScroll();
      if (this.category == Category.THEMES) {
         this.themes().m_3836();
      }
      this.rebuildVisible();
   }

   /**
    * Если меню остаётся в мире или выбрана анимация закрытия, экран снимается сразу, а дальше живёт его снимок
    * ({@link ClickGuiHologram}): управление возвращается игроку, не дожидаясь конца анимации.
    * Иначе первый вызов запускает анимацию закрытия, сам экран снимается, когда она доиграет.
    * Повторный вызов во время анимации (например, второй ESC) закрывает сразу.
    */
   @Override
   public void onClose() {
      if (this.closing) {
         this.finishClose();
         return;
      }
      if (!this.opened) {
         this.finishClose();
         return;
      }
      ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.CLOSE);
      this.closing = true;
      // Если окно закрывают посреди появления, сворачиваем его из текущего состояния, а не с полного.
      float shown = clamp((float) elapsedMs(this.openedAt) / OPEN_MS, 0.0F, 1.0F);
      this.closingAt = System.nanoTime() - (long) ((1.0F - shown) * CLOSE_MS * 1.0E6F);
      // Едва появившееся окно снимать незачем: в мире остался бы полупрозрачный обрывок.
      boolean snapshot = ClickGuiComponent.keepInWorld()
         || ClickGuiComponent.closeAnimation() != ClickGuiComponent.CloseAnimation.NONE;
      this.leavingHologram = snapshot && shown > 0.5F && !this.espEditor.m_1957()
         && ClickGuiHologram.get().available();
      this.releaseInput();
   }

   @Override
   public void removed() {
      this.hideTargetPreview();
      if (this.botsPanel != null) {
         this.botsPanel.preview().release();
      }
      this.espEditor.m_1965();
      // Экран могли заменить другим без onClose — следующее открытие снова проиграет анимацию.
      this.opened = false;
      this.closing = false;
      this.leavingHologram = false;
      super.removed();
   }

   private void finishClose() {
      this.closing = false;
      this.opened = false;
      this.releaseInput();
      super.onClose();
   }

   public GuiGraphicsExtractor getFrameContext() {
      return this.extractor;
   }

   private void releaseInput() {
      this.searchFocused = false;
      this.searchSelected = false;
      this.binding = null;
      this.dragged = null;
      this.profileOpen = false;
      this.profileScaleDrag = false;
      if (this.themePanel != null) {
         this.themePanel.m_3825(false);
         this.themePanel.m_3860(false);
      }
      if (this.botsPanel != null) {
         this.botsPanel.clearFocus();
      }
      if (this.baseFinderPanel != null) this.baseFinderPanel.clearFocus();
      if (this.autoBuyPanel != null) {
         this.autoBuyPanel.finishEditing();
      }
      if (this.cosmeticsPanel != null) {
         this.cosmeticsPanel.m_2192();
      }
      lastCategory = this.category;
      this.hideTargetPreview();
   }

   /* ================================================================== */
   /*                              отрисовка                              */
   /* ================================================================== */

   @Override
   public void extractRenderState(GuiGraphicsExtractor extractor, int mx, int my, float partial) {
      float closeT = this.closing && !this.leavingHologram ? clamp((float) elapsedMs(this.closingAt) / CLOSE_MS, 0.0F, 1.0F) : 0.0F;
      if (this.closing && closeT >= 1.0F) {
         this.finishClose();
         return;
      }

      this.extractor = extractor;
      this.updateClock();
      if (!this.panelActive() && !this.espEditor.m_1957()) {
         this.rebuildVisible();
      }
      if (this.botsPanel != null && !this.closing) {
         // До первой отрисовки меню: мир бота рендерится в свою текстуру отдельными проходами.
         this.botsPanel.preview().beginFrame(this.category == Category.BOTS && this.panelActive(),
            this.category == Category.COSMETICS || this.espEditor.m_1957());
      }
      this.updateLayout();

      AimbotComponent5.m_4814(new Matrix4f());
      AimbotComponent5.m_4830();
      AimbotComponent5.m_4844();

      float openT = clamp((float) elapsedMs(this.openedAt) / OPEN_MS, 0.0F, 1.0F);
      float closeE = easeInCubic(closeT);
      // Открытие: быстрое проявление + пружинящий масштаб с лёгким перелётом.
      float appear = easeOut(clamp(openT * 2.2F, 0.0F, 1.0F)) * (1.0F - closeE);
      float popScale = (0.86F + 0.14F * easeOutBack(openT)) * (1.0F - 0.07F * closeE);
      float screenW = f_11537.getWindow().getScreenWidth();
      float screenH = f_11537.getWindow().getScreenHeight();
      this.drawBackdrop(screenW, screenH, appear);

      Vector2f raw = AimAssistUtils2.m_2693(mx, my);
      float centerX = this.originX + W / 2.0F;
      float centerY = this.originY + H / 2.0F;
      this.mouseX = centerX + (raw.x - centerX) / this.scale;
      this.mouseY = centerY + (raw.y - centerY) / this.scale;

      this.listScroll += (this.listTarget - this.listScroll) * Math.min(1.0F, this.frameDelta * 18.0F);
      this.inspectorScroll += (this.inspectorTarget - this.inspectorScroll) * Math.min(1.0F, this.frameDelta * 18.0F);
      this.panelScroll += (this.panelTarget - this.panelScroll) * Math.min(1.0F, this.frameDelta * 18.0F);

      float previousAlpha = AimbotComponent5.m_4821();
      float drawScale = this.scale * popScale;
      this.windowAlpha = previousAlpha * appear;
      AimbotComponent5.m_4864(this.windowAlpha);
      AimAssistUtils2.m_2692(this.originX, this.originY, W, H, drawScale);
      float lift = 26.0F * (1.0F - easeOut(openT)) + 16.0F * closeE;
      this.drawWindow(lift, openT, closeE);
      if (this.leavingHologram) {
         this.captureHologram(lift, openT, drawScale);
      }
      AimAssistUtils2.m_2694(this.originX, this.originY, W, H, drawScale);
      AimbotComponent5.m_4864(previousAlpha);
      this.windowAlpha = 1.0F;
      if (this.leavingHologram) {
         this.finishClose();
      }
   }

   /** Тот же кадр окна ещё раз, но в текстуру: на экране и в мире он совпадает пиксель в пиксель. */
   private void captureHologram(float lift, float openT, float drawScale) {
      ClickGuiHologram hologram = ClickGuiHologram.get();
      hologram.beginCapture();
      boolean captured = false;
      try {
         this.drawWindow(lift, openT, 0.0F);
         captured = true;
      } finally {
         if (!captured) {
            hologram.clear();
         }
      }
      // Запас по краям — под тень окна.
      float margin = 40.0F * drawScale;
      float halfW = W / 2.0F * drawScale + margin;
      float halfH = H / 2.0F * drawScale + margin;
      // Стекло бьётся от курсора, но не от самой кромки: иначе почти все осколки уйдут в одну сторону.
      float focusX = clamp((this.mouseX - this.originX) / W, 0.15F, 0.85F);
      float focusY = clamp((this.mouseY - this.originY) / H, 0.15F, 0.85F);
      hologram.endCapture(new ClickGuiHologram.Shot(this.originX + W / 2.0F - halfW,
            this.originY + H / 2.0F + lift * drawScale - halfH, halfW * 2.0F, halfH * 2.0F, margin, 14.0F * drawScale,
            focusX, focusY, veilColor(), accent()),
         ClickGuiComponent.closeAnimation(), ClickGuiComponent.keepInWorld());
   }

   /**
    * Прогресс появления отдельной секции окна (0..1): секции выезжают каскадом
    * после того, как корпус уже раскрылся.
    */
   private float sectionReveal(int section) {
      float t = ((float) elapsedMs(this.openedAt) - SECTION_DELAY_MS[section]) / SECTION_MS;
      return easeOut(clamp(t, 0.0F, 1.0F));
   }

   /** Ставит прозорость секции и возвращает её вертикальное смещение. */
   private float beginSection(int section, float shift) {
      float reveal = this.sectionReveal(section);
      AimbotComponent5.m_4864(this.windowAlpha * reveal);
      return shift + 12.0F * (1.0F - reveal);
   }

   private void endSection() {
      AimbotComponent5.m_4864(this.windowAlpha);
   }

   /**
    * Акцентный ореол вокруг корпуса: вспыхивает на открытии и коротко на закрытии.
    * Плюс полоса блика, которая один раз пробегает по стеклу корпуса.
    */
   private void drawOpenFx(float x, float y, float openT, float closeE) {
      int accent = accent();
      float flash = (float) Math.sin(Math.PI * clamp(openT * 1.15F, 0.0F, 1.0F)) * 0.55F
         + (float) Math.sin(Math.PI * closeE) * 0.35F;
      if (flash > 0.01F) {
         float grow = 10.0F + 18.0F * openT;
         AimbotComponent5.m_4859(x - grow, y - grow, W + grow * 2.0F, H + grow * 2.0F, 46.0F, alpha(accent, flash * 0.5F));
         AimbotComponent5.m_4854(x, y, W, H, 1.0F, 14.0F, alpha(accent, flash));
      }

      float sweepT = clamp(((float) elapsedMs(this.openedAt) - 120.0F) / 520.0F, 0.0F, 1.0F);
      if (sweepT > 0.0F && sweepT < 1.0F && closeE <= 0.0F) {
         float sweepW = 90.0F;
         float sweepX = x - sweepW + (W + sweepW * 2.0F) * easeInOut(sweepT);
         float strength = (float) Math.sin(Math.PI * sweepT);
         AimbotComponent5.m_4860(x, y, W, H);
         AimbotComponent5.m_4859(sweepX, y - 20.0F, sweepW, H + 40.0F, 40.0F, alpha(0xFFFFFFFF, strength * 0.07F));
         AimbotComponent5.m_4859(sweepX + sweepW * 0.35F, y - 20.0F, sweepW * 0.3F, H + 40.0F, 18.0F,
            alpha(accent, strength * 0.16F));
         AimbotComponent5.m_4828();
      }
   }

   private void drawWindow(float lift, float openT, float closeE) {
      float x = this.originX;
      float y = this.originY + lift;

      // Тень рисуем вжатой внутрь окна: ядро блюра остаётся под корпусом,
      // наружу выходит только мягкий ореол, без тёмной полосы по нижней кромке.
      if (ClickGuiComponent.backgroundShader() == ClickGuiComponent.SHADER_GLASS) {
         // Корпус сам становится жидким стеклом: сквозь него видно преломлённый мир,
         // а всё содержимое меню ложится сверху. Кромку и блик рисует шейдер.
         if (ClickGuiHologram.capturing()) {
            // В снимке за окном пусто и преломлять нечего: мир будет виден сквозь саму плоскость.
            AimbotComponent5.m_4817(x, y, W, H, 14.0F, 0xB80B0D12);
            AimbotComponent5.m_4854(x, y, W, H, 1.0F, 14.0F, LINE_2);
         } else {
            drawGlassSlab(x, y, W, H, 14.0F);
         }
      } else {
         AimbotComponent5.m_4859(x + 16.0F, y + 18.0F, W - 32.0F, H - 26.0F, 30.0F, 0x8C000000);
         AimbotComponent5.m_4869(x, y, W, H, new Vector4f(14.0F), new Vector4i(BG_BOTTOM, BG_TOP, BG_BOTTOM, BG_TOP));
         if (ClickGuiComponent.backgroundShader() >= ClickGuiComponent.SHADER_WAVES) {
            ArrowsUtils2.drawMenuPattern(x, y, W, H, 14.0F,
               ClickGuiComponent.backgroundShader() == ClickGuiComponent.SHADER_TOPO, accent());
            ArrowsUtils2.flushHudBatch();
         } else if (ClickGuiComponent.backgroundShader() == ClickGuiComponent.SHADER_NEBULA) {
            // Небула из HUD становится фоном корпуса: аврора под рельсом, списком и текстом.
            ArrowsUtils2.drawNebulaPanel(x, y, W, H, 14.0F, false,
               HudAppearance.nebulaPrimary(), HudAppearance.nebulaSecondary());
            ArrowsUtils2.flushHudBatch();
         } else {
            AimbotComponent5.m_4854(x, y, W, H, 1.0F, 14.0F, BORDER);
         }
      }

      this.drawOpenFx(x, y, openT, closeE);
      if (this.espEditor.m_1957()) {
         AimbotComponent5.m_4817(x + 16, y + 16, 138, 32, 8, this.hoverEspBack() ? 0x36FFFFFF : 0x18FFFFFF);
         text(font(), ClickGuiUtils.m_804("<  Назад", "<  Back"), x + 30, y + 32, 12, T0);
         text(font(), "Entity ESP", x + 30, y + 74, 14, T0);
         this.espEditor.m_1948();
         this.espEditor.m_1969(this.extractor, this.mouseX, this.mouseY, f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true));
         return;
      }

      float shift = y - this.originY;
      this.drawTopBar(this.beginSection(SEC_TOP, shift));
      this.drawRail(this.beginSection(SEC_RAIL, shift));
      if (isPanelCategory(this.category) && this.query.isEmpty()) {
         this.drawPanel(this.beginSection(SEC_LIST, shift));
      } else {
         this.drawList(this.beginSection(SEC_LIST, shift));
         this.drawInspector(this.beginSection(SEC_INSPECTOR, shift));
      }
      this.drawStatus(this.beginSection(SEC_STATUS, shift));
      this.endSection();
      if (this.botsPanel != null && !this.leavingHologram) {
         this.botsPanel.preview().render(this.extractor, x + W, y, H, !this.closing);
      }
      if (this.profileOpen) {
         this.drawProfile(shift);
      }
   }

   /**
    * Вуаль за окном меню. Для стекла она лёгкая, чтобы мир за стеклянным корпусом оставался виден,
    * в остальных режимах — обычная тёмная.
    */
   private void drawBackdrop(float screenW, float screenH, float appear) {
      AimbotComponent5.m_4817(0.0F, 0.0F, screenW, screenH, 0.0F, alpha(veilColor(), appear));
   }

   private static int veilColor() {
      return ClickGuiComponent.backgroundShader() == ClickGuiComponent.SHADER_GLASS ? 0x4D040508 : 0xC0040508;
   }

   /** Пластина жидкого стекла: размытие, преломление по фаске, хроматика и блик кромки. */
   private static void drawGlassSlab(float x, float y, float w, float h, float radius) {
      ArrowsUtils2.drawLiquidGlass(x, y, w, h, radius, 14.0F, 22.0F, Math.min(26.0F, Math.min(w, h) * 0.2F), 70.0F,
         0xFF0B0D12);
      ArrowsUtils2.flushHudBatch();
   }

   /* ---------------------------- верхняя панель ---------------------------- */

   private void drawTopBar(float shift) {
      float y = this.originY + shift;
      int accent = accent();

      fill(0.0F, shift + TOP_H - 1.0F, W, 1.0F, 0.0F, LINE);
      fill(RAIL_W - 1.0F, shift, 1.0F, TOP_H, 0.0F, LINE);

      // логотип
      float markX = this.originX + 16.0F;
      float markY = y + 14.0F;
      AimbotComponent5.m_4859(markX, markY, 22.0F, 22.0F, 12.0F, alpha(accent, 0.5F));
      AimbotComponent5.m_4817(markX, markY, 22.0F, 22.0F, 6.0F, accent);
      textCentered(font(), "S", markX + 11.0F, markY + 11.0F, 12.0F, 0xFF06080A);
      text(font(), "SKADI", this.originX + 46.0F, y + 25.0F, 11.5F, T0);
      float versionX = this.originX + 46.0F + width(font(), "SKADI", 11.5F) + 8.0F;
      AimbotComponent5.m_4854(versionX, y + 19.0F, 24.0F, 13.0F, 1.0F, 4.0F, LINE_2);
      textCentered(font(), "2.4", versionX + 12.0F, y + 25.5F, 9.0F, T2);

      // поиск
      float searchX = this.originX + RAIL_W + 14.0F;
      float searchW = SEARCH_W;
      float searchY = y + 14.0F;
      boolean searchHover = hover(searchX, searchY, searchW, SEARCH_H);
      AimbotComponent5.m_4817(searchX, searchY, searchW, SEARCH_H, 6.0F, this.searchFocused ? alpha(accent, 0.07F) : 0x09FFFFFF);
      AimbotComponent5.m_4854(searchX, searchY, searchW, SEARCH_H, 1.0F, 6.0F,
         this.searchFocused ? alpha(accent, 0.45F) : (searchHover ? LINE_2 : LINE));
      textCentered(icons(), "a", searchX + 9.0F, searchY + 11.0F, 9.0F, T2);

      String placeholder = ClickGuiUtils.m_804("Найти модуль, настройку или бинд…", "Search a module, setting or bind…");
      String value = this.query.isEmpty() && !this.searchFocused ? placeholder : this.query;
      int valueColor = this.query.isEmpty() ? T2 : T0;
      String shown = clip(value, searchW - 70.0F, 11.0F);
      float shownW = width(font(), shown, 11.0F);
      if (this.searchFocused && this.searchSelected && !this.query.isEmpty()) {
         AimbotComponent5.m_4817(searchX + 16.0F, searchY + 4.0F, shownW + 4.0F, SEARCH_H - 8.0F, 3.0F, alpha(accent, 0.55F));
         valueColor = 0xFFFFFFFF;
      }
      text(font(), shown, searchX + 18.0F, searchY + 11.0F, 11.0F, valueColor);
      if (this.searchFocused && !this.searchSelected && (System.currentTimeMillis() / 500L) % 2L == 0L) {
         float caret = searchX + 18.0F + (this.query.isEmpty() ? 0.0F : shownW) + 1.0F;
         fill(caret - this.originX, shift + 18.0F, 1.0F, 14.0F, 0.0F, accent);
      }
      float kbdW = width(font(), "CTRL F", 8.0F) + 10.0F;
      AimbotComponent5.m_4854(searchX + searchW - kbdW - 6.0F, searchY + 4.5F, kbdW, 13.0F, 1.0F, 4.0F, LINE_2);
      textCentered(font(), "CTRL F", searchX + searchW - kbdW / 2.0F - 6.0F, searchY + 11.0F, 8.0F, T2);

      // правый угол: точка акцента, конфиг, кнопка стиля
      float styleW = 96.0F;
      float styleX = this.originX + W - 12.0F - styleW;
      boolean styleHover = hover(styleX, y + 12.0F, styleW, 26.0F);
      AimbotComponent5.m_4817(styleX, y + 12.0F, styleW, 26.0F, 7.0F, styleHover ? 0x0DFFFFFF : 0x05FFFFFF);
      AimbotComponent5.m_4854(styleX, y + 12.0F, styleW, 26.0F, 1.0F, 7.0F, styleHover ? LINE_2 : LINE);
      textCentered(font(), ClickGuiUtils.m_804("Стиль меню", "Menu style"), styleX + styleW / 2.0F, y + 25.0F, 11.0F,
         styleHover ? T0 : T1);

      float configX = styleX - 8.0F - 118.0F;
      AimbotComponent5.m_4854(configX, y + 12.0F, 118.0F, 26.0F, 1.0F, 7.0F, LINE);
      text(font(), "config", configX + 10.0F, y + 25.0F, 11.0F, T1);
      textRight(font(), configName(), configX + 108.0F, y + 25.0F, 10.5F, accent);
   }

   /* ---------------------------- рельс категорий ---------------------------- */

   private void drawRail(float shift) {
      fill(0.0F, shift + TOP_H, RAIL_W, BODY_H, 0.0F, RAIL_BG);
      fill(RAIL_W - 1.0F, shift + TOP_H, 1.0F, BODY_H, 0.0F, LINE);

      int accent = accent();
      Category[] categories = Category.values();
      float y = TOP_H + 12.0F;
      int group = -1;

      for (int i = 0; i < categories.length; i++) {
         Category item = categories[i];
         int itemGroup = CATEGORY_GROUP[Math.min(i, CATEGORY_GROUP.length - 1)];
         if (itemGroup != group) {
            group = itemGroup;
            if (i > 0) {
               y += 12.0F;
            }
            text(font(), ClickGuiUtils.m_804(RAIL_GROUPS[group], RAIL_GROUPS_EN[group]),
               this.originX + 16.0F, this.originY + shift + y + 5.0F, 9.0F, 0xFF4B505A);
            y += 16.0F;
         }

         float itemX = this.originX + 8.0F;
         float itemY = this.originY + shift + y;
         float itemW = RAIL_W - 16.0F;
         boolean active = item == this.category;
         boolean hovered = hover(itemX, itemY, itemW, RAIL_ITEM_H);
         float glow = this.animate("rail:" + item.name(), active ? 1.0F : (hovered ? 0.45F : 0.0F));

         if (glow > 0.01F) {
            AimbotComponent5.m_4817(itemX, itemY, itemW, RAIL_ITEM_H, 7.0F,
               alpha(active ? accent : 0xFFFFFFFF, glow * (active ? 0.14F : 0.06F)));
         }
         if (active) {
            AimbotComponent5.m_4859(itemX - 8.0F, itemY + 7.0F, 2.0F, RAIL_ITEM_H - 14.0F, 7.0F, alpha(accent, 0.8F));
            AimbotComponent5.m_4817(itemX - 8.0F, itemY + 7.0F, 2.0F, RAIL_ITEM_H - 14.0F, 1.0F, accent);
         }

         int labelColor = active ? 0xFFFFFFFF : (hovered ? T0 : T1);
         textCentered(icons(), item.m_8688(), itemX + 18.0F, itemY + RAIL_ITEM_H / 2.0F, 13.0F, active ? accent : labelColor);
         text(font(), item.m_8687(), itemX + 31.0F, itemY + RAIL_ITEM_H / 2.0F, 12.5F, labelColor);

         int total = countModules(item, false);
         if (total > 0) {
            textRight(font(), countModules(item, true) + "/" + total, itemX + itemW - 9.0F,
               itemY + RAIL_ITEM_H / 2.0F, 9.5F, active ? accent : T3);
         }
         y += RAIL_ITEM_H;
      }

      // подвал рельса: игрок (открывает карточку профиля)
      float footY = this.originY + shift + TOP_H + BODY_H - RAIL_FOOT_H;
      fill(0.0F, shift + TOP_H + BODY_H - RAIL_FOOT_H, RAIL_W - 1.0F, 1.0F, 0.0F, LINE);
      boolean footHover = hover(this.originX, footY, RAIL_W - 1.0F, RAIL_FOOT_H);
      if (footHover || this.profileOpen) {
         AimbotComponent5.m_4817(this.originX + 6.0F, footY + 6.0F, RAIL_W - 13.0F, RAIL_FOOT_H - 12.0F, 7.0F,
            this.profileOpen ? alpha(accent, 0.12F) : 0x08FFFFFF);
      }
      this.drawPlayerFace(this.originX + 12.0F, footY + 10.0F, 26.0F);
      text(font(), clip(playerName(), 108.0F, 11.5F), this.originX + 46.0F, footY + 19.0F, 11.5F, T0);
      text(font(), ClickGuiUtils.m_804("Профиль", "Profile"), this.originX + 46.0F, footY + 31.0F, 9.5F, T2);
      textCentered(font(), "⋯", this.originX + RAIL_W - 18.0F, footY + 24.0F, 14.0F,
         (footHover || this.profileOpen) ? accent : T3);
   }

   /* ---------------------------- список модулей ---------------------------- */

   private void drawList(float shift) {
      int accent = accent();

      float headY = this.originY + shift + BODY_Y;
      fill(LIST_X, shift + BODY_Y + LIST_HEAD_H - 1.0F, LIST_W, 1.0F, 0.0F, LINE);

      String title = this.query.isEmpty() ? this.category.m_8687().toUpperCase(Locale.ROOT)
         : ClickGuiUtils.m_804("ПОИСК", "SEARCH");
      text(font(), title, this.originX + LIST_X + 16.0F, headY + LIST_HEAD_H / 2.0F, 11.0F, T0);
      float titleW = width(font(), title, 11.0F);
      text(font(), countModules(this.category, true) + " / " + countModules(this.category, false),
         this.originX + LIST_X + 26.0F + titleW, headY + LIST_HEAD_H / 2.0F, 10.0F, T2);

      String[] filters = {
         ClickGuiUtils.m_804("Все", "All"),
         ClickGuiUtils.m_804("Активные", "Active"),
         ClickGuiUtils.m_804("Избранное", "Starred")
      };
      float segW = 0.0F;
      for (String f : filters) {
         segW += width(font(), f, 10.5F) + 18.0F;
      }
      float segX = this.originX + LIST_X + LIST_W - 16.0F - segW;
      AimbotComponent5.m_4854(segX, headY + 8.0F, segW, 18.0F, 1.0F, 6.0F, LINE);
      float cursor = segX;
      for (int i = 0; i < filters.length; i++) {
         float w = width(font(), filters[i], 10.5F) + 18.0F;
         boolean on = this.filter == i;
         boolean hovered = hover(cursor, headY + 8.0F, w, 18.0F);
         if (on) {
            AimbotComponent5.m_4817(cursor, headY + 8.0F, w, 18.0F, 6.0F, accent);
         } else if (hovered) {
            AimbotComponent5.m_4817(cursor, headY + 8.0F, w, 18.0F, 6.0F, 0x0AFFFFFF);
         }
         textCentered(font(), filters[i], cursor + w / 2.0F, headY + 17.0F, 10.5F,
            on ? 0xFF06080A : (hovered ? T0 : T2));
         cursor += w;
      }

      float viewY = BODY_Y + LIST_HEAD_H;
      float viewH = BODY_H - LIST_HEAD_H;
      this.listMax = Math.max(0.0F, this.visible.size() * ROW_H + 12.0F - viewH);
      this.listTarget = clamp(this.listTarget, 0.0F, this.listMax);

      if (this.visible.isEmpty()) {
         textCentered(font(), ClickGuiUtils.m_804("Здесь пусто", "Nothing here"),
            this.originX + LIST_X + LIST_W / 2.0F, this.originY + shift + viewY + viewH / 2.0F - 8.0F, 12.0F, T2);
         textCentered(font(),
            ClickGuiUtils.m_804("Этот раздел живёт в классическом меню", "This section lives in the classic menu"),
            this.originX + LIST_X + LIST_W / 2.0F, this.originY + shift + viewY + viewH / 2.0F + 8.0F, 10.5F, T3);
         return;
      }

      AimbotComponent5.m_4860(this.originX + LIST_X, this.originY + shift + viewY, LIST_W, viewH);
      float top = this.originY + shift + viewY;
      for (int i = 0; i < this.visible.size(); i++) {
         float rowY = entryY(top, i);
         if (rowY + entryHeight() > top && rowY < top + viewH) {
            Module module = this.visible.get(i);
            this.drawRow(module, rowY, accent);
         }
      }
      AimbotComponent5.m_4828();

      if (this.listMax > 0.5F) {
         float trackH = viewH - 16.0F;
         float thumbH = Math.max(28.0F, trackH * (viewH / (viewH + this.listMax)));
         float thumbY = this.originY + shift + viewY + 8.0F + (trackH - thumbH) * (this.listScroll / this.listMax);
         AimbotComponent5.m_4817(this.originX + LIST_X + LIST_W - 5.0F, thumbY, 2.0F, thumbH, 1.0F, 0x1FFFFFFF);
      }
   }

   private float entryX(int i) {
      return this.originX + LIST_X;
   }

   private float entryY(float top, int i) {
      return top + 4 - this.listScroll + i * ROW_H;
   }

   private static float entryHeight() {
      return ROW_H;
   }

   private void drawRow(Module module, float rowY, int accent) {
      float rowX = this.originX + LIST_X;
      boolean hovered = hover(rowX, rowY, LIST_W, ROW_H);
      boolean chosen = module == this.selected;
      boolean on = module.m_776();
      float enable = this.animate("row:" + module.m_793(), on ? 1.0F : 0.0F);

      if (chosen) {
         fillAbsolute(rowX, rowY, LIST_W, ROW_H, 0.0F, ROW_SELECTED);
         AimbotComponent5.m_4817(rowX, rowY, 2.0F, ROW_H, 1.0F, accent);
      } else if (hovered) {
         fillAbsolute(rowX, rowY, LIST_W, ROW_H, 0.0F, ROW_HOVER);
      }
      AimbotComponent5.m_4817(rowX + 16.0F, rowY, LIST_W - 30.0F, 1.0F, 0.0F, 0x09FFFFFF);

      boolean star = module.m_786();
      textCentered(icons(), "F", rowX + 22.0F, rowY + ROW_H / 2.0F, 10.0F,
         star ? accent : (hovered ? T2 : T4));

      String name = module.m_793();
      float nameX = rowX + 32.0F;
      text(font(), name, nameX, rowY + ROW_H / 2.0F, 12.5F, mix(T1, 0xFFFFFFFF, enable));

      float toggleX = rowX + LIST_W - 14.0F - 26.0F;
      String bind = module == this.binding ? "..." : bindName(module);
      float descX = nameX + width(font(), name, 12.5F) + 10.0F;
      float descLimit = toggleX - 12.0F - descX - (bind.isEmpty() ? 0.0F : width(font(), bind, 9.5F) + 10.0F);
      String description = this.query.isEmpty() ? module.m_794()
         : module.m_785().m_8687() + " · " + module.m_794();
      if (descLimit > 24.0F) {
         text(font(), clip(ClickGuiUtils.m_801(description), descLimit, 11.0F), descX, rowY + ROW_H / 2.0F, 11.0F, 0xFF4A4F59);
      }
      if (!bind.isEmpty()) {
         textRight(font(), bind, toggleX - 12.0F, rowY + ROW_H / 2.0F, 9.5F,
            module == this.binding ? accent : (hovered ? T2 : 0xFF3F444D));
      }
      this.drawToggle(toggleX, rowY + (ROW_H - 14.0F) / 2.0F, enable, accent);
   }

   /* ---------------------------- инспектор ---------------------------- */

   private void drawInspector(float shift) {
      int accent = accent();
      fill(INSP_X, shift + BODY_Y, 1.0F, BODY_H, 0.0F, LINE);

      Module module = this.selected;
      if (module == null) {
         textCentered(font(), ClickGuiUtils.m_804("Выберите модуль", "Pick a module"),
            this.originX + INSP_X + INSP_W / 2.0F, this.originY + shift + BODY_Y + BODY_H / 2.0F, 12.0F, T2);
         return;
      }

      float x = this.originX + INSP_X;
      float y = this.originY + shift + BODY_Y;
      float enable = this.animate("insp:" + module.m_793(), module.m_776() ? 1.0F : 0.0F);

      text(font(), module.m_793(), x + 16.0F, y + 24.0F, 14.0F, T0);
      this.drawToggle(x + INSP_W - 16.0F - 26.0F, y + 17.0F, enable, accent);

      float descY = y + 44.0F;
      for (String line : wrap(ClickGuiUtils.m_801(module.m_794()), INSP_W - 32.0F, 11.5F)) {
         text(font(), line, x + 16.0F, descY, 11.5F, T2);
         descY += 15.0F;
      }

      float tagY = descY + 6.0F;
      float tagX = x + 16.0F;
      String bind = module == this.binding ? "..." : bindName(module);
      this.bindTagX = tagX;
      this.bindTagY = tagY - 7.0F;
      tagX = this.drawTag(tagX, tagY, "BIND", bind.isEmpty() ? ClickGuiUtils.m_804("не задан", "unbound") : bind);
      this.bindTagW = tagX - 6.0F - this.bindTagX;
      this.modeTagX = tagX;
      tagX = this.drawTag(tagX, tagY, "MODE", module.m_779().m_1371().m_5840());
      this.modeTagW = tagX - 6.0F - this.modeTagX;

      tagY += 20.0F;
      tagX = this.drawTag(x + 16.0F, tagY, "CAT", module.m_785().m_8687().toUpperCase(Locale.ROOT));
      this.drawTag(tagX, tagY, "★", module.m_786()
         ? ClickGuiUtils.m_804("в избранном", "starred") : ClickGuiUtils.m_804("обычный", "plain"));

      float headBottom = tagY + 20.0F;
      fill(INSP_X, headBottom - this.originY - shift, INSP_W, 1.0F, 0.0F, LINE);

      float viewY = headBottom + 1.0F;
      float viewH = this.originY + shift + BODY_Y + BODY_H - viewY;
      AimbotComponent5.m_4860(x, viewY, INSP_W, viewH);
      float cursor = viewY + 6.0F - this.inspectorScroll;
      cursor = this.drawGroupLabel(x, cursor, ClickGuiUtils.m_804("НАСТРОЙКИ", "SETTINGS"));
      float startedAt = cursor;

      for (Setting<?> setting : module.m_784()) {
         if (!setting.m_8766().getAsBoolean()) {
            continue;
         }
         cursor = this.drawSetting(module, setting, x, cursor, accent);
      }

      if (cursor - startedAt < 2.0F) {
         text(font(), ClickGuiUtils.m_804("У модуля нет настроек", "This module has no settings"),
            x + 16.0F, cursor + 10.0F, 11.0F, T3);
         cursor += 24.0F;
      }
      AimbotComponent5.m_4828();

      if (this.showingTargetPreview) {
         float panelX = this.originX + W + CosmeticComponent.PREVIEW_GAP;
         float panelY = this.originY + shift + COSMETIC_GUI_Y;
         CosmeticComponent.drawPreviewFrame(panelX, panelY, COSMETIC_GUI_H);
         TargetEspPreview.get().submit(this.extractor, panelX, panelY + CosmeticComponent.PREVIEW_HEADER,
            CosmeticComponent.PREVIEW_WIDTH, COSMETIC_GUI_H - CosmeticComponent.PREVIEW_HEADER,
            88.0F, f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(false));
      }

      this.inspectorMax = Math.max(0.0F, cursor + this.inspectorScroll - viewY - viewH + 14.0F);
      this.inspectorTarget = clamp(this.inspectorTarget, 0.0F, this.inspectorMax);
   }

   private float drawTag(float x, float y, String key, String value) {
      float w = width(font(), key, 9.5F) + width(font(), value, 9.5F) + 17.0F;
      AimbotComponent5.m_4854(x, y - 7.0F, w, 15.0F, 1.0F, 5.0F, LINE_2);
      text(font(), key, x + 6.0F, y, 9.5F, T3);
      text(font(), value, x + 11.0F + width(font(), key, 9.5F), y, 9.5F, T1);
      return x + w + 6.0F;
   }

   private float drawGroupLabel(float x, float y, String label) {
      text(font(), label, x + 16.0F, y + 10.0F, 9.0F, T3);
      float lineX = x + 24.0F + width(font(), label, 9.0F);
      AimbotComponent5.m_4817(lineX, y + 10.0F, x + INSP_W - 16.0F - lineX, 1.0F, 0.0F, LINE);
      return y + 24.0F;
   }

   private float drawSetting(Module module, Setting<?> setting, float x, float y, int accent) {
      String label = ClickGuiUtils.m_801(setting.m_8764());
      float left = x + 16.0F;
      float innerW = INSP_W - 32.0F;

      if (setting instanceof CheckboxSetting checkbox) {
         boolean hovered = hover(left, y, innerW, 24.0F);
         if (hovered) {
            AimbotComponent5.m_4817(left - 6.0F, y, innerW + 12.0F, 24.0F, 6.0F, 0x07FFFFFF);
         }
         text(font(), clip(label, innerW - 40.0F, 12.0F), left, y + 12.0F, 12.0F, checkbox.m_8768() ? T0 : T1);
         this.drawToggle(left + innerW - 26.0F, y + 5.0F,
            this.animate("set:" + module.m_793() + label, checkbox.m_8768() ? 1.0F : 0.0F), accent);
         return y + 28.0F;
      }

      if (setting instanceof SliderSetting slider) {
         float min = slider.m_824();
         float max = slider.m_813();
         float value = slider.m_8768();
         float progress = max - min <= 0.0F ? 0.0F : clamp((value - min) / (max - min), 0.0F, 1.0F);
         text(font(), clip(label, innerW - 70.0F, 12.0F), left, y + 8.0F, 12.0F, T1);
         textRight(font(), formatNumber(value, slider.m_817()), left + innerW, y + 8.0F, 11.0F, T0);
         float trackY = y + 20.0F;
         AimbotComponent5.m_4817(left, trackY, innerW, 3.0F, 1.5F, TRACK_OFF);
         AimbotComponent5.m_4817(left, trackY, Math.max(3.0F, innerW * progress), 3.0F, 1.5F, accent);
         float knobX = left + innerW * progress;
         AimbotComponent5.m_4859(knobX - 4.5F, trackY - 3.0F, 9.0F, 9.0F, 7.0F, alpha(accent, 0.35F));
         AimbotComponent5.m_4817(knobX - 4.5F, trackY - 3.0F, 9.0F, 9.0F, 4.5F, 0xFFFFFFFF);
         text(font(), formatNumber(min, slider.m_817()), left, trackY + 12.0F, 8.5F, 0xFF3B4048);
         textRight(font(), formatNumber(max, slider.m_817()), left + innerW, trackY + 12.0F, 8.5F, 0xFF3B4048);
         return y + 42.0F;
      }

      if (setting instanceof ItemListSetting list) {
         text(font(), label, left, y + 8.0F, 12.0F, T1);
         float cursor = y + 20.0F;
         for (ModuleEntry entry : list.m_8768()) {
            boolean checked = entry.m_1187();
            boolean hovered = hover(left - 6.0F, cursor, innerW + 12.0F, 20.0F);
            if (hovered) {
               AimbotComponent5.m_4817(left - 6.0F, cursor, innerW + 12.0F, 20.0F, 6.0F, 0x07FFFFFF);
            }
            AimbotComponent5.m_4817(left, cursor + 3.5F, 13.0F, 13.0F, 4.0F, checked ? accent : 0x00000000);
            AimbotComponent5.m_4854(left, cursor + 3.5F, 13.0F, 13.0F, 1.0F, 4.0F,
               checked ? accent : (hovered ? 0x4DFFFFFF : 0x29FFFFFF));
            if (checked) {
               textCentered(icons(), "g", left + 6.5F, cursor + 10.0F, 8.0F, 0xFF07090B);
            }
            text(font(), clip(ClickGuiUtils.m_801(entry.m_1181()), innerW - 24.0F, 12.0F),
               left + 21.0F, cursor + 10.0F, 12.0F, checked ? T0 : T1);
            cursor += 20.0F;
         }
         return cursor + 8.0F;
      }

      if (setting instanceof MultiChoiceSetting choice) {
         text(font(), label, left, y + 8.0F, 12.0F, T1);
         float cursorX = left;
         float cursorY = y + 18.0F;
         for (ModuleEntry entry : choice.m_8768()) {
            String name = ClickGuiUtils.m_801(entry.m_1181());
            float w = width(font(), name, 11.0F) + 20.0F;
            if (cursorX + w > left + innerW && cursorX > left) {
               cursorX = left;
               cursorY += 26.0F;
            }
            boolean on = choice.m_7568(entry.m_1181());
            boolean hovered = hover(cursorX, cursorY, w, 22.0F);
            if (on) {
               AimbotComponent5.m_4817(cursorX, cursorY, w, 22.0F, 6.0F, accent);
            } else {
               AimbotComponent5.m_4854(cursorX, cursorY, w, 22.0F, 1.0F, 6.0F, hovered ? LINE_2 : LINE);
            }
            textCentered(font(), name, cursorX + w / 2.0F, cursorY + 11.0F, 11.0F,
               on ? 0xFF06080A : (hovered ? T0 : T2));
            cursorX += w + 4.0F;
         }
         return cursorY + 30.0F;
      }

      // остальные типы отдаём штатным контролам клиента
      SettingControl<?> control = this.control(module, setting);
      if (control == null) {
         return y;
      }
      control.m_6138(left);
      control.m_6140(y);
      control.m_6143(innerW);
      control.m_6147().m_843(true);
      control.m_6147().m_848(0.0F, 1.0F, 14.0F, ScreenComponent.f_2285, this.frameDelta);
      control.m_701(this.mouseX, this.mouseY, this.frameDelta);
      return y + Math.max(20.0F, control.m_6139()) + 8.0F;
   }

   /* ---------------------------- статус-строка ---------------------------- */

   private void drawStatus(float shift) {
      float y = this.originY + shift + H - STATUS_H;
      // Vector4f задаёт радиусы по углам: x — левый верхний, y — левый нижний,
      // z — правый нижний, w — правый верхний. Низ повторяет скругление корпуса.
      AimbotComponent5.m_4869(this.originX, y, W, STATUS_H,
         new Vector4f(0.0F, 14.0F, 14.0F, 0.0F), new Vector4i(STATUS_BG));
      fill(0.0F, shift + H - STATUS_H, W, 1.0F, 0.0F, LINE);

      int accent = accent();
      AimbotComponent5.m_4859(this.originX + 14.0F, y + STATUS_H / 2.0F - 2.5F, 5.0F, 5.0F, 7.0F, alpha(accent, 0.9F));
      AimbotComponent5.m_4817(this.originX + 14.0F, y + STATUS_H / 2.0F - 2.5F, 5.0F, 5.0F, 2.5F, accent);

      int total = 0;
      int on = 0;
      for (Module module : DimasikClient.m_9057().m_9049().m_2801()) {
         total++;
         if (module.m_776()) {
            on++;
         }
      }
      String left = ClickGuiUtils.m_804("модулей ", "modules ") + on + "/" + total;
      text(font(), left, this.originX + 27.0F, y + STATUS_H / 2.0F, 9.5F, T2);

      String hint = this.binding == null
         ? ClickGuiUtils.m_804("ESC — закрыть · колесо по модулю — бинд", "ESC — close · middle-click a module to bind")
         : ClickGuiUtils.m_804("Нажмите клавишу или кнопку мыши · DEL — убрать · ESC — отмена",
            "Press a key or mouse button · DEL — clear · ESC — cancel");
      textRight(font(), hint, this.originX + W - 14.0F, y + STATUS_H / 2.0F, 9.5F, T2);
   }

   /* ---------------------------- карточка профиля ---------------------------- */

   public void openStyleMenu() {
      this.searchFocused = false;
      this.profileOpen = true;
   }

   private float profileX() {
      return this.originX + 12.0F;
   }

   private float profileTop(float shift) {
      float footerTop = this.originY + shift + TOP_H + BODY_H - RAIL_FOOT_H;
      return footerTop - PROF_H - 8.0F;
   }

   /** Профиль игрока со всеми настройками меню: масштаб, язык, стиль и фоновый шейдер. */
   private void drawProfile(float shift) {
      int accent = accent();
      float cardX = this.profileX();
      float cardY = this.profileTop(shift);
      float left = cardX + 14.0F;
      float innerR = cardX + PROF_W - 14.0F;

      AimbotComponent5.m_4859(cardX + 8.0F, cardY + 12.0F, PROF_W - 16.0F, PROF_H - 16.0F, 26.0F, 0x99000000);
      if (ClickGuiComponent.backgroundShader() == ClickGuiComponent.SHADER_GLASS) {
         drawGlassSlab(cardX, cardY, PROF_W, PROF_H, 12.0F);
      } else {
         AimbotComponent5.m_4869(cardX, cardY, PROF_W, PROF_H, new Vector4f(12.0F),
            new Vector4i(0xFF121419, 0xFF171A20, 0xFF121419, 0xFF171A20));
         AimbotComponent5.m_4854(cardX, cardY, PROF_W, PROF_H, 1.0F, 12.0F, BORDER);
      }

      // шапка
      this.drawPlayerFace(cardX + 14.0F, cardY + 14.0F, 30.0F);
      text(font(), clip(playerName(), PROF_W - 96.0F, 13.0F), cardX + 52.0F, cardY + 25.0F, 13.0F, T0);
      text(font(), ClickGuiUtils.m_804("Профиль", "Profile"), cardX + 52.0F, cardY + 39.0F, 10.0F, T2);
      boolean closeHover = hover(innerR - 18.0F, cardY + 12.0F, 18.0F, 18.0F);
      textCentered(icons(), "9", innerR - 9.0F, cardY + 21.0F, 10.0F, closeHover ? T0 : T2);

      // UID
      text(font(), "UID", left, cardY + 60.0F, 11.0F, T2);
      textRight(font(), "—", innerR, cardY + 60.0F, 11.0F, T1);
      // подписка
      text(font(), ClickGuiUtils.m_804("Подписка", "Subscription"), left, cardY + 80.0F, 11.0F, T2);
      textRight(font(), ClickGuiUtils.m_804("Нет данных", "No data"), innerR, cardY + 80.0F, 11.0F, T1);

      // язык
      AimbotComponent5.m_4817(left, cardY + 92.0F, PROF_W - 28.0F, 1.0F, 0.0F, LINE);
      boolean langHover = hover(left - 6.0F, cardY + 96.0F, PROF_W - 16.0F, 22.0F);
      if (langHover) {
         AimbotComponent5.m_4817(left - 6.0F, cardY + 96.0F, PROF_W - 16.0F, 22.0F, 6.0F, 0x08FFFFFF);
      }
      text(font(), ClickGuiUtils.m_804("Язык", "Language"), left, cardY + 107.0F, 11.5F, langHover ? T0 : T1);
      String lang = ClickGuiComponent.m_5495() ? "English" : "Русский";
      textRight(font(), ">", innerR, cardY + 107.0F, 10.0F, T2);
      textRight(font(), lang, innerR - 12.0F, cardY + 107.0F, 11.0F, accent);

      // масштаб GUI
      AimbotComponent5.m_4817(left, cardY + 128.0F, PROF_W - 28.0F, 1.0F, 0.0F, LINE);
      text(font(), ClickGuiUtils.m_804("Масштаб GUI", "GUI scale"), left, cardY + 144.0F, 11.5F, T1);
      float scaleValue = this.profileScaleDrag ? scaleFromMouse(this.mouseX, left, PROF_W - 28.0F) : ClickGuiComponent.m_5487();
      textRight(font(), String.valueOf(Math.round(scaleValue * 100.0F)), innerR, cardY + 144.0F, 11.0F, T0);
      float trackW = PROF_W - 28.0F;
      float trackY = cardY + 160.0F;
      float progress = clamp((scaleValue - 0.7F) / 0.5F, 0.0F, 1.0F);
      AimbotComponent5.m_4817(left, trackY, trackW, 3.0F, 1.5F, TRACK_OFF);
      AimbotComponent5.m_4817(left, trackY, Math.max(3.0F, trackW * progress), 3.0F, 1.5F, accent);
      float knobX = left + trackW * progress;
      AimbotComponent5.m_4859(knobX - 5.0F, trackY - 3.5F, 10.0F, 10.0F, 7.0F, alpha(accent, 0.35F));
      AimbotComponent5.m_4817(knobX - 5.0F, trackY - 3.5F, 10.0F, 10.0F, 5.0F, 0xFFFFFFFF);

      // стиль меню
      AimbotComponent5.m_4817(left, cardY + 182.0F, PROF_W - 28.0F, 1.0F, 0.0F, LINE);
      text(font(), ClickGuiUtils.m_804("Стиль меню", "Menu style"), left, cardY + 196.0F, 11.5F, T1);

      ClickGuiComponent.Style[] styles = ClickGuiComponent.Style.values();
      float segW = (PROF_W - 28.0F - 12.0F) / styles.length;
      for (int i = 0; i < styles.length; i++) {
         float sx = left + i * (segW + 6.0F);
         boolean on = styles[i] == ClickGuiComponent.style();
         boolean h = hover(sx, cardY + 208.0F, segW, 22.0F);
         if (on) {
            AimbotComponent5.m_4817(sx, cardY + 208.0F, segW, 22.0F, 6.0F, accent);
         } else {
            AimbotComponent5.m_4854(sx, cardY + 208.0F, segW, 22.0F, 1.0F, 6.0F, h ? LINE_2 : LINE);
         }
         textCentered(font(), styles[i].label(), sx + segW / 2.0F, cardY + 219.0F, 10.5F, on ? 0xFF06080A : (h ? T0 : T2));
      }

      // фоновый шейдер
      text(font(), ClickGuiUtils.m_804("Шейдер фона", "Background shader"), left, cardY + 242.0F, 11.5F, T1);
      String[] shaders = {
         ClickGuiUtils.m_804("Без", "Off"),
         ClickGuiUtils.m_804("Небула", "Nebula"),
         ClickGuiUtils.m_804("Стекло", "Glass"),
         ClickGuiUtils.m_804("Волны", "Waves"),
         ClickGuiUtils.m_804("Рельеф", "Topo")
      };
      int shaderMode = ClickGuiComponent.backgroundShader();
      float shW = (PROF_W - 28.0F - 24.0F) / 5.0F;
      for (int i = 0; i <= ClickGuiComponent.SHADER_TOPO; i++) {
         float sx = left + i * (shW + 6.0F);
         boolean on = shaderMode == i;
         boolean h = hover(sx, cardY + 254.0F, shW, 24.0F);
         if (on) {
            AimbotComponent5.m_4817(sx, cardY + 254.0F, shW, 24.0F, 6.0F, accent);
         } else {
            AimbotComponent5.m_4854(sx, cardY + 254.0F, shW, 24.0F, 1.0F, 6.0F, h ? LINE_2 : LINE);
         }
         textCentered(font(), shaders[i], sx + shW / 2.0F, cardY + 266.0F, 10.0F, on ? 0xFF06080A : (h ? T0 : T2));
      }

      // анимация закрытия
      AimbotComponent5.m_4817(left, cardY + 290.0F, PROF_W - 28.0F, 1.0F, 0.0F, LINE);
      text(font(), ClickGuiUtils.m_804("Анимация закрытия", "Close animation"), left, cardY + 304.0F, 11.5F, T1);
      ClickGuiComponent.CloseAnimation[] closings = ClickGuiComponent.CloseAnimation.values();
      float clW = (PROF_W - 28.0F - 6.0F * (closings.length - 1)) / closings.length;
      for (int i = 0; i < closings.length; i++) {
         float sx = left + i * (clW + 6.0F);
         boolean on = closings[i] == ClickGuiComponent.closeAnimation();
         boolean h = hover(sx, cardY + 316.0F, clW, 22.0F);
         if (on) {
            AimbotComponent5.m_4817(sx, cardY + 316.0F, clW, 22.0F, 6.0F, accent);
         } else {
            AimbotComponent5.m_4854(sx, cardY + 316.0F, clW, 22.0F, 1.0F, 6.0F, h ? LINE_2 : LINE);
         }
         textCentered(font(), closings[i].label(), sx + clW / 2.0F, cardY + 327.0F, 10.5F, on ? 0xFF06080A : (h ? T0 : T2));
      }

      // меню в мире после закрытия
      boolean worldHover = hover(left - 6.0F, cardY + 345.0F, PROF_W - 16.0F, 22.0F);
      if (worldHover) {
         AimbotComponent5.m_4817(left - 6.0F, cardY + 345.0F, PROF_W - 16.0F, 22.0F, 6.0F, 0x08FFFFFF);
      }
      text(font(), ClickGuiUtils.m_804("Оставлять меню в мире", "Leave menu in the world"), left, cardY + 356.0F, 11.5F,
         worldHover ? T0 : T1);
      this.drawToggle(innerR - 26.0F, cardY + 349.0F,
         this.animate("prof:world", ClickGuiComponent.keepInWorld() ? 1.0F : 0.0F), accent);
   }

   private static float scaleFromMouse(float mouseX, float trackX, float trackW) {
      float progress = trackW <= 0.0F ? 0.0F : clamp((mouseX - trackX) / trackW, 0.0F, 1.0F);
      return 0.7F + progress * 0.5F;
   }

   private static void saveInterface() {
      DimasikClient.m_9057().m_9049().m_2802().m_8844().m_5559();
   }


   /* ================================================================== */
   /*            встроенные панели: AutoBuy / Cosmetics / Themes / Bots   */
   /* ================================================================== */

   private static boolean isPanelCategory(Category category) {
      return category == Category.AUTOBUY
         || category == Category.COSMETICS
         || category == Category.THEMES
         || category == Category.BOTS
         || category == Category.BASE_FINDER;
   }

   /** Панель занимает всю рабочую область справа от рельса — поиск её не затрагивает. */
   private boolean panelActive() {
      return isPanelCategory(this.category) && this.query.isEmpty();
   }

   private GuiRenderer3 autoBuy() {
      if (this.autoBuyPanel == null) {
         this.autoBuyPanel = new GuiRenderer3(this);
      }
      return this.autoBuyPanel;
   }

   private CosmeticComponent cosmetics() {
      if (this.cosmeticsPanel == null) {
         this.cosmeticsPanel = new CosmeticComponent(this);
         this.cosmeticsPanel.setDrawWindowChrome(false);
         this.cosmeticsPanel.setCompactSidebar(true);
      }
      return this.cosmeticsPanel;
   }

   private ThemeEditor themes() {
      if (this.themePanel == null) {
         this.themePanel = new ThemeEditor(this);
      }
      return this.themePanel;
   }

   private BotsPanel bots() {
      if (this.botsPanel == null) {
         this.botsPanel = new BotsPanel(DimasikClient.m_9057().m_9049().m_2801().getBots(), this::resetGuiScroll);
      }
      return this.botsPanel;
   }

   private BaseFinderPanel baseFinder() {
      if (this.baseFinderPanel == null) {
         this.baseFinderPanel = new BaseFinderPanel(DimasikClient.m_9057().m_9049().m_2801().getBaseFinder(), this);
      }
      return this.baseFinderPanel;
   }

   @Override
   public void openBaseFinder() {
      this.releaseInput();
      this.query = "";
      this.category = lastCategory = Category.BASE_FINDER;
      this.selected = null;
      this.resetPanelScroll();
   }

   void setBaseFinderScroll(float offset) {
      this.panelTarget = this.panelScroll = offset;
   }

   private void drawPanel(float shift) {
      GuiGraphicsExtractor frame = this.extractor;
      float scroll = this.panelScroll;
      switch (this.category) {
         case AUTOBUY -> {
            this.autoBuy().m_8088(frame, this.mouseX, this.mouseY, scroll);
            this.panelContentH = this.autoBuy().m_8095();
         }
         case COSMETICS -> {
            fill(RAIL_W + COSMETIC_SIDEBAR_W, shift + BODY_Y, 1.0F, BODY_H, 0.0F, LINE);
            this.cosmetics().m_2199(frame, this.mouseX, this.mouseY, scroll);
            this.panelContentH = this.cosmetics().m_2194();
         }
         case THEMES -> {
            this.themes().m_3829(frame, this.mouseX, this.mouseY, scroll);
            this.panelContentH = this.themes().m_3841();
            this.themes().m_3832(frame, this.mouseX, this.mouseY, scroll);
         }
         case BOTS -> {
            AimbotComponent5.m_4860(this.getModuleViewportX(), this.originY + BODY_Y, this.getModuleViewportWidth(), BODY_H);
            this.panelContentH = this.bots().render(this.getModuleViewportX() + 10.0F, this.originY + BODY_Y,
               this.getModuleViewportWidth() - 24.0F, BODY_H, scroll);
            AimbotComponent5.m_4828();
         }
         case BASE_FINDER -> this.panelContentH = baseFinder().render(this.getModuleViewportX() + 14, this.originY + BODY_Y + shift,
            this.getModuleViewportWidth() - 28, BODY_H, scroll, this.mouseX, this.mouseY);
         default -> this.panelContentH = 0.0F;
      }
      this.panelTarget = clamp(this.panelTarget, this.panelMinScroll(), 0.0F);
   }

   private float panelMinScroll() {
      float viewport = this.category == Category.COSMETICS ? this.cosmetics().m_2200() : BODY_H;
      return Math.min(0.0F, viewport - this.panelContentH);
   }

   private void resetPanelScroll() {
      this.panelScroll = 0.0F;
      this.panelTarget = 0.0F;
      this.panelContentH = 0.0F;
   }

   private boolean panelClick(int button) {
      return switch (this.category) {
         case AUTOBUY -> this.autoBuy().m_8062(this.mouseX, this.mouseY, button);
         case COSMETICS -> this.cosmetics().m_2189(this.mouseX, this.mouseY, button);
         case THEMES -> this.themes().m_3811(this.mouseX, this.mouseY, button);
         case BOTS -> this.bots().click(this.mouseX, this.mouseY, button);
         case BASE_FINDER -> this.baseFinder().click(this.mouseX, this.mouseY, button);
         default -> false;
      };
   }

   /* ---------------- ClickGuiHost: геометрия для встроенных панелей ---------------- */

   @Override
   public float getGuiX() {
      if (this.espEditor.m_1957()) return this.originX;
      // Косметика рисует свою колонку категорий — сдвигаем её корпус за рельс, чтобы не налезала на него.
      return this.originX + (this.category == Category.COSMETICS ? RAIL_W : 0.0F);
   }

   @Override
   public float getGuiY() {
      if (this.espEditor.m_1957()) return this.originY;
      return this.originY + (this.category == Category.COSMETICS ? COSMETIC_GUI_Y : HOST_GUI_Y);
   }

   @Override
   public float getGuiWidth() {
      if (this.espEditor.m_1957()) return W;
      return this.category == Category.COSMETICS ? W - RAIL_W : W;
   }

   @Override
   public float getGuiHeight() {
      if (this.espEditor.m_1957()) return H;
      return this.category == Category.COSMETICS ? COSMETIC_GUI_H : HOST_GUI_H;
   }

   @Override
   public float getSidebarWidth() {
      return this.category == Category.COSMETICS ? COSMETIC_SIDEBAR_W : LIST_X - 2.0F;
   }

   @Override
   public float getModuleViewportX() {
      return this.originX + LIST_X;
   }

   @Override
   public float getModuleViewportWidth() {
      return W - LIST_X;
   }

   @Override
   public float getModuleViewportHeight() {
      return BODY_H;
   }

   @Override
   public float getGuiScroll() {
      return this.panelScroll;
   }

   @Override
   public float getTextScale() {
      return this.scale;
   }

   @Override
   public float getGuiAlpha() {
      return 1.0F;
   }

   @Override
   public float getSidebarLabelAlpha() {
      return 1.0F;
   }

   @Override
   public float getLayoutOffset(int index) {
      return 0.0F;
   }

   @Override
   public float getLayoutContentAlpha(int index) {
      return 1.0F;
   }

   @Override
   public float getSearchOverlayAlpha() {
      return 0.0F;
   }

   @Override
   public boolean isUnderSearch(float x, float y, float width, float height) {
      return false;
   }

   @Override
   public void resetGuiScroll() {
      this.resetPanelScroll();
   }

   /* ================================================================== */
   /*                                 ввод                                */
   /* ================================================================== */

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.closing) {
         return true;
      }
      this.updateLayout();
      Vector2f raw = AimAssistUtils2.m_2693(event.x(), event.y());
      float centerX = this.originX + W / 2.0F;
      float centerY = this.originY + H / 2.0F;
      this.mouseX = centerX + (raw.x - centerX) / this.scale;
      this.mouseY = centerY + (raw.y - centerY) / this.scale;
      int button = event.button();

      if (this.espEditor.m_1957()) {
         if (button == 0 && (this.hoverEspBack() || !hover(this.originX, this.originY, W, H))) {
            this.espEditor.m_1965();
         } else {
            this.espEditor.m_1958(this.mouseX, this.mouseY, button);
         }
         return true;
      }
      if (this.binding != null) {
         // ЛКМ отменяет ожидание и работает как обычно, остальные кнопки мыши становятся биндом.
         if (button != 0) {
            this.applyBinding(button);
            return true;
         }
         this.binding = null;
      }
      if (this.showingTargetPreview && hover(this.originX + W + CosmeticComponent.PREVIEW_GAP,
            this.originY + COSMETIC_GUI_Y, CosmeticComponent.PREVIEW_WIDTH, COSMETIC_GUI_H)) {
         if (button == 0 && !this.profileOpen && this.mouseY >= this.originY + COSMETIC_GUI_Y + CosmeticComponent.PREVIEW_HEADER) {
            TargetEspPreview.get().beginDrag();
         }
         return true;
      }
      if (this.botsPanel != null && this.botsPanel.preview().click(this.mouseX, this.mouseY, button)) {
         return true;
      }
      if (!hover(this.originX, this.originY, W, H)) {
         this.onClose();
         return true;
      }
      if (this.profileOpen) {
         return this.clickProfileCard(button);
      }
      if (button == 0 && this.clickProfileToggle()) {
         return true;
      }
      if (button == 0 && (this.clickTopBar() || this.clickRail())) {
         return true;
      }
      if (this.panelActive()) {
         this.panelClick(button);
         return true;
      }
      if (button == 2 && this.clickBind()) {
         return true;
      }
      if (button != 0) {
         this.forwardClick(button);
         return true;
      }

      if (this.clickList() || this.clickInspector()) {
         return true;
      }
      this.forwardClick(button);
      return true;
   }

   private boolean clickTopBar() {
      float y = this.originY;
      float searchX = this.originX + RAIL_W + 14.0F;
      if (hover(searchX, y + 14.0F, SEARCH_W, SEARCH_H)) {
         if (this.baseFinderPanel != null) this.baseFinderPanel.clearFocus();
         this.searchFocused = true;
         this.searchSelected = false;
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.BUTTON);
         return true;
      }
      this.searchFocused = false;
      this.searchSelected = false;

      float styleW = 96.0F;
      float styleX = this.originX + W - 12.0F - styleW;
      if (hover(styleX, y + 12.0F, styleW, 26.0F)) {
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
         this.openStyleMenu();
         return true;
      }
      return false;
   }

   private boolean clickRail() {
      Category[] categories = Category.values();
      float y = TOP_H + 12.0F;
      int group = -1;
      for (int i = 0; i < categories.length; i++) {
         int itemGroup = CATEGORY_GROUP[Math.min(i, CATEGORY_GROUP.length - 1)];
         if (itemGroup != group) {
            group = itemGroup;
            if (i > 0) {
               y += 12.0F;
            }
            y += 16.0F;
         }
         if (hover(this.originX + 8.0F, this.originY + y, RAIL_W - 16.0F, RAIL_ITEM_H)) {
            if (categories[i] == Category.BASE_FINDER) {
               this.openBaseFinder();
               ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
               return true;
            }
            if (this.category != categories[i]) {
               if (this.baseFinderPanel != null) this.baseFinderPanel.clearFocus();
               if (this.botsPanel != null) {
                  this.botsPanel.clearFocus();
               }
               if (this.autoBuyPanel != null) {
                  this.autoBuyPanel.finishEditing();
               }
               this.category = categories[i];
               this.selected = null;
               this.listTarget = 0.0F;
               this.listScroll = 0.0F;
               this.inspectorTarget = 0.0F;
               this.inspectorScroll = 0.0F;
               this.resetPanelScroll();
               if (this.category == Category.THEMES) {
                  this.themes().m_3836();
               }
               ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
            }
            return true;
         }
         y += RAIL_ITEM_H;
      }
      return false;
   }

   private boolean clickList() {
      float headY = this.originY + BODY_Y;
      String[] filters = {
         ClickGuiUtils.m_804("Все", "All"),
         ClickGuiUtils.m_804("Активные", "Active"),
         ClickGuiUtils.m_804("Избранное", "Starred")
      };
      float segW = 0.0F;
      for (String f : filters) {
         segW += width(font(), f, 10.5F) + 18.0F;
      }
      float cursor = this.originX + LIST_X + LIST_W - 16.0F - segW;
      for (int i = 0; i < filters.length; i++) {
         float w = width(font(), filters[i], 10.5F) + 18.0F;
         if (hover(cursor, headY + 8.0F, w, 18.0F)) {
            this.filter = i;
            this.listTarget = 0.0F;
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
            return true;
         }
         cursor += w;
      }

      float viewY = this.originY + BODY_Y + LIST_HEAD_H;
      float viewH = BODY_H - LIST_HEAD_H;
      if (!hover(this.originX + LIST_X, viewY, LIST_W, viewH)) {
         return false;
      }
      float w = LIST_W;
      for (int i = 0; i < this.visible.size(); i++) {
         float x = entryX(i);
         float rowY = entryY(viewY, i);
         if (hover(x, rowY, w, entryHeight())) {
            Module module = this.visible.get(i);
            float toggleX = x + w - 40;
            float controlY = rowY + (ROW_H - 14) / 2;
            if (hover(toggleX, controlY, 26.0F, 14.0F)) {
               module.m_789();
               ClientSounds.m_9463(module.m_776()
                  ? ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_ON : ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_OFF);
            } else if (hover(x + 15, controlY, 14.0F, 14.0F)) {
               module.m_787(!module.m_786());
               ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.MULTI_ON);
            } else if (this.selected != module) {
               this.select(module);
               ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SETTINGS_OPEN);
            }
            return true;
         }
      }
      return true;
   }

   private void select(Module module) {
      this.selected = module;
      this.category = module.m_785();
      lastCategory = this.category;
      this.inspectorTarget = 0.0F;
      this.inspectorScroll = 0.0F;
   }

   /** Клик колесом по строке модуля или по плашке BIND — как в классическом меню. */
   private boolean clickBind() {
      if (this.selected != null && this.hoverBindTag()) {
         this.startBinding(this.selected);
         return true;
      }
      float viewY = this.originY + BODY_Y + LIST_HEAD_H;
      if (!hover(this.originX + LIST_X, viewY, LIST_W, BODY_H - LIST_HEAD_H)) {
         return false;
      }
      for (int i = 0; i < this.visible.size(); i++) {
         if (hover(entryX(i), entryY(viewY, i), LIST_W, entryHeight())) {
            Module module = this.visible.get(i);
            if (this.selected != module) {
               this.select(module);
            }
            this.startBinding(module);
            return true;
         }
      }
      return false;
   }

   private boolean hoverBindTag() {
      return hover(this.bindTagX, this.bindTagY, this.bindTagW, 15.0F);
   }

   private void startBinding(Module module) {
      this.binding = module;
      this.searchFocused = false;
      this.searchSelected = false;
      ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.BIND_START);
   }

   /** Записывает бинд ожидающему модулю; -1 убирает его. */
   private void applyBinding(int key) {
      Module module = this.binding;
      this.binding = null;
      module.m_779().m_1367(key);
      ClientSounds.m_9463(key < 0 ? ClientSounds.KG2FYhAQHwVAXDJG.BIND_RESET : ClientSounds.KG2FYhAQHwVAXDJG.BIND_SET);
      if (key >= 0) {
         ItemUtils.m_1480(key);
      }
      saveInterface();
   }

   private boolean clickInspector() {
      Module module = this.selected;
      if (module == null || !hover(this.originX + INSP_X, this.originY + BODY_Y, INSP_W, BODY_H)) {
         return false;
      }
      float x = this.originX + INSP_X;
      float enableX = x + INSP_W - 16.0F - 26.0F;
      if (hover(enableX, this.originY + BODY_Y + 17.0F, 26.0F, 14.0F)) {
         module.m_789();
         ClientSounds.m_9463(module.m_776()
            ? ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_ON : ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_OFF);
         return true;
      }

      if (this.hoverBindTag()) {
         this.startBinding(module);
         return true;
      }
      if (hover(this.modeTagX, this.bindTagY, this.modeTagW, 15.0F)) {
         module.m_779().m_1370(module.m_779().m_1371() == KeybindMode.TOGGLE ? KeybindMode.HOLD : KeybindMode.TOGGLE);
         saveInterface();
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.MODE);
         return true;
      }

      float left = x + 16.0F;
      float innerW = INSP_W - 32.0F;
      float cursorY = this.inspectorContentTop() + 6.0F - this.inspectorScroll + 24.0F;

      for (Setting<?> setting : module.m_784()) {
         if (!setting.m_8766().getAsBoolean()) {
            continue;
         }
         if (setting instanceof CheckboxSetting checkbox) {
            if (hover(left - 6.0F, cursorY, innerW + 12.0F, 24.0F)) {
               checkbox.m_823(!checkbox.m_8768());
               ClientSounds.m_9463(checkbox.m_8768()
                  ? ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_ON : ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_OFF);
               return true;
            }
            cursorY += 28.0F;
         } else if (setting instanceof SliderSetting slider) {
            if (hover(left - 4.0F, cursorY + 14.0F, innerW + 8.0F, 16.0F)) {
               this.dragged = slider;
               this.dragTrackX = left;
               this.dragTrackW = innerW;
               this.applyDrag();
               ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SLIDER_GRAB);
               return true;
            }
            cursorY += 42.0F;
         } else if (setting instanceof ItemListSetting list) {
            float rowY = cursorY + 20.0F;
            for (ModuleEntry entry : list.m_8768()) {
               if (hover(left - 6.0F, rowY, innerW + 12.0F, 20.0F)) {
                  entry.m_1183(!entry.m_1187());
                  ClientSounds.m_9463(entry.m_1187()
                     ? ClientSounds.KG2FYhAQHwVAXDJG.MULTI_ON : ClientSounds.KG2FYhAQHwVAXDJG.MULTI_OFF);
                  return true;
               }
               rowY += 20.0F;
            }
            cursorY = rowY + 8.0F;
         } else if (setting instanceof MultiChoiceSetting choice) {
            float cx = left;
            float cy = cursorY + 18.0F;
            for (ModuleEntry entry : choice.m_8768()) {
               float w = width(font(), ClickGuiUtils.m_801(entry.m_1181()), 11.0F) + 20.0F;
               if (cx + w > left + innerW && cx > left) {
                  cx = left;
                  cy += 26.0F;
               }
               if (hover(cx, cy, w, 22.0F)) {
                  choice.m_1767(entry);
                  ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.MODE);
                  return true;
               }
               cx += w + 4.0F;
            }
            cursorY = cy + 30.0F;
         } else {
            SettingControl<?> control = this.control(module, setting);
            if (control != null) {
               cursorY += Math.max(20.0F, control.m_6139()) + 8.0F;
            }
         }
      }
      this.forwardClick(0);
      return true;
   }

   /** Клик по подвалу рельса открывает/закрывает карточку профиля. */
   private boolean clickProfileToggle() {
      float footerTop = this.originY + TOP_H + BODY_H - RAIL_FOOT_H;
      if (hover(this.originX, footerTop, RAIL_W - 1.0F, RAIL_FOOT_H)) {
         this.profileOpen = !this.profileOpen;
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
         return true;
      }
      return false;
   }

   /** Обрабатывает клики внутри открытой карточки профиля; клик мимо карточки её закрывает. */
   private boolean clickProfileCard(int button) {
      float cardX = this.profileX();
      float cardY = this.profileTop(0.0F);
      if (!hover(cardX, cardY, PROF_W, PROF_H)) {
         if (!this.clickProfileToggle()) {
            this.profileOpen = false;
         }
         return true;
      }
      if (button != 0) {
         return true;
      }
      float left = cardX + 14.0F;
      float innerR = cardX + PROF_W - 14.0F;

      if (hover(innerR - 18.0F, cardY + 12.0F, 18.0F, 18.0F)) {
         this.profileOpen = false;
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
         return true;
      }
      if (hover(left - 6.0F, cardY + 96.0F, PROF_W - 16.0F, 22.0F)) {
         ClickGuiComponent.m_5490(!ClickGuiComponent.m_5495());
         saveInterface();
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.MODE);
         return true;
      }
      if (hover(left - 4.0F, cardY + 152.0F, PROF_W - 20.0F, 18.0F)) {
         this.profileScaleDrag = true;
         this.profileScaleTrackX = left;
         this.profileScaleTrackW = PROF_W - 28.0F;
         this.applyProfileScale();
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SLIDER_GRAB);
         return true;
      }
      ClickGuiComponent.Style[] styles = ClickGuiComponent.Style.values();
      float segW = (PROF_W - 28.0F - 12.0F) / styles.length;
      for (int i = 0; i < styles.length; i++) {
         if (hover(left + i * (segW + 6.0F), cardY + 208.0F, segW, 22.0F)) {
            if (styles[i] != ClickGuiComponent.style()) {
               ClickGuiComponent.setStyle(styles[i]);
               this.profileOpen = false;
               this.listScroll = this.listTarget = 0.0F;
               saveInterface();
               ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.TAB);
               if (styles[i] == ClickGuiComponent.Style.CLASSIC) {
                  f_11537.gui.setScreen(DimasikClient.m_9057().m_9053().activeClickGui());
               }
            }
            return true;
         }
      }
      float shW = (PROF_W - 28.0F - 24.0F) / 5.0F;
      for (int i = 0; i <= ClickGuiComponent.SHADER_TOPO; i++) {
         if (hover(left + i * (shW + 6.0F), cardY + 254.0F, shW, 24.0F)) {
            ClickGuiComponent.setBackgroundShader(i);
            saveInterface();
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.MODE);
            return true;
         }
      }
      ClickGuiComponent.CloseAnimation[] closings = ClickGuiComponent.CloseAnimation.values();
      float clW = (PROF_W - 28.0F - 6.0F * (closings.length - 1)) / closings.length;
      for (int i = 0; i < closings.length; i++) {
         if (hover(left + i * (clW + 6.0F), cardY + 316.0F, clW, 22.0F)) {
            ClickGuiComponent.setCloseAnimation(closings[i]);
            saveInterface();
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.MODE);
            return true;
         }
      }
      if (hover(left - 6.0F, cardY + 345.0F, PROF_W - 16.0F, 22.0F)) {
         ClickGuiComponent.setKeepInWorld(!ClickGuiComponent.keepInWorld());
         saveInterface();
         ClientSounds.m_9463(ClickGuiComponent.keepInWorld()
            ? ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_ON : ClientSounds.KG2FYhAQHwVAXDJG.CHECKBOX_OFF);
         return true;
      }
      return true;
   }

   private void applyProfileScale() {
      if (this.profileScaleDrag) {
         ClickGuiComponent.m_5493(scaleFromMouse(this.mouseX, this.profileScaleTrackX, this.profileScaleTrackW));
      }
   }

   private void forwardClick(int button) {
      Module module = this.selected;
      if (module == null) {
         return;
      }
      Map<Setting<?>, SettingControl<?>> map = this.controls.get(module);
      if (map == null) {
         return;
      }
      for (SettingControl<?> control : map.values()) {
         control.m_700(this.mouseX, this.mouseY, button);
      }
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.baseFinderPanel != null) this.baseFinderPanel.release();
      if (event.button() == 0 && TargetEspPreview.get().dragging()) {
         TargetEspPreview.get().endDrag();
         return true;
      }
      if (this.espEditor.m_1957()) {
         this.espEditor.m_1977(this.mouseX, this.mouseY, event.button());
         return true;
      }
      if (this.closing) {
         return true;
      }
      if (this.profileScaleDrag) {
         this.profileScaleDrag = false;
         saveInterface();
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SLIDER_RELEASE);
         return true;
      }
      if (this.panelActive()) {
         if (this.category == Category.AUTOBUY && event.button() == 0) {
            this.autoBuy().releaseSettingsSlider();
         } else if (this.category == Category.THEMES) {
            this.themes().m_3814(this.mouseX, this.mouseY, event.button());
         }
         return true;
      }
      if (this.dragged != null) {
         this.dragged = null;
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SLIDER_RELEASE);
      }
      Module module = this.selected;
      if (module != null && this.controls.containsKey(module)) {
         for (SettingControl<?> control : this.controls.get(module).values()) {
            control.m_2083(this.mouseX, this.mouseY, event.button());
         }
      }
      return true;
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.espEditor.m_1957()) {
         return true;
      }
      if (this.closing) {
         return true;
      }
      Vector2f raw = AimAssistUtils2.m_2693(event.x(), event.y());
      float centerX = this.originX + W / 2.0F;
      float centerY = this.originY + H / 2.0F;
      this.mouseX = centerX + (raw.x - centerX) / this.scale;
      this.mouseY = centerY + (raw.y - centerY) / this.scale;
      if (this.category == Category.BASE_FINDER && this.panelActive() && baseFinder().drag(this.mouseY)) return true;
      if (this.showingTargetPreview && TargetEspPreview.get().dragging()) {
         float factor = f_11537.getWindow().getGuiScale() / this.scale;
         TargetEspPreview.get().drag((float) dx * factor, (float) dy * factor);
         return true;
      }
      if (this.profileScaleDrag) {
         this.applyProfileScale();
         return true;
      }
      if (this.dragged != null) {
         this.applyDrag();
         return true;
      }
      Module module = this.selected;
      if (module != null && this.controls.containsKey(module)) {
         for (SettingControl<?> control : this.controls.get(module).values()) {
            control.m_2317(this.mouseX, this.mouseY, event.button());
         }
      }
      return true;
   }

   @Override
   public boolean mouseScrolled(double x, double y, double dx, double dy) {
      if (this.espEditor.m_1957()) {
         this.espEditor.m_1951(this.mouseX, this.mouseY, dy != 0.0 ? dy : dx);
         return true;
      }
      if (this.closing) {
         return true;
      }
      double amount = dy != 0.0 ? dy : dx;
      if (this.profileOpen) {
         return true;
      }
      if (this.panelActive()) {
         switch (this.category) {
            case AUTOBUY -> {
               if (this.autoBuy().m_8085(this.mouseX, this.mouseY, (float) amount)) {
                  return true;
               }
            }
            case THEMES -> {
               if (this.themes().m_3850(this.mouseX, this.mouseY, amount)) {
                  return true;
               }
            }
            case COSMETICS -> {
               if (!this.cosmetics().m_2173(this.mouseX, this.mouseY)) {
                  return true;
               }
            }
            default -> {
            }
         }
         float before = this.panelTarget;
         this.panelTarget = clamp(this.panelTarget + (float) amount * SCROLL_STEP, this.panelMinScroll(), 0.0F);
         if (before != this.panelTarget) {
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SCROLL);
         }
         return true;
      }
      if (hover(this.originX + INSP_X, this.originY + BODY_Y, INSP_W, BODY_H)) {
         Module module = this.selected;
         if (module != null && this.controls.containsKey(module)) {
            for (SettingControl<?> control : this.controls.get(module).values()) {
               if (control.m_2320(this.mouseX, this.mouseY, amount)) {
                  return true;
               }
            }
         }
         this.inspectorTarget = clamp(this.inspectorTarget - (float) amount * SCROLL_STEP, 0.0F, this.inspectorMax);
         return true;
      }
      this.listTarget = clamp(this.listTarget - (float) amount * SCROLL_STEP, 0.0F, this.listMax);
      return true;
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (this.espEditor.m_1957()) {
         this.espEditor.m_1946(event.key());
         return true;
      }
      int key = event.key();
      if (this.closing) {
         if (key == 256) {
            this.onClose();
         }
         return true;
      }
      if (this.binding != null) {
         if (key == 256) {
            this.binding = null;
         } else if (key == 259 || key == 261) {
            this.applyBinding(-1);
         } else if (key >= 0) {
            this.applyBinding(key);
         }
         return true;
      }
      if (this.profileOpen && key == 256) {
         this.profileOpen = false;
         return true;
      }
      if (this.searchFocused) {
         if (key == 256) {
            this.searchFocused = false;
            this.searchSelected = false;
            this.query = "";
            this.listTarget = 0.0F;
            return true;
         }
         if (key == 257 || key == 335) {
            this.searchFocused = false;
            this.searchSelected = false;
            return true;
         }
         if (key == 65 && (ScreenUtils.m_1179() & 2) != 0) {
            this.searchSelected = !this.query.isEmpty();
            return true;
         }
         if (key == 259 || key == 261) {
            if (this.searchSelected) {
               this.query = "";
               this.searchSelected = false;
            } else if (key == 259 && !this.query.isEmpty()) {
               this.query = this.query.substring(0, this.query.length() - 1);
            }
            this.listTarget = 0.0F;
            return true;
         }
      }
      if (this.panelActive()) {
         int modifiers = ScreenUtils.m_1179();
         switch (this.category) {
            case AUTOBUY -> {
               if (this.autoBuy().m_8100(key)) {
                  return true;
               }
            }
            case COSMETICS -> {
               if (this.cosmetics().m_2221(key, modifiers)) {
                  return true;
               }
            }
            case BOTS -> {
               if (this.bots().key(key, modifiers)) {
                  return true;
               }
            }
            case BASE_FINDER -> {
               if (!this.searchFocused && baseFinder().key(key, event.modifiers())) return true;
            }
            case THEMES -> {
               if (this.themes().m_3817() && key == 256) {
                  this.themes().m_3860(false);
                  return true;
               }
               if (this.themes().m_3809()) {
                  return this.themes().m_3807().m_7683(event);
               }
            }
            default -> {
            }
         }
      }
      if (key == 256) {
         this.onClose();
         return true;
      }
      if (key == 70 && (ScreenUtils.m_1179() & 2) != 0) {
         this.searchFocused = true;
         this.searchSelected = false;
         return true;
      }
      Module module = this.selected;
      if (module != null && this.controls.containsKey(module)) {
         for (SettingControl<?> control : this.controls.get(module).values()) {
            control.m_698(key);
         }
      }
      return true;
   }

   @Override
   public boolean keyReleased(KeyEvent event) {
      if (this.espEditor.m_1957()) {
         this.espEditor.m_1967(event.key());
         return true;
      }
      Module module = this.selected;
      if (module != null && this.controls.containsKey(module)) {
         for (SettingControl<?> control : this.controls.get(module).values()) {
            control.m_5916(event.key());
         }
      }
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (this.espEditor.m_1957()) {
         this.espEditor.m_1954(event.codepointAsString(), event.codepoint(), ScreenUtils.m_1179());
         return true;
      }
      if (this.closing || this.binding != null) {
         return true;
      }
      if (this.searchFocused) {
         if (!Character.isISOControl(event.codepoint())) {
            this.query = (this.searchSelected ? "" : this.query) + event.codepointAsString();
            this.searchSelected = false;
            this.listTarget = 0.0F;
         }
         return true;
      }
      if (this.panelActive()) {
         switch (this.category) {
            case AUTOBUY -> {
               if (this.autoBuy().m_8094(event.codepointAsString())) {
                  return true;
               }
            }
            case COSMETICS -> {
               if (this.cosmetics().m_2161(event.codepointAsString())) {
                  return true;
               }
            }
            case BOTS -> {
               if (this.bots().character(event.codepointAsString(), event.codepoint())) {
                  return true;
               }
            }
            case BASE_FINDER -> {
               return baseFinder().character(event.codepointAsString(), event.codepoint());
            }
            case THEMES -> {
               if (this.themes().m_3809()) {
                  return this.themes().m_3807().m_7682(event.codepointAsString());
               }
            }
            default -> {
            }
         }
         return true;
      }
      Module module = this.selected;
      if (module != null && this.controls.containsKey(module)) {
         for (SettingControl<?> control : this.controls.get(module).values()) {
            control.m_2935(event.codepointAsString(), event.codepoint(), ScreenUtils.m_1179());
         }
      }
      return true;
   }

   private void applyDrag() {
      SliderSetting slider = this.dragged;
      if (slider == null || this.dragTrackW <= 0.0F) {
         return;
      }
      float progress = clamp((this.mouseX - this.dragTrackX) / this.dragTrackW, 0.0F, 1.0F);
      float min = slider.m_824();
      float max = slider.m_813();
      float value = min + progress * (max - min);
      float step = slider.m_817();
      if (step > 0.0F) {
         value = min + Math.round((value - min) / step) * step;
      }
      slider.m_818(value);
   }

   /* ================================================================== */
   /*                              вспомогательное                        */
   /* ================================================================== */

   private void hideTargetPreview() {
      if (this.showingTargetPreview) {
         this.showingTargetPreview = false;
         TargetEspPreview.get().close();
      }
   }

   private void updateLayout() {
      float screenW = Math.max(1.0F, f_11537.getWindow().getScreenWidth());
      float screenH = Math.max(1.0F, f_11537.getWindow().getScreenHeight());
      float fit = Math.min(screenW * 0.82F / W, screenH * 0.8F / H);
      this.scale = Math.max(0.35F, fit * ClickGuiComponent.m_5487());
      this.scale = Math.min(this.scale, Math.min(screenW / W, screenH / H));
      this.originX = (screenW - W) / 2.0F;
      this.originY = (screenH - H) / 2.0F;
      if ((!this.closing || this.leavingHologram) && !this.panelActive() && !this.espEditor.m_1957()
            && this.selected instanceof TargetESP) {
         // В прощальном кадре окно остаётся на своём месте, но само превью уже закрыто.
         this.showingTargetPreview = !this.closing;
         // Keep the menu centered when possible. Reserve room on the right on narrow screens.
         float extra = CosmeticComponent.PREVIEW_GAP + CosmeticComponent.PREVIEW_WIDTH + 12.0F;
         this.scale = Math.min(this.scale, screenW / (W + extra + 12.0F));
         this.originX -= Math.max(0.0F, (W / 2.0F + extra) * this.scale - screenW / 2.0F);
      } else {
         this.hideTargetPreview();
         float space = this.botsPanel == null ? 0.0F : this.botsPanel.previewSpace();
         if (space > 0.0F) {
            // Живой экран бота выезжает справа: окно по мере надобности сдвигается и уменьшается.
            float extra = space + 12.0F;
            this.scale = Math.min(this.scale, screenW / (W + extra + 12.0F));
            this.originX -= Math.max(0.0F, (W / 2.0F + extra) * this.scale - screenW / 2.0F);
         }
      }
   }

   private void updateClock() {
      long now = System.nanoTime();
      this.frameDelta = clamp((float) (now - this.lastFrame) / 1.0E9F, 1.0F / 240.0F, 0.05F);
      this.lastFrame = now;
   }

   private void rebuildVisible() {
      this.visible.clear();
      String needle = this.query.trim().toLowerCase(Locale.ROOT);
      for (Module module : DimasikClient.m_9057().m_9049().m_2801()) {
         if (needle.isEmpty() && module.m_785() != this.category) {
            continue;
         }
         if (!needle.isEmpty()
            && !module.m_793().toLowerCase(Locale.ROOT).contains(needle)
            && !ClickGuiUtils.m_801(module.m_794()).toLowerCase(Locale.ROOT).contains(needle)) {
            continue;
         }
         if (this.filter == 1 && !module.m_776()) {
            continue;
         }
         if (this.filter == 2 && !module.m_786()) {
            continue;
         }
         this.visible.add(module);
      }
      if (this.selected == null || !this.visible.contains(this.selected)) {
         this.selected = this.visible.isEmpty() ? null : this.visible.get(0);
      }
   }

   private float inspectorContentTop() {
      Module module = this.selected;
      if (module == null) {
         return this.originY + BODY_Y;
      }
      float descY = this.originY + BODY_Y + 44.0F;
      descY += wrap(ClickGuiUtils.m_801(module.m_794()), INSP_W - 32.0F, 11.5F).size() * 15.0F;
      return descY + 6.0F + 40.0F + 1.0F;
   }

   private SettingControl<?> control(Module module, Setting<?> setting) {
      Map<Setting<?>, SettingControl<?>> map = this.controls.computeIfAbsent(module, key -> new LinkedHashMap<>());
      SettingControl<?> cached = map.get(setting);
      if (cached != null) {
         return cached;
      }
      SettingControl<?> created = createControl(setting);
      if (created != null) {
         map.put(setting, created);
      }
      return created;
   }

   private static SettingControl<?> createControl(Setting<?> setting) {
      if (setting instanceof BooleanSetting value) {
         return new BooleanSettingControl(value, value.m_1471());
      }
      if (setting instanceof ColorSetting value) {
         return new ColorSettingControl(value);
      }
      if (setting instanceof IntegerSetting value) {
         return new IntegerSettingControl(value);
      }
      if (setting instanceof ModeSetting value) {
         return new ModeSettingControl(value);
      }
      if (setting instanceof PositionSetting value) {
         return new PositionSettingControl(value);
      }
      if (setting instanceof StringSetting value) {
         return new StringSettingControl(value);
      }
      if (setting instanceof CheckboxSetting value) {
         return new CheckboxSettingControl(value);
      }
      return null;
   }

   /** Голова игрока из его скина; если скин недоступен — нейтральная заглушка. */
   private void drawPlayerFace(float x, float y, float size) {
      Identifier texture = null;
      if (f_11537.player != null) {
         PlayerSkin skin = f_11537.player.getSkin();
         if (skin != null && skin.body() != null) {
            texture = skin.body().texturePath();
         }
      }
      if (texture == null) {
         AimbotComponent5.m_4817(x, y, size, size, 7.0F, 0xFF23262C);
         textCentered(font(), playerName().isEmpty() ? "?" : playerName().substring(0, 1).toUpperCase(Locale.ROOT),
            x + size / 2.0F, y + size / 2.0F, 12.0F, T1);
         return;
      }
      Vector4f radius = new Vector4f(7.0F);
      Vector4i tint = new Vector4i(0xFFFFFFFF);
      // лицо — квадрат 8x8 в точке (8,8) скина 64x64; поверх него слой шляпы из (40,8)
      AimbotComponent5.m_4850(x, y, size, size, radius,
         new Vector4f(0.125F, 0.125F, 0.125F, 0.125F), tint, texture, FilterMode.NEAREST);
      AimbotComponent5.m_4850(x, y, size, size, radius,
         new Vector4f(0.625F, 0.125F, 0.125F, 0.125F), tint, texture, FilterMode.NEAREST);
   }

   private void drawToggle(float x, float y, float progress, int accent) {
      int track = mix(TRACK_OFF, accent, progress);
      if (progress > 0.05F) {
         AimbotComponent5.m_4859(x, y, 26.0F, 14.0F, 10.0F, alpha(accent, progress * 0.55F));
      }
      AimbotComponent5.m_4817(x, y, 26.0F, 14.0F, 7.0F, track);
      AimbotComponent5.m_4854(x, y, 26.0F, 14.0F, 1.0F, 7.0F, alpha(0xFFFFFFFF, 0.07F * (1.0F - progress)));
      float knobX = x + 2.0F + 12.0F * progress;
      AimbotComponent5.m_4817(knobX, y + 3.0F, 8.0F, 8.0F, 4.0F, mix(0xFF6A707B, 0xFF07090B, progress));
   }

   private float animate(String key, float target) {
      float current = this.animations.getOrDefault(key, target);
      current += (target - current) * Math.min(1.0F, this.frameDelta * 16.0F);
      if (Math.abs(target - current) < 0.002F) {
         current = target;
      }
      this.animations.put(key, current);
      return current;
   }

   private static int countModules(Category category, boolean onlyEnabled) {
      int count = 0;
      for (Module module : DimasikClient.m_9057().m_9049().m_2801()) {
         if (module.m_785() == category && (!onlyEnabled || module.m_776())) {
            count++;
         }
      }
      return count;
   }

   private static String bindName(Module module) {
      int key = module.m_779().m_1369();
      if (key == -1) {
         return "";
      }
      String name = MouseButtonNames.m_9251(key);
      return name == null ? "" : name.toUpperCase(Locale.ROOT);
   }

   /** Имя конфига, загруженного через {@code .cfg load}; {@code auto} отображается как «основной». */
   private static String configName() {
      String active = DimasikClient.m_9057().m_9049().m_2802().m_8863();
      if (active == null || active.isBlank() || active.equals("auto")) {
         return ClickGuiUtils.m_804("основной", "default");
      }
      return active;
   }

   private static String playerName() {
      if (f_11537.player != null) {
         return f_11537.player.getName().getString();
      }
      return f_11537.getUser() == null ? "Player" : f_11537.getUser().getName();
   }

   private static String formatNumber(float value, float step) {
      if (step >= 1.0F || (Math.abs(value - Math.round(value)) < 1.0E-4F && step <= 0.0F)) {
         return String.valueOf(Math.round(value));
      }
      if (step >= 0.1F) {
         return String.format(Locale.ROOT, "%.1f", value);
      }
      return String.format(Locale.ROOT, "%.2f", value);
   }

   private static List<String> wrap(String value, float limit, float size) {
      List<String> lines = new ArrayList<>();
      if (value == null || value.isEmpty()) {
         lines.add("");
         return lines;
      }
      StringBuilder line = new StringBuilder();
      for (String word : value.split(" ")) {
         String candidate = line.isEmpty() ? word : line + " " + word;
         if (width(font(), candidate, size) > limit && !line.isEmpty()) {
            lines.add(line.toString());
            line = new StringBuilder(word);
         } else {
            line = new StringBuilder(candidate);
         }
         if (lines.size() >= 3) {
            break;
         }
      }
      if (lines.size() < 3 && !line.isEmpty()) {
         lines.add(line.toString());
      }
      return lines;
   }

   /* ---------------------------- примитивы ---------------------------- */

   private void fill(float dx, float dy, float w, float h, float radius, int color) {
      AimbotComponent5.m_4817(this.originX + dx, this.originY + dy, w, h, radius, color);
   }

   private static void fillAbsolute(float x, float y, float w, float h, float radius, int color) {
      AimbotComponent5.m_4817(x, y, w, h, radius, color);
   }

   private boolean hover(float x, float y, float w, float h) {
      return AimAssistUtils2.m_2697(this.mouseX, this.mouseY, x, y, w, h);
   }

   private static void text(ScreenComponent5 font, String value, float x, float centerY, float size, int color) {
      AimbotComponent5.m_4857(font, value, x, AimbotComponent5.m_4839(font, centerY, size), size, color, 0.0F, 0.5F, 1.0F);
   }

   private static void textCentered(ScreenComponent5 font, String value, float centerX, float centerY, float size, int color) {
      text(font, value, centerX - width(font, value, size) / 2.0F, centerY, size, color);
   }

   private static void textRight(ScreenComponent5 font, String value, float right, float centerY, float size, int color) {
      text(font, value, right - width(font, value, size), centerY, size, color);
   }

   private static float width(ScreenComponent5 font, String value, float size) {
      return AimbotComponent5.m_4826(font, value, size, 1.0F);
   }

   private static String clip(String value, float limit, float size) {
      if (value == null) {
         return "";
      }
      if (width(font(), value, size) <= limit) {
         return value;
      }
      String cut = value;
      while (!cut.isEmpty() && width(font(), cut + "…", size) > limit) {
         cut = cut.substring(0, cut.length() - 1);
      }
      return cut + "…";
   }

   private static ScreenComponent5 font() {
      return ArmorDurabilityUtils.m_9588();
   }

   private static ScreenComponent5 icons() {
      return ArmorDurabilityUtils.m_9591();
   }

   private static int accent() {
      return ThemeEditor.m_3820(ThemeColorRole.MAIN);
   }

   private static int alpha(int color, float value) {
      int a = Math.round((color >>> 24 & 0xFF) * clamp(value, 0.0F, 1.0F));
      return color & 0xFFFFFF | a << 24;
   }

   private static int mix(int from, int to, float delta) {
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

   private static float easeOut(float value) {
      float inverted = 1.0F - clamp(value, 0.0F, 1.0F);
      return 1.0F - inverted * inverted * inverted;
   }

   private static float easeInCubic(float value) {
      value = clamp(value, 0.0F, 1.0F);
      return value * value * value;
   }

   private static float easeInOut(float value) {
      value = clamp(value, 0.0F, 1.0F);
      return value < 0.5F ? 4.0F * value * value * value : 1.0F - (float) Math.pow(-2.0F * value + 2.0F, 3.0) / 2.0F;
   }

   /** Выход с лёгким перелётом за 1 и возвратом — «пружинка» для масштаба окна. */
   private static float easeOutBack(float value) {
      value = clamp(value, 0.0F, 1.0F);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float t = value - 1.0F;
      return 1.0F + c3 * t * t * t + c1 * t * t;
   }

   private static long elapsedMs(long since) {
      return (System.nanoTime() - since) / 1000000L;
   }
}
