package dev.dimasik.client.system.bot.setting;

import java.util.function.Supplier;

public class ButtonSetting extends Setting<Void> {
   private final Runnable action;
   private Supplier<String> nameSupplier;

   public ButtonSetting(String name, String description, Runnable action) {
      super(name, description, null);
      this.action = action;
   }

   public ButtonSetting(String name, Runnable action) {
      this(name, "", action);
   }

   public ButtonSetting(Supplier<String> nameSupplier, Runnable action) {
      super("", "", null);
      this.nameSupplier = nameSupplier;
      this.action = action;
   }

   public void runAction() {
      if (this.action != null) {
         this.action.run();
      }
   }

   public Runnable getAction() {
      return this.action;
   }

   @Override
   public String name() {
      return this.nameSupplier != null ? this.nameSupplier.get() : super.name();
   }

   @Override
   public String getName() {
      return this.name();
   }

   @Override
   public String serialize() {
      return "";
   }

   @Override
   public void deserialize(String data) {
   }
}
