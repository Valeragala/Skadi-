package dev.dimasik.client.system.ui;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.ClientUserList;
import dev.dimasik.client.system.core.UnknownComponent;
import dev.dimasik.client.system.core.VectorComponent;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.visual.ColorComponent2;
import dev.dimasik.client.system.visual.ColorSettingControl;
import dev.dimasik.client.system.world.OceanUtils;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.ClientSounds;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.ui.screen.ClickGuiHost;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Generated;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ThemeEditor {
   public static final EnumMap<ThemeColorRole, ColorSetting> f_10857 = new EnumMap<>(ThemeColorRole.class);
   private final List<ColorSettingControl> f_10858 = new ArrayList<>();
   private final Map<String, int[]> f_10859 = new LinkedHashMap<>();
   private final ClickGuiHost f_10860;
   private final BoundedAnimation f_10861;
   private final InputComponent f_10862;
   private final VectorComponent f_10863;
   private final BoundedAnimation f_10864;
   private final BoundedAnimation f_10865;
   private final BoundedAnimation f_10866;
   public boolean f_10867;
   public boolean f_10868;
   private ClientUserList f_10869;
   private float f_10870;
   private float f_10871;
   private float f_10872;
   private float f_10873;
   private boolean f_10874;
   private float f_10875;
   private long f_10876;
   private long f_10877;
   private static final float f_10878 = 10.0F;
   private static final float f_10879 = 10.0F;
   private static final float f_10880 = 5.0F;
   private static final float f_10881 = 10.0F;
   private static final float f_10882 = 18.0F;
   private static final float f_10883 = 56.0F;
   private static final float f_10884 = 200.0F;
   private static final float f_10885 = 574.0F;
   private static final float f_10886 = 12.0F;
   private static final float f_10887 = 26.0F;
   private static final float f_10888 = 114.0F;
   private static final float f_10889 = 56.0F;
   private static final float f_10890 = 122.0F;
   private static final float f_10891 = 0.08F;
   private static final float f_10892 = 0.34F;
   private static final float f_10893 = 34.0F;
   private static final float f_10894 = 78.0F;
   private static final float f_10895 = 118.0F;
   private static final float f_10896 = 24.0F;
   private static final float f_10897 = 12.0F;
   private static final float f_10898 = 6.0F;
   private static final String f_10899 = "Кастомизируй свой стиль";
   private static final float f_10900 = 12.0F;
   private static final float f_10901 = 8.0F;
   private static final double f_10902 = 255.0;
   private static final float f_10903 = 14.0F;
   private static final String f_10904 = "Кастомизируй свой стиль";
   private static final float f_10905 = 14.0F;
   private static final float f_10906 = 8.0F;
   private static final float f_10907 = 12.0F;
   private static final float f_10908 = 10.0F;
   private static final double f_10909 = 255.0;
   private static final float f_10910 = 8.0F;
   private static final double f_10911 = 28.0;
   private static final double f_10912 = 13.0;
   private static final String f_10913 = "Готовые темы";
   private static final String f_10914 = "Готовые темы";
   private static final float f_10915 = 12.0F;
   private static final float f_10916 = 4.5F;
   private static final double f_10917 = 255.0;
   private static final double f_10918 = 255.0;
   private static final float f_10919 = 10.0F;
   private static final double f_10920 = 13.0;
   private static final float f_10921 = 4.0F;
   private static final float f_10922 = 24.0F;
   private static final float f_10923 = 36.0F;
   private static final float f_10924 = 48.0F;
   private static final double f_10925 = 13.0;
   private static final float f_10926 = 44.0F;
   private static final float f_10927 = 6.0F;
   private static final float f_10928 = 6.0F;
   private static final float f_10929 = 0.13F;
   private static final float f_10930 = 0.026F;
   private static final float f_10931 = 0.26F;
   private static final float f_10932 = 12.0F;
   private static final float f_10933 = 18.0F;
   private static final float f_10934 = 6.0F;
   private static final float f_10935 = 8.0F;
   private static final float f_10936 = 32.0F;
   private static final float f_10937 = 22.0F;
   private static final float f_10938 = 6.0F;
   private static final float f_10939 = 9.0F;
   private static final float f_10940 = 3.0F;
   private static final float f_10941 = 1.5F;
   private static final float f_10942 = 0.01F;
   private static final float f_10943 = 255.0F;
   private static final float f_10944 = 0.5F;
   private static final float f_10945 = 150.0F;
   private static final float f_10946 = 0.5F;
   private static final float f_10947 = 75.0F;
   private static final float f_10948 = 0.01F;
   private static final float f_10949 = 255.0F;
   private static final float f_10950 = 0.3F;
   private static final float f_10951 = 34.0F;
   private static final float f_10952 = 124.0F;
   private static final float f_10953 = 12.0F;
   private static final float f_10954 = 46.0F;
   private static final float f_10955 = 30.0F;
   private static final float f_10956 = 10.0F;
   private static final double f_10957 = 13.0;
   private static final String f_10958 = "Создать пресет";
   private static final float f_10959 = 12.0F;
   private static final float f_10960 = 40.0F;
   private static final double f_10961 = 255.0;
   private static final String f_10962 = "}";
   private static final float f_10963 = 12.0F;
   private static final String f_10964 = "}";
   private static final float f_10965 = 14.0F;
   private static final float f_10966 = 39.0F;
   private static final double f_10967 = 255.0;
   private static final float f_10968 = 0.07F;
   private static final float f_10969 = 0.045F;
   private static final float f_10970 = 0.3F;
   private static final float f_10971 = -20.0F;
   private static final float f_10972 = 20.0F;
   private static final float f_10973 = 18.0F;
   private static final float f_10974 = 52.0F;
   private static final float f_10975 = 52.0F;
   private static final float f_10976 = 10.0F;
   private static final double f_10977 = 13.0;
   private static final float f_10978 = 12.0F;
   private static final float f_10979 = 8.0F;
   private static final double f_10980 = 255.0;
   private static final double f_10981 = 255.0;
   private static final float f_10982 = 12.0F;
   private static final float f_10983 = 28.0F;
   private static final double f_10984 = 255.0;
   private static final String f_10985 = "{";
   private static final float f_10986 = 12.0F;
   private static final String f_10987 = "{";
   private static final float f_10988 = 12.0F;
   private static final float f_10989 = 8.0F;
   private static final double f_10990 = 255.0;
   private static final float f_10991 = 60.0F;
   private static final float f_10992 = 0.3F;
   private static final float f_10993 = 34.0F;
   private static final float f_10994 = 124.0F;
   private static final float f_10995 = 78.0F;
   private static final double f_10996 = 30.0;
   private static final float f_10997 = 0.08F;
   private static final float f_10998 = 0.34F;
   private static final float f_10999 = 34.0F;
   private static final float f_11000 = 118.0F;
   private static final float f_11001 = 24.0F;
   private static final float f_11002 = 12.0F;
   private static final float f_11003 = 78.0F;
   private static final float f_11004 = 6.0F;
   private static final float f_11005 = 12.0F;
   private static final float f_11006 = 0.07F;
   private static final float f_11007 = 0.045F;
   private static final float f_11008 = 0.3F;
   private static final float f_11009 = -20.0F;
   private static final float f_11010 = 20.0F;
   private static final float f_11011 = 18.0F;
   private static final float f_11012 = 52.0F;
   private static final double f_11013 = 52.0;
   private static final float f_11014 = 60.0F;
   private static final float f_11015 = 122.0F;
   private static final float f_11016 = 13.0F;
   private static final float f_11017 = 122.0F;
   private static final double f_11018 = 12.0;
   private static final float f_11019 = 1.0E9F;
   private static final String f_11020 = "...";
   private static final float f_11021 = 0.5F;
   private static final float f_11022 = 0.5F;
   private static final float f_11023 = 0.5F;
   private static final float f_11024 = 0.5F;
   private static final float f_11025 = 0.3F;
   private static final float f_11026 = 34.0F;
   private static final float f_11027 = 124.0F;
   private static final float f_11028 = 12.0F;
   private static final float f_11029 = 124.0F;
   private static final float f_11030 = 12.0F;
   private static final float f_11031 = 124.0F;
   private static final float f_11032 = 42.0F;
   private static final float f_11033 = 0.08F;
   private static final float f_11034 = 0.34F;
   private static final float f_11035 = 34.0F;
   private static final float f_11036 = 122.0F;
   private static final float f_11037 = 42.0F;
   private static final float f_11038 = 28.0F;
   private static final float f_11039 = 122.0F;
   private static final float f_11040 = 122.0F;
   private static final float f_11041 = 0.5F;
   private static final int f_11042 = 16777215;
   private static final int f_11043 = 16777215;
   private static final String f_11044 = "Interface";
   private static final String f_11045 = "Ocean";

   @Generated
   public InputComponent m_3807() {
      return this.f_10862;
   }

   @Generated
   public BoundedAnimation m_3808() {
      return this.f_10866;
   }

   @Generated
   public boolean m_3809() {
      return this.f_10867;
   }

   public static boolean m_3810() {
      return m_3842() ? false : (m_3845(ThemeColorRole.MAIN) & f_11042) != (m_3845(ThemeColorRole.MAIN_TWO) & f_11043);
   }

   public boolean m_3811(float var1, float var2, int var3) {
      float var4 = this.f_10860.getGuiY();
      float var5 = this.m_3868(this.f_10876, 0.0F, f_10992);
      float var6 = this.m_3821() - f_10993 * (1.0F - var5);
      float var7 = var4 + f_10994;
      if (this.f_10868) {
         return this.f_10863.m_1523(var1, var2, var3);
      }

      if (AimAssistUtils2.m_2697(var1, var2, var6, var4 + f_10995, this.m_3864(), f_10996)) {
         this.f_10867 = true;
      }

      float var8 = this.m_3868(this.f_10877, f_10997, f_10998);
      float var9 = this.m_3867() + f_10999 * (1.0F - var8);
      float var10 = f_11000;
      float var11 = f_11001;
      float var12 = var9 + this.m_3835() - f_11002 - var10;
      float var13 = var4 + f_11003 + f_11004;
      if (var3 == 0 && AimAssistUtils2.m_2697(var1, var2, var12, var13, var10, var11)) {
         this.f_10863.m_1518();
         this.f_10868 = true;
         return true;
      }

      if (this.f_10867 && this.f_10862.m_7680(var1, var2, var3)) {
         return true;
      }

      if (this.f_10867) {
         return false;
      }

      float var14 = var4 + this.f_10860.getGuiHeight() - f_11005 - var7;
      float var15 = this.f_10861.m_9288();
      float var16 = var15;
      int var17 = 0;

      for (UnknownComponent var19 : this.f_10869) {
         float var20 = this.m_3868(this.f_10876, f_11006 + Math.min(var17, 8) * f_11007, f_11008);
         float var21 = var6 + (var17 % 2 == 0 ? f_11009 : f_11010) * (1.0F - var20);
         float var22 = var7 + var16 + f_11011 * (1.0F - var20);
         boolean var23 = var22 + f_11012 >= var7 && var22 <= var7 + var14;
         if (var23 && AimAssistUtils2.m_2697(var1, var2, var21, var22, this.m_3864(), f_11013)) {
            if (var3 == 0) {
               ClientSounds.m_9462(ClientSounds.KG2FYhAQHwVAXDJG.THEME, (float)var17 / Math.max(1, this.f_10869.size() - 1));
               this.m_3813(var1, var2, () -> this.f_10869.m_1235(var19));
               this.f_10877 = System.nanoTime();
            } else if (var3 == 1 && var19.m_4981()) {
               this.f_10869.m_1223(var19);
               float var24 = this.f_10869.isEmpty() ? 0.0F : this.f_10869.size() * 60 - 8;
               float var25 = Math.max(0.0F, var24 - var14);
               this.f_10871 = Math.clamp(this.f_10871, -var25, 0.0F);
            }

            return true;
         }

         var16 += f_11014;
         var17++;
      }

      boolean var26 = AimAssistUtils2.m_2697(var1, var2, var9, var4 + f_11015, this.m_3835(), this.m_3844());
      if (this.f_10869.m_1221()) {
         for (int var27 = this.f_10858.size() - 1; var27 >= 0; var27--) {
            ColorSettingControl var29 = this.f_10858.get(var27);
            if (this.m_3869(var29) && var29.m_2319(var1, var2, var3)) {
               return true;
            }
         }
      }

      if (var3 == 0
         && this.f_10873 > this.m_3844()
         && AimAssistUtils2.m_2697(var1, var2, var9 + this.m_3835() - f_11016, var4 + f_11017, f_11018, this.m_3844())) {
         this.m_3858(var2);
         return true;
      }

      if (this.f_10869.m_1221() && var26) {
         boolean var28 = false;

         for (ColorSettingControl var31 : this.f_10858) {
            boolean var32 = this.m_3869(var31);
            if (var32) {
               if (var31.m_5927(var1, var2)) {
                  var28 = true;
               }

               var31.m_700(var1, var2, var3);
            }
         }

         return var28;
      } else {
         return false;
      }
   }

   @Generated
   public float m_3812() {
      return this.f_10870;
   }

   private void m_3813(float var1, float var2, Runnable var3) {
      int[] var4 = this.f_10869.m_1248();
      var3.run();
      ScreenComponent3.f_20770.m_6747(var1, var2, var4, this.f_10869.m_1248());
   }

   public void m_3814(float var1, float var2, int var3) {
      if (var3 == 0) {
         this.f_10874 = false;
      }

      if (this.f_10869.m_1221()) {
         float var4 = this.f_10860.getGuiY();

         for (ColorSettingControl var6 : this.f_10858) {
            if (this.m_3869(var6)) {
               var6.m_2083(var1, var2, var3);
            }
         }

         this.f_10869.m_1228();
      }
   }

   @Generated
   public BoundedAnimation m_3815() {
      return this.f_10865;
   }

   private void m_3816(float var1) {
      float var2 = Math.max(0.0F, this.f_10873 - this.m_3844());
      float var3 = this.m_3844() - this.m_3818();
      if (!(var2 <= 0.0F) && !(var3 <= 0.0F)) {
         float var4 = Math.clamp((var1 - this.f_10875 - (this.f_10860.getGuiY() + f_11040)) / var3, 0.0F, 1.0F);
         float var5 = this.f_10872;
         this.f_10872 = -var4 * var2;
         this.f_10866.m_9281(this.f_10872);
         if (var5 != this.f_10872) {
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SCROLL);
         }
      } else {
         this.f_10872 = 0.0F;
         this.f_10866.m_9281(0.0F);
         this.f_10874 = false;
      }
   }

   @Generated
   public boolean m_3817() {
      return this.f_10868;
   }

   private float m_3818() {
      float var1 = this.m_3844();
      return Math.min(var1, Math.max(f_11038, var1 * var1 / Math.max(1.0F, this.f_10873)));
   }

   @Generated
   public float m_3819() {
      return this.f_10872;
   }

   public static int m_3820(ThemeColorRole var0) {
      int var1 = m_3845(var0);
      int var2 = AmbienceUtils.m_2297(var1);
      if (m_3854(var0) && m_3842()) {
         return ColorComponent2.m_7458(var0, var2);
      } else if (m_3854(var0) && m_3810()) {
         float var3 = var0 == ThemeColorRole.MAIN_TWO ? f_11041 : 0.0F;
         return AmbienceUtils.m_2307(m_3845(ThemeColorRole.MAIN), m_3845(ThemeColorRole.MAIN_TWO), var3, var2);
      } else {
         return var1;
      }
   }

   private float m_3821() {
      return this.f_10860.getGuiX() + this.f_10860.getSidebarWidth() + f_10882;
   }

   @Generated
   public BoundedAnimation m_3822() {
      return this.f_10864;
   }

   @Generated
   public BoundedAnimation m_3823() {
      return this.f_10861;
   }

   @Generated
   public long m_3824() {
      return this.f_10877;
   }

   @Generated
   public void m_3825(boolean var1) {
      this.f_10867 = var1;
   }

   @Generated
   public boolean m_3826() {
      return this.f_10874;
   }

   public UnknownComponent m_3827(String var1) {
      return this.f_10869.m_1230(var1);
   }

   private static ColorSetting m_3828(ThemeColorRole var0) {
      DimasikClient var1 = DimasikClient.m_9057();
      if (var1 != null && var1.m_9049() != null && var1.m_9049().m_2812() != null) {
         ColorSetting var2 = var1.m_9049().m_2812().m_1232(var0);
         if (var2 != null) {
            f_10857.put(var0, var2);
            return var2;
         }
      }

      return f_10857.get(var0);
   }

   public void m_3829(GuiGraphicsExtractor var1, float var2, float var3, float var4) {
      float var5 = this.f_10860.getGuiY();
      float var6 = this.m_3868(this.f_10877, f_10891, f_10892);
      float var7 = this.m_3867() + f_10893 * (1.0F - var6);
      float var8 = var5 + f_10894;
      float var9 = AimbotComponent5.m_4821();
      AimbotComponent5.m_4864(var9 * var6);
      UnknownComponent var10 = this.f_10869.m_1243();
      String var11 = var10 == null ? "" : ClickGuiUtils.m_801(var10.m_4983());
      float var12 = f_10895;
      float var13 = f_10896;
      float var14 = var7 + this.m_3835() - f_10897 - var12;
      float var15 = var8 + f_10898;
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(f_10899),
         var7 + f_10900,
         var8 + f_10901,
         14,
         AmbienceUtils.m_2303(135, 135, 135, f_10902)
      );
      float var16 = var7 + f_10903 + ArmorDurabilityUtils.m_9588().m_7383().m_2157(ClickGuiUtils.m_801(f_10904), f_10905, 0.0F);
      float var17 = Math.max(0.0F, var14 - f_10906 - var16);
      String var18 = this.m_3839(var11 + "", var17, f_10907);
      AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), var18, var16, var8 + f_10908, 12, AmbienceUtils.m_2303(90, 90, 90, f_10909));
      boolean var19 = AimAssistUtils2.m_2697(var2, var3, var14, var15, var12, var13);
      AimbotComponent5.m_4854(var14, var15, var12, var13, 1.0F, f_10910, AmbienceUtils.m_2303(255, 255, 255, var19 ? f_10911 : f_10912));
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(f_10913),
         var14 + (var12 - ArmorDurabilityUtils.m_9588().m_7383().m_2157(ClickGuiUtils.m_801(f_10914), f_10915, 0.0F)) / 2.0F,
         var15 + f_10916,
         12,
         var19 ? AmbienceUtils.m_2303(220, 220, 220, f_10917) : AmbienceUtils.m_2303(135, 135, 135, f_10918)
      );
      AimbotComponent5.m_4854(var7, var8, this.m_3835(), this.m_3859(), 1.0F, f_10919, AmbienceUtils.m_2303(255, 255, 255, f_10920));
      float var20 = f_10921 * var6 * (1.0F - var6);
      AimbotComponent5.m_4817(var7 + f_10922, var8 + f_10923, this.m_3835() - f_10924, 1.0F, 0.0F, AmbienceUtils.m_2303(255, 255, 255, f_10925));
      float var21 = var8 + f_10926;
      float var22 = this.m_3844();
      this.f_10873 = this.f_10858.isEmpty() ? 0.0F : f_10927;

      for (ColorSettingControl var24 : this.f_10858) {
         this.f_10873 = this.f_10873 + (var24.m_6139() + f_10928);
      }

      float var30 = Math.max(0.0F, this.f_10873 - var22);
      this.f_10872 = Math.clamp(this.f_10872, -var30, 0.0F);
      if (this.m_3851()) {
         this.f_10874 = false;
      }

      if (this.f_10874) {
         this.m_3816(var3);
      }

      this.f_10866.m_9283(this.f_10872);
      float var31 = this.f_10866.m_9288();
      float var25 = var31;
      AimbotComponent5.m_4822(var7, var21, this.m_3835(), var22);
      int var26 = 0;

      for (ColorSettingControl var28 : this.f_10858) {
         float var29 = this.m_3868(this.f_10877, f_10929 + Math.min(var26, 8) * f_10930, f_10931);
         var28.m_6138(var7 + f_10932 + f_10933 * (1.0F - var29));
         var28.m_6140(var21 + var25 + f_10934 + f_10935 * (1.0F - var29));
         var28.m_6143(this.m_3835() - (var30 > 0.0F ? f_10936 : f_10937));
         if (var28.m_6144() + var28.m_6139() >= var21 && var28.m_6144() <= var21 + var22) {
            AimbotComponent5.m_4864(var9 * var6 * var29);
            var28.m_701(var2, var3, 0.0F);
            AimbotComponent5.m_4864(var9 * var6);
         }

         var25 += var28.m_6139() + f_10938;
         var26++;
      }

      AimbotComponent5.m_4830();
      if (var30 > 0.0F) {
         float var32 = this.m_3818();
         float var34 = var22 - var32;
         float var36 = Math.clamp(-var31 / var30, 0.0F, 1.0F);
         AimbotComponent5.m_4817(var7 + this.m_3835() - f_10939, var21 + var34 * var36, f_10940, var32, f_10941, m_3820(ThemeColorRole.SCROLL));
      }

      AimbotComponent5.m_4864(var9);
      this.m_3855(var1, var2, var3, var4);
      if (this.f_10869.m_1221()) {
         AimbotComponent5.m_4864(var9 * var6);

         for (ColorSettingControl var35 : this.f_10858) {
            if (this.m_3869(var35)) {
               var35.m_2317(var2, var3, 0.0F);
            }
         }

         AimbotComponent5.m_4864(var9);
      }

      this.f_10870 = this.f_10860.getModuleViewportHeight();
   }

   public void m_3830() {
      for (ColorSettingControl var2 : this.f_10858) {
         var2.m_694();
      }

      this.f_10869.m_1236();
   }

   private void m_3831() {
      this.f_10858.clear();
      f_10857.clear();
      this.f_10869 = DimasikClient.m_9057().m_9049().m_2812();

      for (ThemeColorRole var4 : ThemeColorRole.values()) {
         ColorSetting var5 = this.f_10869.m_1232(var4);
         if (var5 == null) {
            throw new IllegalStateException(var4 + "");
         }

         f_10857.put(var4, var5);
         this.f_10858.add(new ColorSettingControl(var5));
      }
   }

   public void m_3832(GuiGraphicsExtractor var1, float var2, float var3, float var4) {
      float var5 = this.f_10860.getGuiY();
      this.f_10864.m_9283(this.f_10867 ? 1.0F : 0.0F);
      if (this.f_10864.m_9288() > f_10942) {
         AimbotComponent5.m_4864(f_10943 * this.f_10864.m_9288());
         this.f_10862
            .m_7681(
               var1,
               var2,
               var3,
               var4,
               this.f_10860.getGuiX() + this.f_10860.getGuiWidth() * f_10944 - f_10945,
               var5 + this.f_10860.getGuiHeight() * f_10946 - f_10947
            );
         AimbotComponent5.m_4844();
      }

      this.f_10865.m_9283(this.f_10868 ? 1.0F : 0.0F);
      if (this.f_10865.m_9288() > f_10948) {
         ScreenComponent3.f_20770.m_6745();
         AimbotComponent5.m_4864(f_10949 * this.f_10865.m_9288());
         this.f_10863.m_1517(var1, var2, var3, var4);
         AimbotComponent5.m_4844();
         ScreenComponent3.f_20770.m_6738();
      }
   }

   public boolean m_3833(String var1) {
      return this.f_10869.m_1240(var1);
   }

   public boolean m_3834(String var1) {
      boolean[] var2 = new boolean[1];
      this.m_3813(
         this.f_10860.getGuiX() + this.f_10860.getGuiWidth() * f_11023,
         this.f_10860.getGuiY() + this.f_10860.getGuiHeight() * f_11024,
         () -> var2[0] = this.f_10869.m_1224(var1)
      );
      return var2[0];
   }

   private float m_3835() {
      return this.f_10860.getGuiX() + this.f_10860.getGuiWidth() - f_10887 - this.m_3867();
   }

   public void m_3836() {
      this.f_10874 = false;
      long var1 = System.nanoTime();
      this.f_10876 = var1;
      this.f_10877 = var1;
   }

   private static int m_3837(ThemeColorRole var0, int var1) {
      if (var0 != null && var1 >>> 24 == 0) {
         if (!f_11044.equals(var0.m_9594())) {
            return var1;
         } else {
            int[] var2 = OceanUtils.m_7475().get(f_11045);
            if (var2 == null) {
               return var1;
            } else {
               int var3 = var0.ordinal();
               if (var3 >= 0 && var3 < var2.length) {
                  int var4 = var2[var3];
                  return var4 >>> 24 != 0 ? var4 : var1;
               } else {
                  return var1;
               }
            }
         }
      } else {
         return var1;
      }
   }

   @Generated
   public Map<String, int[]> m_3838() {
      return this.f_10859;
   }

   private String m_3839(String var1, float var2, float var3) {
      if (var2 <= 0.0F) {
         return "";
      }

      if (ArmorDurabilityUtils.m_9588().m_7383().m_2157(var1, var3, 0.0F) <= var2) {
         return var1;
      }

      String var4 = f_11020;
      float var5 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var4, var3, 0.0F);
      if (var5 >= var2) {
         return var4;
      }

      int var6 = var1.length();

      while (var6 > 0) {
         var6 = var1.offsetByCodePoints(var6, -1);
         String var7 = var1.substring(0, var6) + var4;
         if (ArmorDurabilityUtils.m_9588().m_7383().m_2157(var7, var3, 0.0F) <= var2) {
            return var7;
         }
      }

      return var4;
   }

   public float m_3841() {
      return this.f_10870;
   }

   public static boolean m_3842() {
      DimasikClient var0 = DimasikClient.m_9057();
      return var0 != null && var0.m_9049() != null && var0.m_9049().m_2812() != null ? var0.m_9049().m_2812().m_1247() : false;
   }

   @Generated
   public List<ColorSettingControl> m_3843() {
      return this.f_10858;
   }

   private float m_3844() {
      return this.m_3859() - f_10889;
   }

   public static int m_3845(ThemeColorRole var0) {
      ColorSetting var1 = m_3828(var0);
      int var2 = var1 != null ? var1.m_8768() : 0;
      return m_3837(var0, var2);
   }

   @Generated
   public ClientUserList m_3846() {
      return this.f_10869;
   }

   @Generated
   public float m_3847() {
      return this.f_10873;
   }

   public UnknownComponent m_3848(String var1, String var2) {
      return this.f_10869.m_1239(var1, var2);
   }

   @Generated
   public float m_3849() {
      return this.f_10871;
   }

   public boolean m_3850(float var1, float var2, double var3) {
      if (this.f_10868) {
         return this.f_10863.m_1525(var1, var2, var3);
      }

      if (this.f_10867) {
         return true;
      }

      float var5 = this.f_10860.getGuiY();
      float var6 = this.m_3868(this.f_10876, 0.0F, f_11025);
      float var7 = this.m_3821() - f_11026 * (1.0F - var6);
      if (AimAssistUtils2.m_2697(var1, var2, var7, var5 + f_11027, this.m_3864(), var5 + this.f_10860.getGuiHeight() - f_11028 - (var5 + f_11029))) {
         float var11 = var5 + this.f_10860.getGuiHeight() - f_11030 - (var5 + f_11031);
         float var12 = this.f_10869.isEmpty() ? 0.0F : this.f_10869.size() * 60 - 8;
         float var13 = Math.max(0.0F, var12 - var11);
         if (var13 <= 0.0F) {
            this.f_10871 = 0.0F;
            return true;
         } else {
            this.f_10871 = this.f_10871 + (float)var3 * f_11032;
            this.f_10871 = Math.clamp(this.f_10871, -var13, 0.0F);
            return true;
         }
      } else {
         float var8 = this.m_3868(this.f_10877, f_11033, f_11034);
         float var9 = this.m_3867() + f_11035 * (1.0F - var8);
         if (AimAssistUtils2.m_2697(var1, var2, var9, var5 + f_11036, this.m_3835(), this.m_3844())) {
            float var10 = Math.max(0.0F, this.f_10873 - this.m_3844());
            if (var10 <= 0.0F) {
               this.f_10872 = 0.0F;
               return true;
            } else {
               this.f_10872 = this.f_10872 + (float)var3 * f_11037;
               this.f_10872 = Math.clamp(this.f_10872, -var10, 0.0F);
               return true;
            }
         } else {
            return false;
         }
      }
   }

   public boolean m_3851() {
      return this.f_10867 || this.f_10868;
   }

   public static float m_3852(ThemeColorRole var0) {
      return m_3820(var0) >>> 24 & 0xFF;
   }

   @Generated
   public float m_3853() {
      return this.f_10875;
   }

   private static boolean m_3854(ThemeColorRole var0) {
      return var0 == ThemeColorRole.MAIN
         || var0 == ThemeColorRole.MAIN_TWO
         || var0 == ThemeColorRole.ACTIVE_STATE
         || var0 == ThemeColorRole.CIRCLE
         || var0 == ThemeColorRole.SCROLL;
   }

   private void m_3855(GuiGraphicsExtractor var1, float var2, float var3, float var4) {
      float var5 = this.f_10860.getGuiY();
      float var6 = this.m_3868(this.f_10876, 0.0F, f_10950);
      float var7 = this.m_3821() - f_10951 * (1.0F - var6);
      float var8 = var5 + f_10952;
      float var9 = AimbotComponent5.m_4821();
      float var10 = var5 + this.f_10860.getGuiHeight() - f_10953 - var8;
      float var11 = this.f_10869.isEmpty() ? 0.0F : this.f_10869.size() * 60 - 8;
      float var12 = Math.max(0.0F, var11 - var10);
      this.f_10871 = Math.clamp(this.f_10871, -var12, 0.0F);
      this.f_10861.m_9283(this.f_10871);
      float var13 = this.f_10861.m_9288();
      AimbotComponent5.m_4864(var9 * var6);
      AimbotComponent5.m_4854(var7, var8 - f_10954, this.m_3864(), f_10955, 1.0F, f_10956, AmbienceUtils.m_2303(255, 255, 255, f_10957));
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(f_10958),
         var7 + f_10959,
         var8 - f_10960,
         14,
         AmbienceUtils.m_2303(135, 135, 135, f_10961)
      );
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9591(),
         f_10962,
         var7 + this.m_3864() - f_10963 - ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_10964, f_10965, 0.0F),
         var8 - f_10966,
         14,
         AmbienceUtils.m_2303(135, 135, 135, f_10967)
      );
      AimbotComponent5.m_4864(var9);
      AimbotComponent5.m_4822(var7, var8, this.m_3864(), var10);
      float var14 = var13;
      int var15 = 0;

      for (UnknownComponent var17 : this.f_10869) {
         float var18 = this.m_3868(this.f_10876, f_10968 + Math.min(var15, 8) * f_10969, f_10970);
         float var19 = var7 + (var15 % 2 == 0 ? f_10971 : f_10972) * (1.0F - var18);
         float var20 = var8 + var14 + f_10973 * (1.0F - var18);
         if (var20 + f_10974 >= var8 && var20 <= var8 + var10) {
            boolean var21 = var17 == this.f_10869.m_1243();
            AimbotComponent5.m_4864(var9 * var18);
            AimbotComponent5.m_4854(var19, var20, this.m_3864(), f_10975, 1.0F, f_10976, AmbienceUtils.m_2303(255, 255, 255, f_10977));
            AimbotComponent5.m_4866(
               ArmorDurabilityUtils.m_9588(),
               ClickGuiUtils.m_801(var17.m_4983()),
               var19 + f_10978,
               var20 + f_10979,
               14,
               var21 ? AmbienceUtils.m_2303(255, 255, 255, f_10980) : AmbienceUtils.m_2303(175, 175, 175, f_10981)
            );
            AimbotComponent5.m_4866(
               ArmorDurabilityUtils.m_9588(),
               var17.m_4984() + "",
               var19 + f_10982,
               var20 + f_10983,
               14,
               AmbienceUtils.m_2303(135, 135, 135, f_10984)
            );
            if (!var17.m_4981()) {
               AimbotComponent5.m_4866(
                  ArmorDurabilityUtils.m_9591(),
                  f_10985,
                  var19 + this.m_3864() - f_10986 - ArmorDurabilityUtils.m_9591().m_7383().m_2157(f_10987, f_10988, 0.0F),
                  var20 + f_10989,
                  12,
                  AmbienceUtils.m_2303(135, 135, 135, f_10990)
               );
            }

            AimbotComponent5.m_4864(var9);
         }

         var14 += f_10991;
         var15++;
      }

      AimbotComponent5.m_4830();
   }

   public ThemeEditor(ClickGuiHost var1) {
      this.f_10861 = new BoundedAnimation(0.0F, f_10878);
      this.f_10862 = new InputComponent(this);
      this.f_10863 = new VectorComponent(this);
      this.f_10864 = new BoundedAnimation(0.0F, f_10879);
      this.f_10865 = new BoundedAnimation(0.0F, f_10880, ArrowsUtils.f_19100);
      this.f_10866 = new BoundedAnimation(0.0F, f_10881);
      this.f_10867 = false;
      this.f_10868 = false;
      this.f_10876 = System.nanoTime();
      this.f_10877 = this.f_10876;
      this.f_10860 = var1;
      this.m_3831();
   }

   public UnknownComponent m_3857(ColorComponent2.Class_6ABf3zzemVxhvnyS var1, float var2, float var3) {
      if (var1 == null) {
         return null;
      }

      UnknownComponent[] var4 = new UnknownComponent[1];
      this.m_3813(var2, var3, () -> var4[0] = this.f_10869.m_1229(var1.m_7445(), var1.m_7444(), var1.m_7449()));
      this.f_10877 = System.nanoTime();
      return var4[0];
   }

   private void m_3858(float var1) {
      float var2 = this.f_10873 - this.m_3844();
      float var3 = this.m_3818();
      float var4 = this.m_3844() - var3;
      float var5 = Math.clamp(-this.f_10866.m_9288() / var2, 0.0F, 1.0F);
      float var6 = this.f_10860.getGuiY() + f_11039 + var4 * var5;
      this.f_10875 = var1 >= var6 && var1 <= var6 + var3 ? var1 - var6 : var3 / 2.0F;
      this.f_10874 = true;
      this.m_3816(var1);
   }

   private float m_3859() {
      return this.f_10860.getGuiHeight() - f_10888;
   }

   @Generated
   public void m_3860(boolean var1) {
      this.f_10868 = var1;
   }

   @Generated
   public ClickGuiHost m_3861() {
      return this.f_10860;
   }

   public UnknownComponent m_3862(ColorComponent2.Class_6ABf3zzemVxhvnyS var1) {
      return this.m_3857(var1, this.f_10860.getGuiX() + this.f_10860.getGuiWidth() * f_11021, this.f_10860.getGuiY() + this.f_10860.getGuiHeight() * f_11022);
   }

   @Generated
   public VectorComponent m_3863() {
      return this.f_10863;
   }

   private float m_3864() {
      return (this.f_10860.getGuiWidth() - this.f_10860.getSidebarWidth() - f_10883) * f_10884 / f_10885;
   }

   @Generated
   public long m_3866() {
      return this.f_10876;
   }

   private float m_3867() {
      return this.m_3821() + this.m_3864() + f_10886;
   }

   private float m_3868(long var1, float var3, float var4) {
      float var5 = (float)(System.nanoTime() - var1) / f_11019 - var3;
      float var6 = Math.clamp(var5 / var4, 0.0F, 1.0F);
      return (float)ArrowsUtils.f_19100.m_4476(var6);
   }

   private boolean m_3869(ColorSettingControl var1) {
      float var2 = this.f_10860.getGuiY() + f_10890;
      return var1.m_6144() + var1.m_6139() >= var2 && var1.m_6144() <= var2 + this.m_3844();
   }
}
