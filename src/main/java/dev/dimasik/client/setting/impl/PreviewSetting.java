package dev.dimasik.client.setting.impl;

import dev.dimasik.client.setting.Setting;
import java.util.function.BooleanSupplier;

/**
 * A box in the module's settings that shows what the module does, instead of holding a value. Nothing of it is stored
 * in configs; the only thing it carries is how tall the box should be.
 */
public class PreviewSetting extends Setting<Boolean> {
   private final float height;

   public PreviewSetting(String var1, float var2) {
      super(var1, false);
      this.height = var2;
   }

   public float boxHeight() {
      return this.height;
   }

   @Override
   public PreviewSetting m_822(BooleanSupplier var1) {
      this.m_8763(var1);
      return this;
   }
}
