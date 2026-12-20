package dev.dimasik.client.setting.impl;

import dev.dimasik.client.module.KeyBind;
import dev.dimasik.client.module.KeybindMode;
import dev.dimasik.client.setting.Setting;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import lombok.Generated;

public class CheckboxSetting extends Setting<Boolean> {
   private final KeyBind f_14626 = new KeyBind(KeybindMode.TOGGLE, -1);
   private Consumer<Boolean> onChange;

   @Generated
   public KeyBind m_5183() {
      return this.f_14626;
   }

   /**
    * Действие на смену значения: так чекбокс работает кнопкой (например «открыть папку»).
    * Вызывается и при загрузке конфига, поэтому действие само решает, что делать с false.
    */
   public CheckboxSetting onChange(Consumer<Boolean> action) {
      this.onChange = action;
      return this;
   }

   @Override
   public void m_823(Boolean value) {
      super.m_823(value);
      if (this.onChange != null) {
         this.onChange.accept(value);
      }
   }

   public CheckboxSetting(String var1, boolean var2) {
      super(var1, var2);
   }

   public CheckboxSetting m_822(BooleanSupplier var1) {
      this.m_8763(var1);
      return this;
   }
}
