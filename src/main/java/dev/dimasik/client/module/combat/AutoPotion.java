package dev.dimasik.client.module.combat;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.rotation.AppleFarmerRotation;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.movement.AirStuckComponent3;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket.Handler;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.AABB;

public final class AutoPotion extends Module {
   private static final String MODE_LEGIT = "Легит";
   private static final String MODE_HVH = "HvH";
   /** Ticks before the same effect may be thrown again, so the splash has time to apply. */
   private static final int LEGIT_EFFECT_COOLDOWN = 20;
   private static final int HVH_EFFECT_COOLDOWN = 10;
   /** Ticks between two throws in the legit mode. */
   private static final int LEGIT_THROW_DELAY = 5;
   /** HvH rethrows buffs ending this soon together with the missing ones, keeping their timers in step. */
   private static final int HVH_REFRESH_TICKS = 200;
   private final MultiChoiceSetting mode = new MultiChoiceSetting("Режим", 1, new ModuleEntry(MODE_LEGIT), new ModuleEntry(MODE_HVH));
   private final Map<Holder<MobEffect>, Integer> lastThrow = new HashMap<>();
   private int lastThrowTick;
   private final CheckboxSetting f_7165;
   private final ItemListSetting f_7166;
   private final AppleFarmerRotation f_7167;
   private final AhEvent2<AhEvent3> f_7168;
   private final AhEvent2<AntiServerSwapEvent> f_7169;
   private int f_7170;
   private boolean f_7171;
   private boolean f_7172;
   private UUID f_7173;
   private static final String f_7174 = "Auto Potion";
   private static final String f_7175 = "Автоматически использует зелья, бросая их под себя";
   private static final String f_7176 = "Только при пвп";
   private static final String f_7177 = "Что кидать?";
   private static final String f_7178 = "Силка";
   private static final String f_7179 = "Скорка";
   private static final String f_7180 = "Огнестойка";
   private static final String f_7181 = "Исцеление";
   private static final String f_7182 = "Скорка";
   private static final String f_7183 = "Силка";
   private static final String f_7184 = "Огнестойка";
   private static final String f_7185 = "Исцеление";
   private static final float f_7186 = 90.0F;
   private static final float f_7187 = 90.0F;
   private static final double f_7188 = -0.5;

   private int m_2577(boolean var1, Holder<MobEffect> var2) {
      int var3 = var1 ? 9 : 36;

      for (int var4 = 0; var4 < var3; var4++) {
         ItemStack var5 = f_11537.player.getInventory().getItem(var4);
         if (this.m_2582(var5, var2)) {
            return var4;
         }
      }

      return -1;
   }

   private boolean m_2578() {
      if (f_11537.player.getY() < 0.0) {
         return false;
      }

      AABB var1 = f_11537.player.getBoundingBox().move(0.0, f_7188, 0.0);
      return !f_11537.level.getBlockCollisions(f_11537.player, var1).iterator().hasNext();
   }

   @Override
   public void m_778() {
      this.resetThrows();
      this.f_7171 = false;
      super.m_778();
   }

   @Override
   public void m_732() {
      this.m_2583();
      this.resetThrows();
      super.m_732();
   }

   private void resetThrows() {
      this.f_7170 = 0;
      this.lastThrowTick = -LEGIT_THROW_DELAY;
      this.lastThrow.clear();
   }

   private void m_2581(AhEvent3 var1) {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) {
         return;
      }

      this.f_7170++;
      if (this.f_7165.m_8768() && !this.f_7172 || this.m_2578()) {
         this.m_2583();
         return;
      }

      boolean hvh = this.mode.m_7568(MODE_HVH);
      Map<Integer, Holder<MobEffect>> throwsBySlot = this.collectThrows(hvh);
      if (throwsBySlot.isEmpty()) {
         this.m_2583();
      } else if (hvh) {
         this.m_2583();
         this.throwInstantly(throwsBySlot);
      } else {
         this.throwLegit(throwsBySlot);
      }
   }

   /** Inventory slot to throw from, mapped to the effect it was picked for. */
   private Map<Integer, Holder<MobEffect>> collectThrows(boolean hvh) {
      int cooldown = hvh ? HVH_EFFECT_COOLDOWN : LEGIT_EFFECT_COOLDOWN;
      Map<Integer, Holder<MobEffect>> result = new LinkedHashMap<>();
      this.addBuff(result, f_7182, MobEffects.SPEED, cooldown, 0);
      this.addBuff(result, f_7183, MobEffects.STRENGTH, cooldown, 0);
      this.addBuff(result, f_7184, MobEffects.FIRE_RESISTANCE, cooldown, 0);
      if (hvh && !result.isEmpty()) {
         this.addBuff(result, f_7182, MobEffects.SPEED, cooldown, HVH_REFRESH_TICKS);
         this.addBuff(result, f_7183, MobEffects.STRENGTH, cooldown, HVH_REFRESH_TICKS);
         this.addBuff(result, f_7184, MobEffects.FIRE_RESISTANCE, cooldown, HVH_REFRESH_TICKS);
      }

      if (this.f_7166.m_7145(f_7185) && f_11537.player.getHealth() < f_11537.player.getMaxHealth()) {
         this.addThrow(result, MobEffects.INSTANT_HEALTH, cooldown);
      }

      return result;
   }

   private void addBuff(Map<Integer, Holder<MobEffect>> result, String option, Holder<MobEffect> effect, int cooldown, int refreshTicks) {
      if (!this.f_7166.m_7145(option)) {
         return;
      }

      MobEffectInstance active = f_11537.player.getEffect(effect);
      if (active == null || !active.isInfiniteDuration() && active.getDuration() < refreshTicks) {
         this.addThrow(result, effect, cooldown);
      }
   }

   private void addThrow(Map<Integer, Holder<MobEffect>> result, Holder<MobEffect> effect, int cooldown) {
      Integer thrownAt = this.lastThrow.get(effect);
      if (thrownAt == null || this.f_7170 - thrownAt >= cooldown) {
         int slot = this.m_2577(true, effect);
         if (slot == -1) {
            slot = this.m_2577(false, effect);
         }

         if (slot != -1) {
            result.putIfAbsent(slot, effect);
         }
      }
   }

   /** Every potion in one tick; the pitch goes straight into the use packets, with no turn first. */
   private void throwInstantly(Map<Integer, Holder<MobEffect>> throwsBySlot) {
      int selected = f_11537.player.getInventory().getSelectedSlot();
      float pitch = f_11537.player.getXRot();
      f_11537.player.setXRot(f_7186);
      throwsBySlot.forEach((slot, effect) -> this.throwPotion(slot, selected, effect));
      f_11537.player.setXRot(pitch);
      this.selectSlot(selected);
   }

   /** Turns down smoothly, then throws one potion at a time. */
   private void throwLegit(Map<Integer, Holder<MobEffect>> throwsBySlot) {
      this.f_7167.m_2950(f_11537.player.getYRot(), f_7186);
      if (DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.f_7167, 10, 1)) {
         this.f_7171 = true;
         if (Math.abs(f_7187 - f_11537.player.getXRot()) <= 1.0F && this.f_7170 - this.lastThrowTick >= LEGIT_THROW_DELAY) {
            int selected = f_11537.player.getInventory().getSelectedSlot();
            Map.Entry<Integer, Holder<MobEffect>> next = throwsBySlot.entrySet().iterator().next();
            this.throwPotion(next.getKey(), selected, next.getValue());
            this.selectSlot(selected);
         }
      }
   }

   private void throwPotion(int slot, int selected, Holder<MobEffect> effect) {
      boolean fromInventory = slot >= 9;
      if (fromInventory) {
         f_11537.gameMode.handleContainerInput(0, slot, selected, ContainerInput.SWAP, f_11537.player);
      }

      this.selectSlot(fromInventory ? selected : slot);
      // one potion may carry several effects, all of them count as thrown
      PotionContents contents = f_11537.player.getMainHandItem().get(DataComponents.POTION_CONTENTS);
      if (contents != null) {
         for (MobEffectInstance instance : contents.getAllEffects()) {
            this.lastThrow.put(instance.getEffect(), this.f_7170);
         }
      }

      this.lastThrow.put(effect, this.f_7170);
      this.lastThrowTick = this.f_7170;
      f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
      if (fromInventory) {
         f_11537.gameMode.handleContainerInput(0, slot, selected, ContainerInput.SWAP, f_11537.player);
      }
   }

   private void selectSlot(int slot) {
      f_11537.player.getInventory().setSelectedSlot(slot);
      ((MultiPlayerGameModeMixin) f_11537.gameMode).syncSelectedSlot$drug();
      AirStuckComponent3.m_7082(slot);
   }

   private boolean m_2582(ItemStack var1, Holder<MobEffect> var2) {
      if (var1 != null && !var1.isEmpty() && var1.is(Items.SPLASH_POTION)) {
         PotionContents var3 = (PotionContents)var1.get(DataComponents.POTION_CONTENTS);
         if (var3 == null) {
            return false;
         }

         for (MobEffectInstance var5 : var3.getAllEffects()) {
            if (var5.getEffect().equals(var2)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private void m_2583() {
      if (this.f_7171) {
         DimasikClient.m_9057().m_9049().m_2813().completeRotation(this.f_7167);
         this.f_7171 = false;
      }
   }

   public AutoPotion() {
      super(f_7174, f_7175, Category.COMBAT);
      this.f_7165 = new CheckboxSetting(f_7176, true);
      this.f_7166 = new ItemListSetting(
         f_7177,
         new ModuleEntry(f_7178, true),
         new ModuleEntry(f_7179, true),
         new ModuleEntry(f_7180, true),
         new ModuleEntry(f_7181, true)
      );
      this.f_7167 = new AppleFarmerRotation();
      this.f_7168 = this::m_2581;
      this.f_7169 = this::m_2584;
      this.resetThrows();
      this.m_795(this.mode, this.f_7165, this.f_7166);
   }

   private void m_2584(AntiServerSwapEvent var1) {
      if (var1.m_5619() instanceof ClientboundBossEventPacket var2) {
         var2.dispatch(new Handler() {
            public static final String f_7163 = "pvp";
            public static final String f_7164 = "у вас осталось";

            public void remove(UUID var1) {
               if (AutoPotion.this.f_7173 != null && AutoPotion.this.f_7173.equals(var1)) {
                  AutoPotion.this.f_7172 = false;
                  AutoPotion.this.f_7173 = null;
               }
            }

            public void add(UUID var1, Component var2x, float var3, BossBarColor var4, BossBarOverlay var5, boolean var6, boolean var7, boolean var8) {
               String var9 = StringUtil.stripColor(var2x.getString()).toLowerCase(Locale.ROOT);
               if (var9.contains(f_7163) || var9.contains(f_7164)) {
                  AutoPotion.this.f_7172 = true;
                  AutoPotion.this.f_7173 = var1;
               }
            }
         });
      }
   }
}
