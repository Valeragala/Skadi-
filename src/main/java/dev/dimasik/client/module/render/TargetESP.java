package dev.dimasik.client.module.render;

import com.google.gson.JsonObject;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.module.combat.Aura;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.graphics.ShaderComponent7;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.LivingEntity;

/** Displays Aura's current target, with an independent toggle and settings. */
public final class TargetESP extends Module {
   private final MultiChoiceSetting f_742;
   private final CheckboxSetting f_743;
   private final SliderSetting f_744;
   private final SliderSetting f_745;
   private final MultiChoiceSetting f_746;
   private final MultiChoiceSetting f_747;
   private final MultiChoiceSetting f_748;
   private final MultiChoiceSetting f_749;
   private final CheckboxSetting f_750;
   private final MultiChoiceSetting f_751;
   private final CheckboxSetting f_752;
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
   private final CheckboxSetting preview = new CheckboxSetting("Предпросмотр на себе", false);
   private final AhEvent2<AimAssistEvent3> renderListener = this::renderTarget;
   private final AhEvent2<AhEvent3> previewListener = event -> this.updatePreview();
   private CameraType previousCamera;
   private Object previewPlayer;
   private static final String f_897 = "Отображение цели";
   private static final String f_898 = "Квадрат";
   private static final String f_899 = "Кольцо";
   private static final String f_900 = "Кристалики";
   private static final String f_901 = "Куб";
   private static final String f_902 = "Молнии";
   private static final String f_903 = "Обруч";
   private static final String f_904 = "Пентограмма";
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
   private static final String f_940 = "Тип молний";
   private static final String f_941 = "Тип 1";
   private static final String f_942 = "Тип 2";
   private static final String f_943 = "Тип 3";
   private static final String f_944 = "Просвечивать";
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
   private static final String f_1137 = "Молнии";
   private static final String f_1138 = "Молнии";
   private static final String f_1139 = "Молнии";
   private static final String f_1140 = "Кристалики";
   private static final String f_1141 = "Кристалики";
   private static final String f_1142 = "Призраки";
   private static final String f_1143 = "Квадрат";
   private static final String f_1144 = "Кольцо";

   public TargetESP() {
      super("TargetESP", "Отображает цель Aura", Category.RENDER);
      this.f_742 = new MultiChoiceSetting(
         f_897,
         new ModuleEntry(f_898),
         new ModuleEntry("Картинка"),
         new ModuleEntry(f_899),
         new ModuleEntry(f_900),
         new ModuleEntry(f_901),
         new ModuleEntry(f_902),
         new ModuleEntry(f_903),
         new ModuleEntry(f_904),
         new ModuleEntry(f_905),
         new ModuleEntry(f_906),
         new ModuleEntry(f_907)
      );
      this.f_743 = new CheckboxSetting(f_908, true).m_822(this::m_1077);
      this.f_744 = new SliderSetting(f_909, f_910, f_911, f_912).m_828(f_913).m_822(this::m_1077);
      this.f_745 = new SliderSetting(f_914, f_915, f_916, f_917).m_828(1.0F).m_822(this::m_1077);
      this.f_746 = new MultiChoiceSetting(f_918, new ModuleEntry(f_919), new ModuleEntry(f_920), new ModuleEntry(f_921), new ModuleEntry("Тип 4"), new ModuleEntry("Тип 5"))
         .m_822(() -> this.f_742.m_7568(f_1144));
      this.f_747 = new MultiChoiceSetting(f_922, new ModuleEntry(f_923), new ModuleEntry(f_924)).m_822(() -> this.f_742.m_7568(f_1143));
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
      this.f_751 = new MultiChoiceSetting(f_940, new ModuleEntry(f_941), new ModuleEntry(f_942), new ModuleEntry(f_943))
         .m_822(() -> this.f_742.m_7568(f_1139));
      this.f_752 = new CheckboxSetting(f_944, false).m_822(() -> this.f_742.m_7568(f_1138));
      this.f_753 = new CheckboxSetting(f_945, true).m_822(() -> this.f_742.m_7568(f_1136) || this.f_742.m_7568(f_1137));
      this.f_754 = new SliderSetting(f_946, f_947, f_948, f_949).m_828(f_950).m_822(() -> this.f_742.m_7568(f_1134) && !this.m_1077() && !this.f_746.m_7568("Тип 5"));
      this.f_756 = new CheckboxSetting(f_954, true);
      this.f_757 = new CheckboxSetting(f_955, true);
      this.f_758 = new ColorSetting(f_956, false, f_957).m_822(() -> !this.f_757.m_8768());
      this.f_759 = new ColorSetting(f_958, false, f_959)
         .m_822(
            () -> (
                  this.f_742.m_7568(f_1124)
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
      this.m_795(this.f_742, this.imageType, this.imageSize, this.f_747, this.f_746, this.f_748, this.f_749, this.f_750,
         this.f_751, this.f_752, this.f_753, this.f_754, this.f_757, this.f_758,
         this.f_759, this.f_762, this.f_763, this.f_756, this.f_743,
         this.f_744, this.f_745, this.preview);
   }

   private boolean m_1077() {
      return this.f_742.m_7568(f_978) && this.f_746.m_7568(f_979);
   }

   public boolean isSelfPreviewActive() {
      return this.m_776() && this.preview.m_8768() && f_11537.player != null && f_11537.level != null;
   }

   private void renderTarget(AimAssistEvent3 event) {
      if (skadiMode() != null) return;
      ShaderComponent7.m_7905(this.f_762.m_8768(), this.f_763.m_8768());
      ShaderComponent7.m_7919(false, true);
      ShaderComponent7.m_7889(this.f_743.m_8768(), this.f_744.m_8768(), this.f_745.m_8768().intValue());
      ShaderComponent7.m_7921(this.f_754.m_8768(), this.f_746.m_7564().m_1181(),
         3, this.f_756.m_8768(), this.f_748.m_7564().m_1181(),
         this.f_749.m_7564().m_1181(), this.f_750.m_8768(), this.f_751.m_7564().m_1181(),
         this.f_752.m_8768(), this.f_753.m_8768(), this.f_747.m_7564().m_1181());
      int color = this.f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN) : this.f_758.m_8768();
      int second = this.f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO) : this.f_759.m_8768();
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = this.isSelfPreviewActive() ? f_11537.player
         : aura != null && aura.m_776() ? aura.m_1114() : null;
      skadiEffects.clear();
      ShaderComponent7.m_7914(event, target, this.f_742.m_7564().m_1181(), color, second);
   }

   public void renderSkadiAtLevelEnd(float tickDelta, com.mojang.blaze3d.buffers.GpuBufferSlice projection) {
      String mode = skadiMode();
      if (!m_776() || mode == null || f_11537.level == null || f_11537.player == null) return;
      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = isSelfPreviewActive() ? f_11537.player
         : aura != null && aura.m_776() ? aura.m_1114() : null;
      int color = f_757.m_8768() ? ThemeEditor.m_3820(ThemeColorRole.MAIN) : f_758.m_8768();
      var frame = new dev.dimasik.client.system.graphics.skadi.ToshibaRender.RenderFrame(tickDelta, projection);
      skadiEffects.draw(frame, target, mode, color, f_756.m_8768(), f_754.m_8768(), imageSize.m_8768());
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
      return null;
   }

   private void updatePreview() {
      if (this.preview.m_8768() && f_11537.player != null && f_11537.level != null) {
         if (this.previewPlayer != f_11537.player) {
            this.stopPreview();
            this.previewPlayer = f_11537.player;
            this.previousCamera = f_11537.options.getCameraType();
            f_11537.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         }
      } else {
         this.stopPreview();
      }
   }

   private void stopPreview() {
      if (this.previousCamera != null && f_11537.options.getCameraType() == CameraType.THIRD_PERSON_BACK)
         f_11537.options.setCameraType(this.previousCamera);
      this.previousCamera = null;
      this.previewPlayer = null;
   }

   @Override
   public void m_732() {
      skadiEffects.clear();
      this.preview.m_823(false);
      this.stopPreview();
   }

   @Override
   public JsonObject m_782() {
      JsonObject config = super.m_782();
      config.getAsJsonObject("Settings").addProperty(this.preview.m_8764(), false);
      return config;
   }

   @Override
   public void m_791(JsonObject config) {
      super.m_791(config);
      if (this.f_748.m_7566() != null) this.f_748.m_1766("Тип 1");
      this.preview.m_823(false);
      if (f_980.equals(this.f_742.m_7566())) {
         this.f_742.m_1766(f_981);
         this.f_746.m_1766(f_982);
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
