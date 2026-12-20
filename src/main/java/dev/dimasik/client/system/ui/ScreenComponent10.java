package dev.dimasik.client.system.ui;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils;
import dev.dimasik.client.system.inventory.ItemListSettingControl;
import dev.dimasik.client.system.inventory.ItemUtils;
import dev.dimasik.client.system.visual.AmbienceComponent2;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.visual.ColorSettingControl;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.BooleanSetting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.ModeSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.PositionSetting;
import dev.dimasik.client.setting.impl.PreviewSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.setting.impl.StringSetting;
import dev.dimasik.client.ui.screen.Screen_8;
import java.util.ArrayList;
import lombok.Generated;

public class ScreenComponent10 extends SettingGroupControl {
   private static final long f_31931 = 1000L;
   private final ArrayList<SettingControl<? extends Setting<?>>> f_31932 = new ArrayList<>();
   private final BoundedAnimation f_31933;
   private final BoundedAnimation f_31934;
   private final BoundedAnimation f_31935;
   private final BoundedAnimation f_31936;
   private final BoundedAnimation f_31937;
   private final Module f_31938;
   private float f_31939;
   private long f_31940;
   private long f_31941;
   private boolean f_31942;
   private String f_31943;
   private static final float f_31944 = 10.0F;
   private static final float f_31945 = 7.0F;
   private static final float f_31946 = 6.0F;
   private static final float f_31947 = 8.0F;
   private static final float f_31948 = 8.0F;
   private static final float f_31949 = 33.0F;
   private static final float f_31950 = 296.0F;
   private static final float f_31951 = 0.01F;
   private static final float f_31952 = 0.01F;
   private static final float f_31953 = 0.2F;
   private static final float f_31954 = 5.0F;
   private static final float f_31955 = 8.0F;
   private static final float f_31956 = 58.0F;
   private static final double f_31957 = 50.0;
   private static final float f_31958 = 12.0F;
   private static final float f_31959 = 0.2F;
   private static final float f_31960 = 12.0F;
   private static final float f_31961 = 12.0F;
   private static final float f_31962 = 8.5F;
   private static final float f_31963 = 6.0F;
   private static final float f_31964 = 12.0F;
   private static final float f_31965 = 3.0F;
   private static final float f_31966 = 12.0F;
   private static final float f_31967 = 1.5F;
   private static final double f_31968 = 220.0;
   private static final double f_31969 = 255.0;
   private static final double f_31970 = 255.0;
   private static final float f_31971 = 12.0F;
   private static final double f_31972 = 255.0;
   private static final double f_31973 = 255.0;
   private static final float f_31974 = 58.0F;
   private static final float f_31975 = 19.0F;
   private static final float f_31976 = 6.2F;
   private static final float f_31977 = 42.0F;
   private static final float f_31978 = 10.0F;
   private static final float f_31979 = 30.0F;
   private static final float f_31980 = 18.0F;
   private static final float f_31981 = 7.0F;
   private static final float f_31982 = 40.0F;
   private static final float f_31983 = 12.0F;
   private static final float f_31984 = 14.0F;
   private static final float f_31985 = 14.0F;
   private static final float f_31986 = 6.0F;
   private static final float f_31987 = 0.01F;
   private static final float f_31988 = 1.5F;
   private static final float f_31989 = 0.5F;
   private static final float f_31990 = 9.0F;
   private static final float f_31991 = 10.0F;
   private static final float f_31992 = 8.0F;
   private static final float f_31993 = 4.0F;
   private static final float f_31994 = 3.0F;
   private static final float f_31995 = 12.0F;
   private static final float f_31996 = 58.0F;
   private static final float f_31997 = 24.0F;
   private static final float f_31998 = 5.0F;
   private static final float f_31999 = 0.016666668F;
   private static final float f_32000 = 1.0E9F;
   private static final float f_32001 = 0.05F;
   private static final float f_32002 = 0.001F;
   private static final float f_32003 = 38.0F;
   private static final float f_32004 = 13.0F;
   private static final float f_32005 = 29.0F;
   private static final float f_32006 = 26.0F;
   private static final float f_32007 = 18.0F;
   private static final float f_32008 = 255.0F;
   private static final float f_32009 = 8.0F;
   private static final float f_32010 = 32.0F;
   private static final float f_32011 = 255.0F;
   private static final float f_32012 = 255.0F;
   private static final float f_32013 = 42.0F;
   private static final float f_32014 = 32.0F;
   private static final float f_32015 = 255.0F;
   private static final float f_32016 = 32.0F;
   private static final float f_32017 = 0.01F;
   private static final float f_32018 = 68.0F;
   private static final float f_32019 = 8.0F;
   private static final double f_32020 = 20.0;
   private static final double f_32021 = 22.0;
   private static final double f_32022 = 50.0;
   private static final float f_32023 = 173.0F;
   private static final float f_32024 = 167.0F;
   private static final float f_32025 = 84.0F;
   private static final float f_32026 = 0.01F;
   private static final float f_32027 = 1000.0F;
   private static final float f_32028 = 0.9F;
   private static final float f_32029 = 0.5F;
   private static final float f_32030 = 1.5F;
   private static final float f_32031 = 255.0F;
   private static final float f_32032 = 0.001F;
   private static final float f_32033 = 0.45F;
   private static final float f_32034 = 0.01F;
   private static final float f_32035 = 0.01F;
   private static final float f_32036 = 0.01F;
   private static final float f_32037 = 0.01F;

   public boolean m_8910() {
      return !this.f_31932.isEmpty() && (this.f_31942 || this.f_6111.areSettingsPinned());
   }

   public void m_8911(boolean var1) {
      this.f_31942 = var1 && !this.f_31932.isEmpty();
      if (!this.m_8910()) {
         this.m_8917();
      }
   }

   public void m_8912() {
      if (!this.f_31932.isEmpty()) {
         this.f_31941 = System.currentTimeMillis();
         if (!this.f_6111.areSettingsPinned()) {
            this.f_31942 = true;
            this.f_6111.focusModule(this);
         }
      }
   }

   public void m_8913() {
      this.f_31932.clear();
      boolean var1 = this.f_31938.m_784().stream().filter(BooleanSetting.class::isInstance).map(BooleanSetting.class::cast).anyMatch(BooleanSetting::m_1473);

      for (Setting var3 : this.f_31938.m_784()) {
         if (var3 instanceof BooleanSetting var4) {
            Runnable var15 = var4.m_1471();
            this.f_31932.add(new BooleanSettingControl(var4, var15));
         } else if (!var1) {
            if (var3 instanceof CheckboxSetting var5) {
               this.f_31932.add(new CheckboxSettingControl(var5));
            } else if (var3 instanceof IntegerSetting var6) {
               this.f_31932.add(new IntegerSettingControl(var6));
            } else if (var3 instanceof ColorSetting var7) {
               this.f_31932.add(new ColorSettingControl(var7));
            } else if (var3 instanceof SliderSetting var8) {
               this.f_31932.add(new SliderSettingControl(var8));
            } else if (var3 instanceof ModeSetting var9) {
               this.f_31932.add(new ModeSettingControl(var9));
            } else if (var3 instanceof AmbienceComponent2 var10) {
               this.f_31932.add(new GenericSettingControl(var10));
            } else if (var3 instanceof MultiChoiceSetting var11) {
               this.f_31932.add(new MultiChoiceSettingControl(var11));
            } else if (var3 instanceof ItemListSetting var12) {
               this.f_31932.add(new ItemListSettingControl(var12));
            } else if (var3 instanceof PositionSetting var13) {
               this.f_31932.add(new PositionSettingControl(var13));
            } else if (var3 instanceof StringSetting var14) {
               this.f_31932.add(new StringSettingControl(var14));
            } else if (var3 instanceof PreviewSetting var20) {
               this.f_31932.add(new TargetPreviewControl(var20));
            }
         }
      }

      this.f_31943 = this.m_8931();
      if (this.f_31932.isEmpty()) {
         this.f_31942 = false;
      }
   }

   @Override
   public void m_2340(int var1) {
      if (this.m_8910() && this.f_31934.m_9288() > f_32035) {
         for (SettingControl var3 : this.f_31932) {
            var3.m_698(var1);
         }
      }
   }

   public void m_8914() {
      this.m_8917();
   }

   @Override
   public void m_2330(float var1, float var2, int var3) {
      if (this.m_8910() && this.f_31934.m_9288() > f_32034) {
         for (SettingControl var5 : this.f_31932) {
            var5.m_2083(var1, var2, var3);
         }
      }
   }

   @Generated
   public boolean m_8915() {
      return this.f_31942;
   }

   @Generated
   public BoundedAnimation m_8916() {
      return this.f_31934;
   }

   @Override
   public void m_2342(float var1, float var2, float var3) {
      if (this.f_31934.m_9288() > f_32017) {
         float var4 = AimbotComponent5.m_4821();
         AimbotComponent5.m_4864(var4 * this.f_31934.m_9288());

         for (SettingControl var6 : this.f_31932) {
            if (!this.f_6111.intersectsModuleViewport(var6.m_6141(), var6.m_6144(), var6.m_6145(), var6.m_6139())) {
               var6.m_2322();
            } else {
               var6.m_2317(var1, var2, var3);
            }
         }

         AimbotComponent5.m_4864(var4);
      }
   }

   @Override
   public void m_2331(int var1) {
      for (SettingControl var3 : this.f_31932) {
         var3.m_5916(var1);
      }
   }

   private void m_8917() {
      for (SettingControl var2 : this.f_31932) {
         var2.m_2322();
      }
   }

   @Override
   public void m_2335(float var1, float var2, int var3) {
      if (AimAssistUtils2.m_2697(var1, var2, this.f_6112 + this.f_6114 - f_32018, this.f_6113 + f_32019, f_32020, f_32021) && var3 == 0) {
         this.f_31938.m_781();
         DimasikClient.m_9057().m_9049().m_2802().m_8844().m_5559();
      } else {
         if (AimAssistUtils2.m_2697(var1, var2, this.f_6112, this.f_6113, this.f_6114, f_32022)) {
            if (var3 == 0) {
               this.f_31938.m_789();
            } else if (var3 == 1 && !this.f_31932.isEmpty() && !this.f_6111.areSettingsPinned()) {
               this.f_31942 = !this.f_31942;
               if (this.f_31942) {
                  this.f_6111.focusModule(this);
               } else {
                  this.m_8917();
                  this.f_6111.clearFocusedModule();
               }
            } else if (var3 == 2) {
               for (ScreenComponent2 var5 : this.f_6111.getBinds()) {
                  var5.m_6487();
                  if (var5.m_6484() == this.f_31938) {
                     return;
                  }
               }

               this.f_6111.getBinds().add(new ScreenComponent2(this.f_31938, this.f_6111.getGuiX() - f_32023, this.f_6111.getGuiY(), f_32024, f_32025));
            }
         }

         if (this.m_8910() && this.f_31934.m_9288() > f_32026) {
            for (SettingControl var7 : this.f_31932) {
               if (var7.m_6147().m_849()) {
                  var7.m_700(var1, var2, var3);
               }
            }
         }
      }
   }

   @Generated
   public BoundedAnimation m_8918() {
      return this.f_31936;
   }

   private void m_8919(boolean var1) {
      if (ClickGuiComponent.m_5491()) {
         long var2 = System.nanoTime();
         float var4 = this.f_31940 == 0L ? f_31999 : Math.clamp((float)(var2 - this.f_31940) / f_32000, 0.0F, f_32001);
         this.f_31940 = var2;
         float var5 = Math.clamp(this.f_31936.m_9288(), 0.0F, 1.0F);
         if (!var1 && !(var5 > f_32002)) {
            this.f_31939 = 0.0F;
         } else {
            this.f_31939 = this.f_31939 + var4 * f_32003;
         }

         float var6 = this.f_6112 + f_32004;
         float var7 = this.f_6113 + f_32005;
         float var8 = this.f_6114 - f_32006;
         float var9 = f_32007;
         String var10 = ClickGuiUtils.m_801(this.f_31938.m_794());
         if (AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var10, 13) > var8) {
            AimbotComponent5.m_4860(var6, var7, var8, var9);
            int var11 = (int)(f_32008 * (1.0F - var5));
            if (var11 > 0) {
               AimbotComponent5.m_4866(
                  ArmorDurabilityUtils.m_9588(),
                  var10,
                  var6 + var5 * f_32009,
                  this.f_6113 + f_32010,
                  13,
                  AmbienceUtils.m_2306(
                     ThemeEditor.m_3820(ThemeColorRole.SUR_TEXT),
                     ThemeEditor.m_3852(ThemeColorRole.SUR_TEXT) / f_32011 * (1.0F - var5)
                  )
               );
            }

            int var12 = (int)(f_32012 * var5);
            if (var12 > 0) {
               float var13 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var10, 13);
               float var14 = Math.max(1.0F, var13 + f_32013);
               float var15 = var6 - this.f_31939 % var14;
               int var16 = (int)Math.ceil(var8 / var14) + 3;

               for (int var17 = 0; var17 <= var16; var17++) {
                  AimbotComponent5.m_4866(
                     ArmorDurabilityUtils.m_9588(),
                     var10,
                     var15 + var17 * var14,
                     this.f_6113 + f_32014,
                     13,
                     AmbienceUtils.m_2306(
                        ThemeEditor.m_3820(ThemeColorRole.SUR_TEXT),
                        ThemeEditor.m_3852(ThemeColorRole.SUR_TEXT) / f_32015 * var5
                     )
                  );
               }
            }

            AimbotComponent5.m_4828();
         } else {
            AimbotComponent5.m_4866(
               ArmorDurabilityUtils.m_9588(), var10, var6, this.f_6113 + f_32016, 13, ThemeEditor.m_3820(ThemeColorRole.SUR_TEXT)
            );
         }
      }
   }

   @Override
   public boolean m_2334(float var1, float var2, int var3) {
      if (!this.m_8910()) {
         return false;
      }

      boolean var4 = false;

      for (SettingControl var6 : this.f_31932) {
         if (var6.m_2319(var1, var2, var3)) {
            var4 = true;
            break;
         }
      }

      return var4;
   }

   @Generated
   public BoundedAnimation m_8920() {
      return this.f_31937;
   }

   @Generated
   public ArrayList<SettingControl<? extends Setting<?>>> m_8921() {
      return this.f_31932;
   }

   @Generated
   public float m_8922() {
      return this.f_31939;
   }

   @Generated
   public Module m_8923() {
      return this.f_31938;
   }

   @Override
   public void m_2344(String var1, int var2, int var3) {
      if (this.m_8910() && this.f_31934.m_9288() > f_32036) {
         for (SettingControl var5 : this.f_31932) {
            var5.m_2935(var1, var2, var3);
         }
      }
   }

   @Generated
   public long m_8924() {
      return this.f_31940;
   }

   @Generated
   public BoundedAnimation m_8925() {
      return this.f_31935;
   }

   public void m_8926(float var1) {
      this.m_8929();
      this.f_31934.m_9283(this.m_8910() ? 1.0F : 0.0F);
      this.f_31935.m_9283(this.m_8910() ? 1.0F : 0.0F);
      float var2 = 0.0F;
      if (this.f_31934.m_9288() > f_31952) {
         for (SettingControl var4 : this.f_31932) {
            var4.m_6147().m_848(0.0F, 1.0F, f_31953, ScreenComponent.f_2285, var1);
            var2 += (var4.m_6139() + f_31954) * var4.m_6147().m_845();
         }

         var2 += f_31955;
      }

      this.f_6115 = f_31956 + var2 * Math.clamp(this.f_31934.m_9288(), 0.0F, 1.0F);
   }

   public boolean m_8927(float var1, float var2, double var3) {
      if (this.m_8910() && !(this.f_31934.m_9288() <= f_31951)) {
         for (SettingControl var6 : this.f_31932) {
            if (var6.m_2320(var1, var2, var3)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Generated
   public String m_8928() {
      return this.f_31943;
   }

   public ScreenComponent10(Module var1, Screen_8 var2) {
      super(var2);
      this.f_31933 = new BoundedAnimation(0.0F, f_31944);
      this.f_31934 = new BoundedAnimation(0.0F, f_31945, ArrowsUtils.f_19100);
      this.f_31935 = new BoundedAnimation(0.0F, f_31946, ArrowsUtils.f_19121);
      this.f_31936 = new BoundedAnimation(0.0F, f_31947, ArrowsUtils.f_19100);
      this.f_31937 = new BoundedAnimation(0.0F, f_31948, ArrowsUtils.f_19100);
      this.f_31942 = false;
      this.f_31943 = "";
      this.f_31938 = var1;
      this.f_6115 = f_31949;
      this.f_6114 = f_31950;
      this.m_8913();
   }

   @Override
   public void m_2337(float var1, float var2, float var3) {
      this.f_31933.m_9283(this.f_31938.m_776() ? 1.0F : 0.0F);
      this.f_31937.m_9283(this.f_31938.m_786() ? 1.0F : 0.0F);
      boolean var4 = AimAssistUtils2.m_2697(var1, var2, this.f_6112, this.f_6113, this.f_6114, f_31957);
      this.f_31936.m_9283(var4 ? 1.0F : 0.0F);
      float var5 = Math.clamp(this.f_31934.m_9288(), 0.0F, 1.0F);
      float var6 = this.f_31935.m_9288();
      AimbotComponent5.m_4817(
         this.f_6112,
         this.f_6113,
         this.f_6114,
         this.f_6115,
         f_31958,
         AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.BACKGROUND), f_31959)
      );
      AimbotComponent5.m_4854(
         this.f_6112, this.f_6113, this.f_6114, this.f_6115, 1.0F, f_31960, ThemeEditor.m_3820(ThemeColorRole.OUTLINE)
      );
      this.m_8930();
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(this.f_31938.m_793()),
         this.f_6112 + f_31961,
         this.f_6113 + f_31962,
         15,
         ThemeEditor.m_3820(ThemeColorRole.TEXT)
      );
      if (ItemUtils.m_1488(this.f_31938)) {
         AimbotComponent5.m_4817(
            this.f_6112 + f_31963, this.f_6113 + f_31964, f_31965, f_31966, f_31967, AmbienceUtils.m_2303(255, 92, 92, f_31968)
         );
      }

      this.m_8919(var4);
      int var7 = AmbienceUtils.m_2302(
         ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_STATE),
         ThemeEditor.m_3820(ThemeColorRole.ACTIVE_STATE),
         this.f_31933.m_9288()
      );
      int var8 = AmbienceUtils.m_2302(
         AmbienceUtils.m_2303(125, 135, 145, f_31969), AmbienceUtils.m_2303(255, 255, 255, f_31970), this.f_31933.m_9288()
      );
      float var9 = f_31971 * this.f_31933.m_9288();
      float var10 = this.f_31937.m_9288();
      int var11 = AmbienceUtils.m_2302(
         AmbienceUtils.m_2303(186, 190, 200, f_31972), AmbienceUtils.m_2303(255, 210, 64, f_31973), var10
      );
      AimbotComponent5.m_4835(this.f_6112 + this.f_6114 - f_31974, this.f_6113 + f_31975, f_31976, var11);
      AimbotComponent5.m_4817(this.f_6112 + this.f_6114 - f_31977, this.f_6113 + f_31978, f_31979, f_31980, f_31981, var7);
      AimbotComponent5.m_4817(this.f_6112 + this.f_6114 - f_31982 + var9, this.f_6113 + f_31983, f_31984, f_31985, f_31986, var8);
      float var12 = AimbotComponent5.m_4834().x;
      float var13 = AimbotComponent5.m_4834().y;
      float var14 = AimbotComponent5.m_4834().z;
      float var15 = AimbotComponent5.m_4834().w;
      float var16 = Math.max(this.f_6112, var12);
      float var17 = Math.max(this.f_6113, var13);
      float var18 = Math.min(this.f_6112 + this.f_6114, var12 + var14);
      float var19 = Math.min(this.f_6113 + this.f_6115, var13 + var15);
      AimbotComponent5.m_4822(var16, var17, Math.max(0.0F, var18 - var16), Math.max(0.0F, var19 - var17));
      float var20 = 0.0F;
      if (this.f_31934.m_9288() > f_31987) {
         float var21 = AimbotComponent5.m_4821();
         int var22 = 0;

         for (SettingControl var24 : this.f_31932) {
            float var25 = this.f_31932.size() <= 1 ? 0.0F : (float)var22 / (this.f_31932.size() - 1);
            float var26 = Math.clamp(var5 * f_31988 - var25 * f_31989, 0.0F, 1.0F);
            float var27 = (1.0F - var26) * f_31990;
            float var28 = (1.0F - var26) * (f_31991 + var25 * f_31992);
            float var29 = (var6 - var5) * (f_31993 + var25 * f_31994);
            var24.m_6138(this.f_6112 + f_31995 + var27);
            var24.m_6140(this.f_6113 + f_31996 + var20 * var5 + var28 - var29);
            var24.m_6143(this.f_6114 - f_31997 - var27 * 2.0F);
            AimbotComponent5.m_4864(var21 * var26 * var24.m_6147().m_845());
            if (var24.m_6147().m_849() && this.f_6111.intersectsModuleViewport(var24.m_6141(), var24.m_6144(), var24.m_6145(), var24.m_6139())) {
               var24.m_701(var1, var2, var3);
            }

            var20 += (var24.m_6139() + f_31998) * var24.m_6147().m_845();
            var22++;
         }

         AimbotComponent5.m_4864(var21);
      }

      AimbotComponent5.m_4822(var12, var13, var14, var15);
   }

   @Override
   public void m_2332() {
      if (this.f_31934.m_9288() > f_32037) {
         for (SettingControl var2 : this.f_31932) {
            var2.m_6147().m_843(var2.m_6149().m_8766().getAsBoolean());
            var2.m_694();
         }
      }
   }

   private void m_8929() {
      String var1 = this.m_8931();
      if (!var1.equals(this.f_31943)) {
         this.m_8913();
      }
   }

   private void m_8930() {
      if (this.f_31941 != 0L) {
         float var1 = (float)(System.currentTimeMillis() - this.f_31941) / f_32027;
         if (var1 >= 1.0F) {
            this.f_31941 = 0L;
         } else {
            float var2 = f_32028;
            float var3 = Math.clamp(var1 / var2, 0.0F, 1.0F);
            float var4 = var3;
            float var5 = f_32029;
            if (var1 > var2) {
               float var6 = Math.clamp((var1 - var2) / (1.0F - var2), 0.0F, 1.0F);
               var4 = 1.0F;
               var5 = f_32030 - var6;
            }

            var5 *= AimbotComponent5.m_4821() / f_32031;
            if (var5 > f_32032) {
               AimbotComponent5.m_4824(this.f_6112, this.f_6113, this.f_6114, this.f_6115, var4, var5, f_32033);
            }
         }
      }
   }

   private String m_8931() {
      StringBuilder var1 = new StringBuilder();

      for (Setting var3 : this.f_31938.m_784()) {
         var1.append(var3.m_8764()).append('\u0000').append(var3.getClass().getName()).append('\n');
      }

      return var1.toString();
   }

   @Generated
   public long m_8932() {
      return this.f_31941;
   }

   @Generated
   public BoundedAnimation m_8933() {
      return this.f_31933;
   }
}
