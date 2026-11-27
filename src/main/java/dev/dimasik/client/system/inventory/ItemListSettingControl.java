package dev.dimasik.client.system.inventory;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.ui.ClickGuiUtils;
import dev.dimasik.client.system.ui.MouseButtonNames;
import dev.dimasik.client.system.ui.SettingControl;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.visual.AmbienceUtils2;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.ClientSounds;
import dev.dimasik.client.setting.impl.ItemListSetting;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;

public class ItemListSettingControl extends SettingControl<ItemListSetting> {
   private static final int f_5988 = 5;
   private static final float f_5989 = 26.0F;
   private static final float f_5990 = 22.0F;
   private static final float f_5991 = 4.0F;
   private static final float f_5992 = 42.0F;
   private final BoundedAnimation f_5993;
   private final BoundedAnimation f_5994;
   private final IdentityHashMap<ModuleEntry, BoundedAnimation> f_5995;
   private boolean f_5996;
   private ModuleEntry f_5997;
   private float f_5998;
   private float f_5999;
   private boolean f_6000;
   private float f_6001;
   private static final float f_6002 = 24.0F;
   private static final float f_6003 = 10.0F;
   private static final float f_6004 = 14.0F;
   private static final float f_6005 = 26.0F;
   private static final float f_6006 = 26.0F;
   private static final float f_6007 = 50.0F;
   private static final float f_6008 = 5.0F;
   private static final float f_6009 = 4.0F;
   private static final float f_6010 = 26.0F;
   private static final float f_6011 = 4.0F;
   private static final float f_6012 = 1.25F;
   private static final float f_6013 = 4.0F;
   private static final float f_6014 = 26.0F;
   private static final float f_6015 = 24.0F;
   private static final float f_6016 = 5.0F;
   private static final float f_6017 = 100.0F;
   private static final float f_6018 = 100.0F;
   private static final float f_6019 = 6.0F;
   private static final String f_6020 = "Выбрать";
   private static final float f_6021 = 92.0F;
   private static final float f_6022 = 5.0F;
   private static final float f_6023 = 22.0F;
   private static final float f_6024 = 5.0F;
   private static final float f_6025 = 16.0F;
   private static final float f_6026 = 16.0F;
   private static final String f_6027 = "gui/arrow";
   private static final float f_6028 = 26.0F;
   private static final float f_6029 = 26.0F;
   private static final float f_6030 = 50.0F;
   private static final float f_6031 = 5.0F;
   private static final float f_6032 = 4.0F;
   private static final float f_6033 = 26.0F;
   private static final float f_6034 = 4.0F;
   private static final float f_6035 = 4.0F;
   private static final float f_6036 = 1.25F;
   private static final float f_6037 = 4.0F;
   private static final float f_6038 = 24.0F;
   private static final float f_6039 = 22.0F;
   private static final float f_6040 = 14.0F;
   private static final float f_6041 = 255.0F;
   private static final float f_6042 = 14.0F;
   private static final float f_6043 = 8.0F;
   private static final float f_6044 = 4.0F;
   private static final float f_6045 = 26.0F;
   private static final float f_6046 = 26.0F;
   private static final float f_6047 = 16.0F;
   private static final String f_6048 = "r";
   private static final float f_6049 = 11.0F;
   private static final float f_6050 = 4.0F;
   private static final float f_6051 = 6.0F;
   private static final float f_6052 = 255.0F;
   private static final float f_6053 = 12.0F;
   private static final float f_6054 = 4.0F;
   private static final float f_6055 = 0.85F;
   private static final float f_6056 = 4.0F;
   private static final float f_6057 = 4.0F;
   private static final float f_6058 = 5.0F;
   private static final float f_6059 = 100.0F;
   private static final double f_6060 = 100.0;
   private static final float f_6061 = 4.0F;
   private static final float f_6062 = 26.0F;
   private static final float f_6063 = 50.0F;
   private static final float f_6064 = 5.0F;
   private static final float f_6065 = 4.0F;
   private static final float f_6066 = 26.0F;
   private static final float f_6067 = 26.0F;
   private static final float f_6068 = 26.0F;
   private static final float f_6069 = 50.0F;
   private static final float f_6070 = 5.0F;
   private static final float f_6071 = 4.0F;
   private static final float f_6072 = 26.0F;
   private static final float f_6073 = 4.0F;
   private static final float f_6074 = 4.0F;
   private static final float f_6075 = 8.0F;
   private static final float f_6076 = 15.0F;
   private static final float f_6077 = 4.0F;
   private static final double f_6078 = 10.0;
   private static final float f_6079 = 4.0F;
   private static final float f_6080 = 26.0F;
   private static final String f_6081 = "r";
   private static final float f_6082 = 159.0F;
   private static final String f_6083 = "...";
   private static final long f_6084 = 280L;
   private static final long f_6085 = 3L;
   private static final String f_6086 = ".";
   private static final String f_6087 = "SPC";
   private static final String f_6088 = "LSH";
   private static final String f_6089 = "RSH";
   private static final String f_6090 = "LCT";
   private static final String f_6091 = "RCT";
   private static final String f_6092 = "LAL";
   private static final String f_6093 = "RAL";
   private static final String f_6094 = "ENT";
   private static final String f_6095 = "TAB";
   private static final String f_6096 = "CAP";
   private static final String f_6097 = "UP";
   private static final String f_6098 = "DN";
   private static final String f_6099 = "LT";
   private static final String f_6100 = "RT";
   private static final String f_6101 = "DEL";
   private static final String f_6102 = "BS";
   private static final float f_6103 = 15.0F;
   private static final float f_6104 = 3.5F;
   private static final float f_6105 = 3.5F;
   private static final float f_6106 = 255.0F;
   private static final float f_6107 = 0.9F;
   private static final float f_6108 = 0.7F;
   private static final float f_6109 = 22.0F;
   private static final float f_6110 = 7.0F;

   @Override
   public void m_700(float var1, float var2, int var3) {
      if (var3 == 0 && AimAssistUtils2.m_2697(var1, var2, this.f_18143 + this.f_18145 - f_6059, this.f_18144, f_6060, this.f_18146)) {
         this.f_5996 = !this.f_5996;
         ClientSounds.m_9463(this.f_5996 ? ClientSounds.KG2FYhAQHwVAXDJG.PICKER_OPEN : ClientSounds.KG2FYhAQHwVAXDJG.PICKER_CLOSE);
         if (!this.f_5996) {
            this.f_6000 = false;
         }
      } else if (this.f_5996) {
         List var4 = this.m_2327();
         if (var4.isEmpty()) {
            this.f_5996 = false;
         } else {
            float var5 = this.m_2326(var4);
            int var6 = Math.min(5, var4.size());
            float var7 = f_6061 + var6 * f_6062;
            float var8 = this.m_6148(this.f_18143 + this.f_18145 - f_6063, var5);
            float var9 = this.m_6146(this.f_18144 + this.f_18146 + f_6064, f_6065 + Math.min(5, var4.size()) * f_6066);
            if (!AimAssistUtils2.m_2697(var1, var2, var8, var9, var5, var7)) {
               this.f_5996 = false;
               this.f_5997 = null;
               this.f_6000 = false;
            }
         }
      }
   }

   private float m_2315(float var1, float var2) {
      return Math.max(f_6109, var1 * var1 / var2);
   }

   private void m_2316(float var1, float var2, float var3, float var4, float var5, float var6) {
      float var7 = var1 + var2 - f_6103;
      float var8 = this.m_2315(var4, var5);
      float var9 = var4 - var8;
      float var10 = var3 + var9 * (this.f_5998 / var6) - 1.0F;
      AimbotComponent5.m_4817(var7, var3, f_6104, var4, 1.0F, ThemeEditor.m_3820(ThemeColorRole.OUTLINE));
      AimbotComponent5.m_4817(
         var7,
         var10,
         f_6105,
         var8,
         1.0F,
         AmbienceUtils.m_2306(
            ThemeEditor.m_3820(ThemeColorRole.SCROLL),
            ThemeEditor.m_3852(ThemeColorRole.SCROLL) / f_6106 * (this.f_6000 ? f_6107 : f_6108)
         )
      );
   }

   @Override
   public void m_2317(float var1, float var2, float var3) {
      List var4 = this.m_2327();
      if (var4.isEmpty()) {
         this.f_5998 = 0.0F;
         this.f_5999 = 0.0F;
         this.f_5994.m_9281(0.0F);
         this.f_6000 = false;
      } else {
         float var5 = this.m_2326(var4);
         int var6 = Math.min(5, var4.size());
         float var7 = var6 * f_6028;
         float var8 = var4.size() * f_6029;
         float var9 = Math.max(0.0F, var8 - var7);
         this.f_5999 = Math.clamp(this.f_5999, 0.0F, var9);
         this.f_5994.m_9283(this.f_5999);
         this.f_5998 = this.f_5994.m_9288();
         float var10 = this.m_6148(this.f_18143 + this.f_18145 - f_6030, var5);
         float var11 = this.m_6146(this.f_18144 + this.f_18146 + f_6031, f_6032 + Math.min(5, var4.size()) * f_6033);
         float var12 = var11 + f_6034;
         float var13 = f_6035 + var7;
         if (this.f_6000 && var9 > 0.0F) {
            this.m_2321(var2, var12, var7, var8, var9);
         }

         if (var9 <= 0.0F) {
            this.f_5998 = 0.0F;
            this.f_5999 = 0.0F;
            this.f_5994.m_9281(0.0F);
            this.f_6000 = false;
         }

         float var14 = Math.max(1.0F, f_6036 * (1.0F - this.f_5993.m_9288() / f_6037));
         float var15 = AimbotComponent5.m_4821();
         AimAssistUtils2.m_2692(var10, var11, var5, var13, var14);
         AimbotComponent5.m_4864(var15 * this.f_5993.m_9288());
         AimbotComponent5.m_4859(var10, var11, var5, var13, f_6038, ThemeEditor.m_3820(ThemeColorRole.SHADOW));
         AimbotComponent5.m_4858(var10, var11, var5, var13, f_6039, f_6040, AmbienceUtils.m_2303(255, 255, 255, f_6041 * this.f_5993.m_9288()));
         AimbotComponent5.m_4854(var10, var11, var5, var13, 1.0F, f_6042, ThemeEditor.m_3820(ThemeColorRole.OUTLINE));
         boolean var16 = var9 > 0.0F;
         float var17 = var5 - f_6043 - (var16 ? 8 : 0);
         AimbotComponent5.m_4860(var10 + f_6044, var12, var17, var7);

         for (int var18 = 0; var18 < var4.size(); var18++) {
            ModuleEntry var19 = (ModuleEntry)var4.get(var18);
            float var20 = var12 + var18 * f_6045 - this.f_5998;
            if (!(var20 + f_6046 < var12) && !(var20 > var12 + var7)) {
               BoundedAnimation var21 = this.f_5995
                  .computeIfAbsent(var19, var0 -> new BoundedAnimation(0.0F, f_6110, ArrowsUtils.f_19101));
               var21.m_9283(var19.m_1187() ? 1.0F : 0.0F);
               float var22 = var21.m_9288();
               int var23 = AmbienceUtils.m_2302(
                  ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_TEXT), ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT), var22
               );
               float var24 = f_6047 * var22;
               AimbotComponent5.m_4866(
                  ArmorDurabilityUtils.m_9591(),
                  f_6048,
                  var10 + f_6049 + f_6050 * (1.0F - var22),
                  var20 + f_6051,
                  11,
                  AmbienceUtils.m_2306(
                     ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT),
                     ThemeEditor.m_3852(ThemeColorRole.ACTIVE_TEXT) / f_6052 * var22
                  )
               );
               AimbotComponent5.m_4866(
                  ArmorDurabilityUtils.m_9588(), ClickGuiUtils.m_801(var19.m_1181()), var10 + f_6053 + var24, var20 + f_6054, 11, var23
               );
               String var25 = var19 == this.f_5997 ? this.m_2323() : this.m_2324(var19.m_1189().m_1369());
               float var26 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var25, 10);
               int var27 = ItemUtils.m_1486(
                  var19.m_1189().m_1369(),
                  var19 == this.f_5997,
                  AmbienceUtils.m_2306(ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_TEXT), f_6055),
                  ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT),
                  this.f_18147
               );
               AimbotComponent5.m_4866(ArmorDurabilityUtils.m_9588(), var25, var10 + f_6056 + var17 - var26 - f_6057, var20 + f_6058, 10, var27);
            }
         }

         AimbotComponent5.m_4828();
         AimbotComponent5.m_4864(var15);
         AimAssistUtils2.m_2694(var10, var11, var5, var13, var14);
      }
   }

   private void m_2318() {
      DimasikClient.m_9057().m_9049().m_2802().m_8844().m_5559();
   }

   @Override
   public boolean m_2319(float var1, float var2, int var3) {
      if (!this.f_5996) {
         return false;
      }

      List var4 = this.m_2327();
      if (var4.isEmpty()) {
         return false;
      }

      float var5 = this.m_2326(var4);
      int var6 = Math.min(5, var4.size());
      float var7 = var6 * f_6067;
      float var8 = var4.size() * f_6068;
      float var9 = Math.max(0.0F, var8 - var7);
      this.f_5998 = Math.clamp(this.f_5998, 0.0F, var9);
      float var10 = this.m_6148(this.f_18143 + this.f_18145 - f_6069, var5);
      float var11 = this.m_6146(this.f_18144 + this.f_18146 + f_6070, f_6071 + Math.min(5, var4.size()) * f_6072);
      float var12 = var11 + f_6073;
      float var13 = f_6074 + var7;
      boolean var14 = var9 > 0.0F;
      float var15 = var5 - f_6075 - (var14 ? 8 : 0);
      if (this.f_5997 != null) {
         if (var3 != 0) {
            this.f_5997.m_1189().m_1367(var3);
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.BIND_SET);
            ItemUtils.m_1480(var3);
            this.f_5997 = null;
            this.m_2318();
         }

         return true;
      } else {
         if (var3 == 0 && var14) {
            float var16 = var10 + var5 - f_6076;
            if (AimAssistUtils2.m_2697(var1, var2, var16 - f_6077, var12, f_6078, var7)) {
               this.m_2328(var2, var12, var7, var8, var9);
               return true;
            }
         }

         if (AimAssistUtils2.m_2697(var1, var2, var10 + f_6079, var12, var15, var7)) {
            float var19 = var2 - var12 + this.f_5998;
            int var17 = (int)(var19 / f_6080);
            if (var17 >= 0 && var17 < var4.size()) {
               ModuleEntry var18 = (ModuleEntry)var4.get(var17);
               if (var3 == 1) {
                  this.f_5997 = var18;
                  ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.BIND_START);
               } else if (var3 == 0) {
                  var18.m_1183(!var18.m_1187());
                  ClientSounds.m_9463(var18.m_1187() ? ClientSounds.KG2FYhAQHwVAXDJG.MULTI_ON : ClientSounds.KG2FYhAQHwVAXDJG.MULTI_OFF);
               }
            }

            return true;
         } else {
            return var3 == 0 && AimAssistUtils2.m_2697(var1, var2, var10, var11, var5, var13);
         }
      }
   }

   @Override
   public boolean m_702() {
      return this.f_5997 != null;
   }

   @Override
   public boolean m_2320(float var1, float var2, double var3) {
      if (!this.f_5996) {
         return false;
      }

      List var5 = this.m_2327();
      float var6 = this.m_2326(var5);
      int var7 = Math.min(5, var5.size());
      float var8 = var7 * f_6005;
      float var9 = var5.size() * f_6006;
      float var10 = var9 - var8;
      float var11 = this.m_6148(this.f_18143 + this.f_18145 - f_6007, var6);
      float var12 = this.m_6146(this.f_18144 + this.f_18146 + f_6008, f_6009 + Math.min(5, var5.size()) * f_6010);
      float var13 = f_6011 + var8;
      float var14 = Math.max(1.0F, f_6012 * (1.0F - this.f_5993.m_9288() / f_6013));
      float var15 = var11 + var6 / 2.0F;
      float var16 = var12 + var13 / 2.0F;
      float var17 = var15 + (var1 - var15) / var14;
      float var18 = var16 + (var2 - var16) / var14;
      if (!AimAssistUtils2.m_2697(var17, var18, var11, var12, var6, var13)) {
         return false;
      }

      float var19 = this.f_5999;
      this.f_5999 = this.f_5999 - (float)var3 * f_6014;
      this.f_5999 = Math.clamp(this.f_5999, 0.0F, var10);
      if (var19 != this.f_5999) {
         ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.SCROLL);
      }

      return true;
   }

   private void m_2321(float var1, float var2, float var3, float var4, float var5) {
      float var6 = this.m_2315(var3, var4);
      float var7 = var3 - var6;
      if (!(var7 <= 0.0F) && !(var5 <= 0.0F)) {
         float var8 = var1 - this.f_6001;
         float var9 = Math.clamp((var8 - var2) / var7, 0.0F, 1.0F);
         this.f_5998 = var9 * var5;
         this.f_5999 = this.f_5998;
         this.f_5994.m_9281(this.f_5998);
      } else {
         this.f_5998 = 0.0F;
      }
   }

   @Override
   public void m_2083(float var1, float var2, int var3) {
      if (var3 == 0) {
         this.f_6000 = false;
      }
   }

   public ItemListSettingControl(ItemListSetting var1) {
      super(var1, f_6002);
      this.f_5993 = new BoundedAnimation(0.0F, f_6003);
      this.f_5994 = new BoundedAnimation(0.0F, f_6004, ArrowsUtils.f_19100);
      this.f_5995 = new IdentityHashMap<>();
   }

   @Override
   public void m_694() {
      for (ModuleEntry var2 : this.f_18147.m_8768()) {
         var2.m_1182().m_843(var2.m_1188().getAsBoolean());
         var2.m_1186().m_9283(var2.m_1187() ? 1.0F : 0.0F);
      }
   }

   @Override
   public void m_2322() {
      this.f_5996 = false;
      this.f_5997 = null;
      this.f_6000 = false;
   }

   private String m_2323() {
      int var1 = (int)(System.currentTimeMillis() / f_6084 % f_6085) + 1;
      return f_6086.repeat(var1);
   }

   private String m_2324(int var1) {
      if (var1 < 0) {
         return "";
      }

      if (var1 >= 0 && var1 <= 7) {
         return var1 + 1 + "";
      }

      return switch (var1) {
         case 32 -> f_6087;
         case 257 -> f_6094;
         case 258 -> f_6095;
         case 259 -> f_6102;
         case 261 -> f_6101;
         case 262 -> f_6100;
         case 263 -> f_6099;
         case 264 -> f_6098;
         case 265 -> f_6097;
         case 280 -> f_6096;
         case 340 -> f_6088;
         case 341 -> f_6090;
         case 342 -> f_6092;
         case 344 -> f_6089;
         case 345 -> f_6091;
         case 346 -> f_6093;
         default -> {
            String var2 = MouseButtonNames.m_9251(var1);
            yield var2.isEmpty() ? var1 + "" : var2.toUpperCase(Locale.ROOT);
         }
      };
   }

   private float m_2326(List<ModuleEntry> var1) {
      boolean var2 = var1.size() > 5;
      float var3 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9591(), f_6081, 11);
      float var4 = f_6082;

      for (ModuleEntry var6 : var1) {
         String var7 = var6 == this.f_5997 ? f_6083 : this.m_2324(var6.m_1189().m_1369());
         float var8 = AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), var7, 10);
         var4 = Math.max(
            var4,
            AimbotComponent5.m_4847(ArmorDurabilityUtils.m_9588(), ClickGuiUtils.m_801(var6.m_1181()), 11) + var3 + var8 + (var2 ? 56 : 48)
         );
      }

      return var4;
   }

   private List<ModuleEntry> m_2327() {
      return this.f_18147.m_8768().stream().filter(var0 -> var0.m_1188().getAsBoolean()).toList();
   }

   @Override
   public void m_701(float var1, float var2, float var3) {
      this.f_18146 = f_6015;
      this.f_5993.m_9283(this.f_5996 ? 1.0F : 0.0F);
      int var4 = AmbienceUtils.m_2302(
         ThemeEditor.m_3820(ThemeColorRole.DEACTIVE_TEXT),
         ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT),
         this.f_5993.m_9288()
      );
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(),
         ClickGuiUtils.m_801(this.f_18147.m_8764()),
         this.f_18143,
         this.f_18144 + f_6016,
         13,
         ThemeEditor.m_3820(ThemeColorRole.ACTIVE_TEXT)
      );
      AimbotComponent5.m_4854(
         this.f_18143 + this.f_18145 - f_6017, this.f_18144, f_6018, this.f_18146, 1.0F, f_6019, ThemeEditor.m_3820(ThemeColorRole.OUTLINE)
      );
      AimbotComponent5.m_4866(
         ArmorDurabilityUtils.m_9588(), ClickGuiUtils.m_801(f_6020), this.f_18143 + this.f_18145 - f_6021, this.f_18144 + f_6022, 11, var4
      );
      AimbotComponent5.m_4838(
         this.f_18143 + this.f_18145 - f_6023, this.f_18144 + f_6024, f_6025, f_6026, 0.0F, var4, AmbienceUtils2.m_9311(f_6027)
      );
   }

   @Override
   public void m_698(int var1) {
      if (this.f_5997 != null) {
         if (var1 == 256) {
            this.f_5997 = null;
         } else if (var1 != 261 && var1 != 259) {
            this.f_5997.m_1189().m_1367(var1);
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.BIND_SET);
            ItemUtils.m_1480(var1);
            this.f_5997 = null;
            this.m_2318();
         } else {
            this.f_5997.m_1189().m_1367(-1);
            ClientSounds.m_9463(ClientSounds.KG2FYhAQHwVAXDJG.BIND_RESET);
            this.f_5997 = null;
            this.m_2318();
         }
      }
   }

   private void m_2328(float var1, float var2, float var3, float var4, float var5) {
      float var6 = this.m_2315(var3, var4);
      float var7 = var3 - var6;
      float var8 = var5 <= 0.0F ? 0.0F : this.f_5998 / var5;
      float var9 = var2 + var7 * var8;
      if (var1 >= var9 && var1 <= var9 + var6) {
         this.f_6001 = var1 - var9;
      } else {
         this.f_6001 = var6 / 2.0F;
      }

      this.f_6000 = true;
      this.m_2321(var1, var2, var3, var4, var5);
   }
}
