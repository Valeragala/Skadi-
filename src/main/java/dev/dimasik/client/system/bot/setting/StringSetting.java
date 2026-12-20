package dev.dimasik.client.system.bot.setting;

public class StringSetting extends Setting<String> {
   private final int maxLength;
   private boolean masked;

   public StringSetting masked(boolean value) {
      this.masked = value;
      return this;
   }

   public boolean isMasked() {
      return this.masked;
   }

   public StringSetting(String name, String defaultValue) {
      this(name, name, defaultValue, 256);
   }

   public StringSetting(String name, String description, String defaultValue) {
      this(name, description, defaultValue, 256);
   }

   public StringSetting(String name, String description, String defaultValue, int maxLength) {
      super(name, description, defaultValue != null ? defaultValue : "");
      this.maxLength = maxLength;
   }

   public String get() {
      return this.value();
   }

   public void setValue(String value) {
      if (value == null) {
         value = "";
      } else if (value.length() > this.maxLength) {
         value = value.substring(0, this.maxLength);
      }

      super.setValue(value);
   }

   public void append(String text) {
      if (text != null && !text.isEmpty()) {
         String cur = this.value() != null ? this.value() : "";
         if (cur.length() + text.length() <= this.maxLength) {
            this.setValue(cur + text);
         } else if (cur.length() < this.maxLength) {
            this.setValue(cur + text.substring(0, this.maxLength - cur.length()));
         }
      }
   }

   public void removeLast() {
      String cur = this.value();
      if (cur != null && !cur.isEmpty()) {
         this.setValue(cur.substring(0, cur.length() - 1));
      }
   }

   public void clear() {
      this.setValue("");
   }

   public boolean isEmpty() {
      return this.value() == null || this.value().isEmpty();
   }

   public int maxLength() {
      return this.maxLength;
   }

   @Override
   public String serialize() {
      return this.value();
   }

   @Override
   public void deserialize(String data) {
      this.setValue(data);
   }
}
