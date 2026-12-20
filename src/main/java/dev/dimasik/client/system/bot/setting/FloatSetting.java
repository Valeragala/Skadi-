package dev.dimasik.client.system.bot.setting;

public class FloatSetting extends Setting<Float> {
   private float min;
   private float max;
   private float step;
   private String suffix = "";

   public FloatSetting(String name, String description, float value, float min, float max, float step) {
      super(name, description, Math.clamp(value, min, max));
      this.min = min;
      this.max = max;
      this.step = step;
   }

   public FloatSetting(String name, String description, float value, float min, float max, float step, String suffix) {
      super(name, description, Math.clamp(value, min, max));
      this.min = min;
      this.max = max;
      this.step = step;
      this.suffix = suffix != null ? suffix : "";
   }

   public FloatSetting(String name, float value, float min, float max, float step) {
      this(name, "", value, min, max, step);
   }

   public FloatSetting(String name, float value, float min, float max, float step, String suffix) {
      this(name, "", value, min, max, step, suffix);
   }

   public float getMin() {
      return this.min;
   }

   public float getMax() {
      return this.max;
   }

   public float getStep() {
      return this.step;
   }

   public String getSuffix() {
      return this.suffix;
   }

   public FloatSetting setSuffix(String suffix) {
      this.suffix = suffix != null ? suffix : "";
      return this;
   }

   public void set(float val) {
      this.setValue(Math.clamp(val, this.min, this.max));
   }

   @Override
   public String serialize() {
      return String.valueOf(this.get());
   }

   @Override
   public void deserialize(String data) {
      try {
         this.setValue(Float.parseFloat(data));
      } catch (NumberFormatException var3) {
      }
   }
}
