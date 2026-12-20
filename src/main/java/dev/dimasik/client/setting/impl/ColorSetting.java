package dev.dimasik.client.setting.impl;

import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import java.util.function.BooleanSupplier;
import lombok.Generated;

public class ColorSetting extends Setting<Integer> {
   private final int f_6408;
   private final boolean f_6409;
   private BooleanSupplier themeEnabled;
   private ThemeColorRole themeRole;
   private boolean ownThemeToggle;

   /** For a module that decides itself when the theme color replaces this one, so no automatic toggle hides it. */
   public ColorSetting ownThemeToggle() {
      this.ownThemeToggle = true;
      return this;
   }

   public boolean hasOwnThemeToggle() {
      return this.ownThemeToggle;
   }

   public void linkToTheme(BooleanSupplier enabled, ThemeColorRole role) {
      BooleanSupplier originalVisibility = this.m_8766();
      this.themeEnabled = enabled;
      this.themeRole = role;
      this.m_8763(() -> originalVisibility.getAsBoolean() && !enabled.getAsBoolean());
   }

   public int storedColor() {
      return super.m_8768();
   }

   @Override
   public Integer m_8768() {
      int color = super.m_8768();
      return this.themeEnabled != null && this.themeEnabled.getAsBoolean()
         ? color & 0xFF000000 | ThemeEditor.m_3820(this.themeRole) & 0x00FFFFFF
         : color;
   }

   @Generated
   public boolean m_2447() {
      return this.f_6409;
   }

   public ColorSetting(String var1, boolean var2, int var3) {
      super(var1, var3);
      this.f_6408 = var3;
      this.f_6409 = var2;
   }

   public ColorSetting(String var1, int var2) {
      this(var1, true, var2);
   }

   public ColorSetting m_822(BooleanSupplier var1) {
      this.m_8763(var1);
      return this;
   }

   @Generated
   public int m_2448() {
      return this.f_6408;
   }

   public float m_2449() {
      return this.m_8768() >>> 24 & 0xFF;
   }
}
