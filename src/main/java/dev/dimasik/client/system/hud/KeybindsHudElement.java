package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.MouseButtonNames;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.manager.ModuleManager;
import dev.dimasik.client.module.KeyBind;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.Setting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Vector4f;
import org.joml.Vector4i;

public class KeybindsHudElement extends HudElement {
   private final BoundedAnimation f_15397;
   private final BoundedAnimation f_15398;
   private final BoundedAnimation f_15399;
   private final Map<KeybindsHudElement.BKlM91oVq4JbHufi, BoundedAnimation[]> f_15400;
   private final List<KeybindsHudElement.BKlM91oVq4JbHufi> f_15401;
   private final List<KeybindsHudElement.Rui3j5oVp4pYhHBU> f_15402;
   private final Map<Module, Integer> f_15403;
   private List<Module> f_15404;
   private long f_15405;
   private final AhEvent2<AimAssistEvent> f_15406;
   private static final String f_15407 = "Keybinds";
   private static final float f_15408 = 239.0F;
   private static final float f_15409 = 820.0F;
   private static final float f_15410 = 120.0F;
   private static final float f_15411 = 35.0F;
   private static final float f_15412 = 15.0F;
   private static final float f_15413 = 15.0F;
   private static final float f_15414 = 10.0F;
   private static final long f_15415 = Long.MIN_VALUE;
   private static final String f_15416 = "Горячие клавиши";
   private static final float f_15417 = 0.001F;
   private static final float f_15418 = 13.0F;
   private static final float f_15419 = 13.0F;
   private static final float f_15420 = 13.0F;
   private static final float f_15421 = 110.0F;
   private static final float f_15422 = 50.0F;
   private static final float f_15423 = 255.0F;
   private static final float f_15424 = 12.0F;
   private static final float f_15425 = 33.0F;
   private static final float f_15426 = 10.0F;
   private static final float f_15427 = 0.01F;
   private static final float f_15428 = 0.5F;
   private static final float f_15429 = 0.5F;
   private static final double f_15430 = 700.0;
   private static final float f_15431 = 0.55F;
   private static final float f_15432 = 10.0F;
   private static final float f_15433 = 33.0F;
   private static final float f_15434 = 20.0F;
   private static final float f_15435 = 1.4F;
   private static final String f_15436 = "@";
   private static final float f_15437 = 10.0F;
   private static final float f_15438 = 8.0F;
   private static final String f_15439 = "Keybinds";
   private static final float f_15440 = 32.0F;
   private static final float f_15441 = 9.0F;
   private static final float f_15442 = -10.0F;
   private static final float f_15443 = 36.0F;
   private static final float f_15444 = 255.0F;
   private static final float f_15445 = 32.0F;
   private static final float f_15446 = 2.5F;
   private static final float f_15447 = 10.0F;
   private static final float f_15448 = 13.0F;
   private static final float f_15449 = 2.5F;
   private static final float f_15450 = 10.0F;
   private static final float f_15451 = 3.0F;
   private static final float f_15452 = 36.0F;
   private static final float f_15453 = 15.0F;
   private static final float f_15454 = -10.0F;
   private static final float f_15455 = 15.0F;
   private static final float f_15456 = 15.0F;

   private List<KeybindsHudElement.BKlM91oVq4JbHufi> m_5397() {
      ModuleManager var1 = DimasikClient.m_9057().m_9049().m_2801();
      long var2 = KeyBind.m_1368();
      boolean var4 = this.f_15405 != var2 || !this.f_15404.equals(var1);
      if (!var4) {
         for (Module var6 : var1) {
            if (this.f_15403.get(var6) != var6.m_780().size()) {
               var4 = true;
               break;
            }
         }
      }

      if (var4) {
         this.m_5398(var1, var2);
      }

      this.f_15401.clear();

      for (KeybindsHudElement.Rui3j5oVp4pYhHBU var8 : this.f_15402) {
         if (var8.module().m_776() && (var8.setting() == null || var8.setting().m_8768())) {
            this.f_15401.add(var8.item());
         }
      }

      return this.f_15401;
   }

   private void m_5398(List<Module> var1, long var2) {
      this.f_15402.clear();
      this.f_15403.clear();
      this.f_15404 = List.copyOf(var1);
      this.f_15405 = var2;

      for (Module var5 : var1) {
         this.f_15403.put(var5, var5.m_780().size());
         if (var5.m_779().m_1369() != -1) {
            this.f_15402
               .add(
                  new KeybindsHudElement.Rui3j5oVp4pYhHBU(
                     var5, null, new KeybindsHudElement.BKlM91oVq4JbHufi(var5.m_793() + "", var5.m_793(), var5.m_785().m_8688(), var5.m_779().m_1369())
                  )
               );
         }

         for (Setting var7 : var5.m_780()) {
            if (var7 instanceof CheckboxSetting var8) {
               int var9 = var8.m_5183().m_1369();
               if (var9 >= 0) {
                  this.f_15402
                     .add(
                        new KeybindsHudElement.Rui3j5oVp4pYhHBU(
                           var5, var8, new KeybindsHudElement.BKlM91oVq4JbHufi(var5.m_793() + var8.m_8764(), var8.m_8764(), var5.m_785().m_8688(), var9)
                        )
                     );
               }
            }
         }
      }
   }

   public KeybindsHudElement() {
      super(f_15407, f_15408, f_15409, f_15410, f_15411);
      this.f_15397 = new BoundedAnimation(0.0F, f_15412);
      this.f_15398 = new BoundedAnimation(0.0F, f_15413);
      this.f_15399 = new BoundedAnimation(0.0F, f_15414);
      this.f_15400 = new HashMap<>();
      this.f_15401 = new ArrayList<>();
      this.f_15402 = new ArrayList<>();
      this.f_15403 = new IdentityHashMap<>();
      this.f_15404 = List.of();
      this.f_15405 = f_15415;
      this.f_15406 = this::m_5399;
   }

   public void m_5399(AimAssistEvent var1) {
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_15416)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         List var2 = this.m_5397();
         boolean var3 = f_11537.gui.screen() instanceof ChatScreen || !var2.isEmpty();
         this.f_15399.m_9283(var3 ? 1.0F : 0.0F);
         if (!var3 && this.f_15399.m_9288() <= f_15417) {
            this.f_15400.clear();
            this.m_4012(0.0F);
            this.m_4007(0.0F);
         } else {
            if (this.usesNebula()) {
               this.renderNebula(var2);
               return;
            }
            float var4 = this.m_3998();
            float var5 = this.m_3993();
            float var6 = 0.0F;
            float var7 = 0.0F;
            float var8 = 0.0F;

            for (Object var10_obj : var2) {
            KeybindsHudElement.BKlM91oVq4JbHufi var10 = (KeybindsHudElement.BKlM91oVq4JbHufi)var10_obj;
               var6 = Math.max(var6, ArmorDurabilityUtils.m_9588().m_7383().m_2157(var10.name(), f_15418, 0.0F));
               var7 = Math.max(var7, ArmorDurabilityUtils.m_9588().m_7383().m_2157(MouseButtonNames.m_9251(var10.key()), f_15419, 0.0F));
               var8 = Math.max(var8, ArmorDurabilityUtils.m_9588().m_7383().m_2157(var10.icon(), f_15420, 0.0F));
            }

            float var23 = Math.max(f_15421, var6 + var7 + var8 + f_15422);
            this.f_15397.m_9283(var23);
            AimbotComponent5.m_4864(f_15423 * this.f_15399.m_9288());
            this.m_4013();
            ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());

            try {
               this.drawPanel(var4, var5, this.f_15397.m_9288(), this.f_15398.m_9288(), f_15424, true);
               float var24 = Math.clamp((this.f_15398.m_9288() - f_15425) / f_15426, 0.0F, 1.0F);
               if (!this.usesVolt() && var24 > f_15427) {
                  int var11 = AmbienceUtils.m_2306(
                     AmbienceUtils.m_2312(
                        this.hudColor(ThemeColorRole.MAIN),
                        ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO),
                        f_15428 + f_15429 * (float)Math.sin(System.currentTimeMillis() / f_15430)
                     ),
                     f_15431 * var24
                  );
                  int var12 = AmbienceUtils.m_2306(this.hudColor(ThemeColorRole.MAIN), 0.0F);
                  ArrowsUtils2.m_5220(
                     var4 + f_15432, var5 + f_15433, this.f_15397.m_9288() - f_15434, f_15435, new Vector4f(0.0F), new Vector4i(var12, var11, var11, var12)
                  );
               }

               ArrowsUtils2.m_5186(
                  ArmorDurabilityUtils.m_9591(), f_15436, var4 + f_15437, var5 + f_15438, 16, this.badgeIconColor(this.hudColor(ThemeColorRole.MAIN))
               );
               ArrowsUtils2.m_5186(
                  ArmorDurabilityUtils.m_9588(),
                  f_15439,
                  var4 + f_15440,
                  var5 + f_15441,
                  14,
                  this.hudColor(ThemeColorRole.WINDOW_TEXT)
               );
               ArrayList var25 = new ArrayList();

               for (int var26 = 0; var26 < var2.size(); var26++) {
                  KeybindsHudElement.BKlM91oVq4JbHufi var13 = (KeybindsHudElement.BKlM91oVq4JbHufi)var2.get(var26);
                  int var14 = var26;
                  BoundedAnimation[] var15 = this.f_15400
                     .computeIfAbsent(
                        var13,
                        var1x -> new BoundedAnimation[]{
                           new BoundedAnimation(0.0F, f_15453),
                           new BoundedAnimation(f_15454, f_15455),
                           new BoundedAnimation(var14 * 20, f_15456)
                        }
                     );
                  var15[0].m_9283(1.0F);
                  var15[1].m_9283(0.0F);
                  float var16 = var26 * 20;
                  var15[2].m_9283(var16);
               }

               for (Entry var29 : this.f_15400.entrySet()) {
                  if (!var2.contains(var29.getKey())) {
                     BoundedAnimation[] var31 = (BoundedAnimation[])var29.getValue();
                     var31[0].m_9283(0.0F);
                     var31[1].m_9283(f_15442);
                     if (var31[0].m_9280() && var31[1].m_9280()) {
                        var25.add((KeybindsHudElement.BKlM91oVq4JbHufi)var29.getKey());
                     }
                  }
               }

               var25.forEach(this.f_15400::remove);

               for (Entry var30 : this.f_15400.entrySet()) {
                  KeybindsHudElement.BKlM91oVq4JbHufi var32 = (KeybindsHudElement.BKlM91oVq4JbHufi)var30.getKey();
                  BoundedAnimation[] var33 = (BoundedAnimation[])var30.getValue();
                  float var34 = var33[0].m_9288();
                  if (!(var34 <= 0.0F) || !var33[0].m_9280()) {
                     float var17 = var5 + f_15443 + var33[2].m_9288();
                     String var18 = MouseButtonNames.m_9251(var32.key());
                     float var19 = var33[1].m_9288();
                     AimbotComponent5.m_4864(var34 * f_15444);
                     float keyWidth = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var18, f_15448, 0.0F);
                     float keyX = var4 + this.f_15397.m_9288() - f_15447 - keyWidth;
                     float keyY = var17 + f_15449 + var19;
                     if (this.usesAmber()) {
                        ArrowsUtils2.m_5199(keyX - 4.0F, keyY - 1.0F, keyWidth + 8.0F, 16.0F, 2.0F, 0xFF372F26);
                     } else if (this.usesVolt()) {
                        ArrowsUtils2.m_5199(keyX - 5.0F, keyY - 1.5F, keyWidth + 10.0F, 16.0F, 4.0F, HudAppearance.VOLT_KEY);
                     }
                     ArrowsUtils2.m_5186(
                        ArmorDurabilityUtils.m_9588(),
                        var32.name(),
                        var4 + f_15445,
                        var17 + f_15446 + var19,
                        13,
                        this.hudColor(ThemeColorRole.WINDOW_TEXT)
                     );
                     ArrowsUtils2.m_5186(
                        ArmorDurabilityUtils.m_9588(),
                        var18,
                        keyX,
                        keyY,
                        13,
                        this.hudColor(this.usesAmber() ? ThemeColorRole.MAIN : ThemeColorRole.WINDOW_SUR_TEXT)
                     );
                     ArrowsUtils2.m_5186(
                        ArmorDurabilityUtils.m_9591(),
                        var32.icon(),
                        var4 + f_15450,
                        var17 + f_15451 + var19,
                        13,
                        this.hudColor(ThemeColorRole.MAIN)
                     );
                     AimbotComponent5.m_4844();
                  }
               }
            } finally {
               ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
               AimbotComponent5.m_4844();
               this.m_4005();
            }

            this.f_15398.m_9283(var2.isEmpty() ? f_15452 : 36 + var2.size() * 20 + 7);
            this.m_4012(this.f_15397.m_9288());
            this.m_4007(this.f_15398.m_9288());
         }
      }
   }

   private void renderNebula(List<KeybindsHudElement.BKlM91oVq4JbHufi> binds) {
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      ScreenComponent5 icons = ArmorDurabilityUtils.m_9591();
      int count = binds.size();
      float width = 140.0F;
      for (KeybindsHudElement.BKlM91oVq4JbHufi bind : binds) {
         width = Math.max(width, 34.0F + AimbotComponent5.m_4847(font, bind.name(), 13) + 14.0F
            + NebulaHud.capsuleWidth(font, MouseButtonNames.m_9251(bind.key()), 11) + 8.0F);
      }
      float height = NebulaHud.listHeight(count, NebulaHud.ROW);
      float x = this.m_3998();
      float y = this.m_3993();
      this.m_4012(width);
      this.m_4007(height);
      AimbotComponent5.m_4864(255.0F * this.f_15399.m_9288());
      this.m_4013();
      ArrowsUtils2.m_5201(font, icons);
      try {
         NebulaHud.header(x, y, width, f_15436, f_15439, Integer.toString(count));
         if (count > 0) {
            NebulaHud.body(x, NebulaHud.bodyTop(y), width, height - NebulaHud.HEADER - NebulaHud.GAP);
            for (int i = 0; i < count; i++) {
               KeybindsHudElement.BKlM91oVq4JbHufi bind = binds.get(i);
               float center = NebulaHud.rowTop(y, i, NebulaHud.ROW) + NebulaHud.ROW * 0.5F;
               ArrowsUtils2.m_5186(icons, bind.icon(), x + 10.0F, NebulaHud.textY(center, 12) + 0.5F, 12, NebulaHud.rowTone(i, count));
               ArrowsUtils2.m_5186(font, bind.name(), x + 28.0F, NebulaHud.textY(center, 13), 13, HudAppearance.NEBULA_TEXT);
               NebulaHud.capsule(font, MouseButtonNames.m_9251(bind.key()), x + width - 7.0F, center, 11, HudAppearance.NEBULA_TEXT,
                  NebulaHud.CAPSULE);
            }
         }
      } finally {
         ArrowsUtils2.m_5193(font, icons);
         AimbotComponent5.m_4844();
         this.m_4005();
      }
   }

   private record BKlM91oVq4JbHufi(String id, String name, String icon, int key) {
      public String m_5396() {
         return this.id;
      }
   }

   private record Rui3j5oVp4pYhHBU(Module module, CheckboxSetting setting, KeybindsHudElement.BKlM91oVq4JbHufi item) {
   }
}
