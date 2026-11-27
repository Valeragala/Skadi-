package dev.dimasik.client.module.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.system.visual.AtmospherePostPipeline;
import com.google.gson.JsonObject;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.StringSetting;
import dev.dimasik.client.system.visual.BeautifulComponent;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.visual.AmbienceComponent;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.movement.AirStuckEvent2;
import dev.dimasik.client.system.visual.AmbienceUtils2;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

public final class Atmosphere extends Module {
   private final CheckboxSetting atmosphericEffects = new CheckboxSetting("Эффекты атмосферы", true);
   private final MultiChoiceSetting mode = new MultiChoiceSetting("Режим атмосферы", 0,
      new ModuleEntry("Рассвет"), new ModuleEntry("Осенняя дымка"), new ModuleEntry("Снегопад"), new ModuleEntry("Пепельный закат"))
      .m_822(atmosphericEffects::m_8768);
   private final SliderSetting density = new SliderSetting("Плотность", .35F, .05F, .8F).m_828(.01F).m_822(this::isDawn);
   private final SliderSetting scatterHeight = new SliderSetting("Высота рассеивания", 76, 60, 120).m_828(1).m_822(this::isDawn);
   private final SliderSetting godRays = new SliderSetting("Солнечные лучи", 75, 0, 100).m_828(1).m_822(this::isDawn);
   private final SliderSetting softness = new SliderSetting("Мягкость", 60, 0, 100).m_828(1).m_822(this::isDawn);
   private final ColorSetting dawnColor = new ColorSetting("Цвет рассвета", false, 0xffffad7a).m_822(this::isDawn);
   private final SliderSetting amount = new SliderSetting("Частицы", 50, 0, 100).m_828(1).m_822(this::isMood);
   private final SliderSetting speed = new SliderSetting("Скорость частиц", 100, 10, 300).m_828(5).m_822(this::isMood);
   private final SliderSetting wind = new SliderSetting("Ветер", 35, 0, 100).m_828(5).m_822(this::isMood);
   private final ModuleEntry volumetricFlakes = new ModuleEntry("Объёмные");
   private final MultiChoiceSetting flakeStyle = new MultiChoiceSetting("Вид снежинок", 0,
      new ModuleEntry("Простые"), volumetricFlakes).m_822(this::isSnow);
   private final SliderSetting snowSize = new SliderSetting("Размер снежинок", 50, 0, 100).m_828(5)
      .m_822(this::isSnow);
   private final SliderSetting haze = new SliderSetting("Дымка", 50, 0, 100).m_828(1).m_822(this::isMood);
   private final CheckboxSetting seasonalSurface = new CheckboxSetting("Покрытие блоков", true)
      .m_822(() -> isMood() && (modeIndex() == 1 || modeIndex() == 2));
   private final SliderSetting surfaceCoverage = new SliderSetting("Слой покрытия", 75, 0, 100).m_828(5)
      .m_822(() -> seasonalSurface.m_8768() && isMood() && (modeIndex() == 1 || modeIndex() == 2));
   private final SliderSetting seasonalChunks = new SliderSetting("Радиус эффектов (чанки)", 2, 1, 3).m_828(1)
      .m_822(() -> isMood() && (modeIndex() == 1 || modeIndex() == 2));
   private final CheckboxSetting fallingLeaves = new CheckboxSetting("Листопад с деревьев", true)
      .m_822(() -> isMood() && modeIndex() == 1);
   private final SliderSetting grade = new SliderSetting("Тонировка", 70, 0, 100).m_828(1).m_822(this::isMood);
   private final SliderSetting vignette = new SliderSetting("Виньетка", 40, 0, 100).m_828(1).m_822(this::isMood);
   private final CheckboxSetting customFog = new CheckboxSetting("Свой туман", false);
   private final SliderSetting fogDistance = new SliderSetting("Дальность тумана", 128, 16, 512).m_828(4).m_822(customFog::m_8768);
   private final SliderSetting fogStrength = new SliderSetting("Густота тумана", 85, 0, 100).m_828(5).m_822(customFog::m_8768);
   private final ColorSetting fogColor = new ColorSetting("Цвет тумана", false, 0xffffad7a).m_822(customFog::m_8768);
   private final SliderSetting wetShine;
   private final AtmospherePostPipeline atmospherePipeline = new AtmospherePostPipeline();

   public int modeIndex() {
      return Math.max(0, mode.m_8768().indexOf(mode.m_7564()));
   }

   private boolean isDawn() {
      return atmosphericEffects.m_8768() && modeIndex() == 0;
   }

   public boolean isMood() {
      return atmosphericEffects.m_8768() && modeIndex() != 0;
   }

   private boolean isSnow() {
      return atmosphericEffects.m_8768() && modeIndex() == 2;
   }

   public record PostSettings(boolean atmosphereEnabled, float wind, float snowSize,
      int fogColor, float fogDistance, float fogStrength, int seasonalChunks, float surfaceCoverage,
      boolean fallingLeaves, boolean volumetricSnow) {}

   private PostSettings postSettings() {
      return new PostSettings(atmosphericEffects.m_8768(), percent(wind), percent(snowSize), fogColor.m_8768(),
         customFog.m_8768() ? fogDistance.m_8768() : 0, percent(fogStrength),
         Math.clamp(seasonalChunks.m_8768().intValue(), 1, 3), seasonalSurface.m_8768() ? percent(surfaceCoverage) : 0,
         fallingLeaves.m_8768(), flakeStyle.m_7564() == volumetricFlakes);
   }

   private void renderAtmosphere(BeautifulComponent event) {
      if (!m_776() || Rain.m_6679() || f_11537.level == null || f_11537.player == null
         || f_11537.gameRenderer == null || event.m_5009() == null || event.m_5007() == null) return;
      Camera camera = f_11537.gameRenderer.mainCamera();
      if (camera == null || camera.getFluidInCamera() != FogType.NONE) return;
      // Finish the surface reflections before weather and fog, so they cannot wash out the fog color.
      m_9227(event);
      if (atmosphericEffects.m_8768() || customFog.m_8768()) {
         atmospherePipeline.render(camera, event.m_5007(), event.m_5009(),
            parameters(f_11537.level.getOverworldClockTime()), postSettings());
      } else {
         atmospherePipeline.reset();
      }
   }

   @Override
   public void m_778() {
      atmospherePipeline.reset();
   }

   @Override
   public void m_791(JsonObject config) {
      super.m_791(migrateAtmosphereSettings(config));
   }

   /** Preserve both the selected preset and its keybind when loading earlier configs. */
   public static JsonObject migrateAtmosphereSettings(JsonObject config) {
      if (config == null || !config.has("Settings") || !config.get("Settings").isJsonObject()) return config;
      JsonObject migrated = config.deepCopy();
      JsonObject settings = migrated.getAsJsonObject("Settings");
      String name = "Режим атмосферы";
      String[][] aliases = {{"Пыль", "Осенняя дымка"}, {"Снег", "Снегопад"}, {"Угли", "Пепельный закат"}};
      for (String[] alias : aliases) {
         if (settings.has(name) && settings.get(name).isJsonPrimitive()
            && alias[0].equals(settings.get(name).getAsString())) settings.addProperty(name, alias[1]);
         for (String key : new String[]{name, name + "$keys"}) {
            if (settings.has(key) && settings.get(key).isJsonObject()) {
               JsonObject keys = settings.getAsJsonObject(key);
               if (keys.has(alias[0])) {
                  if (!keys.has(alias[1])) keys.add(alias[1], keys.get(alias[0]));
                  keys.remove(alias[0]);
               }
            }
         }
      }
      return migrated;
   }

   private static final int f_33181 = 208;
   private static final Vec3[] f_33182 = new Vec3[]{
      new Vec3(Atmosphere.f_33255, Atmosphere.f_33256, 0.0),
      new Vec3(Atmosphere.f_33257, Atmosphere.f_33258, 0.0),
      new Vec3(0.0, Atmosphere.f_33259, Atmosphere.f_33260),
      new Vec3(0.0, Atmosphere.f_33261, Atmosphere.f_33262)
   };
   private final StringSetting f_33183;
   private final CheckboxSetting f_33184;
   private final SliderSetting f_33185;
   private final SliderSetting f_33186;
   private final MultiChoiceSetting f_33187;
   private final StringSetting f_33188;
   private final CheckboxSetting f_33189;
   private final SliderSetting f_33190;
   private final RenderPipeline f_33191;
   private final Matrix4f f_33192;
   private final Matrix4f f_33193;
   private final float[] f_33194;
   private final float[] f_33195;
   private final AhEvent2<BeautifulComponent> f_33196;
   private final AhEvent2<AirStuckEvent2> f_33197;
   private TextureTarget f_33198;
   private GpuBuffer f_33199;
   private final Atmosphere.x9KMS6OujxSFpXbI[] f_33200;
   private int f_33201;
   private static final String f_33202 = "Atmosphere";
   private static final String f_33203 = "Снегопад, рассвет, осенняя дымка, пепельный закат и мокрые поверхности";
   private static final String f_33204 = "Мокрый мир";
   private static final String f_33205 = "Мокрые поверхности";
   private static final String f_33206 = "Отражение";
   private static final float f_33207 = 70.0F;
   private static final float f_33208 = 100.0F;
   private static final float f_33209 = 5.0F;
   private static final String f_33210 = "Количество влаги";
   private static final float f_33211 = 60.0F;
   private static final float f_33212 = 100.0F;
   private static final float f_33213 = 5.0F;
   private static final String f_33214 = "Качество влаги";
   private static final String f_33215 = "Низкое";
   private static final String f_33216 = "Среднее";
   private static final String f_33217 = "Высокое";
   private static final String f_33218 = "Атмосфера";
   private static final String f_33219 = "Звуки дождя";
   private static final String f_33220 = "Громкость дождя";
   private static final float f_33221 = 0.65F;
   private static final float f_33222 = 0.05F;
   private static final String f_33223 = "dimasik/beautiful_wet_world";
   private static final String f_33224 = "hands_fullscreen";
   private static final String f_33225 = "beautiful_wet_world";
   private static final String f_33226 = "WetWorld";
   private static final String f_33227 = "SceneSampler";
   private static final String f_33228 = "DepthSampler";
   private static final long f_33229 = 3600000L;
   private static final float f_33230 = 1000.0F;
   private static final String f_33231 = "Низкое";
   private static final float f_33232 = 14.0F;
   private static final String f_33233 = "Высокое";
   private static final float f_33234 = 48.0F;
   private static final float f_33235 = 24.0F;
   private static final float f_33236 = 100.0F;
   private static final float f_33237 = 100.0F;
   private static final float f_33238 = 0.30F;
   private static final float f_33239 = 0.45F;
   private static final float f_33240 = 0.16F;
   private static final float f_33241 = 24.0F;
   private static final String f_33242 = "Atmosphere wet world";
   private static final String f_33243 = "WetWorld";
   private static final String f_33244 = "SceneSampler";
   private static final String f_33245 = "DepthSampler";
   private static final String f_33246 = "Atmosphere scene backup";
   private static final float f_33247 = 0.45F;
   private static final float f_33248 = 0.6F;
   private static final float f_33249 = 0.9F;
   private static final float f_33250 = 255.0F;
   private static final float f_33251 = 255.0F;
   private static final float f_33252 = 255.0F;
   private static final float f_33253 = (float) (Math.PI / 180.0);
   private static final String f_33254 = "Atmosphere wet world";
   private static final double f_33255 = -4.0;
   private static final double f_33256 = 1.5;
   private static final double f_33257 = 4.0;
   private static final double f_33258 = 1.5;
   private static final double f_33259 = 1.5;
   private static final double f_33260 = -4.0;
   private static final double f_33261 = 1.5;
   private static final double f_33262 = 4.0;

   private float[] m_9225(Camera var1, float var2) {
      float var3 = 0.0F;

      try {
         var3 = (Float)var1.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, var2) * f_33253;
      } catch (Throwable var5) {
      }

      this.f_33195[0] = -Mth.sin(var3);
      this.f_33195[1] = Mth.cos(var3);
      this.f_33195[2] = 0.0F;
      return this.f_33195;
   }

   private void m_9227(AimAssistEvent3 var1) {
      if (this.m_776()
         && this.f_33184.m_8768()
         && !Rain.m_6679()
         && f_11537.level != null
         && f_11537.player != null
         && f_11537.gameRenderer != null
         && var1.m_5007() != null
         && var1.m_5009() != null) {
         if (!(this.f_33185.m_8768() <= 0.0F) || !(this.f_33186.m_8768() <= 0.0F)) {
            Camera var2 = f_11537.gameRenderer.mainCamera();
            if (var2 != null && var2.getFluidInCamera() == FogType.NONE) {
               RenderTarget var3 = f_11537.gameRenderer.mainRenderTarget();
               if (var3 != null
                  && var3.getColorTexture() != null
                  && var3.getDepthTexture() != null
                  && var3.getColorTextureView() != null
                  && var3.getDepthTextureView() != null
                  && !var3.getDepthTexture().isClosed()) {
                  this.f_33192.set(var1.m_5009()).mul(var1.m_5007());
                  this.f_33193.set(this.f_33192).invert();
                  Vec3 var4 = var2.position();
                  float var5 = var1.m_5004();
                  CommandEncoder var6 = RenderSystem.getDevice().createCommandEncoder();
                  this.m_9232(var6, var3, var2, var4, var5);
               }
            }
         }
      }
   }

   private static void m_9228(CommandEncoder var0, RenderTarget var1, RenderTarget var2) {
      int var3 = Math.min(var1.width, var2.width);
      int var4 = Math.min(var1.height, var2.height);
      var0.copyTextureToTexture(var1.getColorTexture(), var2.getColorTexture(), 0, 0, 0, 0, 0, var3, var4);
   }

   private static GpuBuffer m_9230(GpuBuffer var0, String var1, int var2) {
      return var0 != null && !var0.isClosed() ? var0 : RenderSystem.getDevice().createBuffer(() -> var1, 136, var2);
   }

   private static void m_9231(GpuBuffer var0) {
      if (var0 != null && !var0.isClosed()) {
         var0.close();
      }
   }

   private void m_9232(CommandEncoder var1, RenderTarget var2, Camera var3, Vec3 var4, float var5) {
      this.m_9233(var2.width, var2.height);
      m_9228(var1, var2, this.f_33198);
      float var6 = (float)(System.currentTimeMillis() % f_33229) / f_33230;
      float var7 = this.f_33187.m_7568(f_33231) ? f_33232 : (this.f_33187.m_7568(f_33233) ? f_33234 : f_33235);
      float[] var8 = this.m_9234(var3, var5);
      float[] var9 = this.m_9225(var3, var5);
      boolean var10 = f_11537.level.dimensionType().hasSkyLight();
      MemoryStack var11 = MemoryStack.stackPush();

      try {
         ByteBuffer var12 = Std140Builder.onStack(var11, 208)
            .putMat4f(this.f_33192)
            .putMat4f(this.f_33193)
            .putVec4((float)var4.x, (float)var4.y, (float)var4.z, var6)
            .putVec4(var8[0], var8[1], var8[2], this.f_33185.m_8768() / f_33236)
            .putVec4(var9[0], var9[1], var9[2], this.f_33186.m_8768() / f_33237)
            .putVec4(f_33238, var10 ? f_33239 * this.wetShine.m_8768() / 70.0F : 0.0F, var7, f_33240)
            .putVec4(f_33241, 1.0F, 0.0F, 0.0F)
            .get();
         this.f_33199 = m_9230(this.f_33199, f_33242, 208);
         var1.writeToBuffer(this.f_33199.slice(), var12);
      } catch (Throwable var17) {
         if (var11 != null) {
            try {
               var11.close();
            } catch (Throwable var15) {
               var17.addSuppressed(var15);
            }
         }

         throw var17;
      }

      if (var11 != null) {
         var11.close();
      }

      RenderPass var18 = var1.createRenderPass(() -> f_33254, var2.getColorTextureView(), Optional.empty());

      try {
         var18.setPipeline(this.f_33191);
         var18.setUniform(f_33243, this.f_33199);
         var18.bindTexture(f_33244, this.f_33198.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         var18.bindTexture(f_33245, var2.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         var18.draw(3, 1, 0, 0);
      } catch (Throwable var16) {
         if (var18 != null) {
            try {
               var18.close();
            } catch (Throwable var14) {
               var16.addSuppressed(var14);
            }
         }

         throw var16;
      }

      if (var18 != null) {
         var18.close();
      }
   }

   private void m_9233(int var1, int var2) {
      int var3 = Math.max(1, var1);
      int var4 = Math.max(1, var2);
      if (this.f_33198 == null) {
         this.f_33198 = new TextureTarget(f_33246, var3, var4, false, GpuFormat.RGBA8_UNORM);
      } else {
         if (this.f_33198.width != var3 || this.f_33198.height != var4) {
            this.f_33198.resize(var3, var4);
         }
      }
   }

   private float[] m_9234(Camera var1, float var2) {
      float[] var3 = this.f_33194;
      if (atmosphericEffects.m_8768()) {
         VisualState state = parameters(f_11537.level.getOverworldClockTime());
         float[] horizon = state.skyHorizon();
         System.arraycopy(horizon, 0, var3, 0, 3);
         return var3;
      }
      var3[0] = f_33247;
      var3[1] = f_33248;
      var3[2] = f_33249;

      try {
         Object var4 = var1.attributeProbe().getValue(EnvironmentAttributes.SKY_COLOR, var2);
         if (var4 instanceof Integer var5) {
            var3[0] = (var5 >> 16 & 0xFF) / f_33250;
            var3[1] = (var5 >> 8 & 0xFF) / f_33251;
            var3[2] = (var5 & 0xFF) / f_33252;
         } else if (var4 instanceof Vector3f var6) {
            var3[0] = var6.x;
            var3[1] = var6.y;
            var3[2] = var6.z;
         } else if (var4 instanceof Vector4f var7) {
            var3[0] = var7.x;
            var3[1] = var7.y;
            var3[2] = var7.z;
         }
      } catch (Throwable var8) {
      }

      return var3;
   }

   public void m_9235() {
      this.atmospherePipeline.reset();
      this.m_9236();
      this.m_9237();
      m_9231(this.f_33199);
      this.f_33199 = null;
   }

   public Atmosphere() {
      super(f_33202, f_33203, Category.RENDER);
      this.f_33183 = new StringSetting(f_33204);
      this.f_33184 = new CheckboxSetting(f_33205, true);
      this.wetShine = new SliderSetting("Блеск", 70, 0, 100).m_828(5).m_822(this.f_33184::m_8768);
      this.f_33185 = new SliderSetting(f_33206, f_33207, 0.0F, f_33208).m_828(f_33209).m_822(this.f_33184::m_8768);
      this.f_33186 = new SliderSetting(f_33210, f_33211, 0.0F, f_33212).m_828(f_33213).m_822(this.f_33184::m_8768);
      this.f_33187 = new MultiChoiceSetting(
            f_33214, 1, new ModuleEntry(f_33215), new ModuleEntry(f_33216), new ModuleEntry(f_33217)
         )
         .m_822(this.f_33184::m_8768);
      this.f_33188 = new StringSetting(f_33218);
      this.f_33189 = new CheckboxSetting(f_33219, false);
      this.f_33190 = new SliderSetting(f_33220, f_33221, 0.0F, 1.0F).m_828(f_33222).m_822(this.f_33189::m_8768);
      this.f_33191 = AmbienceComponent.m_2718()
         .m_2726(f_33223)
         .m_2734(AmbienceUtils2.m_9312(f_33224))
         .m_2740(AmbienceUtils2.m_9312(f_33225))
         .m_2719(CompareOp.ALWAYS_PASS)
         .m_2737(false)
         .m_2725(false)
         .m_2727()
         .m_2739(AmbienceComponent.f_7670, PrimitiveTopology.TRIANGLES)
         .m_2729(f_33226, UniformType.UNIFORM_BUFFER)
         .m_2741(f_33227)
         .m_2741(f_33228)
         .m_2722();
      this.f_33192 = new Matrix4f();
      this.f_33193 = new Matrix4f();
      this.f_33194 = new float[3];
      this.f_33195 = new float[3];
      this.f_33196 = this::renderAtmosphere;
      this.f_33197 = var1 -> this.m_9238();
      this.f_33200 = new Atmosphere.x9KMS6OujxSFpXbI[f_33182.length];
      this.m_795(new StringSetting("Окружение"), atmosphericEffects, mode,
         new CheckboxSetting("Авто цвет под тему", false), density, scatterHeight, godRays, softness,
         dawnColor, amount, speed, wind, flakeStyle, snowSize, seasonalSurface, surfaceCoverage, seasonalChunks, fallingLeaves,
         haze, grade, vignette, customFog, fogDistance, fogStrength, fogColor);
      this.m_795(this.f_33183, this.f_33184, this.f_33185, this.f_33186, this.wetShine, this.f_33187, this.f_33188, this.f_33189, this.f_33190);
   }

   @Override
   public void m_732() {
      this.m_9235();
   }

   private void m_9236() {
      for (int var1 = 0; var1 < this.f_33200.length; var1++) {
         if (this.f_33200[var1] != null) {
            this.f_33200[var1].finish();
            f_11537.getSoundManager().stop(this.f_33200[var1]);
            this.f_33200[var1] = null;
         }
      }

      this.f_33201 = 0;
   }

   private void m_9237() {
      if (this.f_33198 != null) {
         this.f_33198.destroyBuffers();
         this.f_33198 = null;
      }
   }

   private void m_9238() {
      if (this.m_776() && this.f_33189.m_8768() && !(this.f_33190.m_8768() <= 0.0F) && f_11537.level != null && f_11537.player != null) {
         if (!f_11537.isPaused()) {
            SoundManager var1 = f_11537.getSoundManager();
            if (this.f_33201 > 0) {
               this.f_33201--;
            } else {
               for (int var2 = 0; var2 < this.f_33200.length; var2++) {
                  if (this.f_33200[var2] == null || !var1.isActive(this.f_33200[var2])) {
                     this.f_33200[var2] = new Atmosphere.x9KMS6OujxSFpXbI(var2);
                     var1.play(this.f_33200[var2]);
                     this.f_33201 = 20;
                  }
               }
            }
         }
      } else {
         this.m_9236();
      }
   }

   private final class x9KMS6OujxSFpXbI extends AbstractTickableSoundInstance {
      public final ClientLevel f_33173 = MinecraftContext.f_11537.level;
      public final Vec3 f_33174;
      public static final float f_33176 = 0.88F;
      public static final float f_33177 = 0.07F;
      public static final float f_33178 = 0.2F;
      public static final float f_33179 = 0.15F;
      public static final float f_33180 = 0.38F;

      public void finish() {
         this.stop();
      }

      public x9KMS6OujxSFpXbI(int var2) {
         super(SoundEvents.WEATHER_RAIN, SoundSource.MASTER, RandomSource.create());
         this.f_33174 = Atmosphere.f_33182[var2];
         this.looping = true;
         this.delay = 0;
         this.relative = false;
         this.attenuation = Attenuation.LINEAR;
         this.pitch = f_33176 + var2 * f_33177;
         this.volume = 0.0F;
         this.updatePosition();
      }

      public void tick() {
         if (MinecraftContext.f_11537.level == this.f_33173
            && MinecraftContext.f_11537.player != null
            && Atmosphere.this.m_776()
            && Atmosphere.this.f_33189.m_8768()) {
            this.updatePosition();
            float var1 = MinecraftContext.f_11537.gameRenderer.mainCamera().getFluidInCamera() == FogType.NONE ? 1.0F : f_33178;
            this.volume = Mth.lerp(f_33179, this.volume, Atmosphere.this.f_33190.m_8768() * f_33180 * var1);
         } else {
            this.stop();
         }
      }

      public void updatePosition() {
         Vec3 var1 = MinecraftContext.f_11537.gameRenderer.mainCamera().position().add(this.f_33174);
         this.x = var1.x;
         this.y = var1.y;
         this.z = var1.z;
      }

      public boolean canStartSilent() {
         return true;
      }
   }
    /** Native values; semantic color names are inferred for the independent renderer. */
    public VisualState parameters(long worldTime) {
        int index = modeIndex();
        if (index == 0) {
            int argb = dawnColor.m_8768();
            float[] warm = {(argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f};
            return new VisualState(0,
                mixLms(new float[]{.16f, .19f, .38f}, warm, .14f),
                scaled(warm, 1.12f, .88f, .62f), new float[]{.56f, .62f, .8f},
                mixLms(warm, new float[]{.95f, .55f, .63f}, .42f),
                new float[]{.6f, .67f, .82f}, scaled(warm, 1.08f, .94f, .72f),
                sunDirection(worldTime, .11f),
                clamp((float) density.m_8768(), .05f, .8f), (float) scatterHeight.m_8768(),
                percent(godRays), percent(softness), 0, 1, 0, 0, 0);
        }
        if (index == 2) {
            return new VisualState(2, new float[]{.43f, .50f, .58f}, new float[]{.72f, .77f, .81f},
                new float[]{.65f, .71f, .77f}, new float[]{.76f, .80f, .83f},
                new float[]{.38f, .45f, .51f}, new float[]{.85f, .90f, .94f},
                sunDirection(worldTime, .11f), 0, 76, 0, .45f,
                percent(amount), speed.m_8768() / 100f, percent(haze), percent(grade), percent(vignette));
        }
        int p = index - 1;
        return new VisualState(index, NativePalettes.rgb(p, 4), NativePalettes.rgb(p, 0x10),
            NativePalettes.rgb(p, 0x28), NativePalettes.rgb(p, 0x34),
            NativePalettes.rgb(p, 0x40), NativePalettes.rgb(p, 0x4c),
            sunDirection(worldTime, NativePalettes.value(p, 0x88)),
            0, 76, NativePalettes.sunEnabled(p) ? NativePalettes.value(p, 0x68) : 0, .35f,
            percent(amount), (float) speed.m_8768() / 100f,
            percent(haze) * NativePalettes.value(p, 0x8c) * 2, percent(grade), percent(vignette));
    }

    public record VisualState(int mode, float[] skyTop, float[] skyHorizon,
        float[] fogCool, float[] fogWarm, float[] shadow, float[] sunColor, float[] sunDirection,
        float density, float scatterHeight, float godRays, float softness,
        float amount, float speed, float haze, float grade, float vignette) {}

    /** Native RVA 0xedb20: day-time sign switches a fixed-height sun east/west. */
    public static float[] sunDirection(long worldTime, float elevation) {
        double cycle = Math.floorMod(worldTime, 24000L) / 24000.0 - .25;
        cycle -= Math.floor(cycle);
        double angle = (2 * cycle + .5 - Math.cos(cycle * Math.PI) * .5) / 3 * 2 * Math.PI;
        float sign = -(float) Math.sin((float) angle) < 0 ? -1 : 1;
        return new float[]{sign * (float) Math.cos(elevation), (float) Math.sin(elevation), 0};
    }

    /** Native RVA 0xed640: interpolate cube-root LMS, then return sRGB. */
    public static float[] mixLms(float[] a, float[] b, float weight) {
        float[] x = toLms(a), y = toLms(b);
        float t = clamp(weight, 0, 1);
        for (int i = 0; i < 3; i++) {
            float value = x[i] + (y[i] - x[i]) * t;
            x[i] = value * value * value;
        }
        return new float[]{
            srgb(4.0767417f*x[0] - 3.3077116f*x[1] + .23096994f*x[2]),
            srgb(-1.268438f*x[0] + 2.6097574f*x[1] - .34131938f*x[2]),
            srgb(-.0041960864f*x[0] - .70341861f*x[1] + 1.7076147f*x[2])};
    }
    private static float[] toLms(float[] color) {
        float r = linear(color[0]), g = linear(color[1]), b = linear(color[2]);
        return new float[]{
            (float) Math.cbrt(.41222147f*r + .53633255f*g + .051445995f*b),
            (float) Math.cbrt(.2119035f*r + .6806995f*g + .10739696f*b),
            (float) Math.cbrt(.08830246f*r + .28171885f*g + .6299787f*b)};
    }
    private static float linear(float v) {
        return v <= .04045f ? v / 12.92f : (float) Math.pow((v + .055f) / 1.055f, 2.4);
    }
    private static float srgb(float v) {
        v = clamp(v, 0, 1);
        return v <= .0031308f ? v * 12.92f : (float) (1.055 * Math.pow(v, 1 / 2.4) - .055);
    }
    private static float[] scaled(float[] a, float r, float g, float b) {
        return new float[]{clamp(a[0]*r,0,1), clamp(a[1]*g,0,1), clamp(a[2]*b,0,1)};
    }
    private static float percent(SliderSetting s) { return clamp((float) s.m_8768() / 100f, 0, 1); }
    public static float clamp(float v, float low, float high) {
        return Float.isNaN(v) ? low : Math.max(low, Math.min(high, v));
    }
/** Exact 0xac-byte palette records extracted from ClientGUI.dll, RVA 0x42f8e0.
 * Field meanings are partly inferred. Word 0 is an integer; word 36 is a flag.
 * This is original data, not the original shader implementation.
 */
private static final class NativePalettes {
    private NativePalettes() {}
    private static final int[][] WORDS = {
        {0x00000000, 0x3f000000, 0x3f23d70a, 0x3f6147ae, 0x3f570a3d, 0x3f4ccccd, 0x3f333333, 0x3f800000, 0x3f6e147b, 0x3f400000, 0x3f666666, 0x3f570a3d, 0x3f3851ec, 0x3f800000, 0x3f733333, 0x3f5c28f6, 0x3e99999a, 0x3e851eb8, 0x3e75c28f, 0x3f800000, 0x3f75c28f, 0x3f6147ae, 0x3f828f5c, 0x3f866666, 0x3f733333, 0x00000000, 0x3f666666, 0x3e99999a, 0x3eb33333, 0x3e19999a, 0x00000000, 0x3f800000, 0x3f800000, 0x3f800000, 0x3ed70a3d, 0x3eb33333, 0x00000001, 0x3e99999a, 0x3e6b851f, 0x3e051eb8, 0x3f59999a, 0x3f333333, 0x00000000},
        {0x00000001, 0x3f19999a, 0x3f2b851f, 0x3f47ae14, 0x3f5c28f6, 0x3f6147ae, 0x3f6e147b, 0x00000000, 0x00000000, 0x00000000, 0x3f570a3d, 0x3f6147ae, 0x3f70a3d7, 0x3f800000, 0x3f800000, 0x3f800000, 0x3e6147ae, 0x3e8f5c29, 0x3ecccccd, 0x3f733333, 0x3f7851ec, 0x3f800000, 0x3f800000, 0x3f733333, 0x3f400000, 0x00000000, 0x00000000, 0x00000000, 0x3f666666, 0x00000000, 0x00000000, 0x3f800000, 0x3f800000, 0x3f800000, 0x00000000, 0x3f0ccccd, 0x00000000, 0x3e23d70a, 0x3e3851ec, 0x3e75c28f, 0x3f800000, 0x3f266666, 0x3f800000},
        {0x00000002, 0x3d75c28f, 0x3d23d70a, 0x3d23d70a, 0x3f0ccccd, 0x3e6147ae, 0x3da3d70a, 0x3f800000, 0x3f000000, 0x3e4ccccd, 0x3e8f5c29, 0x3e23d70a, 0x3dcccccd, 0x3f800000, 0x3f0ccccd, 0x3e3851ec, 0x3e23d70a, 0x3d75c28f, 0x3d23d70a, 0x3f800000, 0x3f1eb852, 0x3e99999a, 0x3f4ccccd, 0x3f99999a, 0x3f800000, 0x3ca3d70a, 0x3eb33333, 0x3f19999a, 0x3f800000, 0x3ecccccd, 0x3f333333, 0x3f800000, 0x3f19999a, 0x3e99999a, 0x3df5c28f, 0x3f19999a, 0x00000001, 0x3e99999a, 0x3df5c28f, 0x3d23d70a, 0x3f333333, 0x3f333333, 0x00000000}
    };
    public static float value(int palette, int byteOffset) {
        if (palette < 0 || palette > 2 || byteOffset < 0 || byteOffset >= 0xac || byteOffset % 4 != 0)
            throw new IllegalArgumentException("Invalid native palette offset");
        return Float.intBitsToFloat(WORDS[palette][byteOffset / 4]);
    }
    public static float[] rgb(int palette, int byteOffset) {
        return new float[]{value(palette, byteOffset), value(palette, byteOffset + 4), value(palette, byteOffset + 8)};
    }
    public static boolean sunEnabled(int palette) { return WORDS[palette][0x90 / 4] != 0; }
}

}
