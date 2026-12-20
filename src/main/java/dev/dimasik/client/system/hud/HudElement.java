package dev.dimasik.client.system.hud;

import dev.dimasik.client.module.render.Hud;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.config.ConfigUtils;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.world.EntityComponent14;
import net.minecraft.client.gui.screens.ChatScreen;
import org.lwjgl.glfw.GLFW;


import lombok.Generated;

public class HudElement implements MinecraftContext {
   private final String f_11517;
   protected float f_11518;
   protected float f_11519;
   protected float f_11520;
   protected float f_11521;
   private MultiChoiceSetting appearance;
   private MultiChoiceSetting hudAppearance;
   private EntityComponent14 standaloneAppearanceMenu;
   private final MultiChoiceSetting layout;
   private final String amberLayout;

   final EntityComponent14 configureAppearance(Hud hud, EntityComponent14 existingMenu) {
      this.hudAppearance = hud.hudAppearance();
      ModuleEntry[] options = this.layout == null
         ? new ModuleEntry[]{new ModuleEntry(HudAppearance.INHERIT), new ModuleEntry(HudAppearance.CLASSIC),
            new ModuleEntry(HudAppearance.PRISM), new ModuleEntry(HudAppearance.AMBER), new ModuleEntry(HudAppearance.VOLT),
            new ModuleEntry(HudAppearance.NEBULA)}
         : new ModuleEntry[]{new ModuleEntry(HudAppearance.INHERIT), new ModuleEntry(HudAppearance.CLASSIC),
            new ModuleEntry(HudAppearance.PRISM), new ModuleEntry(HudAppearance.VOLT), new ModuleEntry(HudAppearance.NEBULA)};
      this.appearance = new MultiChoiceSetting("Вид " + this.f_11517, options).m_822(() -> false);
      hud.m_795(this.appearance);
      hud.registerElementAppearance(this.appearance);
      if (existingMenu != null) {
         existingMenu.withAppearance(this.appearance);
         return existingMenu;
      }
      this.standaloneAppearanceMenu = new EntityComponent14(this.f_11517, "Вид", () -> this.appearance);
      return this.standaloneAppearanceMenu;
   }

   final boolean handleAppearanceClick(float x, float y, int button) {
      if (this.standaloneAppearanceMenu == null || !(f_11537.gui.screen() instanceof ChatScreen)) {
         return false;
      }
      if (this.standaloneAppearanceMenu.m_9070(x, y, button)) {
         return true;
      }
      if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && this.appearanceContains(x, y)) {
         this.standaloneAppearanceMenu.m_9060(x, y);
         return true;
      }
      return false;
   }

   protected boolean appearanceContains(float x, float y) {
      return this.m_1757() > 1.0F && this.m_1758() > 1.0F
         && AimAssistUtils2.m_2697(x, y, this.m_3998(), this.m_3993(), this.m_1757(), this.m_1758());
   }

   public final boolean usesPrism() {
      return this.appearanceStyle() == HudAppearance.Style.PRISM;
   }

   public final boolean usesAmber() {
      return this.appearanceStyle() == HudAppearance.Style.AMBER;
   }

   public final boolean usesVolt() {
      return this.appearanceStyle() == HudAppearance.Style.VOLT;
   }

   public final boolean usesNebula() {
      return this.appearanceStyle() == HudAppearance.Style.NEBULA;
   }

   public final HudAppearance.Style appearanceStyle() {
      if (this.layout != null && this.layout.m_7568(this.amberLayout)) {
         return HudAppearance.Style.AMBER;
      }
      return HudAppearance.resolve(this.appearance, this.hudAppearance);
   }

   protected final void drawPanel(float x, float y, float width, float height, float rounding, boolean badge) {
      this.appearanceStyle().drawPanel(x, y, width, height, rounding, badge);
   }

   protected final void drawImmediatePanel(float x, float y, float width, float height, float rounding) {
      HudAppearance.Style style = this.appearanceStyle();
      if (style != HudAppearance.Style.CLASSIC || HudAppearance.hasShader()) {
         style.drawPanel(x, y, width, height, rounding, false);
         ArrowsUtils2.flushHudBatch();
      } else {
         AimbotComponent5.m_4848(x, y, width, height, rounding);
      }
   }

   protected final int hudColor(ThemeColorRole role) {
      return this.appearanceStyle().color(role);
   }

   protected final int badgeIconColor(int classic) {
      return this.usesPrism() ? (HudAppearance.hasShader() ? HudAppearance.TEXT : HudAppearance.BADGE_ICON) : classic;
   }

   public void m_4005() {
      AimbotComponent5.m_4831();
   }

   public float m_3999() {
      return this.f_11519;
   }

   public float m_1757() {
      return this.f_11520 * KillCardsUtils.m_8354();
   }

   public float m_1758() {
      return this.f_11521 * KillCardsUtils.m_8354();
   }

   public float m_3993() {
      return this.f_11519 + ConfigUtils.m_9296(this);
   }

   @Generated
   public String m_4006() {
      return this.f_11517;
   }

   @Generated
   public void m_4007(float var1) {
      this.f_11521 = var1;
   }

   public HudElement(String var1, float var2, float var3, float var4, float var5) {
      this(var1, var2, var3, var4, var5, null, null);
   }

   protected HudElement(String var1, float var2, float var3, float var4, float var5, MultiChoiceSetting layout, String amberLayout) {
      this.f_11517 = var1;
      this.f_11518 = var2;
      this.f_11519 = var3;
      this.f_11520 = var4;
      this.f_11521 = var5;
      this.layout = layout;
      this.amberLayout = amberLayout;
   }

   @Generated
   public float m_3998() {
      return this.f_11518;
   }

   @Generated
   public void m_4008(float var1) {
      this.f_11519 = var1;
   }

   public float m_4009() {
      return this.f_11520;
   }

   public float m_4010() {
      return this.f_11521;
   }

   public boolean m_4011() {
      return this.m_1757() > 1.0F && this.m_1758() > 1.0F;
   }

   public boolean isDraggable() {
      return true;
   }

   /** Whether the HUD layout config stores this element's position. */
   public boolean persistsPosition() {
      return this.isDraggable();
   }

   public boolean hasPersistedPosition() {
      return true;
   }

   public float persistedX() {
      return this.m_3998();
   }

   public float persistedY() {
      return this.m_3999();
   }

   @Generated
   public void m_4012(float var1) {
      this.f_11520 = var1;
   }

   @Generated
   public void m_3997(float var1) {
      this.f_11518 = var1;
   }

   public void m_4013() {
      AimbotComponent5.m_4862(this.m_3998(), this.m_3993());
   }
}
