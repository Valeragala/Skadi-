package dev.dimasik.client.module.render;

import com.google.gson.JsonObject;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.PreviewSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.graphics.ShaderComponent7;
import dev.dimasik.client.system.graphics.skadi.BlackHoleMotion;
import dev.dimasik.client.system.graphics.skadi.BlackHoleRenderer;
import dev.dimasik.client.system.graphics.skadi.SkadiGlowShapes;
import dev.dimasik.client.system.graphics.skadi.TargetFieldRenderer;
import dev.dimasik.client.system.graphics.skadi.TargetEspPreview;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import net.minecraft.world.entity.LivingEntity;

/** Displays Aura's current target, with an independent toggle and settings. */
public final class TargetESP extends Module {
   private final MultiChoiceSetting f_742;
   private final CheckboxSetting f_743;
   private final SliderSetting f_744;
   private final SliderSetting f_745;
   private final MultiChoiceSetting f_746;
   private final MultiChoiceSetting f_748;
   private final MultiChoiceSetting f_749;
   private final CheckboxSetting f_750;
   private final CheckboxSetting f_753;
   private final SliderSetting f_754;
   private final CheckboxSetting f_756;
   private final CheckboxSetting f_757;
   private final ColorSetting f_758;
   private final ColorSetting f_759;
   private final CheckboxSetting f_762;
   private final SliderSetting f_763;
   private final dev.dimasik.client.system.graphics.skadi.SkadiTargetEffects skadiEffects =
      new dev.dimasik.client.system.graphics.skadi.SkadiTargetEffects();
   private final MultiChoiceSetting imageType = new MultiChoiceSetting("Тип картинки", new ModuleEntry("Тип 1"), new ModuleEntry("Тип 2"), new ModuleEntry("Тип 3"), new ModuleEntry("Тип 4")).m_822(this::isImageSelected);
   private final SliderSetting imageSize = new SliderSetting("Размер картинки", 1.15F, 0.6F, 2.5F).m_828(0.05F).m_822(this::isImageSelected);
   private final SliderSetting freshSpeed = new SliderSetting("Скорость анимации", 1.0F, 0.2F, 3.0F)
      .m_828(0.05F).m_822(this::isFreshMode);
   private final SliderSetting glowSize = new SliderSetting("Размер", 1.0F, 0.5F, 2.0F)
      .m_828(0.05F).m_822(this::usesGlowControls);
   private final SliderSetting glowOpacity = new SliderSetting("Прозрачность", 0.75F, 0.2F, 1.0F)
      .m_828(0.05F).m_822(this::usesGlowControls);
   private final SliderSetting glowPower = new SliderSetting("Сила свечения", 0.9F, 0.2F, 2.0F)
      .m_828(0.05F).m_822(this::usesGlowControls);
   private final MultiChoiceSetting holeBirth = new MultiChoiceSetting("Появление дыры",
      new ModuleEntry(BlackHoleMotion.BIRTH_SINGULARITY), new ModuleEntry(BlackHoleMotion.BIRTH_SPIRAL))
      .m_822(this::isBlackHole);
   private final MultiChoiceSetting holeDeath = new MultiChoiceSetting("Исчезновение дыры",
      new ModuleEntry(BlackHoleMotion.DEATH_IMPLODE), new ModuleEntry(BlackHoleMotion.DEATH_DECAY))
      .m_822(this::isBlackHole);
   /** Off: the parts of the effect that swing behind the target are hidden by its body, walls still ignored. */
   private final CheckboxSetting throughTarget = new CheckboxSetting("Сквозь таргета", true)
      .m_822(this::isFreshMode);
   private final PreviewSetting preview = new PreviewSetting("Предпросмотр", 118.0F);
   private final AhEvent2<AimAssistEvent3> renderListener = this::renderTarget;
   /** The preview keeps its own effect state, so the box and the real target never fight over one animation. */
   private final dev.dimasik.client.system.graphics.skadi.SkadiTargetEffects previewEffects =
      new dev.dimasik.client.system.graphics.skadi.SkadiTargetEffects();
   private static final long HOLE_PREVIEW_CYCLE_MS = 6000L;
   private static final long HOLE_PREVIEW_SHOWN_MS = 4700L;
   private static final String f_897 = "Отображение цели";
   private static final String MODE_NEBULA = "Небула";
   private static final String MODE_HONEYCOMB = "Соты";
   private static final String MODE_VORTEX = "Вихрь";
   private static final String MODE_MERCURY = "Ртуть";
   private static final String MODE_PRISM = "Призма";
   private static final String MODE_GLASS = "Жидкое стекло";
   private static final String MODE_PLASMA = "Плазма";
   private static final String f_898 = "Квадрат";
   private static final String f_899 = "Кольцо";
   private static final String f_900 = "Кристалики";
   private static final String f_901_dna = "ДНК";
   private static final String f_901_scan = "Сканер";
   private static final String f_903 = "Обруч";
   private static final String f_905 = "Призраки";
   private static final String f_906 = "Ромбики";
   private static final String f_907 = "Треугольник";
   private static final String f_908 = "Сквозь стены";
   private static final String f_909 = "Размер частиц желе";
   private static final float f_910 = 0.2F;
   private static final float f_911 = 0.08F;
   private static final float f_912 = 0.45F;
   private static final float f_913 = 0.01F;
   private static final String f_914 = "Слои желе";
   private static final float f_915 = 14.0F;
   private static final float f_916 = 6.0F;
   private static final float f_917 = 22.0F;
   private static final String f_918 = "Тип кольца";
   private static final String f_919 = "Тип 1";
   private static final String f_920 = "Тип 2";
   private static final String f_921 = "Тип 3";
   private static final String f_922 = "Тип квадрата";
   private static final String f_923 = "Тип 1";
   private static final String f_924 = "Тип 2";
   private static final String f_925 = "Тип призраков";
   private static final String f_926 = "Тип 1";
   private static final String f_927 = "Тип 2";
   private static final String f_928 = "Тип 3";
   private static final String f_929 = "Тип 4";
   private static final String f_930 = "Тип 5";
   private static final String f_931 = "Тип 6";
   private static final String f_932 = "Тип 7";
   private static final String f_933 = "Тип 8";
   private static final String f_934 = "Тип кристалликов";
   private static final String f_935 = "Тип 1";
   private static final String f_936 = "Тип 2";
   private static final String f_937 = "Тип 3";
   private static final String f_938 = "Тип 4";
   private static final String f_939 = "Просвечивать кристаллы";
   private static final String f_941 = "Тип 1";
   private static final String f_945 = "Освещение";
   private static final String f_946 = "Скорость кольца";
   private static final float f_947 = 1.2F;
   private static final float f_948 = 0.1F;
   private static final float f_949 = 5.0F;
   private static final float f_950 = 0.1F;
   private static final String f_951 = "Кол-во душ";
   private static final float f_952 = 3.0F;
   private static final float f_953 = 4.0F;
   private static final String f_954 = "Красный при ударе";
   private static final String f_955 = "Авто цвет под тему";
   private static final String f_956 = "Цвет отображения";
   private static final int f_957 = -65400;
   private static final String f_958 = "Цвет градиента кристаллов";
   private static final int f_959 = -11486721;
   private static final String f_960 = "Свечение";
   private static final String f_961 = "Просвечивать";
   private static final String f_962 = "Искажение";
   private static final String f_963 = "Сила искажения";
   private static final float f_964 = 12.0F;
   private static final float f_965 = 3.0F;
   private static final float f_966 = 30.0F;
   private static final String f_978 = "Кольцо";
   private static final String f_979 = "Тип 3";
   private static final String f_980 = "Желе";
   private static final String f_981 = "Кольцо";
   private static final String f_982 = "Тип 3";
   private static final String f_1110 = "Призраки";
   private static final String f_1111 = "Тип 2";
   private static final String f_1112 = "Тип 4";
   private static final String f_1113 = "Тип 5";
   private static final String f_1114 = "Призраки";
   private static final String f_1115 = "Тип 2";
   private static final String f_1116 = "Тип 4";
   private static final String f_1117 = "Тип 5";
   private static final String f_1118 = "Призраки";
   private static final String f_1119 = "Тип 2";
   private static final String f_1120 = "Тип 4";
   private static final String f_1121 = "Тип 5";
   private static final String f_1122 = "Призраки";
   private static final String f_1123 = "Тип 2";
   private static final String f_1124 = "Ромбики";
   private static final String f_1125 = "Кольцо";
   private static final String f_1126 = "Тип 2";
   private static final String f_1127 = "Призраки";
   private static final String f_1128 = "Тип 2";
   private static final String f_1129 = "Тип 3";
   private static final String f_1130 = "Тип 4";
   private static final String f_1131 = "Тип 5";
   private static final String f_1132 = "Призраки";
   private static final String f_1133 = "Тип 6";
   private static final String f_1134 = "Кольцо";
   private static final String f_1135 = "Призраки";
   private static final String f_1136 = "Кристалики";
   private static final String f_1140 = "Кристалики";
   private static final String f_1141 = "Кристалики";
   private static final String f_1142 = "Призраки";
   private static final String f_1143 = "Квадрат";
   private static final String f_1144 = "Кольцо";

   public TargetESP() {
      super("TargetESP", "Отображает цель Aura", Category.RENDER);
      this.f_742 = new MultiChoiceSetting(
         f_897,
         new ModuleEntry("Картинка"),
         new ModuleEntry(f_899),
         new ModuleEntry(f_900),
         new ModuleEntry(f_901_dna),
         new ModuleEntry(f_905),
         new ModuleEntry(f_906),
         new ModuleEntry(f_907),
         new ModuleEntry(MODE_NEBULA),
         new ModuleEntry(MODE_HONEYCOMB),
         new ModuleEntry(MODE_VORTEX),
         new ModuleEntry(MODE_MERCURY),
         new ModuleEntry("Abyss"),
         new ModuleEntry("Bubble"),
         new ModuleEntry("Venom"),
         new ModuleEntry("Rift"),
         new ModuleEntry("Ink"),
         new ModuleEntry("Butterfly"),
         new ModuleEntry("Corruption"),
         new ModuleEntry("Solar Flare"),
         new ModuleEntry(MODE_GLASS),
         new ModuleEntry(MODE_PLASMA),
         new ModuleEntry(BlackHoleRenderer.MODE),
         new ModuleEntry(SkadiGlowShapes.MODE_SHARDS)
      );
      this.f_743 = new CheckboxSetting(f_908, true).m_822(() -> this.m_1077() || this.isFreshMode());
      this.f_744 = new SliderSetting(f_909, f_910, f_911, f_912).m_828(f_913).m_822(this::m_1077);
      this.f_745 = new SliderSetting(f_914, f_915, f_916, f_917).m_828(1.0F).m_822(this::m_1077);
      this.f_746 = new MultiChoiceSetting(f_918, new ModuleEntry(f_919), new ModuleEntry(f_920), new ModuleEntry(f_921), new ModuleEntry("Тип 4"), new ModuleEntry("Тип 5"))
         .m_822(() -> this.f_742.m_7568(f_1144));
      this.f_748 = new MultiChoiceSetting(
            f_925,
            new ModuleEntry(f_926),
            new ModuleEntry(f_927),
            new ModuleEntry(f_928),
            new ModuleEntry(f_929),
            new ModuleEntry(f_930)
         )
         .m_822(() -> this.f_742.m_7568(f_1142));
      this.f_749 = new MultiChoiceSetting(
            f_934, new ModuleEntry(f_935), new ModuleEntry(f_936), new ModuleEntry(f_937), new ModuleEntry(f_938)
         )
         .m_822(() -> this.f_742.m_7568(f_1141));
      this.f_750 = new CheckboxSetting(f_939, true).m_822(() -> this.f_742.m_7568(f_1140));
      this.f_753 = new CheckboxSetting(f_945, true).m_822(() -> this.f_742.m_7568(f_1136));
      this.f_754 = new SliderSetting(f_946, f_947, f_948, f_949).m_828(f_950).m_822(() -> this.f_742.m_7568(f_1134) && !this.m_1077() && !this.f_746.m_7568("Тип 5"));
      this.f_756 = new CheckboxSetting(f_954, true);
      this.f_757 = new CheckboxSetting(f_955, true);
      this.f_758 = new ColorSetting(f_956, false, f_957).m_822(() -> !this.f_757.m_8768());
      this.f_759 = new ColorSetting(f_958, false, f_959)
         .m_822(
            () -> (
                  this.f_742.m_7568(f_1124)
                     || this.f_742.m_7568(f_901_dna)
                     || this.isFreshMode()
                     || this.f_742.m_7568(f_1125) && this.f_746.m_7568(f_1126)
               )
               && !this.f_757.m_8768()
         );
      this.f_762 = new CheckboxSetting(f_962, true)
         .m_822(() -> !this.m_1077() && skadiMode() == null);
      this.f_763 = new SliderSetting(f_963, f_964, f_965, f_966)
         .m_828(1.0F)
         .m_822(
            () -> !this.m_1077()
               && skadiMode() == null
               && this.f_762.m_8768()
         );
      this.m_795(this.f_742, this.imageType, this.imageSize, this.f_746, this.f_748, this.f_749, this.f_750,
         this.f_753, this.f_754, this.holeBirth, this.holeDeath, this.freshSpeed, this.glowSize, this.glowOpacity, this.glowPower,
         this.f_757, this.f_758,
         this.f_759, this.f_762, this.f_763, this.f_756, this.f_743, this.throughTarget,
         this.f_744, this.f_745, this.preview);
   }

   /** True for the shapes added in this pass; they all share the speed slider and the through-walls toggle. */
   private boolean isFreshMode() {
      return this.f_742.m_7568(MODE_NEBULA) || this.f_742.m_7568(MODE_HONEYCOMB)
         || this.f_742.m_7568(MODE_VORTEX) || this.f_742.m_7568(MODE_MERCURY)
         || this.f_742.m_7568(MODE_PRISM) || this.f_742.m_7568(MODE_GLASS)
         || this.f_742.m_7568(MODE_PLASMA) || this.usesGlowControls();
   }

   /** Effects sharing the size, transparency and glow-strength sliders. */
   private boolean usesGlowControls() {
      String mode = this.f_742.m_7564().m_1181();
      return SkadiGlowShapes.isGlowMode(mode) || TargetFieldRenderer.supports(mode) || MODE_MERCURY.equals(mode)
         || BlackHoleRenderer.MODE.equals(mode);
   }

   private boolean isBlackHole() {
      return this.f_742.m_7568(BlackHoleRenderer.MODE);
   }

   private boolean m_1077() {
      return this.f_742.m_7568(f_978) && this.f_746.m_7568(f_979);
   }

   private void renderTarget(AimAssistEvent3 event) {
      if (skadiMode() != null) return;
      // While the ClickGui box is up the effect belongs to the dummy; the shape code keeps one target at a time.
      if (TargetEspPreview.get().active()) return;
      ShaderComponent7.m_7905(this.f_762.m_8768(), this.f_763.m_8768());
      ShaderComponent7.m_7919(false, true);
      ShaderComponent7.m_7889(this.f_743.m_8768(), this.f_744.m_8768(), this.f_745.m_8768().intValue());
      ShaderComponent7.m_7921(this.f_754.m_8768(), this.f_746.m_7564().m_1181(),
         3, this.f_756.m_8768(), this.f_748.m_7564().m_1181(),
         this.f_749.m_7564().m_1181(), this.f_750.m_8768(), f_941,
         false, this.f_753.m_8768(), f_923);
      int color = this.f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN) : this.f_758.m_8768();
      int second = this.f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO) : this.f_759.m_8768();
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura != null && aura.m_776() ? aura.m_1114() : null;
      skadiEffects.clear();
      ShaderComponent7.m_7914(event, target, this.f_742.m_7564().m_1181(), color, second);
   }

   public void renderSkadiAtLevelEnd(float tickDelta, com.mojang.blaze3d.buffers.GpuBufferSlice projection) {
      String mode = skadiMode();
      if (!m_776() || mode == null || f_11537.level == null || f_11537.player == null) return;
      if (TargetEspPreview.get().active()) return;
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura != null && aura.m_776() ? aura.m_1114() : null;
      int color = f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN) : f_758.m_8768();
      int second = f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO) : f_759.m_8768();
      boolean fresh = isFreshMode();
      float speed = fresh ? freshSpeed.m_8768() : f_754.m_8768();
      var frame = new dev.dimasik.client.system.graphics.skadi.ToshibaRender.RenderFrame(tickDelta, projection);
      skadiEffects.blackHoleStyle(holeBirth.m_7564().m_1181(), holeDeath.m_7564().m_1181());
      skadiEffects.draw(frame, target, mode, color, second, f_756.m_8768(), speed, imageSize.m_8768(),
         fresh && f_743.m_8768(), throughTarget.m_8768(), glowSize.m_8768(), glowOpacity.m_8768(),
         glowPower.m_8768());
   }

   private boolean isImageSelected() { return this.f_742.m_7568("Картинка"); }

   private String skadiMode() {
      if (this.f_742.m_7568("Картинка")) return "Картинка " + this.imageType.m_7564().m_1181().substring(4);
      if (this.f_742.m_7568("Призраки")) {
         return switch (this.f_748.m_7564().m_1181()) {
            case "Тип 2" -> "Призраки 2";
            case "Тип 3" -> "Призрачные орбиты";
            case "Тип 4" -> "Райдер";
            case "Тип 5" -> "Циркуль";
            default -> "Призраки";
         };
      }
      if (this.f_742.m_7568("Кольцо")) {
         if (this.f_746.m_7568("Тип 4")) return "Кольцо";
         if (this.f_746.m_7568("Тип 5")) return "Торус";
      }
      if (this.isFreshMode()) return this.f_742.m_7564().m_1181();
      return null;
   }

   /**
    * Draws the picked effect around the ClickGui dummy. {@code base} goes from a block around the dummy straight to a
    * pixel of the preview box, and the camera is already standing on the dummy, so the effect code needs no changes.
    */
   public void renderPreview(LivingEntity dummy, org.joml.Matrix4f base, float tickDelta) {
      if (dummy == null) return;
      com.mojang.blaze3d.buffers.GpuBufferSlice projection =
         com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrixBuffer();
      if (projection == null) return;
      int color = this.f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN) : this.f_758.m_8768();
      int second = this.f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO) : this.f_759.m_8768();
      String mode = this.skadiMode();
      if (mode != null) {
         boolean fresh = this.isFreshMode();
         float speed = fresh ? this.freshSpeed.m_8768() : this.f_754.m_8768();
         var frame = new dev.dimasik.client.system.graphics.skadi.ToshibaRender.RenderFrame(tickDelta, projection, base);
         // In a box there are no walls and no reason to hide anything behind the dummy.
         // The black hole's appear and disappear animations are picked here, so the box keeps replaying both.
         boolean shown = !this.isBlackHole() || System.currentTimeMillis() % HOLE_PREVIEW_CYCLE_MS < HOLE_PREVIEW_SHOWN_MS;
         this.previewEffects.blackHoleStyle(this.holeBirth.m_7564().m_1181(), this.holeDeath.m_7564().m_1181());
         this.previewEffects.draw(frame, shown ? dummy : null, mode, color, second, this.f_756.m_8768(), speed,
            this.imageSize.m_8768(), true, true, this.glowSize.m_8768(), this.glowOpacity.m_8768(),
            this.glowPower.m_8768());
      } else {
         ShaderComponent7.m_7905(this.f_762.m_8768(), this.f_763.m_8768());
         ShaderComponent7.m_7919(false, true);
         ShaderComponent7.m_7889(true, this.f_744.m_8768(), this.f_745.m_8768().intValue());
         ShaderComponent7.m_7921(this.f_754.m_8768(), this.f_746.m_7564().m_1181(),
            3, this.f_756.m_8768(), this.f_748.m_7564().m_1181(),
            this.f_749.m_7564().m_1181(), this.f_750.m_8768(), f_941,
            false, this.f_753.m_8768(), f_923);
         com.mojang.blaze3d.vertex.PoseStack matrices = new com.mojang.blaze3d.vertex.PoseStack();
         matrices.mulPose(base);
         AimAssistEvent3 event = new AimAssistEvent3(f_11537.getDeltaTracker(), matrices, null,
            dummy.position(), tickDelta, new org.joml.Matrix4f(), new org.joml.Matrix4f());
         ShaderComponent7.drawPreviewNow(event, dummy, this.f_742.m_7564().m_1181(), color, second);
      }
   }

   /** Called when the preview box closes: the effect state goes with it. */
   public void closePreview() {
      this.previewEffects.clear();
   }

   @Override
   public void m_732() {
      skadiEffects.clear();
      this.previewEffects.clear();
   }

   @Override
   public void m_791(JsonObject config) {
      super.m_791(config);
      if (this.f_748.m_7566() != null) this.f_748.m_1766("Тип 1");
      if (f_980.equals(this.f_742.m_7566())) {
         this.f_742.m_1766(f_981);
         this.f_746.m_1766(f_982);
      }

      // Квадрат, Сканер и Обруч (и их старые имена) убраны — переводим на ближайшие новые формы.
      String mode = this.f_742.m_7566();
      if ("Молнии".equals(mode)) {
         this.f_742.m_1766(f_900);
      } else if (f_898.equals(mode) || "Куб".equals(mode) || f_901_scan.equals(mode)
            || "Глитч".equals(mode)) {
         this.f_742.m_1766(MODE_HONEYCOMB);
      } else if (f_903.equals(mode) || "Пентограмма".equals(mode)) {
         this.f_742.m_1766(MODE_HONEYCOMB);
      }
   }

   /** Imports ESP settings from an older Aura config. New module settings can override these. */
   public void migrateLegacy(JsonObject settings, boolean enabled) {
      JsonObject legacy = new JsonObject();
      legacy.add("Settings", settings.deepCopy());
      legacy.addProperty("State", enabled);
      this.m_791(legacy);
   }
}
