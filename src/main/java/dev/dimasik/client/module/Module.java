package dev.dimasik.client.module;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.ClientSounds;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.ModeSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.PositionSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.StringSetting;
import dev.dimasik.client.system.ui.ClickGuiUtils;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.inventory.ArrowSwapComponent;
import dev.dimasik.client.system.ui.UiRenderUtils;
import dev.dimasik.client.system.hud.HudMode;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.animation.BoundedAnimation;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import lombok.Generated;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.joml.Vector2f;

public class Module implements MinecraftContext {
   private final ArrayList<Setting<?>> f_407 = new ArrayList<>();
   private final Consumer<Throwable> f_408 = Throwable::printStackTrace;
   private final KeyBind f_409 = new KeyBind(KeybindMode.TOGGLE, -1);
   private final BoundedAnimation f_410;
   private final String f_411;
   private final String f_412;
   private final Category f_413;
   public boolean f_414;
   private boolean f_415;
   private static final float f_416 = 15.0F;
   private static final String f_417 = "Модуль ";
   private static final String f_418 = " включён";
   private static final String f_419 = "H";
   private static final String f_420 = "Модуль ";
   private static final String f_421 = " выключен";
   private static final String f_422 = "I";
   private static final String f_423 = "State";
   private static final String f_424 = "Favorite";
   private static final String f_425 = "Key";
   private static final String f_426 = "Type";
   private static final String f_427 = ":";
   private static final String f_428 = "Settings";
   private static final String f_429 = "State";
   private static final String f_430 = "State";
   private static final String f_431 = "Favorite";
   private static final String f_432 = "Favorite";
   private static final String f_433 = "Key";
   private static final String f_434 = "Key";
   private static final String f_435 = "Type";
   private static final String f_436 = "Type";
   private static final String f_437 = "Settings";
   private static final String f_438 = "Settings";
   private static final String f_439 = ":";
   private static final String f_440 = ":";
   private static final String SETTING_KEY_SUFFIX = "$key";
   private static final String ENTRY_KEYS_SUFFIX = "$keys";

   @Generated
   public boolean m_776() {
      return this.f_414;
   }

   public void m_777() {
      this.f_414 = false;

      try {
         this.m_732();
      } catch (Throwable var2) {
         this.f_408.accept(var2);
      }

      DimasikClient.m_9057().m_9051().m_9715(this);
      if (!UiRenderUtils.m_2883() && f_11537.level != null && f_11537.player != null) {
         MutableComponent var1 = Component.empty()
            .append(Component.literal(ClickGuiUtils.m_801(f_420)))
            .append(Component.literal(this.f_411))
            .append(Component.literal(ClickGuiUtils.m_801(f_421)));
         ArrowSwapComponent.m_1784(f_422, var1, -1, HudMode.MODULES);
         ClientSounds.m_9460(false);
      }
   }

   public void m_778() {
   }

   @Generated
   public KeyBind m_779() {
      return this.f_409;
   }

   @Generated
   public ArrayList<Setting<?>> m_780() {
      return this.f_407;
   }

   public void m_781() {
      this.f_415 = !this.f_415;
   }

   public JsonObject m_782() {
      JsonObject var1 = new JsonObject();
      JsonObject var2 = new JsonObject();
      var1.addProperty(f_423, this.f_414);
      var1.addProperty(f_424, this.f_415);
      var1.addProperty(f_425, this.f_409.m_1369());
      var1.addProperty(f_426, this.f_409.m_1371().m_5840());

      for (Setting var4 : this.f_407) {
         if (var4 instanceof CheckboxSetting var5) {
            var2.addProperty(var5.configKey(), var5.m_8768());
            var2.addProperty(var5.configKey() + SETTING_KEY_SUFFIX, var5.m_5183().m_1369());
         } else if (var4 instanceof ColorSetting var6) {
            var2.addProperty(var6.configKey(), var6.storedColor());
         } else if (var4 instanceof SliderSetting var7) {
            var2.addProperty(var7.configKey(), Math.clamp(var7.m_8768(), var7.m_824(), var7.m_813()));
         } else if (var4 instanceof ModeSetting var8) {
            var2.addProperty(var8.configKey(), var8.m_8768());
         } else if (var4 instanceof IntegerSetting var9) {
            var2.addProperty(var9.configKey(), var9.m_8768());
         } else if (var4 instanceof PositionSetting var10) {
            var2.addProperty(var10.configKey(), var10.m_8768().x + f_439 + var10.m_8768().y);
         } else if (var4 instanceof MultiChoiceSetting var11) {
            JsonObject var17 = new JsonObject();
            String selected = var11.m_7566() != null ? var11.m_7566()
               : (var11.m_7564() == null ? "" : var11.m_7564().m_1181());
            var2.addProperty(var11.configKey(), selected);

            for (ModuleEntry var19 : var11.m_8768()) {
               var17.addProperty(var19.m_1181(), var19.m_1189().m_1369());
            }

            var2.add(var11.configKey() + ENTRY_KEYS_SUFFIX, var17);
         } else if (var4 instanceof ItemListSetting var12) {
            JsonObject var13 = new JsonObject();
            StringBuilder var14 = new StringBuilder();

            for (ModuleEntry var16 : var12.m_8768()) {
               var13.addProperty(var16.m_1181(), var16.m_1189().m_1369());
               if (var16.m_1187()) {
                  if (!var14.isEmpty()) {
                     var14.append(f_427);
                  }
                  var14.append(var16.m_1181());
               }
            }

            var2.addProperty(var12.configKey(), var14.toString());
            var2.add(var12.configKey() + ENTRY_KEYS_SUFFIX, var13);
         }
      }

      var1.add(f_428, var2);
      return var1;
   }

   @Generated
   public BoundedAnimation m_783() {
      return this.f_410;
   }

   public List<Setting<?>> m_784() {
      return this.f_407;
   }

   @Generated
   public Category m_785() {
      return this.f_413;
   }

   @Generated
   public boolean m_786() {
      return this.f_415;
   }

   public void m_732() {
   }

   public void m_787(boolean var1) {
      this.f_415 = var1;
   }

   @Generated
   public Consumer<Throwable> m_788() {
      return this.f_408;
   }

   public void m_789() {
      if (this.f_414) {
         this.m_777();
      } else {
         this.m_792();
      }
   }

   @Generated
   public void m_790(boolean var1) {
      this.f_414 = var1;
   }

   public void m_791(JsonObject var1) {
      if (var1 != null) {
         if (var1.has(f_429) && this.f_414 != var1.get(f_430).getAsBoolean()) {
            this.m_789();
         }

         if (var1.has(f_431)) {
            this.f_415 = var1.get(f_432).getAsBoolean();
         }

         if (var1.has(f_433)) {
            this.f_409.m_1367(var1.get(f_434).getAsInt());
         } else {
            this.f_409.m_1367(-1);
         }

         if (var1.has(f_435)) {
            this.f_409.m_1370(KeybindMode.m_5839(var1.get(f_436).getAsString()));
         }

         if (var1.has(f_437)) {
            JsonObject var2 = var1.getAsJsonObject(f_438);

            for (Setting var4 : this.f_407) {
               if (!(var4 instanceof StringSetting) && var2.has(var4.configKey())) {
                  try {
                     switch (var4) {
                        case CheckboxSetting var7:
                           JsonElement checkboxValue = var2.get(var4.configKey());
                           if (checkboxValue.isJsonPrimitive() && checkboxValue.getAsJsonPrimitive().isBoolean()) {
                              var7.m_823(checkboxValue.getAsBoolean());
                           } else {
                              // Older configs stored only the key code at this name.
                              var7.m_823(var7.m_8765());
                           }
                           var7.m_5183().m_1367(-1);
                           if (var2.has(var7.configKey() + SETTING_KEY_SUFFIX)) {
                              var7.m_5183().m_1367(var2.get(var7.configKey() + SETTING_KEY_SUFFIX).getAsInt());
                           } else if (checkboxValue.isJsonPrimitive() && checkboxValue.getAsJsonPrimitive().isNumber()) {
                              var7.m_5183().m_1367(checkboxValue.getAsInt());
                           }
                           break;
                        case ColorSetting var8:
                           var8.m_823(var2.get(var4.configKey()).getAsInt());
                           break;
                        case SliderSetting var9:
                           var9.m_829(var2.get(var9.configKey()).getAsFloat());
                           break;
                        case ModeSetting var10:
                           var10.m_823(var2.get(var4.configKey()).getAsString());
                           break;
                        case IntegerSetting var11:
                           var11.m_823(var2.get(var4.configKey()).getAsInt());
                           break;
                        case PositionSetting var12:
                           String[] var23 = var2.get(var4.configKey()).getAsString().split(f_439);
                           if (var23.length == 2) {
                              Vector2f var25 = new Vector2f(Float.parseFloat(var23[0]), Float.parseFloat(var23[1]));
                              var12.m_823(var25);
                           }
                           break;
                        case MultiChoiceSetting var13:
                           var13.m_1765();
                           JsonElement choiceValue = var2.get(var13.configKey());
                           if (choiceValue.isJsonPrimitive()) {
                              var13.m_1766(choiceValue.getAsString());
                           }
                           JsonObject choiceKeys = var2.has(var13.configKey() + ENTRY_KEYS_SUFFIX)
                              ? var2.getAsJsonObject(var13.configKey() + ENTRY_KEYS_SUFFIX)
                              : (choiceValue.isJsonObject() ? choiceValue.getAsJsonObject() : null);
                           if (choiceKeys != null) {
                              for (ModuleEntry entry : var13.m_8768()) {
                                 if (choiceKeys.has(entry.m_1181())) {
                                    entry.m_1189().m_1367(choiceKeys.get(entry.m_1181()).getAsInt());
                                 }
                              }
                           }
                           break;
                        case ItemListSetting var14:
                           var14.m_7146();
                           JsonElement listValue = var2.get(var14.configKey());
                           String[] var15 = listValue.isJsonPrimitive() ? listValue.getAsString().split(f_440) : new String[0];
                           for (ModuleEntry var17 : var14.m_8768()) {
                              if (listValue.isJsonPrimitive()) {
                                 var17.m_1183(false);
                                 for (String var21 : var15) {
                                    if (var17.m_1181().equals(var21)) {
                                       var17.m_1183(true);
                                    }
                                 }
                              }
                           }

                           JsonObject listKeys = var2.has(var14.configKey() + ENTRY_KEYS_SUFFIX)
                              ? var2.getAsJsonObject(var14.configKey() + ENTRY_KEYS_SUFFIX)
                              : (listValue.isJsonObject() ? listValue.getAsJsonObject() : null);
                           if (listKeys != null) {
                              for (ModuleEntry entry : var14.m_8768()) {
                                 if (listKeys.has(entry.m_1181())) {
                                    entry.m_1189().m_1367(listKeys.get(entry.m_1181()).getAsInt());
                                 }
                              }
                           }
                           continue;
                        default:
                     }
                  } catch (Exception var22) {
                     System.out.println(var22.getMessage());
                  }
               }
            }
         }
      }
   }

   public void m_792() {
      this.f_414 = true;

      try {
         this.m_778();
      } catch (Throwable var2) {
         this.f_408.accept(var2);
      }

      DimasikClient.m_9057().m_9051().m_9713(this);
      if (!UiRenderUtils.m_2883() && f_11537.level != null && f_11537.player != null) {
         MutableComponent var1 = Component.empty()
            .append(Component.literal(ClickGuiUtils.m_801(f_417)))
            .append(Component.literal(this.f_411))
            .append(Component.literal(ClickGuiUtils.m_801(f_418)));
         ArrowSwapComponent.m_1784(f_419, var1, -1, HudMode.MODULES);
         ClientSounds.m_9460(true);
      }
   }

   @Generated
   public String m_793() {
      return this.f_411;
   }

   public Module(String var1, String var2, Category var3) {
      this.f_410 = new BoundedAnimation(0.0F, f_416);
      this.f_414 = false;
      this.f_415 = false;
      this.f_411 = var1;
      this.f_412 = var2;
      this.f_413 = var3;
   }

   @Generated
   public String m_794() {
      return this.f_412;
   }

   public void m_795(Setting<?>... var1) {
      CheckboxSetting themeToggle = null;
      int colorCount = 0;
      for (Setting<?> setting : this.f_407) {
         if (setting instanceof CheckboxSetting checkbox && "Авто цвет под тему".equals(checkbox.m_8764())) {
            themeToggle = checkbox;
         }
      }
      for (Setting<?> setting : var1) {
         if (setting instanceof CheckboxSetting checkbox && "Авто цвет под тему".equals(checkbox.m_8764())) {
            themeToggle = checkbox;
         }
         if (setting instanceof ColorSetting color && !color.hasOwnThemeToggle()) {
            colorCount++;
         }
      }
      if (colorCount > 0) {
         if (themeToggle == null) {
            themeToggle = new CheckboxSetting("Авто цвет под тему", true);
            this.f_407.add(themeToggle);
         }
         int colorIndex = 0;
         for (Setting<?> setting : var1) {
            if (setting instanceof ColorSetting color && !color.hasOwnThemeToggle()) {
               ThemeColorRole role = colorIndex++ % 2 == 0 ? ThemeColorRole.MAIN : ThemeColorRole.MAIN_TWO;
               CheckboxSetting selectedToggle = themeToggle;
               color.linkToTheme(selectedToggle::m_8768, role);
            }
         }
      }
      this.f_407.addAll(List.of(var1));
   }
}
