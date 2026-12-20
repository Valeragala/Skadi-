package dev.dimasik.client.system.hud;

import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimAssistUtils2;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.ManagerUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.graphics.TextureSession;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.inventory.ItemShortcut;
import dev.dimasik.client.system.ui.MouseButtonNames;
import dev.dimasik.client.system.world.EntityComponent14;
import dev.dimasik.client.system.world.WorldComponent8;


import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.FuntimeHelper;
import dev.dimasik.client.module.misc.HolyWorldHelper;
import dev.dimasik.client.module.misc.RwHelper;
import dev.dimasik.client.setting.impl.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.IdentityHashMap;
import java.util.Map;
import lombok.Generated;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.joml.Vector4i;

public class ItemIndicatorHudElement extends HudElement implements HudRenderOption {
   private static final float f_30682 = 28.0F;
   private static final float f_30683 = 4.0F;
   private static final float f_30684 = 8.0F;
   private static final int f_30685 = 7;
   private final Matrix4f f_30686 = new Matrix4f();
   private final Vector4f f_30687 = new Vector4f();
   private final Vector4i f_30688 = new Vector4i(-1);
   private final List<TextureSession.Class_6SoEwLZCu5bs5f6U> f_30689 = new ArrayList<>();
   private final Map<ItemShortcut, WorldComponent8.LoKKlnZQ2TbAeIWv> rwItems = new IdentityHashMap<>();
   private final SliderSetting f_30690;
   private final EntityComponent14 f_30691;
   private final AhEvent2<AimAssistEvent> f_30692 = this::m_8633;
   private static final String f_30693 = "ItemIndicator";
   private static final float f_30694 = 1226.0F;
   private static final float f_30695 = 1029.0F;
   private static final String f_30696 = "ItemIndicator";
   private static final String f_30697 = "Размер";
   private static final String f_30698 = "Индикатор предметов";
   private static final float f_30699 = 0.5F;
   private static final float f_30700 = 28.0F;
   private static final float f_30701 = 4.0F;
   private static final float f_30702 = 8.0F;
   private static final float f_30703 = 7.0F;
   private static final float f_30704 = 16.0F;
   private static final float f_30705 = 0.5F;
   private static final float f_30706 = 0.5F;
   private static final float f_30707 = 0.5F;
   private static final String f_30708 = "SHIFT";
   private static final String f_30709 = "CTRL";
   private static final String f_30710 = "ALT";
   private static final String f_30711 = "SPACE";
   private static final String f_30712 = "TAB";
   private static final String f_30713 = "CAPS";
   private static final String f_30714 = "KEY";
   private static final String f_30715 = "%.2fx";

   void m_8633(AimAssistEvent var1) {
      if (BotHud.player() != null && var1.m_6083() != null && DimasikClient.m_9057().m_9049().m_2801().m_3433().m_6177().m_7145(f_30698)) {
         List var2 = this.m_8636();
         if (var2.isEmpty()) {
            this.m_4012(0.0F);
            this.m_4007(0.0F);
            this.f_30691.m_9093();
         } else {
            float var3 = Math.max(f_30699, this.f_30690.m_8768());
            float var4 = f_30700 * var3;
            float var5 = f_30701 * var3;
            float var6 = f_30702 * var3;
            int var7 = Math.max(6, Math.round(f_30703 * var3));
            float var8 = f_30704 * var3;
            AimbotComponent5.m_4814(this.f_30686.identity());

            while (this.f_30689.size() < var2.size()) {
               this.f_30689.add(new TextureSession.Class_6SoEwLZCu5bs5f6U());
            }

            float var9 = var2.size() * var4 + Math.max(0, var2.size() - 1) * var5;
            float var10 = var4;
            float var11 = Math.round(this.m_3998());
            float var12 = Math.round(this.m_3993());
            this.m_4013();
            ArrowsUtils2.m_5201(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());

            try {
               for (int var13 = 0; var13 < var2.size(); var13++) {
                  float var14 = var11 + var13 * (var4 + var5);
                  this.drawPanel(var14, var12, var4, var4, var6, false);
               }

               for (int var25 = 0; var25 < var2.size(); var25++) {
                  ItemShortcut var27 = (ItemShortcut)var2.get(var25);
                  float var15 = var11 + var25 * (var4 + var5);
                  float var16 = (var4 - var8) * f_30705;
                  float var17 = Math.round(var15 + var16);
                  float var18 = Math.round(var12 + var16);
                  if (var27.hasCustomIcon()) {
                     ArrowsUtils2.m_5189(var17, var18, var8, var8, this.f_30687, this.f_30688, var27.icon());
                  } else {
                     ArrowsUtils2.m_5206(var17, var18, var8, var8, var27.stack(), false, this.f_30689.get(var25));
                  }
               }

               for (int var26 = 0; var26 < var2.size(); var26++) {
                  ItemShortcut var28 = (ItemShortcut)var2.get(var26);
                  float var29 = var11 + var26 * (var4 + var5);
                  String var30 = this.m_8638(var28.key());
                  float var31 = ArmorDurabilityUtils.m_9588().m_7383().m_2157(var30, var7, 0.0F);
                  int var32 = LootTrackerComponent.m_7740(var26 * 5 + 2);
                  float var19 = var29 + (var4 - var31) * f_30706;
                  float var20 = var12 + var4 - var7 * f_30707 + 2.0F * var3;
                  float var21 = AimbotComponent5.m_4863(ArmorDurabilityUtils.m_9588(), var30, var20, var7);
                  ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), var30, var19, var21, var7, var32);
               }
               for (int i = 0; i < var2.size(); i++) {
                  ItemShortcut shortcut = (ItemShortcut)var2.get(i);
                  String count = Integer.toString(this.countItems(shortcut));
                  int countSize = Math.max(7, Math.round(8.0F * var3));
                  float countWidth = ArmorDurabilityUtils.m_9588().m_7383().m_2157(count, countSize, 0.0F);
                  float x = var11 + i * (var4 + var5) + var4 - countWidth - 2.0F * var3;
                  ArrowsUtils2.m_5186(ArmorDurabilityUtils.m_9588(), count, x, var12 + 2.0F * var3, countSize, -1);
               }
            } finally {
               ArrowsUtils2.m_5193(ArmorDurabilityUtils.m_9588(), ArmorDurabilityUtils.m_9591());
               this.m_4005();
            }

            this.m_4012(var9);
            this.m_4007(var10);
         }
      } else {
         this.m_4012(0.0F);
         this.m_4007(0.0F);
         this.f_30691.m_9093();
      }
   }

   @Override
   public boolean m_1340(float var1, float var2, int var3) {
      if (!(this.m_1757() <= 0.0F) && !(this.m_1758() <= 0.0F)) {
         if (var3 == 1 && AimAssistUtils2.m_2697(var1, var2, this.m_3998(), this.m_3993(), this.m_1757(), this.m_1758())) {
            this.f_30691.m_9060(var1, var2);
            return true;
         } else {
            return this.f_30691.m_9070(var1, var2, var3);
         }
      } else {
         return false;
      }
   }

   @Override
   public void m_1333() {
      this.f_30691.m_9093();
   }

   @Generated
   public EntityComponent14 m_8635() {
      return this.f_30691;
   }

   private List<ItemShortcut> m_8636() {
      FuntimeHelper var1 = DimasikClient.m_9057().m_9049().m_2801().m_3479();
      HolyWorldHelper var2 = DimasikClient.m_9057().m_9049().m_2801().m_3518();
      RwHelper var3 = DimasikClient.m_9057().m_9049().m_2801().m_3543();
      ArrayList var4 = new ArrayList();
      this.rwItems.clear();
      this.m_8637(var4, var1 != null && var1.m_776() ? var1.m_711() : null);
      this.m_8637(var4, var2 != null && var2.m_776() ? var2.m_3141() : null);
      List<ItemShortcut> rwShortcuts = var3 != null && var3.m_776() ? var3.m_9015() : null;
      if (rwShortcuts != null) {
         WorldComponent8.LoKKlnZQ2TbAeIWv[] types = {
            WorldComponent8.LoKKlnZQ2TbAeIWv.TRAP, WorldComponent8.LoKKlnZQ2TbAeIWv.ENDER_TRAP,
            WorldComponent8.LoKKlnZQ2TbAeIWv.STONE_TRAP, WorldComponent8.LoKKlnZQ2TbAeIWv.HELL_TRAP,
            WorldComponent8.LoKKlnZQ2TbAeIWv.ANTI_FLIGHT, WorldComponent8.LoKKlnZQ2TbAeIWv.DARK_PULSE
         };
         for (int i = 0; i < Math.min(rwShortcuts.size(), types.length); i++) this.rwItems.put(rwShortcuts.get(i), types[i]);
      }
      this.m_8637(var4, rwShortcuts);
      return var4;
   }

   private int countItems(ItemShortcut shortcut) {
      int count = 0;
      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = BotHud.player().getInventory().getItem(slot);
         if (stack.isEmpty() || stack.getItem() != shortcut.item()) continue;
         WorldComponent8.LoKKlnZQ2TbAeIWv rwType = this.rwItems.get(shortcut);
         if (rwType != null && WorldComponent8.m_7234(stack) != rwType) continue;
         ItemStack template = shortcut.stack();
         if (shortcut.item() == Items.SPLASH_POTION) {
            PotionContents expected = template.get(DataComponents.POTION_CONTENTS);
            PotionContents actual = stack.get(DataComponents.POTION_CONTENTS);
            if (expected != null) {
               if (!expected.equals(actual)) continue;
            } else {
               boolean healing = false;
               if (actual != null) {
                  for (var effect : actual.getAllEffects()) {
                     if (effect.getEffect().equals(MobEffects.INSTANT_HEALTH)) healing = true;
                  }
               }
               if (!healing) continue;
            }
         }
         count += stack.getCount();
      }
      return count;
   }

   private void m_8637(List<ItemShortcut> var1, List<ItemShortcut> var2) {
      if (var2 != null) {
         for (ItemShortcut var4 : var2) {
            if (var4.key() >= 0) {
               var1.add(var4);
            }
         }
      }
   }

   public ItemIndicatorHudElement(SliderSetting var1) {
      super(f_30693, f_30694, f_30695, 0.0F, 0.0F);
      this.f_30690 = var1;
      this.f_30691 = new EntityComponent14(f_30696, f_30697, var1, var0 -> String.format(Locale.US, f_30715, var0));
   }

   private String m_8638(int var1) {
      String var2 = ManagerUtils.f_5178.get(var1);
      if (var2 != null) {
         return var2.toUpperCase(Locale.ROOT);
      }

      String var3 = MouseButtonNames.m_9251(var1);
      if (!var3.isBlank()) {
         return var3.toUpperCase(Locale.ROOT);
      }

      return switch (var1) {
         case 32 -> f_30711;
         case 258 -> f_30712;
         case 280 -> f_30713;
         case 340, 344 -> f_30708;
         case 341, 345 -> f_30709;
         case 342, 346 -> f_30710;
         default -> f_30714;
      };
   }

   @Generated
   public SliderSetting m_8639() {
      return this.f_30690;
   }

   @Override
   public void m_3992() {
      this.f_30691.m_9082();
   }
}
