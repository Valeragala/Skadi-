package dev.dimasik.client.setting.impl;

import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.system.ui.ModeSettingMode;
import java.util.function.BooleanSupplier;
import lombok.Generated;

public class ModeSetting extends Setting<String> {
   private ModeSettingMode f_1651;

   @Generated
   public ModeSettingMode m_1344() {
      return this.f_1651;
   }

   public ModeSetting m_822(BooleanSupplier var1) {
      this.m_8763(var1);
      return this;
   }

   public ModeSetting(String var1, String var2) {
      super(var1, var2);
   }

   public ModeSetting m_1345(ModeSettingMode var1) {
      this.f_1651 = var1;
      return this;
   }
}
