package dev.dimasik.client.system.ui;


import com.google.gson.JsonObject;

public final class ClickGuiComponent {
   private static boolean f_15703;
   private static boolean f_15704 = true;
   private static float f_15705 = 1.0F;
   private static int f_15706 = 2;
   private static ClickGuiComponent.K4ufvBpHGycE5Var f_15707 = ClickGuiComponent.K4ufvBpHGycE5Var.DEFAULT;
   public enum Style {
      CLASSIC("classic", "Старый", "Old"),
      NEO("neo", "Новый", "New");

      private final String key, ru, en;

      Style(String key, String ru, String en) {
         this.key = key;
         this.ru = ru;
         this.en = en;
      }

      public String label() {
         return ClickGuiUtils.m_804(ru, en);
      }
   }

   /** Чем заканчивается закрытие нового меню: сразу на экране или после того, как оно повисело в мире. */
   public enum CloseAnimation {
      NONE("default", "Обычная", "Default"),
      GLASS("glass", "Стекло", "Glass"),
      DUST("dust", "Пыль", "Dust"),
      VORTEX("vortex", "Воронка", "Vortex");

      private final String key, ru, en;

      CloseAnimation(String key, String ru, String en) {
         this.key = key;
         this.ru = ru;
         this.en = en;
      }

      public String label() {
         return ClickGuiUtils.m_804(ru, en);
      }
   }

   private static Style style = Style.NEO;
   private static final String STYLE_KEY = "Style";
   public static final int SHADER_NONE = 0;
   public static final int SHADER_NEBULA = 1;
   public static final int SHADER_GLASS = 2;
   public static final int SHADER_WAVES = 3;
   public static final int SHADER_TOPO = 4;
   private static int backgroundShader = SHADER_NONE;
   private static final String SHADER_KEY = "BgShader";
   private static boolean keepInWorld = true;
   private static final String WORLD_KEY = "KeepInWorld";
   private static CloseAnimation closeAnimation = CloseAnimation.NONE;
   private static final String CLOSE_KEY = "CloseAnimation";
   private static final float f_15708 = 100.0F;
   private static final float f_15709 = 100.0F;
   private static final float f_15710 = 0.7F;
   private static final float f_15711 = 1.2F;
   private static final String f_15712 = "Language";
   private static final String f_15713 = "English";
   private static final String f_15714 = "Русский";
   private static final String f_15715 = "Hints";
   private static final String f_15716 = "Scale";
   private static final String f_15717 = "Quality";
   private static final String f_15718 = "Layout";
   private static final String f_15719 = "Language";
   private static final String f_15720 = "English";
   private static final String f_15721 = "Language";
   private static final String f_15722 = "Hints";
   private static final String f_15723 = "Hints";
   private static final String f_15724 = "Scale";
   private static final String f_15725 = "Scale";
   private static final String f_15726 = "Quality";
   private static final String f_15727 = "Quality";
   private static final String f_15728 = "Layout";
   private static final String f_15729 = "Layout";
   private static final String f_15730 = "Layout";

   public static ClickGuiComponent.K4ufvBpHGycE5Var m_5484() {
      return f_15707;
   }

   public static int m_5485() {
      return f_15706;
   }

   public static JsonObject m_5486() {
      JsonObject var0 = new JsonObject();
      var0.addProperty(f_15712, f_15703 ? f_15713 : f_15714);
      var0.addProperty(f_15715, f_15704);
      var0.addProperty(f_15716, f_15705);
      var0.addProperty(f_15717, f_15706);
      var0.addProperty(f_15718, f_15707.f_15697);
      var0.addProperty(STYLE_KEY, style.key);
      var0.addProperty(SHADER_KEY, backgroundShader);
      var0.addProperty(WORLD_KEY, keepInWorld);
      var0.addProperty(CLOSE_KEY, closeAnimation.key);
      return var0;
   }

   public static float m_5487() {
      return f_15705;
   }

   public static void m_5488(ClickGuiComponent.K4ufvBpHGycE5Var var0) {
      f_15707 = var0 == null ? ClickGuiComponent.K4ufvBpHGycE5Var.DEFAULT : var0;
   }

   public static void m_5489(int var0) {
      f_15706 = Math.clamp(var0, 0, 2);
   }

   public static void m_5490(boolean var0) {
      f_15703 = var0;
      ClickGuiUtils.m_803(var0);
   }

   public static boolean m_5491() {
      return f_15704;
   }

   public static void m_5492(boolean var0) {
      f_15704 = var0;
   }

   public static void m_5493(float var0) {
      if (Float.isFinite(var0)) {
         f_15705 = Math.clamp(Math.round(var0 * f_15708) / f_15709, f_15710, f_15711);
      }
   }

   public static void m_5494(JsonObject var0) {
      if (var0 != null) {
         if (var0.has(f_15719)) {
            m_5490(f_15720.equals(var0.get(f_15721).getAsString()));
         }

         if (var0.has(f_15722)) {
            m_5492(var0.get(f_15723).getAsBoolean());
         }

         if (var0.has(f_15724)) {
            m_5493(var0.get(f_15725).getAsFloat());
         }

         if (var0.has(f_15726)) {
            m_5489(var0.get(f_15727).getAsInt());
         }

         if (var0.has(STYLE_KEY) && var0.get(STYLE_KEY).isJsonPrimitive()) {
            String key = var0.get(STYLE_KEY).getAsString();
            style = Style.NEO;
            for (Style candidate : Style.values()) {
               if (candidate.key.equals(key)) style = candidate;
            }
         }

         if (var0.has(SHADER_KEY) && var0.get(SHADER_KEY).isJsonPrimitive()) {
            setBackgroundShader(var0.get(SHADER_KEY).getAsInt());
         }

         if (var0.has(WORLD_KEY) && var0.get(WORLD_KEY).isJsonPrimitive()) {
            setKeepInWorld(var0.get(WORLD_KEY).getAsBoolean());
         }

         if (var0.has(CLOSE_KEY) && var0.get(CLOSE_KEY).isJsonPrimitive()) {
            String key = var0.get(CLOSE_KEY).getAsString();
            closeAnimation = CloseAnimation.NONE;
            for (CloseAnimation candidate : CloseAnimation.values()) {
               if (candidate.key.equals(key)) closeAnimation = candidate;
            }
         }

         f_15707 = ClickGuiComponent.K4ufvBpHGycE5Var.DEFAULT;
         if (var0.has(f_15728) && var0.get(f_15729).isJsonPrimitive()) {
            String var1 = var0.get(f_15730).getAsString();

            for (ClickGuiComponent.K4ufvBpHGycE5Var var5 : ClickGuiComponent.K4ufvBpHGycE5Var.values()) {
               if (var5.f_15697.equals(var1)) {
                  f_15707 = var5;
                  break;
               }
            }
         }
      }
   }

   private ClickGuiComponent() {
   }

   public static boolean m_5495() {
      return f_15703;
   }

   /** Выбран ли новый вид ClickGUI. */
   public static Style style() {
      return style;
   }

   public static void setStyle(Style value) {
      style = value;
   }

   /** Остаётся ли новое меню после закрытия висеть в мире ({@link ClickGuiHologram}). */
   public static boolean keepInWorld() {
      return keepInWorld;
   }

   public static void setKeepInWorld(boolean value) {
      keepInWorld = value;
   }

   public static CloseAnimation closeAnimation() {
      return closeAnimation;
   }

   public static void setCloseAnimation(CloseAnimation value) {
      closeAnimation = value;
   }

   public static int backgroundShader() {
      return backgroundShader;
   }

   public static void setBackgroundShader(int value) {
      backgroundShader = Math.clamp(value, SHADER_NONE, SHADER_TOPO);
   }

   public enum K4ufvBpHGycE5Var {
      COMPACT("compact", "Компактный", "Compact", "\ue121", true, false),
      COMPACT_SETTINGS("compact_settings", "Компактный с настройками", "Compact with settings", "\ue122", true, true),
      FULL_SETTINGS("full_settings", "Полный с настройками", "Full with settings", "\ue123", false, true),
      DEFAULT("default", "Обычный", "Default", "\ue124", false, false);

      public final String f_15697;
      public final String f_15698;
      public final String f_15699;
      public final String f_15700;
      public final boolean f_15701;
      public final boolean f_15702;

      K4ufvBpHGycE5Var(String var3, String var4, String var5, String var6, boolean var7, boolean var8) {
         this.f_15697 = var3;
         this.f_15698 = var4;
         this.f_15699 = var5;
         this.f_15700 = var6;
         this.f_15701 = var7;
         this.f_15702 = var8;
      }

      public String m_5480() {
         return ClickGuiUtils.m_804(this.f_15698, this.f_15699);
      }

      public String m_5481() {
         return this.f_15700;
      }

      public boolean m_5482() {
         return this.f_15701;
      }

      public boolean m_5483() {
         return this.f_15702;
      }
   }
}
