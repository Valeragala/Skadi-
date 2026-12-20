package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.animation.BoundedAnimation;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.combat.AutoExplosionEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ScreenComponent5;
import dev.dimasik.client.system.ui.ThemeColorRole;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.world.WorldComponent8;
import dev.dimasik.client.system.world.WorldUtils5;

import dev.dimasik.client.DimasikClient;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;

import lombok.Generated;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector4f;
import org.joml.Vector4i;

public class CooldownsHudElement extends HudElement {
   private final BoundedAnimation f_23293;
   private final BoundedAnimation f_23294;
   private final BoundedAnimation f_23295;
   private final Map<CooldownsHudElement.soSB3ermcddVuI3c, BoundedAnimation[]> f_23296;
   private final Set<Item> f_23297;
   private final Map<Integer, String> f_23298;
   private final AhEvent2<AhEvent3> f_23299;
   private final AhEvent2<AutoExplosionEvent> f_23300;
   private final AhEvent2<AimAssistEvent> f_23301;
   private static final String f_23302 = "Cooldowns";
   private static final float f_23303 = 192.0F;
   private static final float f_23304 = 425.0F;
   private static final float f_23305 = 120.0F;
   private static final float f_23306 = 35.0F;
   private static final float f_23307 = 15.0F;
   private static final float f_23308 = 15.0F;
   private static final float f_23309 = 10.0F;
   private static final String f_23310 = "Задержки";
   private static final float f_23311 = 0.001F;
   private static final float f_23312 = 13.0F;
   private static final float f_23313 = 13.0F;
   private static final float f_23314 = 120.0F;
   private static final float f_23315 = 50.0F;
   private static final float f_23316 = 255.0F;
   private static final float f_23317 = 12.0F;
   private static final float f_23318 = 33.0F;
   private static final float f_23319 = 10.0F;
   private static final float f_23320 = 0.01F;
   private static final float f_23321 = 0.5F;
   private static final float f_23322 = 0.5F;
   private static final double f_23323 = 700.0;
   private static final float f_23324 = 0.55F;
   private static final float f_23325 = 10.0F;
   private static final float f_23326 = 33.0F;
   private static final float f_23327 = 20.0F;
   private static final float f_23328 = 1.4F;
   private static final String f_23329 = "O";
   private static final float f_23330 = 10.0F;
   private static final float f_23331 = 8.0F;
   private static final String f_23332 = "Cooldowns";
   private static final float f_23333 = 32.0F;
   private static final float f_23334 = 9.0F;
   private static final float f_23335 = 15.0F;
   private static final float f_23336 = -10.0F;
   private static final float f_23337 = 15.0F;
   private static final float f_23338 = 20.0F;
   private static final float f_23339 = 15.0F;
   private static final float f_23340 = 20.0F;
   private static final float f_23341 = -10.0F;
   private static final float f_23342 = 36.0F;
   private static final float f_23343 = 255.0F;
   private static final String f_23344 = "enchanted_golden_apple";
   private static final String f_23345 = "crossbow";
   private static final String f_23346 = "golden_apple";
   private static final String f_23347 = "crossbow_arrow";
   private static final float f_23348 = 10.0F;
   private static final float f_23349 = 2.5F;
   private static final float f_23350 = 16.0F;
   private static final float f_23351 = 16.0F;
   private static final float f_23352 = 30.0F;
   private static final float f_23353 = 2.5F;
   private static final float f_23354 = 13.0F;
   private static final float f_23355 = 10.0F;
   private static final float f_23356 = 2.5F;
   private static final float f_23357 = 36.0F;
   private static final float f_23358 = 36.0F;
   private static final float f_23359 = 20.0F;
   private static final float f_23360 = 7.0F;
   private static final String f_23361 = "%d:%02d";

   private List<CooldownsHudElement.soSB3ermcddVuI3c> m_7151(boolean includeProgress) {
      var var1 = new ArrayList<CooldownsHudElement.soSB3ermcddVuI3c>();
      if (BotHud.player() == null) {
         return var1;
      }

      WorldComponent8 var2 = BotHud.viewingBot() ? null : WorldComponent8.m_7233();
      float var3 = f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      this.f_23297.clear();

      for (WorldComponent8.Class_17CWr7BjGPqwVJoH var5 : var2 == null ? List.<WorldComponent8.Class_17CWr7BjGPqwVJoH>of() : var2.m_7231()) {
         ItemStack var6 = var5.icon().getDefaultInstance();
         if (this.f_23297.add(var6.getItem())) {
            var1.add(new CooldownsHudElement.soSB3ermcddVuI3c(var5.item().name(), var6, this.m_7154(var5.remaining()),
               var5.remaining(), var5.remaining() / var5.item().f_23559));
         }
      }

      for (int var8 = 0; var8 < BotHud.player().getInventory().getContainerSize(); var8++) {
         ItemStack var9 = BotHud.player().getInventory().getItem(var8);
         if (!var9.isEmpty()) {
            Item var10 = var9.getItem();
            if (this.f_23297.add(var10) && (var2 == null || !var2.m_7230(var10))) {
               float var7 = WorldUtils5.m_5618(BotHud.player().getCooldowns(), var9, var3);
               if (!(var7 <= 0.0F)) {
                  float progress = includeProgress ? BotHud.player().getCooldowns().getCooldownPercent(var9, var3) : 0.0F;
                  var1.add(new CooldownsHudElement.soSB3ermcddVuI3c(var10.getDescriptionId(), var9.copy(), this.m_7154(var7), var7, progress));
               }
            }
         }
      }

      return var1;
   }

   // $VF: Unable to simplify switch-on-enum, as the enum class was not able to be found.
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   public void m_7152(AimAssistEvent var1) {
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_23310)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
      } else {
         boolean amber = this.usesAmber();
         boolean nebula = this.usesNebula();
         var var2 = this.m_7151(amber || nebula);
         if (amber) {
            this.renderAmberCooldowns(var2);
            return;
         }
         if (nebula) {
            this.renderNebulaCooldowns(var2);
            return;
         }
         boolean var3 = f_11537.gui.screen() instanceof ChatScreen || !var2.isEmpty();
         this.f_23295.m_9283(var3 ? 1.0F : 0.0F);
         if (!var3 && this.f_23295.m_9288() <= f_23311) {
            this.f_23296.clear();
            this.m_4012(0.0F);
            this.m_4007(0.0F);
         } else {
            float var4 = this.m_3998();
            float var5 = this.m_3993();
            float var6 = 0.0F;
            float var7 = 0.0F;

            for (Object var9_obj : var2) {
            CooldownsHudElement.soSB3ermcddVuI3c var9 = (CooldownsHudElement.soSB3ermcddVuI3c)var9_obj;
               var6 = Math.max(var6, ArmorDurabilityUtils.m_9588().m_7383().m_2157(var9.m_7148().getString(), f_23312, 0.0F));
               var7 = Math.max(var7, ArmorDurabilityUtils.m_9588().m_7383().m_2157(var9.m_7149(), f_23313, 0.0F));
            }

            float var29 = Math.max(f_23314, var6 + var7 + f_23315);
            this.f_23293.m_9283(var29);
            AimbotComponent5.m_4864(f_23316 * this.f_23295.m_9288());
            this.m_4013();
            ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());

            try {
               this.drawPanel(var4, var5, this.f_23293.m_9288(), this.f_23294.m_9288(), f_23317, true);
               float var30 = Math.clamp((this.f_23294.m_9288() - f_23318) / f_23319, 0.0F, 1.0F);
               if (!this.usesVolt() && var30 > f_23320) {
                  int var10 = AmbienceUtils.m_2306(
                     AmbienceUtils.m_2312(
                        this.hudColor(ThemeColorRole.MAIN),
                        ThemeEditor.m_3820(ThemeColorRole.MAIN_TWO),
                        f_23321 + f_23322 * (float)Math.sin(System.currentTimeMillis() / f_23323)
                     ),
                     f_23324 * var30
                  );
                  int var11 = AmbienceUtils.m_2306(this.hudColor(ThemeColorRole.MAIN), 0.0F);
                  ArrowsUtils2.m_5220(
                     var4 + f_23325, var5 + f_23326, this.f_23293.m_9288() - f_23327, f_23328, new Vector4f(0.0F), new Vector4i(var11, var10, var10, var11)
                  );
               }

               ArrowsUtils2.m_5186(
                  ArmorDurabilityUtils.m_9591(), f_23329, var4 + f_23330, var5 + f_23331, 16, this.badgeIconColor(this.hudColor(ThemeColorRole.MAIN))
               );
               ArrowsUtils2.m_5186(
                  ArmorDurabilityUtils.m_9588(),
                  f_23332,
                  var4 + f_23333,
                  var5 + f_23334,
                  14,
                  this.hudColor(ThemeColorRole.WINDOW_TEXT)
               );
               ArrayList var31 = new ArrayList();

               for (int var32 = 0; var32 < var2.size(); var32++) {
                  CooldownsHudElement.soSB3ermcddVuI3c var12 = (CooldownsHudElement.soSB3ermcddVuI3c)var2.get(var32);
                  BoundedAnimation[] var13 = this.f_23296.remove(var12);
                  if (var13 == null) {
                     var13 = new BoundedAnimation[]{
                        new BoundedAnimation(0.0F, f_23335),
                        new BoundedAnimation(f_23336, f_23337),
                        new BoundedAnimation(var32 * f_23338, f_23339)
                     };
                  }

                  this.f_23296.put(var12, var13);
                  var13[0].m_9283(1.0F);
                  var13[1].m_9283(0.0F);
                  var13[2].m_9283(var32 * f_23340);
               }

               for (Entry var35 : this.f_23296.entrySet()) {
                  if (!var2.contains(var35.getKey())) {
                     BoundedAnimation[] var37 = (BoundedAnimation[])var35.getValue();
                     var37[0].m_9283(0.0F);
                     var37[1].m_9283(f_23341);
                     if (var37[0].m_9280() && var37[1].m_9280()) {
                        var31.add((CooldownsHudElement.soSB3ermcddVuI3c)var35.getKey());
                     }
                  }
               }

               var31.forEach(this.f_23296::remove);

               for (Entry var36 : this.f_23296.entrySet()) {
                  CooldownsHudElement.soSB3ermcddVuI3c var38 = (CooldownsHudElement.soSB3ermcddVuI3c)var36.getKey();
                  BoundedAnimation[] var14 = (BoundedAnimation[])var36.getValue();
                  float var15 = var14[0].m_9288();
                  if (!(var15 <= 0.0F) || !var14[0].m_9280()) {
                     float var16 = var5 + f_23342 + var14[2].m_9288();
                     float var17 = var14[1].m_9288();
                     String var18 = var38.m_7149();
                     AimbotComponent5.m_4864(var15 * f_23343);

                     ChatFormatting var19 = switch (var38.m_7150().getRarity().ordinal()) {
                        case 1 -> ChatFormatting.YELLOW;
                        case 2 -> ChatFormatting.AQUA;
                        case 3 -> ChatFormatting.LIGHT_PURPLE;
                        default -> null;
                     };
                     Object var20 = var19 == null ? var38.m_7148() : var38.m_7148().copy().setStyle(Style.EMPTY.withColor(var19));
                     Identifier var21 = BuiltInRegistries.ITEM.getKey(var38.m_7150().getItem());
                     String var22 = var21.getPath();

                     String var23 = switch (var22) {
                        case f_23344 -> f_23346;
                        case f_23345 -> f_23347;
                        default -> var22;
                     };
                     Identifier var39 = Identifier.fromNamespaceAndPath(var21.getNamespace(), var23 + "");
                     ArrowsUtils2.m_5184(
                        var4 + f_23348,
                        var16 + f_23349 + var17,
                        f_23350,
                        f_23351,
                        new Vector4f(0.0F),
                        new Vector4f(0.0F, 0.0F, 1.0F, 1.0F),
                        new Vector4i(-1),
                        var39
                     );
                     ArrowsUtils2.m_5192(
                        ArmorDurabilityUtils.m_9588(),
                        (Component)var20,
                        var4 + f_23352,
                        var16 + f_23353 + var17,
                        13,
                        this.hudColor(ThemeColorRole.WINDOW_TEXT)
                     );
                     float var40 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var18, f_23354, 0.0F);
                     ArrowsUtils2.m_5186(
                        ArmorDurabilityUtils.m_9588(),
                        var18,
                        var4 + this.f_23293.m_9288() - f_23355 - var40,
                        var16 + f_23356 + var17,
                        13,
                        this.hudColor(ThemeColorRole.WINDOW_SUR_TEXT)
                     );
                     AimbotComponent5.m_4844();
                  }
               }
            } finally {
               ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
               AimbotComponent5.m_4844();
               this.m_4005();
            }

            this.f_23294.m_9283(var2.isEmpty() ? f_23357 : f_23358 + var2.size() * f_23359 + f_23360);
            this.m_4012(this.f_23293.m_9288());
            this.m_4007(this.f_23294.m_9288());
         }
      }
   }

   public CooldownsHudElement() {
      super(f_23302, f_23303, f_23304, f_23305, f_23306);
      this.f_23293 = new BoundedAnimation(0.0F, f_23307);
      this.f_23294 = new BoundedAnimation(0.0F, f_23308);
      this.f_23295 = new BoundedAnimation(0.0F, f_23309);
      this.f_23296 = new HashMap<>();
      this.f_23297 = new HashSet<>();
      this.f_23298 = new HashMap<>();
      this.f_23299 = var0 -> WorldComponent8.m_7233().m_7240();
      this.f_23300 = var0 -> WorldComponent8.m_7233().m_7229();
      this.f_23301 = this::m_7152;
   }

   private String m_7154(float var1) {
      return this.f_23298.computeIfAbsent((int)Math.ceil(var1), var0 -> {
         int var1x = var0 / 60;
         int var2 = var0 % 60;
         return String.format(f_23361, var1x, var2);
      });
   }

   private void renderAmberCooldowns(List<soSB3ermcddVuI3c> cooldowns) {
      if (cooldowns.isEmpty() && !(f_11537.gui.screen() instanceof ChatScreen)) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
         return;
      }
      var font = ArmorDurabilityUtils.m_9588();
      float width = 166.0F;
      float height = 31.0F + ((cooldowns.size() + 1) / 2) * 30.0F;
      float x = this.m_3998();
      float y = this.m_3993();
      this.m_4012(width);
      this.m_4007(height);
      this.m_4013();
      ArrowsUtils2.m_5201(font);
      try {
         this.drawPanel(x, y, width, height, 0.0F, false);
         ArrowsUtils2.m_5186(font, "COOLDOWNS", x + 10.0F, y + 8.0F, 11, HudAppearance.AMBER_MUTED);
         for (int i = 0; i < cooldowns.size(); i++) {
            var cooldown = cooldowns.get(i);
            float left = x + 10.0F + i % 2 * 77.0F;
            float top = y + 27.0F + i / 2 * 30.0F;
            ArrowsUtils2.m_5190(left, top, 16.0F, 16.0F, new Vector4f(), new Vector4i(-1), cooldown.m_7150());
            String time = cooldown.seconds < 60.0F ? String.format(Locale.ROOT, "%.1fs", cooldown.seconds) : cooldown.m_7149();
            ArrowsUtils2.m_5186(font, time, left + 22.0F, top + 1.0F, 13, HudAppearance.AMBER_TEXT);
            ArrowsUtils2.m_5199(left, top + 20.0F, 68.0F, 3.0F, 0.5F, HudAppearance.AMBER_TRACK);
            ArrowsUtils2.m_5199(left, top + 20.0F, 68.0F * Math.clamp(cooldown.progress, 0.0F, 1.0F), 3.0F,
               0.5F, HudAppearance.AMBER_ACCENT);
         }
      } finally {
         ArrowsUtils2.m_5193(font);
         this.m_4005();
      }
   }

   private void renderNebulaCooldowns(List<soSB3ermcddVuI3c> cooldowns) {
      boolean chat = f_11537.gui.screen() instanceof ChatScreen;
      this.f_23295.m_9283(chat || !cooldowns.isEmpty() ? 1.0F : 0.0F);
      if (cooldowns.isEmpty() && this.f_23295.m_9288() <= f_23311) {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
         return;
      }
      ScreenComponent5 font = ArmorDurabilityUtils.m_9588();
      ScreenComponent5 icons = ArmorDurabilityUtils.m_9591();
      float row = 24.0F;
      int count = cooldowns.size();
      float width = 150.0F;
      for (soSB3ermcddVuI3c cooldown : cooldowns) {
         width = Math.max(width, 30.0F + AimbotComponent5.m_4847(font, cooldown.m_7148().getString(), 13) + 14.0F
            + NebulaHud.capsuleWidth(font, nebulaTime(cooldown), 10) + 8.0F);
      }
      width = Math.min(width, 230.0F);
      float height = NebulaHud.listHeight(count, row);
      float x = this.m_3998();
      float y = this.m_3993();
      this.m_4012(width);
      this.m_4007(height);
      AimbotComponent5.m_4864(255.0F * this.f_23295.m_9288());
      this.m_4013();
      ArrowsUtils2.m_5201(font, icons);
      try {
         NebulaHud.header(x, y, width, f_23329, f_23332, Integer.toString(count));
         if (count > 0) {
            NebulaHud.body(x, NebulaHud.bodyTop(y), width, height - NebulaHud.HEADER - NebulaHud.GAP);
            for (int i = 0; i < count; i++) {
               soSB3ermcddVuI3c cooldown = cooldowns.get(i);
               float top = NebulaHud.rowTop(y, i, row);
               float center = top + 9.0F;
               ArrowsUtils2.m_5190(x + 7.0F, center - 8.0F, 16.0F, 16.0F, new Vector4f(), new Vector4i(-1), cooldown.m_7150());
               String time = nebulaTime(cooldown);
               float capsule = NebulaHud.capsule(font, time, x + width - 7.0F, center, 10, HudAppearance.NEBULA_TEXT, NebulaHud.CAPSULE);
               String name = NebulaHud.fit(font, cooldown.m_7148().getString(), 13, width - 28.0F - capsule - 14.0F);
               ArrowsUtils2.m_5186(font, name, x + 28.0F, NebulaHud.textY(center, 13), 13, HudAppearance.NEBULA_TEXT);
               HudAppearance.drawNebulaBar(x + 28.0F, top + row - 4.0F, width - 35.0F, 2.0F, cooldown.progress);
            }
         }
      } finally {
         ArrowsUtils2.m_5193(font, icons);
         AimbotComponent5.m_4844();
         this.m_4005();
      }
   }

   private static String nebulaTime(soSB3ermcddVuI3c cooldown) {
      return cooldown.seconds < 60.0F ? String.format(Locale.ROOT, "%.1fs", cooldown.seconds) : cooldown.m_7149();
   }

   private static class soSB3ermcddVuI3c {
      public final String f_23290;
      public final ItemStack f_23291;
      public final String f_23292;
      private final float seconds;
      private final float progress;

      @Override
      public int hashCode() {
         return Objects.hash(this.f_23290);
      }

      @Generated
      public String m_7147() {
         return this.f_23290;
      }

      public soSB3ermcddVuI3c(String var1, ItemStack var2, String var3, float seconds, float progress) {
         this.f_23290 = var1;
         this.f_23291 = var2;
         this.f_23292 = var3;
         this.seconds = seconds;
         this.progress = progress;
      }

      @Override
      public boolean equals(Object var1) {
         if (this == var1) {
            return true;
         } else {
            return var1 instanceof CooldownsHudElement.soSB3ermcddVuI3c var2 ? this.f_23290.equals(var2.f_23290) : false;
         }
      }

      public Component m_7148() {
         return this.f_23291.getHoverName();
      }

      @Generated
      public String m_7149() {
         return this.f_23292;
      }

      @Generated
      public ItemStack m_7150() {
         return this.f_23291;
      }
   }
}
