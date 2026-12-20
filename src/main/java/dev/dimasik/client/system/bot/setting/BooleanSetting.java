package dev.dimasik.client.system.bot.setting;

public class BooleanSetting extends Setting<Boolean> {
   private final BindSetting toggleBind = new BindSetting("bind", -1);

   public BindSetting toggleBind() {
      return this.toggleBind;
   }

   public BooleanSetting(String name, String description, boolean defaultValue) {
      super(name, description, defaultValue);
   }

   public BooleanSetting(String name, boolean defaultValue) {
      super(name, "", defaultValue);
   }

   public boolean isEnabled() {
      return Boolean.TRUE.equals(this.value());
   }

   public boolean isState() {
      return this.isEnabled();
   }

   public boolean getState() {
      return this.isEnabled();
   }

   public boolean getValue() {
      return this.isEnabled();
   }

   public void setState(boolean state) {
      this.setValue(state);
   }

   public void toggle() {
      this.setValue(!this.value());
   }

   @Override
   public String serialize() {
      return String.valueOf(this.value());
   }

   @Override
   public void deserialize(String data) {
      this.setValue(Boolean.parseBoolean(data));
   }
}
