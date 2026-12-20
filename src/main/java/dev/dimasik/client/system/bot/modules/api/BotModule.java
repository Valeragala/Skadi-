package dev.dimasik.client.system.bot.modules.api;

import dev.dimasik.client.system.bot.setting.BooleanSetting;
import dev.dimasik.client.system.bot.setting.ButtonSetting;
import dev.dimasik.client.system.bot.setting.FloatSetting;
import dev.dimasik.client.system.bot.setting.ModeSetting;
import dev.dimasik.client.system.bot.setting.NumberSetting;
import dev.dimasik.client.system.bot.setting.Setting;
import dev.dimasik.client.system.bot.setting.StringSetting;
import dev.dimasik.client.system.bot.client.BotClient;
import dev.dimasik.client.system.bot.client.BotEventBus;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public abstract class BotModule {
   public final String name;
   public final String nameLower;
   public final String description;
   public volatile boolean enabled;
   public BotClient bot;
   public BotEventBus eventBus;
   public final List<Setting<?>> settings = new ArrayList<>();

   protected BotModule(String name, String description) {
      this.name = name;
      this.nameLower = name.toLowerCase(Locale.ROOT);
      this.description = description;
   }

   public void addSettings(Setting<?>... s) {
      Collections.addAll(this.settings, s);
   }

   public List<Setting<?>> getSettings() {
      return this.settings;
   }

   public final void bind(BotClient var1) {
      this.bot = var1;
      this.eventBus = var1 != null ? var1.getEventBus() : null;
   }

   public String getName() {
      return this.name;
   }

   public String getNameLower() {
      return this.nameLower;
   }

   public String getDescription() {
      return this.description;
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void toggle() {
      this.enabled = !this.enabled;

      try {
         if (this.enabled) {
            this.onEnable();
         } else {
            this.onDisable();
         }
      } catch (LinkageError | RuntimeException var2) {
         this.enabled = false;
         if (this.eventBus != null) {
            this.eventBus.unregister(this);
         }

         if (this.bot != null) {
            BotClient.LOGGER.error("Bot {} module {} toggle failed", this.bot.getName(), this.name, var2);
            this.bot.systemMessage("Модуль " + this.name + " отключён из-за ошибки: " + var2.getClass().getSimpleName());
         }
      }
   }

   public void setToggled(boolean var1) {
      if (var1 && !this.enabled) {
         this.toggle();
      }

      if (!var1 && this.enabled) {
         this.toggle();
      }
   }

   protected final void disableSelf() {
      this.setToggled(false);
   }

   public void onEnable() {
      if (this.eventBus != null) {
         this.eventBus.register(this);
      }
   }

   public void onDisable() {
      if (this.eventBus != null) {
         this.eventBus.unregister(this);
      }
   }

   public JsonObject save() {
      JsonObject obj = new JsonObject();
      obj.addProperty("enabled", this.enabled);
      if (!this.settings.isEmpty()) {
         JsonObject sets = new JsonObject();

         for (Setting<?> s : this.settings) {
            if (s instanceof BooleanSetting bs) {
               sets.addProperty(bs.name(), bs.getValue());
            } else if (s instanceof FloatSetting fs) {
               sets.addProperty(fs.name(), fs.get());
            } else if (s instanceof NumberSetting ns) {
               sets.addProperty(ns.name(), ns.getValue());
            } else if (s instanceof StringSetting ss) {
               sets.addProperty(ss.name(), ss.get());
            } else if (s instanceof ModeSetting ms) {
               sets.addProperty(ms.name(), ms.get());
            } else if (s.isPersistent() && !(s instanceof ButtonSetting)) {
               sets.addProperty(s.name(), s.serialize());
            }
         }

         obj.add("settings", sets);
      }

      return obj;
   }

   public void load(JsonObject obj) {
      if (obj != null) {
         if (obj.has("settings") && obj.get("settings").isJsonObject()) {
            JsonObject sets = obj.getAsJsonObject("settings");

            for (Setting<?> s : this.settings) {
               if (sets.has(s.name())) {
                  if (s instanceof BooleanSetting bs) {
                     bs.setValue(sets.get(bs.name()).getAsBoolean());
                  } else if (s instanceof FloatSetting fs) {
                     fs.setValue(sets.get(fs.name()).getAsFloat());
                  } else if (s instanceof NumberSetting ns) {
                     ns.setValue(sets.get(ns.name()).getAsDouble());
                  } else if (s instanceof StringSetting ss) {
                     ss.setValue(sets.get(ss.name()).getAsString());
                  } else if (s instanceof ModeSetting ms) {
                     ms.setMode(sets.get(ms.name()).getAsString());
                  } else if (s.isPersistent() && !(s instanceof ButtonSetting)) {
                     s.deserialize(sets.get(s.name()).getAsString());
                  }
               }
            }
         }

         if (obj.has("enabled")) {
            this.setToggled(obj.get("enabled").getAsBoolean());
         }
      }
   }
}
