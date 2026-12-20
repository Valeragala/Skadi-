package dev.dimasik.client.module.movement;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.system.inventory.ItemUseNotice;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.inventory.LegitItemUse;
import dev.dimasik.client.system.movement.AirStuckComponent2;
import dev.dimasik.client.system.movement.AirStuckComponent3;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import dev.dimasik.client.system.rotation.AppleFarmerRotation;
import dev.dimasik.client.system.rotation.RotationRegistry;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;

public class WindHop extends Module {
   private static final boolean DEBUG = true;
   private static final int QUEUE_TICKS = 10;
   private static final int SLOT_TIMEOUT_TICKS = 10;
   private static final float ROTATION_TOLERANCE = 6.0F;
   /** Скільки тіків чекати приземлення перед броском, якщо гравець у повітрі. */
   private static final int USE_WAIT_TICKS = 25;
   /** Тривалість ротації вниз: поворот + очікування приземлення. */
   private static final int ROTATION_DURATION_TICKS = 50;
   private int useWaitTicks;

   private final CheckboxSetting legit = new CheckboxSetting("Легит", false);
   private final LegitItemUse legitUse = new LegitItemUse();
   private final AhEvent2<AuraEvent2> legitInput = new AhEvent2<>() {
      public void m_1781(AuraEvent2 event) { legitUse.onInput(event); }
      public int m_1780() { return Integer.MIN_VALUE; }
   };
   private final IntegerSetting boostKey = new IntegerSetting("Кнопка заряда ветра");
   private final AhEvent2<AhEvent> boostKeyListener = this::onBoostKey;
   private boolean boostRequested;
   private int queuedTicks;
   private boolean legitJumpStarted;
   private int inventorySlot = -1;
   private boolean selectedSlotChanged;
   private LocalPlayer boostPlayer;
   private static final int f_16002 = 5;
   private static final int f_16003 = 4;
   private final CheckboxSetting f_16004;
   private final CheckboxSetting f_16005;
   private final CheckboxSetting f_16006;
   private final AppleFarmerRotation f_16007;
   private WindHop.pxg204TVNshUIjE7 f_16008;
   private int f_16009;
   private int f_16010;
   private int f_16011;
   private int f_16012;
   private int f_16013;
   private boolean f_16014;
   private boolean f_16015;
   private final AhEvent2<AhEvent3> f_16016;
   private static final String f_16017 = "WindHop";
   private static final String f_16018 = "По бинду использует заряд ветра под игрока и прыгает";
   private static final String f_16019 = "Авто Свап";
   private static final String f_16020 = "Взмах рукой";
   private static final String f_16021 = "Авто прыжок";
   private static final float f_16022 = 90.0F;
   private static final float f_16023 = 90.0F;
   private static final float f_16024 = ROTATION_TOLERANCE;

   private void m_5572() {
      if (this.f_16014) {
         this.f_16012++;
         if (f_11537.player.onGround() && this.f_16012 <= 4) {
            return;
         }
         this.m_5585();
      }
      this.finishBoost("switchBackDone");
   }

   private boolean m_5573() {
      return f_11537.player != null && f_11537.player.isAlive() && f_11537.level != null
              && f_11537.gameMode != null && f_11537.getConnection() != null;
   }

   private void m_5574() {
      if (!f_11537.player.onGround()) {
         this.finishBoost("jumpNotOnGround");
      } else {
         f_11537.options.keyJump.setDown(true);
         this.f_16014 = true;
         this.f_16012 = 0;
         this.f_16008 = WindHop.pxg204TVNshUIjE7.SWITCH_BACK;
      }
   }

   private void m_5575() {
      this.f_16011++;
      int var1 = DimasikClient.m_9057().m_9052().m_6338().m_1507();
      if (var1 != this.f_16010) {
         if (this.f_16011 > SLOT_TIMEOUT_TICKS) {
            this.finishBoost("slotTimeout");
         }
      } else {
         this.m_5579();
      }
   }

   @Override
   public void m_732() {
      this.queuedTicks = 0;
      this.finishBoost("moduleDisabled");
      this.f_16013 = -1000;
      super.m_732();
   }

   private void onBoostKey(AhEvent event) {
      if (!this.m_5573() || f_11537.gui.screen() != null || this.boostKey.m_8768() == -1
              || event.m_2116() != 1 || event.m_2117() != this.boostKey.m_8768()) {
         return;
      }
      if (this.f_16008 != WindHop.pxg204TVNshUIjE7.IDLE) {
         // Натиск під час активного циклу не губиться, а чекає до QUEUE_TICKS тіків.
         this.queuedTicks = QUEUE_TICKS;
         return;
      }
      int slot = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 0, 35);
      if (slot < 0) {
         ItemUseNotice.missing("Заряд ветра", Items.WIND_CHARGE.getDefaultInstance());
         return;
      }
      var stack = f_11537.player.getInventory().getItem(slot);
      if (f_11537.player.getCooldowns().isOnCooldown(stack)) {
         ItemUseNotice.cooldown("Заряд ветра", stack.copy());
         return;
      }
      this.boostRequested = true;
   }

   private void selectSlot(int slot) {
      f_11537.player.getInventory().selected = slot;
      ((MultiPlayerGameModeMixin)f_11537.gameMode).syncSelectedSlot$drug();
   }

   private void finishBoost(String reason) {
      if (DEBUG && this.f_16008 != WindHop.pxg204TVNshUIjE7.IDLE) {
         System.out.println("[WindHop] abort: " + reason + " state=" + this.f_16008
                 + " rot=" + (DimasikClient.m_9057().m_9049().m_2813().getActiveRotation() == this.f_16007)
                 + " xRot=" + (f_11537.player != null ? f_11537.player.getXRot() : Float.NaN));
      }
      this.legitUse.cancel();
      this.m_5585();
      this.m_5583();
      if (this.m_5573() && f_11537.player == this.boostPlayer && this.selectedSlotChanged
              && this.f_16009 >= 0 && this.f_16009 <= 8) {
         this.selectSlot(this.f_16009);
      }
      this.m_5582();
   }

   private void m_5576() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      if (var1.getActiveRotation() != this.f_16007) {
         this.finishBoost("rotationStolen");
         return;
      }
      if (++this.f_16011 > 20) {
         this.finishBoost("rotationTimeout");
         return;
      }
      if (!(Math.abs(f_16023 - f_11537.player.getXRot()) > f_16024)) {
         if (this.f_16004.m_8768() && this.f_16009 != this.f_16010) {
            this.selectedSlotChanged = true;
            this.selectSlot(this.f_16010);
            this.f_16011 = 0;
            this.f_16008 = WindHop.pxg204TVNshUIjE7.WAIT_SWITCH;
         } else {
            this.m_5579();
         }
      }
   }

   private void m_5577(AhEvent3 var1) {
      if (this.queuedTicks > 0) {
         this.queuedTicks--;
      }

      if (!this.m_5573() || this.boostPlayer != null && this.boostPlayer != f_11537.player) {
         if (this.f_16008 != WindHop.pxg204TVNshUIjE7.IDLE) {
            this.finishBoost("invalidState");
         }
         this.queuedTicks = 0;
         this.f_16013 = -1000;
         return;
      }

      if (this.f_16008 == WindHop.pxg204TVNshUIjE7.WAIT_LEGIT) {
         if (this.legitJumpStarted && this.f_16014) {
            if (f_11537.player.onGround() && ++this.f_16012 <= 4) return;
            this.m_5585();
         }
         this.legitUse.tick();
         if (this.legitUse.used() && !this.legitJumpStarted && this.f_16006.m_8768() && f_11537.player.onGround()) {
            this.legitJumpStarted = true;
            this.f_16013 = DimasikClient.m_9057().m_9052().m_6340().m_1750();
            f_11537.options.keyJump.setDown(true);
            this.f_16014 = true;
            this.f_16012 = 0;
         }
         if (!this.legitUse.busy()) {
            if (this.legitUse.used()) {
               if (this.legitJumpStarted) {
                  this.m_5583();
                  this.f_16008 = WindHop.pxg204TVNshUIjE7.SWITCH_BACK;
               } else {
                  this.afterUse();
               }
            } else {
               this.finishBoost("legitNotUsed");
            }
         }
         return;
      }

      if (f_11537.gui.screen() != null || f_11537.player.isUsingItem()) {
         if (this.f_16008 != WindHop.pxg204TVNshUIjE7.IDLE) {
            this.finishBoost("screenOrUsingItem");
         }
         return;
      }

      switch (this.f_16008) {
         case IDLE:
            if (this.boostRequested || this.queuedTicks > 0) {
               this.boostRequested = false;
               this.queuedTicks = 0;
               this.m_5581();
            }
            break;
         case ROTATING:
            this.m_5576();
            break;
         case WAIT_SWITCH:
            this.m_5575();
            break;
         case JUMP:
            this.m_5574();
            break;
         case USE:
            this.m_5578();
            break;
         case SWITCH_BACK:
            this.m_5572();
            break;
         default:
            break;
      }
   }

   private void m_5578() {
      int sourceSlot = this.inventorySlot >= 9 ? this.inventorySlot : this.f_16010;
      if (!f_11537.player.onGround()) {
         // Поки йшов поворот вниз, гравець міг відірватися від землі (стрибок, сходинка).
         // Раніше тут цикл скасовувався, і заряд спрацьовував лише з другого натиску.
         if (++this.useWaitTicks > USE_WAIT_TICKS) {
            this.finishBoost("useNotOnGround");
         }
         return;
      }
      if (sourceSlot < 0 || sourceSlot > 35) {
         this.finishBoost("useBadSlot");
         return;
      }
      if (DimasikClient.m_9057().m_9049().m_2813().getActiveRotation() != this.f_16007) {
         this.finishBoost("useRotationStolen");
         return;
      }
      if (Math.abs(f_16023 - f_11537.player.getXRot()) > f_16024) {
         this.finishBoost("useRotationDrift");
         return;
      }
      if (!f_11537.player.getInventory().getItem(sourceSlot).is(Items.WIND_CHARGE)) {
         this.finishBoost("useNoWindCharge");
         return;
      }
      if (f_11537.player.getCooldowns().isOnCooldown(f_11537.player.getInventory().getItem(sourceSlot))) {
         this.finishBoost("useCooldown");
         return;
      }
      if (f_11537.player.containerMenu != f_11537.player.inventoryMenu) {
         this.finishBoost("useContainerOpen");
         return;
      }
      if (!f_11537.player.inventoryMenu.getCarried().isEmpty()) {
         this.finishBoost("useCarriedItem");
         return;
      }
      if (f_11537.player.getInventory().selected != this.f_16010) {
         this.finishBoost("useSelectedMismatch");
         return;
      }

      if (this.legit.m_8768()) {
         if (this.legitUse.begin(Items.WIND_CHARGE, sourceSlot, this.f_16005.m_8768())) {
            this.f_16008 = WindHop.pxg204TVNshUIjE7.WAIT_LEGIT;
         } else {
            this.finishBoost("legitBeginFailed");
         }
         return;
      }

      boolean swapped = this.inventorySlot >= 9;
      boolean used;
      // Тимчасовий свап інвентаря і його повернення мають відбутися в одному тіку, як у ClickPearl.
      if (swapped) {
         AirStuckComponent2.m_2129(this.f_16010, this.inventorySlot);
      }
      try {
         used = f_11537.player.getMainHandItem().is(Items.WIND_CHARGE)
                 && f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND).consumesAction();
      } finally {
         if (swapped) {
            AirStuckComponent2.m_2129(this.f_16010, this.inventorySlot);
         }
      }

      if (used) {
         if (this.f_16005.m_8768()) {
            AirStuckComponent3.m_7072(AirStuckComponent3.dpblX4sGlSoWbrTC.MainHand);
         }
         this.afterUse();
      } else {
         this.finishBoost("useItemFailed");
      }
   }

   private void afterUse() {
      this.f_16013 = DimasikClient.m_9057().m_9052().m_6340().m_1750();
      this.m_5583();
      this.f_16008 = this.f_16006.m_8768() ? WindHop.pxg204TVNshUIjE7.JUMP : WindHop.pxg204TVNshUIjE7.SWITCH_BACK;
   }

   private void m_5579() {
      this.useWaitTicks = 0;
      this.f_16008 = WindHop.pxg204TVNshUIjE7.USE;
   }

   public WindHop() {
      super(f_16017, f_16018, Category.MOVEMENT);
      this.f_16004 = new CheckboxSetting(f_16019, true);
      this.f_16005 = new CheckboxSetting(f_16020, true);
      this.f_16006 = new CheckboxSetting(f_16021, true);
      this.f_16007 = new AppleFarmerRotation();
      this.f_16008 = WindHop.pxg204TVNshUIjE7.IDLE;
      this.useWaitTicks = 0;
      this.f_16009 = -1;
      this.f_16010 = -1;
      this.f_16013 = -1000;
      this.f_16016 = this::m_5577;
      this.m_795(this.boostKey, this.f_16004, this.f_16005, this.f_16006, this.legit);
   }

   public boolean m_5580() {
      return this.f_16008 != WindHop.pxg204TVNshUIjE7.IDLE
              || f_11537.player != null && DimasikClient.m_9057().m_9052().m_6340().m_1750() - this.f_16013 <= 2 && this.m_776();
   }

   private void m_5581() {
      // На землі бути не обов'язково: натиск у повітрі дочекається приземлення у фазі USE.
      if (f_11537.player.containerMenu != f_11537.player.inventoryMenu
              || !f_11537.player.inventoryMenu.getCarried().isEmpty()) {
         this.finishBoost("startConditions");
         return;
      }

      this.boostPlayer = f_11537.player;
      this.f_16009 = f_11537.player.getInventory().selected;
      this.f_16010 = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 0, 8);
      if (this.f_16004.m_8768() && this.f_16010 == -1) {
         this.inventorySlot = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 9, 35);
         if (this.inventorySlot != -1) {
            this.f_16010 = this.f_16009;
         }
      }
      if (this.f_16010 == -1) {
         this.finishBoost("noWindChargeInHotbar");
         return;
      }
      if (!this.f_16004.m_8768()) {
         if (!f_11537.player.getMainHandItem().is(Items.WIND_CHARGE)) {
            this.finishBoost("mainHandNotCharge");
            return;
         }
         this.f_16010 = this.f_16009;
      }

      int sourceSlot = this.inventorySlot >= 9 ? this.inventorySlot : this.f_16010;
      if (f_11537.player.getCooldowns().isOnCooldown(f_11537.player.getInventory().getItem(sourceSlot))) {
         this.finishBoost("startCooldown");
         return;
      }

      this.f_16007.m_2950(f_11537.player.getYRot(), f_16022);
      if (DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.f_16007, ROTATION_DURATION_TICKS, 10)) {
         this.f_16015 = true;
         this.f_16011 = 0;
         this.f_16008 = WindHop.pxg204TVNshUIjE7.ROTATING;
         return;
      }
      this.finishBoost("scheduleRotationFailed");
   }

   private void m_5582() {
      this.boostRequested = false;
      this.legitJumpStarted = false;
      this.inventorySlot = -1;
      this.selectedSlotChanged = false;
      this.boostPlayer = null;
      this.f_16008 = WindHop.pxg204TVNshUIjE7.IDLE;
      this.useWaitTicks = 0;
      this.f_16009 = -1;
      this.f_16010 = -1;
      this.f_16011 = 0;
      this.f_16012 = 0;
      this.f_16014 = false;
      this.f_16015 = false;
   }

   private void m_5583() {
      if (this.f_16015) {
         DimasikClient.m_9057().m_9049().m_2813().completeRotation(this.f_16007);
         this.f_16015 = false;
      }
   }

   private boolean m_5584() {
      return DimasikClient.m_9057().m_9049().m_2801().m_3576().m_1065();
   }

   private void m_5585() {
      if (this.f_16014) {
         f_11537.options.keyJump.setDown(false);
         this.f_16014 = false;
      }
   }

   private enum pxg204TVNshUIjE7 {
      IDLE,
      ROTATING,
      WAIT_SWITCH,
      WAIT_LEGIT,
      JUMP,
      USE,
      SWITCH_BACK;
   }
}