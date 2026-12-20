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
   /** Скільки тіків натиск бінда чекає, якщо кинути заряд одразу не можна. */
   private static final int WIND_QUEUE_TICKS = 10;
   private static final int WIND_ROTATION_TIMEOUT = 15;
   private static final int WIND_USE_RETRIES = 3;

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
   private int windQueuedTicks;
   private int windTicks;
   private int windRetries;
   private boolean windOffhand;
   private int windInventorySlot = -1;
   private int windUseSlot = -1;
   private int windPrevSlot = -1;
   private boolean windSlotChanged;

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

      this.tickWindCharge();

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
      if (f_11537.player == null || f_11537.gui.screen() != null) {
         return;
      }
      if (this.windPhase == WindPhase.IDLE && this.findWindCharge() == null) {
         AiTesterUtils.m_6731("Mace Helper - заряда ветра нет в инвентаре");
         return;
      }
      // Натиск не губиться: якщо кинути зараз не можна (ротація, кулдаун, чужа ротація), він чекає кілька тіків.
      this.windQueuedTicks = WIND_QUEUE_TICKS;
   }

   private void tickWindCharge() {
      switch (this.windPhase) {
         case IDLE -> {
            if (this.windQueuedTicks <= 0) return;
            this.windQueuedTicks--;
            String failure = this.startWindCharge();
            if (failure == null) {
               this.windQueuedTicks = 0;
            } else if (this.windQueuedTicks == 0) {
               AiTesterUtils.m_6731("Mace Helper - " + failure);
            }
         }
         case ROTATING -> this.handleWindRotation();
         case SWITCH_BACK -> this.finishWindCharge();
      }
   }

   /** Returns null when the throw has started, otherwise the reason it cannot start yet. */
   private String startWindCharge() {
      var player = f_11537.player;
      if (f_11537.gui.screen() != null) return "закрой меню";
      if (player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) {
         return "открыт контейнер";
      }
      WindSource source = this.findWindCharge();
      if (source == null) {
         this.windQueuedTicks = 0;
         return "заряда ветра нет в инвентаре";
      }
      if (player.getCooldowns().isOnCooldown(Items.WIND_CHARGE.getDefaultInstance())) {
         return "заряд ветра на кулдауне";
      }

      this.windRotation.m_2950(player.getYRot(), WIND_CHARGE_PITCH);
      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      if (!registry.scheduleRotation(this.windRotation, 20, 10)) {
         return "ротация занята другим модулем";
      }

      this.windOffhand = source.offhand();
      this.windInventorySlot = source.inventorySlot();
      this.windPrevSlot = player.getInventory().getSelectedSlot();
      this.windSlotChanged = false;
      this.windTicks = 0;
      this.windRetries = 0;

      int useSlot = source.offhand() ? this.windPrevSlot : source.hotbarSlot();
      if (!source.offhand() && source.inventorySlot() >= 9) {
         // Тимчасовий свап іде в поточний слот; зілля в руці не чіпаємо.
         useSlot = this.windPrevSlot;
         if (this.skipPotion.m_8768() && this.isPotion(player.getMainHandItem())) {
            int safeSlot = this.findSafeHotbarSlot();
            if (safeSlot != -1) useSlot = safeSlot;
         }
      }
      this.windUseSlot = useSlot;
      // Слот перемикаємо одразу, щоб сервер встиг його прийняти, поки йде поворот вниз.
      if (useSlot != this.windPrevSlot) {
         this.selectSlot(useSlot);
         this.windSlotChanged = true;
      }
      this.windPhase = WindPhase.ROTATING;
      return null;
   }

   private void handleWindRotation() {
      var player = f_11537.player;
      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      this.windTicks++;
      if (this.windTicks > WIND_ROTATION_TIMEOUT) {
         this.abortWindCharge("не удалось повернуться вниз для броска");
         return;
      }
      if (registry.getActiveRotation() != this.windRotation
            && !registry.scheduleRotation(this.windRotation, 20, 10)) {
         // Ротацію перехопив модуль з вищим пріоритетом — чекаємо, поки звільнить.
         return;
      }
      if (f_11537.gui.screen() != null || player.containerMenu != player.inventoryMenu
            || !player.inventoryMenu.getCarried().isEmpty()) {
         return;
      }

      boolean pitchReady = player.getXRot() >= WIND_CHARGE_READY_PITCH;
      boolean delayReady = this.windTicks >= Math.max(0, this.throwDelay.m_8768().intValue());
      // Трекер бачить лише наші пакети слота, тож перевіряємо його тільки коли слот змінювали ми.
      boolean slotSynced = this.windOffhand || !this.windSlotChanged
            || DimasikClient.m_9057().m_9052().m_6338().m_1507() == this.windUseSlot;
      if (!pitchReady || !delayReady || !slotSynced) {
         return;
      }
      if (player.getCooldowns().isOnCooldown(Items.WIND_CHARGE.getDefaultInstance())) {
         return;
      }

      if (this.useWindChargeNow()) {
         this.releaseWindRotation();
         if (this.windSlotChanged) {
            // Повертаємо слот наступного тіку, а не в тому ж, що й бросок.
            this.windPhase = WindPhase.SWITCH_BACK;
         } else {
            this.resetWindCharge();
         }
      } else if (++this.windRetries >= WIND_USE_RETRIES) {
         this.abortWindCharge("заряд ветра не использовался");
      }
   }

   private boolean useWindChargeNow() {
      var player = f_11537.player;
      if (this.windOffhand) {
         if (!player.getOffhandItem().is(Items.WIND_CHARGE)) return false;
         boolean used = f_11537.gameMode.useItem(player, InteractionHand.OFF_HAND).consumesAction();
         if (used) player.swing(InteractionHand.OFF_HAND);
         return used;
      }
      if (player.getInventory().getSelectedSlot() != this.windUseSlot) return false;

      boolean swap = this.windInventorySlot >= 9;
      if (swap && !player.getInventory().getItem(this.windInventorySlot).is(Items.WIND_CHARGE)) return false;
      boolean used;
      // Тимчасовий свап з інвентаря і його повернення — в одному тіку.
      if (swap) this.swapInventory(this.windInventorySlot, this.windUseSlot);
      try {
         used = player.getMainHandItem().is(Items.WIND_CHARGE)
               && f_11537.gameMode.useItem(player, InteractionHand.MAIN_HAND).consumesAction();
      } finally {
         if (swap) this.swapInventory(this.windInventorySlot, this.windUseSlot);
      }
      if (used) player.swing(InteractionHand.MAIN_HAND);
      return used;
   }

   private void finishWindCharge() {
      this.restoreWindSlot();
      this.resetWindCharge();
   }

   private void abortWindCharge(String reason) {
      if (reason != null) AiTesterUtils.m_6731("Mace Helper - " + reason);
      if (f_11537.player != null) {
         this.releaseWindRotation();
         this.restoreWindSlot();
      }
      this.resetWindCharge();
   }

   /**
    * Віддаємо ротацію за один тік. Раніше тут ставилась окрема ротація повернення
    * з пріоритетом 3 на 10 тіків, і весь цей час Aura не могла навестись (selectRotation
    * не працює при priority > 0) — через це булава часто не била після заряду.
    */
   private void releaseWindRotation() {
      DimasikClient.m_9057().m_9049().m_2813().completeRotation(this.windRotation);
   }

   private void restoreWindSlot() {
      if (this.windSlotChanged && f_11537.player != null && f_11537.gameMode != null
            && this.windPrevSlot >= 0 && this.windPrevSlot <= 8
            && f_11537.player.getInventory().getSelectedSlot() == this.windUseSlot) {
         this.selectSlot(this.windPrevSlot);
      }
      this.windSlotChanged = false;
   }

   private WindSource findWindCharge() {
      var player = f_11537.player;
      if (player == null) return null;
      if (player.getOffhandItem().is(Items.WIND_CHARGE) && !player.getMainHandItem().is(Items.WIND_CHARGE)) {
         return new WindSource(true, -1, -1);
      }
      int hotbar = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 0, 8);
      if (hotbar != -1) return new WindSource(false, hotbar, -1);
      int inventory = AirStuckComponent3.m_7077(Items.WIND_CHARGE, 9, 35);
      if (inventory != -1) return new WindSource(false, -1, inventory);
      return null;
   }

   private void resetWindCharge() {
      this.windPhase = WindPhase.IDLE;
      this.windTicks = 0;
      this.windRetries = 0;
      this.windOffhand = false;
      this.windInventorySlot = -1;
      this.windUseSlot = -1;
      this.windPrevSlot = -1;
      this.windSlotChanged = false;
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
      this.windQueuedTicks = 0;
   }

   @Override
   public void m_732() {
      if (this.windPhase != WindPhase.IDLE) {
         this.abortWindCharge(null);
      }
      if (this.swapBack.m_8768()) {
         this.restoreMaceSlot();
      }
      this.resetState();
      super.m_732();
   }

   private enum WindPhase {
      IDLE,
      ROTATING,
      SWITCH_BACK
   }

   private record WindSource(boolean offhand, int hotbarSlot, int inventorySlot) {
   }
}
