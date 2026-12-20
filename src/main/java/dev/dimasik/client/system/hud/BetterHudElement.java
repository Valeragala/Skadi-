package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.ManagerList2;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.BetterEvent;
import dev.dimasik.client.system.event.BetterEvent2;
import dev.dimasik.client.system.event.BetterEvent3;
import dev.dimasik.client.system.graphics.ShaderComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.UiRenderUtils;
import dev.dimasik.client.system.world.EntityComponent14;


import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.Hud;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;

import lombok.Generated;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class BetterHudElement extends ArrayList<HudElement> {
   private final List<EntityComponent14> contextMenus = new ArrayList<>();
   private static final float DRAG_THRESHOLD = 2.0F;
   private static final String CHAT_HINT = "ЛКМ — переместить HUD  •  Ctrl + Shift — показать сетку";
   private static final String DRAG_HINT = "Alt — свободное перемещение";
   private float f_15247;
   private float f_15248;
   private HudElement f_15251 = null;
   private HudElement f_15252 = null;
   private float f_15253;
   private float f_15254;
   private float f_15255;
   private float f_15256;
   private float dragStartMouseX;
   private float dragStartMouseY;
   private boolean dragMoved;
   private float verticalGuide = -1.0F;
   private float horizontalGuide = -1.0F;
   private long f_15259;
   private final WaterMarkHudElement f_15260;
   private final TargetHudHudElement f_15261;
   private final PotionsHudElement f_15262;
   private final PvAssistHudElement f_15263;
   private final LootTrackerHudElement f_15264;
   private final KillCardsHudElement f_15265;
   private final ScoreboardHudElement f_15266;
   private final NotificationsHudElement f_15267;
   private final ItemIndicatorHudElement f_15268;
   private final CheckboxSetting f_15269;
   private final BoundedAnimation f_15270;
   private boolean f_15271;
   private final AhEvent2<BetterEvent2> f_15272;
   private final AhEvent2<BetterEvent3> f_15273;
   private final AhEvent2<AimAssistEvent> f_15274;
   private final AhEvent2<AimAssistEvent> f_15275;
   private final AhEvent2<BetterEvent> f_15276;
   private static final float f_15277 = 12.0F;
   private static final float f_15278 = -180.0F;
   private static final float f_15279 = 180.0F;
   private static final float f_15280 = 7.0F;
   private static final float f_15281 = 10.0F;
   private static final float f_15285 = -180.0F;
   private static final float f_15286 = 180.0F;
   private static final float f_15287 = 7.0F;
   private static final float f_15336 = 0.1F;
   private static final float f_15337 = 1.0E9F;
   private static final float f_15338 = 0.016F;
   private static final float f_15339 = 520.0F;
   private static final float f_15340 = 30.0F;
   private static final float f_15341 = 520.0F;
   private static final float f_15342 = 30.0F;
   private static final float f_15343 = 0.05F;
   private static final float f_15344 = 0.05F;
   private static final float f_15345 = 0.5F;
   private static final float f_15346 = 0.5F;

   @Generated
   public LootTrackerHudElement m_5355() {
      return this.f_15264;
   }

   private void m_5356() {
      if (this.f_15252 != null) {
         if (this.f_15252 instanceof NotificationsHudElement) {
            this.f_15253 = this.f_15252.m_3998();
            this.f_15252.m_4008(this.f_15254);
            this.f_15255 = this.f_15256 = 0.0F;
            if (this.f_15251 == null) {
               this.m_5372();
            }
         } else {
            long var1 = System.nanoTime();
            float var3 = this.f_15259 == 0L ? 0.0F : Math.min(f_15336, (float)(var1 - this.f_15259) / f_15337);
            this.f_15259 = var1;
            if (!(var3 <= 0.0F)) {
               while (var3 > 0.0F) {
                  float var4 = Math.min(f_15338, var3);
                  float var5 = this.f_15253 - this.f_15252.m_3998();
                  float var6 = this.f_15254 - this.f_15252.m_3999();
                  this.f_15255 = this.f_15255 + (var5 * f_15339 - this.f_15255 * f_15340) * var4;
                  this.f_15256 = this.f_15256 + (var6 * f_15341 - this.f_15256 * f_15342) * var4;
                  this.f_15252.m_3997(this.f_15252.m_3998() + this.f_15255 * var4);
                  this.f_15252.m_4008(this.f_15252.m_3999() + this.f_15256 * var4);
                  var3 -= var4;
               }

               if (this.f_15251 == null
                  && Math.abs(this.f_15253 - this.f_15252.m_3998()) < f_15343
                  && Math.abs(this.f_15254 - this.f_15252.m_3999()) < f_15344
                  && Math.abs(this.f_15255) < f_15345
                  && Math.abs(this.f_15256) < f_15346) {
                  this.f_15252.m_3997(this.f_15253);
                  this.f_15252.m_4008(this.f_15254);
                  this.m_5372();
               }
            }
         }
      }
   }

   private void m_5357() {
      if (!this.m_5364() || this.f_15251 == null || !this.dragMoved) {
         return;
      }

      float width = this.f_15251.m_1757();
      float height = this.f_15251.m_1758();
      int outline = this.verticalGuide >= 0.0F || this.horizontalGuide >= 0.0F ? 0xF287DBFF : 0xE6FFFFFF;
      AimbotComponent5.m_4814(new Matrix4f());
      ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588());
      try {
         ArrowsUtils2.m_5199(this.f_15253, this.f_15254, width, height, 5.0F, 0x28303949);
         ArrowsUtils2.m_5187(this.f_15253, this.f_15254, width, height, 1.25F, 5.0F, outline);
      } finally {
         ArrowsUtils2.m_5193();
      }
   }

   @Generated
   public ScoreboardHudElement m_5359() {
      return this.f_15266;
   }

   public boolean m_5360(float var1, float var2, int var3) {
      if (!this.f_15271) {
         return false;
      }

      for (HudElement var5 : this.reversed()) {
         if (var5 instanceof HudRenderOption var6 && var6.m_1340(var1, var2, var3)) {
            return true;
         }
         if (var5.handleAppearanceClick(var1, var2, var3)) {
            return true;
         }
      }

      return false;
   }

   private static boolean gridShortcutHeld(long window) {
      return modifierHeld(window, GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL)
         && modifierHeld(window, GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_RIGHT_SHIFT);
   }

   private static boolean modifierHeld(long window, int leftKey, int rightKey) {
      return GLFW.glfwGetKey(window, leftKey) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(window, rightKey) == GLFW.GLFW_PRESS;
   }

   public void m_5363(BetterEvent event) {
      if (!event.m_1581() && (this.m_5360(event.m_2413(), event.m_2414(), event.m_2415())
         || this.m_5365(event.m_2413(), event.m_2414(), event.m_2415()))) {
         event.m_1582(true);
      }
   }

   private boolean m_5364() {
      return !(this.f_15251 instanceof NotificationsHudElement) && this.f_15269 != null && this.f_15269.m_8768();
   }

   public boolean m_5365(float mouseX, float mouseY, int button) {
      if (!this.f_15271 || button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
         return false;
      }

      for (HudElement element : this.reversed()) {
         if (!element.isDraggable() || !element.m_4011() || !AimAssistUtils2.m_2697(
            mouseX, mouseY, element.m_3998(), element.m_3993(), element.m_1757(), element.m_1758()
         )) {
            continue;
         }

         this.m_5379(element);
         float x = element.m_3998();
         float y = element.m_3999();
         this.dragStartMouseX = mouseX;
         this.dragStartMouseY = mouseY;
         this.dragMoved = false;
         this.f_15247 = x - mouseX;
         this.f_15248 = y - mouseY;
         this.f_15253 = x;
         this.f_15254 = y;
         this.f_15251 = element;
         this.f_15252 = element;
         if (element instanceof ScoreboardHudElement scoreboard) {
            scoreboard.m_5282();
         }

         this.f_15255 = this.f_15256 = 0.0F;
         this.f_15259 = System.nanoTime();
         return true;
      }

      return false;
   }

   public void m_5367(BetterEvent3 event) {
      for (HudElement element : this) {
         if (element instanceof HudRenderOption option) {
            option.m_1333();
         }
      }
      this.contextMenus.forEach(EntityComponent14::m_9093);

      this.finishDrag();
   }

   @Generated
   public KillCardsHudElement m_5368() {
      return this.f_15265;
   }

   public void m_5369() {
      if (!this.f_15271) {
         this.f_15271 = true;
         this.forEach(var0 -> DimasikClient.m_9057().m_9051().m_9713(var0));
         this.contextMenus.forEach(menu -> DimasikClient.m_9057().m_9051().m_9713(menu));
      }
   }

   public void m_5370() {
      for (HudElement element : this) {
         if (element instanceof HudRenderOption option) {
            option.m_3992();
         }
      }

      this.finishDrag();
   }

   private void finishDrag() {
      if (this.f_15251 == null) {
         return;
      }

      this.f_15251 = null;
      this.verticalGuide = this.horizontalGuide = -1.0F;
      if (!this.dragMoved) {
         this.m_5372();
         return;
      }

      this.m_5379(null);
      ManagerList2 managers = DimasikClient.m_9057().m_9049().m_2802();
      managers.m_8848().m_5559();
      managers.m_8844().m_5559();
   }

   private void m_5372() {
      this.f_15252 = null;
      this.f_15255 = this.f_15256 = 0.0F;
      this.f_15259 = 0L;
   }

   private void m_5373() {
      if (UiRenderUtils.m_2883()) {
         this.f_15270.m_9281(0.0F);
         return;
      }

      Minecraft client = Minecraft.getInstance();
      if (this.f_15271 && client.gui.screen() instanceof ChatScreen) {
         float width = client.getWindow().getScreenWidth();
         float height = client.getWindow().getScreenHeight();
         boolean dragging = this.f_15251 != null;
         this.f_15270.m_9283(dragging || gridShortcutHeld(client.getWindow().handle()) ? 1.0F : 0.0F);
         float opacity = this.f_15270.m_9288();
         if (opacity > 0.01F) {
            ShaderComponent5.f_25551.renderGrid(
               width, height, opacity, HudAlignmentGrid.spacing(width, height), this.verticalGuide, this.horizontalGuide
            );
         }

         String hint = dragging ? DRAG_HINT : CHAT_HINT;
         float textWidth = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), hint, 11);
         AimbotComponent5.m_4814(new Matrix4f());
         AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), hint, (width - textWidth) * 0.5F, 17.0F, 11, 0xDDFFFFFF);
      } else {
         this.f_15270.m_9281(0.0F);
      }

      this.m_5357();
   }

   public void m_5374() {
      if (this.f_15271) {
         this.f_15271 = false;
         this.contextMenus.forEach(EntityComponent14::m_9093);
         this.f_15267.m_1333();
         this.f_15267.m_4012(0.0F);
         this.f_15267.m_4007(0.0F);
         this.forEach(var0 -> DimasikClient.m_9057().m_9051().m_9715(var0));
         this.contextMenus.forEach(menu -> DimasikClient.m_9057().m_9051().m_9715(menu));
      }
   }

   public boolean m_5376() {
      return this.f_15271;
   }

   public void m_5377(BetterEvent2 event) {
      Minecraft client = Minecraft.getInstance();
      this.updateDragTarget(client, (float)client.mouseHandler.xpos(), (float)client.mouseHandler.ypos());
      this.m_5370();
   }

   public void m_5378(AimAssistEvent event) {
      this.updateDragTarget(Minecraft.getInstance(), event.m_6082(), event.m_6084());
      if (!this.m_5364() || this.f_15251 == null) {
         this.m_5356();
      }
   }

   private void updateDragTarget(Minecraft client, float mouseX, float mouseY) {
      HudElement element = this.f_15251;
      if (element == null) {
         return;
      }

      this.dragMoved |= Math.max(Math.abs(mouseX - this.dragStartMouseX), Math.abs(mouseY - this.dragStartMouseY)) >= DRAG_THRESHOLD;
      if (!this.dragMoved) {
         return;
      }

      float width = client.getWindow().getScreenWidth();
      float height = client.getWindow().getScreenHeight();
      float spacing = HudAlignmentGrid.spacing(width, height);
      long window = client.getWindow().handle();
      boolean snap = (client.gui.screen() instanceof ChatScreen || gridShortcutHeld(window))
         && !modifierHeld(window, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT);
      float targetX = element.m_3998();
      float targetY = f_15281;
      this.verticalGuide = this.horizontalGuide = -1.0F;

      if (!(element instanceof NotificationsHudElement)) {
         HudAlignmentGrid.Alignment x = HudAlignmentGrid.align(mouseX + this.f_15247, element.m_1757(), width, spacing, snap);
         targetX = x.position();
         this.verticalGuide = x.guide();
      }

      if (!(element instanceof MusicPlayerHudElement)) {
         HudAlignmentGrid.Alignment y = HudAlignmentGrid.align(mouseY + this.f_15248, element.m_1758(), height, spacing, snap);
         targetY = y.position();
         this.horizontalGuide = y.guide();
      }

      this.f_15255 += Math.clamp((targetX - this.f_15253) * f_15280, f_15278, f_15279);
      this.f_15256 += Math.clamp((targetY - this.f_15254) * f_15287, f_15285, f_15286);
      this.f_15253 = targetX;
      this.f_15254 = targetY;

      if (this.m_5364()) {
         this.f_15255 = this.f_15256 = 0.0F;
         this.f_15259 = System.nanoTime();
      }
   }

   public BetterHudElement(
      MultiChoiceSetting var1,
      MultiChoiceSetting var2,
      CheckboxSetting var3,
      CheckboxSetting var4,
      SliderSetting var5,
      MultiChoiceSetting var6,
      CheckboxSetting var7,
      SliderSetting var8,
      SliderSetting var9,
      SliderSetting var10,
      CheckboxSetting var11,
      CheckboxSetting var12,
      ItemListSetting var13,
      CheckboxSetting var14,
      CheckboxSetting var15,
      Hud hud
   ) {
      this.f_15270 = new BoundedAnimation(0.0F, f_15277);
      this.f_15272 = this::m_5377;
      this.f_15273 = this::m_5367;
      this.f_15274 = this::m_5378;
      this.f_15275 = new AhEvent2<AimAssistEvent>() {
         public void m_1781(AimAssistEvent var1) {
            BetterHudElement.this.m_5373();
         }

         @Override
         public int m_1780() {
            return -150;
         }
      };
      this.f_15276 = this::m_5363;
      this.add(new HudWithoutConfigHudElement());
      this.addWidget(hud, new KeybindsHudElement(), null);
      this.f_15260 = new WaterMarkHudElement();
      this.add(this.f_15260);
      this.contextMenus.add(this.f_15260.settingsMenu());
      this.f_15261 = new TargetHudHudElement(var1, var3, var4, var5, var6, var7, var14, var15);
      hud.m_795(this.f_15261.totemCounterSetting());
      this.addWidget(hud, this.f_15261, this.f_15261.m_6247());
      this.f_15262 = new PotionsHudElement(var2);
      this.addWidget(hud, this.f_15262, this.f_15262.m_9200());
      this.addWidget(hud, new CooldownsHudElement(), null);
      this.addWidget(hud, new StaffListHudElement(), null);
      this.addWidget(hud, new CoordinatesHudElement(), null);
      this.addWidget(hud, new SpeedHudElement(), null);
      this.addWidget(hud, new PvPSellHudElement(), null);
      this.addWidget(hud, new ProfilerHudElement(), null);
      this.addWidget(hud, new TimerHudElement(), null);
      this.f_15268 = new ItemIndicatorHudElement(var10);
      this.addWidget(hud, this.f_15268, this.f_15268.m_8635());
      this.addWidget(hud, new InventoryHudElement(), null);
      this.f_15263 = new PvAssistHudElement(var8);
      this.addWidget(hud, this.f_15263, this.f_15263.m_9650());
      this.f_15264 = new LootTrackerHudElement(var9);
      this.addWidget(hud, this.f_15264, this.f_15264.m_7121());
      this.f_15265 = new KillCardsHudElement();
      this.addWidget(hud, this.f_15265, null);
      this.addWidget(hud, new MusicPlayerHudElement(), null);
      this.addWidget(hud, new HudOverlayElement(), null);
      this.f_15266 = new ScoreboardHudElement();
      this.addWidget(hud, this.f_15266, null);
      this.f_15267 = new NotificationsHudElement(var13);
      this.addWidget(hud, this.f_15267, this.f_15267.m_4003());
      this.addWidget(hud, hud.armorWidget(), null);
      this.addWidget(hud, hud.totemWidget(), null);
      this.add(new HudWithoutConfigHudElement2());
      this.f_15269 = var12;
      DimasikClient.m_9057().m_9051().m_9713(this);
   }

   private void addWidget(Hud hud, HudElement element, EntityComponent14 existingMenu) {
      this.contextMenus.add(element.configureAppearance(hud, existingMenu));
      this.add(element);
   }

   private void m_5379(HudElement var1) {
      if (this.f_15252 != null && this.f_15252 != var1) {
         this.f_15252.m_3997(this.f_15253);
         this.f_15252.m_4008(this.f_15254);
         this.m_5372();
      }
   }

   @Generated
   public NotificationsHudElement m_5380() {
      return this.f_15267;
   }
}
