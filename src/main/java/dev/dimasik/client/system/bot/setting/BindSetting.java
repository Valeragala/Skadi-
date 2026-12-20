package dev.dimasik.client.system.bot.setting;

import com.mojang.blaze3d.platform.InputConstants;

/**
 * Клавиша для настройки бота. Перенесено из Brokke; имя клавиши берём у ванильного
 * {@link InputConstants}, потому что у Skadi нет своего справочника имён.
 */
public class BindSetting extends Setting<Integer> {
   public BindSetting(String name, String description, int defaultKey) {
      super(name, description, defaultKey);
   }

   public BindSetting(String name, int defaultKey) {
      super(name, "", defaultKey);
   }

   public int getKey() {
      return this.value() != null ? this.value() : -1;
   }

   public int key() {
      return this.getKey();
   }

   public void setKey(int key) {
      this.setValue(key);
   }

   public String getKeyName() {
      int key = this.getKey();
      if (key == 0 || key == -1) {
         return "NONE";
      }

      try {
         return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
      } catch (RuntimeException broken) {
         return "KEY_" + key;
      }
   }

   @Override
   public String serialize() {
      return String.valueOf(this.getKey());
   }

   @Override
   public void deserialize(String data) {
      try {
         this.setValue(Integer.parseInt(data));
      } catch (NumberFormatException broken) {
         this.setValue(this.defaultValue());
      }
   }
}
