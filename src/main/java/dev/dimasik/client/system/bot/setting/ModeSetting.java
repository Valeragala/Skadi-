package dev.dimasik.client.system.bot.setting;

import java.util.ArrayList;
import java.util.List;

public class ModeSetting extends Setting<String> {
   private final List<String> modes;
   private boolean expanded = false;

   public ModeSetting(String name, String defaultMode, String... modes) {
      super(name, name, defaultMode);
      this.modes = new ArrayList<>();
      if (modes != null && modes.length > 0) {
         for (String m : modes) {
            if (!this.modes.contains(m)) {
               this.modes.add(m);
            }
         }

         if (defaultMode != null && !defaultMode.isEmpty() && !this.modes.contains(defaultMode)) {
            this.modes.add(0, defaultMode);
         }
      } else if (defaultMode != null && !defaultMode.isEmpty()) {
         this.modes.add(defaultMode);
      }
   }

   public ModeSetting(String name, String description, String defaultMode, List<String> modes) {
      super(name, description, defaultMode);
      this.modes = new ArrayList<>();
      if (modes != null && !modes.isEmpty()) {
         for (String m : modes) {
            if (!this.modes.contains(m)) {
               this.modes.add(m);
            }
         }

         if (defaultMode != null && !defaultMode.isEmpty() && !this.modes.contains(defaultMode)) {
            this.modes.add(0, defaultMode);
         }
      } else if (defaultMode != null && !defaultMode.isEmpty()) {
         this.modes.add(defaultMode);
      }
   }

   public ModeSetting(String name, String[] modes) {
      this(name, modes != null && modes.length > 0 ? modes[0] : "", modes);
   }

   public List<String> getModes() {
      return this.modes;
   }

   public String getCurrent() {
      return this.value();
   }

   public int getIndex() {
      return this.modes.indexOf(this.value());
   }

   public void runnable(Runnable r) {
      this.onChange(val -> r.run());
   }

   public boolean is(String mode) {
      return this.value() != null && this.value().equalsIgnoreCase(mode);
   }

   public void cycle() {
      if (!this.modes.isEmpty()) {
         int idx = this.modes.indexOf(this.value());
         if (idx == -1) {
            this.setValue(this.modes.get(0));
         } else {
            this.setValue(this.modes.get((idx + 1) % this.modes.size()));
         }
      }
   }

   public void set(String mode) {
      this.setMode(mode);
   }

   public void setMode(String mode) {
      if (mode != null) {
         for (String m : this.modes) {
            if (m.equalsIgnoreCase(mode)) {
               this.setValue(m);
               return;
            }
         }
      }
   }

   public boolean isExpanded() {
      return this.expanded;
   }

   public void setExpanded(boolean expanded) {
      this.expanded = expanded;
   }

   public void toggleExpanded() {
      this.expanded = !this.expanded;
   }

   @Override
   public String serialize() {
      return this.value() != null ? this.value() : "";
   }

   @Override
   public void deserialize(String data) {
      if (data != null) {
         for (String m : this.modes) {
            if (m.equalsIgnoreCase(data)) {
               this.setValue(m);
               return;
            }
         }
      }
   }
}
