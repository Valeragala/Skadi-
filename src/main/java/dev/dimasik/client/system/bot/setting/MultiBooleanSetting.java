package dev.dimasik.client.system.bot.setting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MultiBooleanSetting extends Setting<Map<String, Boolean>> {
   private final List<String> options;
   private boolean expanded = false;

   public MultiBooleanSetting(String name, String description, List<String> options, List<String> defaultEnabled) {
      super(name, description, createDefaultMap(options, defaultEnabled));
      this.options = new ArrayList<>(options);
   }

   public MultiBooleanSetting(String name, List<String> options, List<String> defaultEnabled) {
      this(name, name, options, defaultEnabled);
   }

   public MultiBooleanSetting(String name, String... options) {
      this(name, Arrays.asList(options), Arrays.asList(options));
   }

   public MultiBooleanSetting(String name, BooleanSetting... settings) {
      this(name, Arrays.stream(settings).map(Setting::name).toList(), Arrays.stream(settings).filter(BooleanSetting::isEnabled).map(Setting::name).toList());
   }

   private static Map<String, Boolean> createDefaultMap(List<String> options, List<String> defaultEnabled) {
      Map<String, Boolean> map = new LinkedHashMap<>();

      for (String opt : options) {
         map.put(opt, defaultEnabled != null && defaultEnabled.contains(opt));
      }

      return map;
   }

   public List<String> getOptions() {
      return Collections.unmodifiableList(this.options);
   }

   public boolean is(String option) {
      return this.isSelected(option);
   }

   public boolean isSelected(String option) {
      Map<String, Boolean> map = this.value();
      return map != null && Boolean.TRUE.equals(map.get(option));
   }

   public void setSelected(String option, boolean state) {
      Map<String, Boolean> map = new LinkedHashMap<>(this.value());
      map.put(option, state);
      this.setValue(map);
   }

   public void toggleOption(String option) {
      this.setSelected(option, !this.isSelected(option));
   }

   public int getSelectedCount() {
      int count = 0;
      Map<String, Boolean> map = this.value();
      if (map != null) {
         for (String opt : this.options) {
            if (Boolean.TRUE.equals(map.get(opt))) {
               count++;
            }
         }
      }

      return count;
   }

   public int getTotalCount() {
      return this.options.size();
   }

   public String getCountText() {
      return this.getSelectedCount() + " / " + this.getTotalCount();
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
      StringBuilder sb = new StringBuilder();
      Map<String, Boolean> map = this.value();
      if (map != null) {
         for (String opt : this.options) {
            if (Boolean.TRUE.equals(map.get(opt))) {
               if (!sb.isEmpty()) {
                  sb.append(",");
               }

               sb.append(opt);
            }
         }
      }

      return sb.toString();
   }

   @Override
   public void deserialize(String data) {
      if (data != null) {
         Set<String> enabled = new HashSet<>(Arrays.asList(data.split(",")));
         Map<String, Boolean> map = new LinkedHashMap<>();

         for (String opt : this.options) {
            map.put(opt, enabled.contains(opt));
         }

         this.setValue(map);
      }
   }
}
