package dev.dimasik.client.system.world;

import dev.dimasik.client.system.core.ModuleEntry;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import lombok.Generated;

public final class EntityComponent16 {
   public static final String f_35231 = "Обычный";
   public static final String f_35232 = "Космос";
   public static final String f_35233 = "Плазма";
   public static final String f_35234 = "Стекло";
   public static final String f_35235 = "Обычное";
   public static final String f_35236 = "Мягкий неон";
   public static final String f_35237 = "Дымчатая аура";
   public static final String f_35238 = "Энергопоток";
   private final String f_35239;
   private final String f_35240;
   private final EntityComponent16.Class_9rSCnGK5awbHdLno f_35241;
   private final List<Setting<?>> f_35242 = new ArrayList<>();
   private final CheckboxSetting f_35243;
   private final CheckboxSetting f_35244;
   private final CheckboxSetting f_35245;
   private final CheckboxSetting simpleTag;

   public boolean simpleTag() {
      return this.simpleTag != null && this.simpleTag.m_8768();
   }
   private final CheckboxSetting f_35246;
   private final CheckboxSetting f_35247;
   private final CheckboxSetting f_35248;
   private final MultiChoiceSetting f_35249;
   private final ColorSetting f_35250;
   private final SliderSetting f_35251;
   private final CheckboxSetting f_35252;
   private final ColorSetting f_35253;
   private final SliderSetting f_35254;
   private final CheckboxSetting f_35255;
   private final SliderSetting f_35256;
   private final SliderSetting f_35257;
   private final MultiChoiceSetting f_35258;
   private final SliderSetting f_35259;
   private final SliderSetting f_35260;
   private final SliderSetting f_35261;
   private final SliderSetting f_35262;
   private final SliderSetting f_35263;
   private final SliderSetting f_35264;
   private final SliderSetting f_35265;
   private final SliderSetting f_35266;
   private final CheckboxSetting f_35267;
   private final ColorSetting f_35268;
   private final ColorSetting f_35269;
   private final SliderSetting f_35270;
   private static final String f_35271 = "Отображать";
   private static final String f_35272 = "Ник";
   private static final String f_35273 = "Броня";
   private static final String f_35274 = "Зачарования";
   private static final String f_35275 = "Цвет под тему";
   private static final String f_35276 = "Заливка";
   private static final String f_35277 = "Режим заливки";
   private static final String f_35278 = "Обычный";
   private static final String f_35279 = "Космос";
   private static final String f_35280 = "Плазма";
   private static final String f_35281 = "Стекло";
   private static final String f_35282 = "Цвет заливки";
   private static final String f_35283 = "Прозрачность заливки";
   private static final float f_35284 = 0.45F;
   private static final float f_35285 = 0.05F;
   private static final float f_35286 = 0.05F;
   private static final String f_35287 = "Обводка";
   private static final String f_35288 = "Свечение";
   private static final String f_35289 = "Вид свечения";
   private static final String f_35290 = "Обычное";
   private static final String f_35291 = "Мягкий неон";
   private static final String f_35292 = "Дымчатая аура";
   private static final String f_35293 = "Энергопоток";
   private static final String f_35294 = "Радиус свечения";
   private static final float f_35295 = 8.0F;
   private static final float f_35296 = 25.0F;
   private static final String f_35297 = "Яркость свечения";
   private static final float f_35298 = 3.0F;
   private static final float f_35299 = 0.05F;
   private static final String f_35300 = "Мягкость свечения";
   private static final float f_35301 = 0.7F;
   private static final float f_35302 = 0.1F;
   private static final float f_35303 = 1.5F;
   private static final float f_35304 = 0.05F;
   private static final String f_35305 = "Плотность ауры";
   private static final float f_35306 = 0.2F;
   private static final float f_35307 = 2.5F;
   private static final float f_35308 = 0.05F;
   private static final String f_35309 = "Размер завихрений";
   private static final float f_35310 = 0.3F;
   private static final float f_35311 = 3.0F;
   private static final float f_35312 = 0.05F;
   private static final String f_35313 = "Скорость ауры";
   private static final float f_35314 = 0.4F;
   private static final float f_35315 = 0.05F;
   private static final String f_35316 = "Скорость потока";
   private static final float f_35317 = 0.8F;
   private static final float f_35318 = 3.0F;
   private static final float f_35319 = 0.05F;
   private static final String f_35320 = "Ширина волн";
   private static final float f_35321 = 0.16F;
   private static final float f_35322 = 0.04F;
   private static final float f_35323 = 0.4F;
   private static final float f_35324 = 0.01F;
   private static final String f_35325 = "Изгиб волн";
   private static final float f_35326 = 3.0F;
   private static final float f_35327 = 0.05F;
   private static final String f_35328 = "Двухцветное свечение";
   private static final String f_35329 = "Первый цвет свечения";
   private static final int f_35330 = -10176769;
   private static final String f_35331 = "Второй цвет свечения";
   private static final int f_35332 = -3770113;
   private static final String f_35333 = "Скорость перелива";
   private static final float f_35334 = 0.3F;
   private static final float f_35335 = 0.05F;
   private static final String f_35336 = "Внутреннее свечение";
   private static final float f_35337 = 0.5F;
   private static final float f_35338 = 0.5F;
   private static final float f_35339 = 0.05F;
   private static final String f_35340 = "Цвет обводки";
   private static final String f_35341 = "Толщина";
   private static final float f_35342 = 3.0F;
   private static final String f_35343 = "Энергопоток";
   private static final String f_35344 = "Энергопоток";
   private static final String f_35345 = "Энергопоток";
   private static final String f_35346 = "Дымчатая аура";
   private static final String f_35347 = "Дымчатая аура";
   private static final String f_35348 = "Дымчатая аура";
   private static final String f_35349 = "Обычное";
   private static final String SETTING_KEY_SUFFIX = "$key";
   private static final String ENTRY_KEYS_SUFFIX = "$keys";

   @Generated
   public MultiChoiceSetting m_9597() {
      return this.f_35249;
   }

   @Generated
   public SliderSetting m_9599() {
      return this.f_35259;
   }

   @Generated
   public ColorSetting m_9600() {
      return this.f_35250;
   }

   @Generated
   public CheckboxSetting m_9601() {
      return this.f_35244;
   }

   @Generated
   public String m_9602() {
      return this.f_35240;
   }

   public JsonObject m_9603() {
      JsonObject var1 = new JsonObject();

      for (Setting var3 : this.f_35242) {
         String var4 = var3.m_8764();
         if (var3 instanceof CheckboxSetting var5) {
            var1.addProperty(var4, var5.m_8768());
            var1.addProperty(var4 + SETTING_KEY_SUFFIX, var5.m_5183().m_1369());
         } else if (var3 instanceof ColorSetting var6) {
            var1.addProperty(var4, var6.m_8768());
         } else if (var3 instanceof SliderSetting var7) {
            var1.addProperty(var4, var7.m_8768());
         } else if (var3 instanceof MultiChoiceSetting var8) {
            String selected = var8.m_7566() != null ? var8.m_7566()
               : (var8.m_7564() == null ? "" : var8.m_7564().m_1181());
            var1.addProperty(var4, selected);
            JsonObject var9 = new JsonObject();

            for (ModuleEntry var11 : var8.m_8768()) {
               var9.addProperty(var11.m_1181(), var11.m_1189().m_1369());
            }

            var1.add(var4 + ENTRY_KEYS_SUFFIX, var9);
         }
      }

      return var1;
   }

   @Generated
   public ColorSetting m_9604() {
      return this.f_35253;
   }

   @Generated
   public MultiChoiceSetting m_9607() {
      return this.f_35258;
   }

   public void m_9608(JsonObject var1) {
      for (Setting var3 : this.f_35242) {
         String var4 = var3.m_8764();
         JsonElement var5 = var1.get(var4);
         if (var5 != null) {
            try {
               if (var3 instanceof CheckboxSetting var6) {
                  if (var5.isJsonPrimitive() && var5.getAsJsonPrimitive().isBoolean()) {
                     var6.m_823(var5.getAsBoolean());
                  } else {
                     // Older configs stored the key code over the checkbox value.
                     var6.m_823(var6.m_8765());
                  }

                  JsonElement var17 = var1.get(var4 + SETTING_KEY_SUFFIX);
                  if (var17 == null && var5.isJsonPrimitive() && var5.getAsJsonPrimitive().isNumber()) {
                     var17 = var5;
                  }
                  var6.m_5183().m_1367(-1);
                  if (var17 != null && var17.isJsonPrimitive()) {
                     var6.m_5183().m_1367(var17.getAsInt());
                  }
               } else if (var3 instanceof ColorSetting var7) {
                  if (var5.isJsonPrimitive() && var5.getAsJsonPrimitive().isNumber()) {
                     var7.m_823(var5.getAsInt());
                  }
               } else if (var3 instanceof SliderSetting var8) {
                  if (var5.isJsonPrimitive()) {
                     float var16 = var5.getAsFloat();
                     if (Float.isFinite(var16)) {
                        var8.m_823(Math.clamp(var16, var8.m_824(), var8.m_813()));
                     }
                  }
               } else if (var3 instanceof MultiChoiceSetting var9) {
                  var9.m_1765();
                  if (var5.isJsonPrimitive()) {
                     var9.m_1766(var5.getAsString());
                  }

                  JsonElement var15 = var1.get(var4 + ENTRY_KEYS_SUFFIX);
                  if (var15 == null && var5.isJsonObject()) {
                     var15 = var5;
                  }
                  if (var15 != null && var15.isJsonObject()) {
                     for (ModuleEntry var12 : var9.m_8768()) {
                        JsonElement var13 = var15.getAsJsonObject().get(var12.m_1181());
                        if (var13 != null && var13.isJsonPrimitive()) {
                           var12.m_1189().m_1367(var13.getAsInt());
                        }
                     }
                  }
               }
            } catch (IllegalArgumentException | UnsupportedOperationException var14) {
            }
         }
      }
   }

   @Generated
   public ColorSetting m_9609() {
      return this.f_35268;
   }

   @Generated
   public CheckboxSetting m_9610() {
      return this.f_35267;
   }

   @Generated
   public SliderSetting m_9611() {
      return this.f_35266;
   }

   @Generated
   public EntityComponent16.Class_9rSCnGK5awbHdLno m_9612() {
      return this.f_35241;
   }

   @Generated
   public CheckboxSetting m_9613() {
      return this.f_35248;
   }

   @Generated
   public SliderSetting m_9615() {
      return this.f_35270;
   }

   @Generated
   public SliderSetting m_9616() {
      return this.f_35264;
   }

   public EntityComponent16(String var1, String var2, EntityComponent16.Class_9rSCnGK5awbHdLno var3, boolean var4) {
      this.f_35239 = var1;
      this.f_35240 = var2;
      this.f_35241 = var3;
      this.f_35243 = this.m_9641(new CheckboxSetting(f_35271, var4));
      this.f_35244 = this.m_9641(new CheckboxSetting(f_35272, true));
      if (var3 == EntityComponent16.Class_9rSCnGK5awbHdLno.PLAYER) {
         this.simpleTag = this.m_9641(new CheckboxSetting("Простой ник", false).m_822(this.f_35244::m_8768));
         this.f_35245 = this.m_9641(new CheckboxSetting(f_35273, true));
         this.f_35246 = this.m_9641(new CheckboxSetting(f_35274, false).m_822(this.f_35245::m_8768));
      } else {
         this.simpleTag = null;
         this.f_35245 = null;
         this.f_35246 = null;
      }

      this.f_35247 = this.m_9641(new CheckboxSetting(f_35275, false));
      this.f_35248 = this.m_9641(new CheckboxSetting(f_35276, false));
      this.f_35249 = this.m_9641(
         new MultiChoiceSetting(
               f_35277,
               new ModuleEntry(f_35278),
               new ModuleEntry(f_35279),
               new ModuleEntry(f_35280),
               new ModuleEntry(f_35281)
            )
            .m_822(this.f_35248::m_8768)
      );
      this.f_35250 = this.m_9641(new ColorSetting(f_35282, false, -1).m_822(() -> this.f_35248.m_8768() && !this.f_35247.m_8768()));
      this.f_35251 = this.m_9641(new SliderSetting(f_35283, f_35284, f_35285, 1.0F).m_828(f_35286).m_822(this.f_35248::m_8768));
      this.f_35252 = this.m_9641(new CheckboxSetting(f_35287, false));
      this.f_35255 = this.m_9641(new CheckboxSetting(f_35288, false));
      this.f_35258 = this.m_9641(
         new MultiChoiceSetting(
               f_35289,
               new ModuleEntry(f_35290),
               new ModuleEntry(f_35291),
               new ModuleEntry(f_35292),
               new ModuleEntry(f_35293)
            )
            .m_822(this.f_35255::m_8768)
      );
      this.f_35256 = this.m_9641(new SliderSetting(f_35294, f_35295, 1.0F, f_35296).m_828(1.0F).m_822(() -> this.f_35255.m_8768()));
      this.f_35259 = this.m_9641(new SliderSetting(f_35297, 1.0F, 0.0F, f_35298).m_828(f_35299).m_822(this.f_35255::m_8768));
      this.f_35260 = this.m_9641(
         new SliderSetting(f_35300, f_35301, f_35302, f_35303).m_828(f_35304).m_822(() -> this.f_35255.m_8768() && !this.f_35258.m_7568(f_35349))
      );
      this.f_35261 = this.m_9641(
         new SliderSetting(f_35305, 1.0F, f_35306, f_35307).m_828(f_35308).m_822(() -> this.f_35255.m_8768() && this.f_35258.m_7568(f_35348))
      );
      this.f_35262 = this.m_9641(
         new SliderSetting(f_35309, 1.0F, f_35310, f_35311).m_828(f_35312).m_822(() -> this.f_35255.m_8768() && this.f_35258.m_7568(f_35347))
      );
      this.f_35263 = this.m_9641(
         new SliderSetting(f_35313, f_35314, 0.0F, 2.0F).m_828(f_35315).m_822(() -> this.f_35255.m_8768() && this.f_35258.m_7568(f_35346))
      );
      this.f_35264 = this.m_9641(
         new SliderSetting(f_35316, f_35317, 0.0F, f_35318).m_828(f_35319).m_822(() -> this.f_35255.m_8768() && this.f_35258.m_7568(f_35345))
      );
      this.f_35265 = this.m_9641(
         new SliderSetting(f_35320, f_35321, f_35322, f_35323).m_828(f_35324).m_822(() -> this.f_35255.m_8768() && this.f_35258.m_7568(f_35344))
      );
      this.f_35266 = this.m_9641(
         new SliderSetting(f_35325, 1.0F, 0.0F, f_35326).m_828(f_35327).m_822(() -> this.f_35255.m_8768() && this.f_35258.m_7568(f_35343))
      );
      this.f_35267 = this.m_9641(new CheckboxSetting(f_35328, false).m_822(this.f_35255::m_8768));
      this.f_35268 = this.m_9641(
         new ColorSetting(f_35329, false, f_35330).m_822(() -> this.f_35255.m_8768() && this.f_35267.m_8768() && !this.f_35247.m_8768())
      );
      this.f_35269 = this.m_9641(
         new ColorSetting(f_35331, false, f_35332).m_822(() -> this.f_35255.m_8768() && this.f_35267.m_8768() && !this.f_35247.m_8768())
      );
      this.f_35270 = this.m_9641(new SliderSetting(f_35333, f_35334, 0.0F, 2.0F).m_828(f_35335).m_822(() -> this.f_35255.m_8768() && this.f_35267.m_8768()));
      this.f_35257 = this.m_9641(new SliderSetting(f_35336, f_35337, 0.0F, f_35338).m_828(f_35339).m_822(() -> this.f_35255.m_8768()));
      this.f_35253 = this.m_9641(new ColorSetting(f_35340, -1).m_822(() -> (this.f_35252.m_8768() || this.f_35255.m_8768()) && !this.f_35247.m_8768()));
      this.f_35254 = this.m_9641(new SliderSetting(f_35341, 2.0F, 1.0F, f_35342).m_828(1.0F).m_822(this.f_35252::m_8768));
   }

   @Generated
   public CheckboxSetting m_9617() {
      return this.f_35245;
   }

   @Generated
   public SliderSetting m_9618() {
      return this.f_35251;
   }

   @Generated
   public CheckboxSetting m_9619() {
      return this.f_35255;
   }

   @Generated
   public CheckboxSetting m_9620() {
      return this.f_35247;
   }

   @Generated
   public List<Setting<?>> m_9621() {
      return this.f_35242;
   }

   @Generated
   public CheckboxSetting m_9622() {
      return this.f_35246;
   }

   @Generated
   public SliderSetting m_9624() {
      return this.f_35263;
   }

   @Generated
   public ColorSetting m_9625() {
      return this.f_35269;
   }

   @Generated
   public SliderSetting m_9626() {
      return this.f_35262;
   }

   @Generated
   public SliderSetting m_9627() {
      return this.f_35265;
   }

   @Generated
   public String m_9628() {
      return this.f_35239;
   }

   @Generated
   public SliderSetting m_9630() {
      return this.f_35260;
   }

   @Generated
   public SliderSetting m_9632() {
      return this.f_35256;
   }

   @Generated
   public CheckboxSetting m_9635() {
      return this.f_35243;
   }

   @Generated
   public SliderSetting m_9636() {
      return this.f_35254;
   }

   @Generated
   public SliderSetting m_9638() {
      return this.f_35257;
   }

   @Generated
   public CheckboxSetting m_9640() {
      return this.f_35252;
   }

   private <S extends Setting<?>> S m_9641(S var1) {
      this.f_35242.add(var1);
      return (S)var1;
   }

   @Generated
   public SliderSetting m_9642() {
      return this.f_35261;
   }

   public enum Class_9rSCnGK5awbHdLno {
      PLAYER,
      LIVING,
      ITEM;
   }
}
