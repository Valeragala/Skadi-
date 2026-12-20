package dev.dimasik.client.system.bot.setting;

import java.math.BigDecimal;
import java.util.Locale;

public class NumberSetting extends Setting<Double> {
   private double min;
   private double max;
   private double step;
   private String suffix = "";

   public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
      super(name, description, Math.clamp(defaultValue, min, max));
      this.min = min;
      this.max = max;
      this.step = step;
   }

   public NumberSetting(String name, String description, double defaultValue, double min, double max, double step, String suffix) {
      super(name, description, Math.clamp(defaultValue, min, max));
      this.min = min;
      this.max = max;
      this.step = step;
      this.suffix = suffix != null ? suffix : "";
   }

   public NumberSetting(String name, double defaultValue, double min, double max, double step) {
      this(name, "", defaultValue, min, max, step);
   }

   public NumberSetting(String name, double defaultValue, double min, double max, double step, String suffix) {
      this(name, "", defaultValue, min, max, step, suffix);
   }

   public NumberSetting setSuffix(String suffix) {
      this.suffix = suffix != null ? suffix : "";
      return this;
   }

   public String getSuffix() {
      return this.suffix != null ? this.suffix : "";
   }

   public double min() {
      return this.min;
   }

   public double max() {
      return this.max;
   }

   public double step() {
      return this.step;
   }

   public float getFloat() {
      return this.value().floatValue();
   }

   public int getInt() {
      return this.value().intValue();
   }

   public double getValue() {
      return this.value();
   }

   public String getFormattedValue() {
      double v = this.getValue();
      if (Math.abs(v - Math.round(v)) < 1.0E-4) {
         return String.valueOf(Math.round(v));
      } else {
         int decimals = this.step > 0.0 && Double.isFinite(this.step) ? Math.max(1, BigDecimal.valueOf(this.step).stripTrailingZeros().scale()) : 1;
         return String.format(Locale.US, "%." + decimals + "f", v);
      }
   }

   public void setValue(Double val) {
      if (val != null) {
         super.setValue(Math.clamp(val, this.min, this.max));
      }
   }

   @Override
   public String serialize() {
      return String.valueOf(this.value());
   }

   @Override
   public void deserialize(String data) {
      try {
         this.setValue(Double.parseDouble(data));
      } catch (NumberFormatException var3) {
      }
   }
}
