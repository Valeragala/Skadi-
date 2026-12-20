package dev.dimasik.client.system.bot.setting;

import java.util.List;

public class ListSetting extends MultiBooleanSetting {
   public ListSetting(String name, BooleanSetting... settings) {
      super(name, settings);
   }

   public ListSetting(String name, String description, List<String> options, List<String> defaultEnabled) {
      super(name, description, options, defaultEnabled);
   }

   public static ListSetting of(String name, BooleanSetting... settings) {
      return new ListSetting(name, settings);
   }
}
