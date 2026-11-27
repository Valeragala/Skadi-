package dev.dimasik.client.system.ui;

import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;

import dev.dimasik.client.setting.impl.StringSetting;

public class StringSettingControl extends SettingControl<StringSetting> {
   private static final float f_8241 = 22.0F;
   private static final float f_8242 = 17.0F;
   private static final float f_8243 = 22.0F;

   @Override
   public void m_700(float var1, float var2, int var3) {
   }

   @Override
   public void m_698(int var1) {
   }

   @Override
   public void m_694() {
   }

   @Override
   public void m_701(float var1, float var2, float var3) {
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(this.f_18147.m_8764()),
         this.f_18143
            + this.f_18145 / 2.0F
            - ArmorDurabilityUtils.m_9588().m_7383().m_2157(ClickGuiUtils.m_801(this.f_18147.m_8764()), f_8242, 0.0F) / 2.0F,
         this.f_18144 + 1.0F,
         17,
         ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT)
      );
      this.f_18146 = f_8243;
   }

   @Override
   public void m_2935(String var1, int var2, int var3) {
   }

   public StringSettingControl(StringSetting var1) {
      super(var1, f_8241);
   }
}
