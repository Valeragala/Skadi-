package dev.dimasik.client.system.bot.setting;

import java.util.function.Consumer;
import java.util.function.Supplier;

public abstract class Setting<T> {
   private final String name;
   private final String description;
   private T value;
   private final T defaultValue;
   private Consumer<T> onChange;
   private Supplier<Boolean> visible = () -> true;
   private String header = null;
   private boolean persistent = true;

   public Setting(String name, String description, T defaultValue) {
      this.name = name;
      this.description = description;
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public String getHeader() {
      return this.header;
   }

   public Setting<T> setHeader(String header) {
      this.header = header;
      return this;
   }

   public String name() {
      return this.name;
   }

   public String description() {
      return this.description;
   }

   public T value() {
      return this.value;
   }

   public T get() {
      return this.value;
   }

   public T defaultValue() {
      return this.defaultValue;
   }

   public void setValue(T value) {
      if (value != null) {
         this.value = value;
         if (this.onChange != null) {
            this.onChange.accept(value);
         }
      }
   }

   public void reset() {
      this.setValue(this.defaultValue);
   }

   public <S extends Setting<T>> S onChange(Consumer<T> callback) {
      this.onChange = callback;
      return (S)this;
   }

   public boolean isPersistent() {
      return this.persistent;
   }

   public <S extends Setting<T>> S transientValue() {
      this.persistent = false;
      return (S)this;
   }

   public boolean isVisible() {
      return this.visible == null || this.visible.get();
   }

   public <S extends Setting<T>> S setVisible(Supplier<Boolean> visible) {
      this.visible = visible;
      return (S)this;
   }

   public <S extends Setting<T>> S visible(Supplier<Boolean> visible) {
      return this.setVisible(visible);
   }

   public String getName() {
      return this.name();
   }

   public abstract String serialize();

   public abstract void deserialize(String var1);
}
