package dev.dimasik.client.module.combat;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.IntegerSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.MaceUtil;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.movement.AirStuckComponent2;
import dev.dimasik.client.system.movement.AirStuckComponent3;
import dev.dimasik.client.system.rotation.AppleFarmerRotation;
import dev.dimasik.client.system.rotation.RotationRegistry;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public class MaceHelper extends Module {
   private static final float WIND_CHARGE_PITCH = 90.0F;
   private static final float WIND_CHARGE_READY_PITCH = 80.0F;
   /** Запасной таймаут: если приземления не было, возвращаем слот через это число тиков. */
   private static final int MAX_HOLD_TICKS = 60;

   public final CheckboxSetting skipPotion = new CheckboxSetting("Skip Potion", true);
   public final CheckboxSetting boostDamage = new CheckboxSetting("Усиление урона", true);
   public final CheckboxSetting autoSwap = new CheckboxSetting("Авто-переключение булавы", true);
   public final SliderSetting swapDistance = new SliderSetting("Дистанция свапа", 6.0F, 1.0F, 10.0F).m_828(0.5F);
   public final SliderSetting minFallDist = new SliderSetting("Мин. высота падения", 3.5F, 1.0F, 10.0F).m_828(0.5F);
   public final SliderSetting maxFallDist = new SliderSetting("Макс. высота падения", 20.0F, 5.0F, 50.0F).m_828(0.5F);
   public final CheckboxSetting onlyWithTarget = new CheckboxSetting("Только с целью", true);
   public final CheckboxSetting swapBack = new CheckboxSetting("Возвращать слот", true);
   public final SliderSetting swapBackTicks = new SliderSetting("Задержка возврата (тики)", 3.0F, 0.0F, 20.0F).m_828(1.0F);
   public final IntegerSetting windChargeBind = new IntegerSetting("Кинуть заряд ветра", -1);
   public final SliderSetting throwDelay = new SliderSetting("Задержка броска заряда", 2.0F, 0.0F, 10.0F).m_828(1.0F);

   private final AppleFarmerRotation windRotation = new AppleFarmerRotation();
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private final AhEvent2<AhEvent> keyListener = this::onKey;

   private int swapBackDelay;
   private int holdTicks;
   private boolean swapped;
   private int[] prevSlot = {-1, -1};

   private WindPhase windPhase = WindPhase.IDLE;
   private int windRotationTicks;
   private long lastWindThrowMs;
   private float savedWindYaw;
   private float savedWindPitch;

   public MaceHelper() {
      super("Mace Helper", "Автоматизирует действия при использовании булавы", Category.COMBAT);
      this.m_795(
              this.skipPotion,
              this.boostDamage,
              this.autoSwap,
              this.swapDistance,
              this.minFallDist,
              this.maxFallDist,
              this.onlyWithTarget,
              this.swapBack,
              this.swapBackTicks,
              this.windChargeBind,
              this.throwDelay);
   }

   /** True while the helper has the mace in hand and still owes a slot restore. */
   public boolean isSwapped() {
      return this.swapped;
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) {
         resetState();
         return;
      }

      boolean onGround = f_11537.player.onGround();

      if (this.windPhase == WindPhase.ROTATING) {
         this.handleWindRotation();
      }

      if (!this.autoSwap.m_8768() || this.windPhase != WindPhase.IDLE) {
         this.handleSwapBack(onGround);
         return;
      }

      int hotbar = AirStuckComponent3.m_7077(Items.MACE, 0, 8);
      int slotMace = AirStuckComponent3.m_7077(Items.MACE, 9, 35);
      if (hotbar == -1 && slotMace == -1) {
         this.handleSwapBack(onGround);
         return;
      }

      Aura aura = DimasikClient.m_9057().m_9049().m_2801().m_3576();
      LivingEntity target = aura != null && aura.m_776() ? aura.m_1114() : null;
      if (target == null && f_11537.hitResult instanceof EntityHitResult hit
              && hit.getEntity() instanceof LivingEntity living) {
         target = living;
      }

      boolean shouldSwap = false;
      if (target != null && target.isAlive()) {
         double dist = Math.hypot(target.getX() - f_11537.player.getX(), target.getZ() - f_11537.player.getZ());
         double fallDist = f_11537.player.fallDistance;
         boolean hasTarget = !this.onlyWithTarget.m_8768() || target != null;
         boolean notOnGround = !onGround;
         boolean falling = fallDist > 0.0;
         boolean inRange = dist <= this.swapDistance.m_8768();
         boolean notTooHigh = fallDist <= this.maxFallDist.m_8768();
         boolean notBlocking = !target.isBlocking();
         boolean maceNotHeld = !MaceUtil.isHoldingMace();
         boolean noCooldown = !f_11537.player.getCooldowns().isOnCooldown(Items.MACE.getDefaultInstance());
         boolean landingValid = MaceUtil.findLandingPosition()
                 .map(pos -> fallDist + f_11537.player.getY() - pos.y >= this.minFallDist.m_8768()
                         && f_11537.player.getY() + f_11537.player.getDeltaMovement().y > pos.y)
                 .orElse(false);

         shouldSwap = hasTarget && notOnGround && falling && inRange && notTooHigh
                 && notBlocking && maceNotHeld && noCooldown && landingValid;
      }

      if (shouldSwap && !this.swapped) {
         int currentSlot = f_11537.player.getInventory().getSelectedSlot();

         if (this.skipPotion.m_8768() && this.isPotion(f_11537.player.getMainHandItem())) {
            int safeSlot = this.findSafeHotbarSlot();
            if (safeSlot != -1) {
               this.selectSlot(safeSlot);
               currentSlot = safeSlot;
            }
         }

         int maceSlot = hotbar != -1 ? hotbar : slotMace;
         if (currentSlot != maceSlot) {
            this.prevSlot[0] = currentSlot;
            this.prevSlot[1] = maceSlot;
            this.swapped = true;
            this.swapBackDelay = 0;
            this.holdTicks = 0;

            if (hotbar == -1) {
               this.swapInventory(maceSlot, currentSlot);
            } else {
               this.selectSlot(maceSlot);
            }
         }
      }

      this.handleSwapBack(onGround);
   }

   private void onKey(AhEvent event) {
      if (this.windChargeBind.m_8768() < 0 || event.m_2116() != 1 || event.m_2117() != this.windChargeBind.m_8768()) {
         return;
      }
      this.throwWindCharge();
   }

   private void throwWindCharge() {
      if (this.windPhase != WindPhase.IDLE || f_11537.player == null || f_11537.gui.screen() != null) {
         return;
      }
      if (System.currentTimeMillis() - this.lastWindThrowMs < 100L) {
         return;
      }
      if (AirStuckComponent3.m_7077(Items.WIND_CHARGE, 0, 35) == -1
              && !f_11537.player.getOffhandItem().is(Items.WIND_CHARGE)) {
         AiTesterUtils.m_6731("Mace Helper - заряда ветра нет в инвентаре");
         return;
      }
      if (f_11537.player.getCooldowns().isOnCooldown(Items.WIND_CHARGE.getDefaultInstance())) {
         AiTesterUtils.m_6731("Mace Helper - заряд ветра на кулдауне");
         return;
      }

      this.lastWindThrowMs = System.currentTimeMillis();
      this.savedWindYaw = f_11537.player.getYRot();
      this.savedWindPitch = f_11537.player.getXRot();
      this.windRotationTicks = 0;
      this.windRotation.m_2950(this.savedWindYaw, WIND_CHARGE_PITCH);

      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      if (registry.scheduleRotation(this.windRotation, 20, 10)) {
         this.windPhase = WindPhase.ROTATING;
      }
   }

   private void handleWindRotation() {
      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      if (registry.getActiveRotation() != this.windRotation) {
         this.resetWindCharge();
         return;
      }

      this.windRotationTicks++;
      boolean rotationReady = f_11537.player.getXRot() >= WIND_CHARGE_READY_PITCH
              && this.windRotationTicks >= Math.max(0, this.throwDelay.m_8768().intValue());
      if (rotationReady) {
         this.useWindChargeNow();
         return;
      }
      if (this.windRotationTicks > 10) {
         this.restoreWindRotation();
         this.resetWindCharge();
      }
   }

   private void useWindChargeNow() {
      if (f_11537.player.getOffhandItem().is(Items.WIND_CHARGE)
              && !f_11537.player.getMainHandItem().is(Items.WIND_CHARGE)) {
         f_11537.gameMode.useItem(f_11537.player, InteractionHand.OFF_HAND);
         this.restoreWindRotation();
         this.resetWindCharge();
         return;
      }

      int selected = f_11537.player.getInventory().getSelectedSlot();

      if (this.skipPotion.m_8768() && this.isPotion(f_11537.player.getMainHandItem())) {
         int safeSlot = this.findSafeHotbarSlot();
         if (safeSlot != -1) {
            this.selectSlot(safeSlot);
            selected = safeSlot;
         }
      }

      int hotbarSlot = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 0, 8);
      int anySlot = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 0, 35);
      if (anySlot == -1) {
         this.restoreWindRotation();
         this.resetWindCharge();
         return;
      }

      boolean inventorySwap = hotbarSlot == -1;
      int chargeSlot = inventorySwap ? anySlot : hotbarSlot;
      if (inventorySwap) {
         this.swapInventory(chargeSlot, selected);
      } else if (chargeSlot != selected) {
         this.selectSlot(chargeSlot);
      }

      if (f_11537.player.getMainHandItem().is(Items.WIND_CHARGE)) {
         f_11537.gameMode.useItem(f_11537.player, InteractionHand.MAIN_HAND);
      }

      if (inventorySwap) {
         this.swapInventory(chargeSlot, selected);
      } else if (chargeSlot != selected) {
         this.selectSlot(selected);
      }

      this.restoreWindRotation();
      this.resetWindCharge();
   }

   private void restoreWindRotation() {
      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      registry.clearRotation(this.windRotation);
      this.windRotation.m_2950(this.savedWindYaw, this.savedWindPitch);
      registry.scheduleRotation(this.windRotation, 10, 3);
   }

   private void resetWindCharge() {
      this.windPhase = WindPhase.IDLE;
      this.windRotationTicks = 0;
   }

   /**
    * Булава держится в руке до приземления (удар происходит в полёте),
    * после чего слот возвращается с задержкой swapBackTicks.
    * Если приземления нет слишком долго — возвращаем по таймауту.
    */
   private void handleSwapBack(boolean onGround) {
      if (!this.swapped) return;

      if (!this.swapBack.m_8768()) {
         this.clearSwapState();
         return;
      }

      if (onGround) {
         this.swapBackDelay++;
      } else {
         this.swapBackDelay = 0;
      }
      boolean landedAndWaited = onGround && this.swapBackDelay >= this.swapBackTicks.m_8768().intValue();
      boolean timedOut = ++this.holdTicks >= MAX_HOLD_TICKS;

      if (landedAndWaited || timedOut) {
         this.restoreMaceSlot();
      }
   }

   private void restoreMaceSlot() {
      if (this.swapped && this.prevSlot[0] != -1 && f_11537.player != null) {
         if (this.prevSlot[1] > 8) {
            // Inventory swaps keep the selected hotbar index; it can never equal source > 8.
            this.swapInventory(this.prevSlot[1], this.prevSlot[0]);
         } else if (f_11537.player.getInventory().getSelectedSlot() == this.prevSlot[1]) {
            this.selectSlot(this.prevSlot[0]);
         }
      }
      this.clearSwapState();
   }

   private void clearSwapState() {
      this.swapped = false;
      this.prevSlot = new int[]{-1, -1};
      this.swapBackDelay = 0;
      this.holdTicks = 0;
   }

   private void swapInventory(int inventorySlot, int hotbarSlot) {
      AirStuckComponent2.m_2129(hotbarSlot, inventorySlot);
   }

   private void selectSlot(int slot) {
      f_11537.player.getInventory().setSelectedSlot(slot);
      ((MultiPlayerGameModeMixin) f_11537.gameMode).syncSelectedSlot$drug();
   }

   private int findSafeHotbarSlot() {
      if (f_11537.player == null) return -1;
      for (int i = 0; i < 9; i++) {
         if (f_11537.player.getInventory().getItem(i).isEmpty()) {
            return i;
         }
      }
      for (int i = 0; i < 9; i++) {
         if (!this.isPotion(f_11537.player.getInventory().getItem(i))) {
            return i;
         }
      }
      return -1;
   }

   private boolean isPotion(ItemStack stack) {
      if (stack == null || stack.isEmpty()) return false;
      return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
   }

   private void resetState() {
      clearSwapState();
      this.resetWindCharge();
   }

   @Override
   public void m_732() {
      if (this.swapBack.m_8768()) {
         this.restoreMaceSlot();
      }
      this.resetState();
      super.m_732();
   }

   private enum WindPhase {
      IDLE,
      ROTATING
   }
}
