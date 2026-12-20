package dev.dimasik.client.module.movement;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.movement.MetadataNoSlow;
import dev.dimasik.client.system.movement.MetadataNoSlowEnvelope;
import dev.dimasik.client.system.movement.NoSlowEvent;
import dev.dimasik.client.system.movement.NoSlowReallyWorld2Cycle;
import dev.dimasik.client.system.movement.NoSlowReallyWorld2Drop;
import dev.dimasik.client.system.movement.NoSlowTestCycle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import java.util.Locale;

public class NoSlow extends Module {
   private static final String METADATA_MODE = "Metadata";
   private static final String REALLY_WORLD_2 = "ReallyWorld2";
   public static final MultiChoiceSetting f_14788 = new MultiChoiceSetting(
           NoSlow.f_14807,
           new ModuleEntry(NoSlow.f_14808),
           new ModuleEntry(NoSlow.f_14809),
           new ModuleEntry(NoSlow.f_14810),
           new ModuleEntry(NoSlow.f_14811),
           new ModuleEntry(NoSlow.f_14812),
           new ModuleEntry("SP2"),
           new ModuleEntry("SP3"),
           new ModuleEntry("test"),
           new ModuleEntry(REALLY_WORLD_2),
           new ModuleEntry(METADATA_MODE)
   );

   // ------------------------------------------------------------------
   // Metadata mode
   //
   // In 26.2 the use slowdown is pure item metadata: the minecraft:use_effects
   // component (canSprint, interactVibrations, speedMultiplier), whose DEFAULT is
   // (false, true, 0.2F) - so every item without an explicit component slows the
   // player to 20% and blocks sprinting. Metadata mode reads that component for the
   // stack actually in use and rebuilds the multiplier from it instead of blindly
   // forcing 1.0F, which is all the plain Vanilla mode does.
   //
   // Smooth consumption bounds the gain relative to the item's own multiplier
   // and leaves sprint eligibility to the item's canSprint component.
   // ------------------------------------------------------------------
   private static final SliderSetting METADATA_STRENGTH = new SliderSetting("Metadata: сила", 0.75F, 0.0F, 1.0F)
           .m_828(0.05F)
           .m_822(NoSlow::isMetadataMode);
   private static final SliderSetting METADATA_CEILING = new SliderSetting("Metadata: потолок множителя", 1.0F, 0.2F, 1.0F)
           .m_828(0.05F)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_FOOD = new CheckboxSetting("Metadata: еда и зелья", true)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_SMOOTH_FOOD = new CheckboxSetting("Metadata: плавная еда", true)
           .m_822(() -> isMetadataMode() && METADATA_FOOD.m_8768());
   private static final SliderSetting METADATA_FOOD_LIMIT = new SliderSetting("Metadata: лимит прибавки еды (%)", 5.0F, 0.0F, 100.0F)
           .m_828(1.0F)
           .m_822(() -> isMetadataMode() && METADATA_FOOD.m_8768() && METADATA_SMOOTH_FOOD.m_8768());
   private static final CheckboxSetting METADATA_SHIELD = new CheckboxSetting("Metadata: щит", true)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_RANGED = new CheckboxSetting("Metadata: лук и арбалет", true)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_OTHER = new CheckboxSetting("Metadata: прочие предметы", true)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_SPRINT = new CheckboxSetting("Metadata: спринт с предметом", false)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_MAIN_HAND = new CheckboxSetting("Metadata: только главная рука", false)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_MOVING = new CheckboxSetting("Metadata: только в движении", false)
           .m_822(NoSlow::isMetadataMode);
   private static final CheckboxSetting METADATA_GROUND = new CheckboxSetting("Metadata: только на земле", false)
           .m_822(NoSlow::isMetadataMode);
   private static final SliderSetting METADATA_RAMP_TICKS = new SliderSetting("Metadata: нарастание (тики)", 3.0F, 0.0F, 10.0F)
           .m_828(1.0F)
           .m_822(NoSlow::isMetadataMode);
   private static final SliderSetting METADATA_RELEASE_TICKS = new SliderSetting("Metadata: спад (тики)", 3.0F, 0.0F, 10.0F)
           .m_828(1.0F)
           .m_822(NoSlow::isMetadataMode);
   private static final SliderSetting METADATA_START_TICKS = new SliderSetting("Metadata: задержка (тики)", 1.0F, 0.0F, 10.0F)
           .m_828(1.0F)
           .m_822(NoSlow::isMetadataMode);
   private static final SliderSetting METADATA_HURT_DELAY = new SliderSetting("Metadata: пауза после урона (мс)", 150.0F, 0.0F, 1000.0F)
           .m_828(50.0F)
           .m_822(NoSlow::isMetadataMode);

   private final NoSlowTestCycle testCycle = new NoSlowTestCycle();
   private final NoSlowReallyWorld2Cycle rw2Cycle = new NoSlowReallyWorld2Cycle();
   private final NoSlowReallyWorld2Drop rw2Drop = new NoSlowReallyWorld2Drop();
   private final MetadataNoSlowEnvelope metadataEnvelope = new MetadataNoSlowEnvelope();
   private final AhEvent2<AntiServerSwapEvent> rw2ChatListener = this::onReallyWorld2Chat;
   private final ElapsedTimer f_14789 = new ElapsedTimer();
   private final ElapsedTimer f_14790 = new ElapsedTimer();
   private int f_14791 = 0;
   private static int f_14792 = 0;
   private boolean f_14793 = false;
   private int metadataLastUseTicks = -1;
   private ItemStack metadataStack;
   private InteractionHand metadataHand;
   private int metadataLastHurt = 0;
   private final AhEvent2<AhEvent3> f_14794 = this::m_5244;
   private final AhEvent2<NoSlowEvent> f_14795 = this::m_5242;
   private static final String f_14796 = "NoSlow";
   private static final String f_14797 = "Убирает замедление";
   private static final String f_14798 = "Grim New";
   private static final String f_14799 = "Reallyworld";
   private static final String f_14800 = "Grim Ticks";
   private static final long f_14801 = 125L;
   private static final String f_14802 = "Vanilla";
   private static final String f_14803 = "Reallyworld";
   private static final String f_14804 = "Grim Ticks";
   private static final String f_14805 = "Funtime арбалет";
   private static final String f_14806 = "Grim New";
   private static final String f_14807 = "Режим";
   private static final String f_14808 = "Vanilla";
   private static final String f_14809 = "Grim Ticks";
   private static final String f_14810 = "Grim New";
   private static final String f_14811 = "Reallyworld";
   private static final String f_14812 = "Funtime арбалет";

   private void m_5241() {
      if (f_11537.getConnection() != null) {
         if (f_11537.player.getUsedItemHand() == InteractionHand.MAIN_HAND && f_11537.player.getTicksUsingItem() == 1) {
            f_11537.getConnection().send(new ServerboundPlayerActionPacket(Action.DROP_ALL_ITEMS, BlockPos.ZERO, f_11537.player.getDirection()));
         }
      }
   }

   public void m_5242(NoSlowEvent var1) {
      if (!isMetadataMode()) {
         this.resetMetadataUse();
      }
      if (f_14788.m_7568("test")) {
         this.rw2Cycle.reset();
         this.rw2Drop.endUse();
         this.applyTest(var1);
         return;
      }
      if (f_14788.m_7568(REALLY_WORLD_2)) {
         this.testCycle.reset();
         this.applyReallyWorld2(var1);
         return;
      }
      this.testCycle.reset();
      this.rw2Cycle.reset();
      this.rw2Drop.endUse();
      if (f_11537.player != null && f_11537.level != null) {
         if (!f_11537.player.isFallFlying()) {
            if (f_11537.player.isUsingItem()) {
               switch (f_14788.m_7564().m_1181()) {
                  case f_14802:
                     var1.m_1582(true);
                     break;
                  case METADATA_MODE:
                     this.applyMetadata(var1);
                     break;
                  case f_14803:
                  case f_14804:
                     if (this.f_14793) {
                        var1.m_1582(true);
                     }
                     break;
                  case f_14805:
                     this.m_5243(var1);
                     break;
                  case f_14806:
                     if (f_11537.player.getUsedItemHand() == InteractionHand.MAIN_HAND && f_11537.player.getTicksUsingItem() > 1 && this.f_14791 % 2 == 0) {
                        var1.m_1582(true);
                     }
                     break;
                  case "SP2", "SP3":
                     if (f_11537.player.isPassenger()) break;
                     int useTicks = f_11537.player.getTicksUsingItem();
                     boolean fasterFoodMovement = f_14788.m_7568("SP3")
                             && f_11537.player.getUseItem().getUseAnimation() == ItemUseAnimation.EAT;
                     // SP3 keeps one slowdown tick per three eating ticks.
                     boolean skipSlowdown = fasterFoodMovement ? useTicks % 3 != 1 : useTicks % 2 == 0;
                     if (useTicks >= 2 && skipSlowdown) {
                        var1.m_1582(true);
                     }
                     break;
               }
            }
         }
      }
   }

   private static boolean isMetadataMode() {
      return f_14788.m_7568(METADATA_MODE);
   }

   private void resetMetadataUse() {
      this.metadataEnvelope.reset();
      this.metadataLastUseTicks = -1;
      this.metadataStack = null;
      this.metadataHand = null;
   }

   private boolean sameMetadataUse(LocalPlayer player) {
      return this.metadataStack == player.getUseItem() && this.metadataHand == player.getUsedItemHand()
              && player.getTicksUsingItem() >= this.metadataLastUseTicks;
   }

   private static boolean smoothFood(ItemUseAnimation animation) {
      return METADATA_SMOOTH_FOOD.m_8768() && (animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK);
   }

   private void applyMetadata(NoSlowEvent event) {
      LocalPlayer player = f_11537.player;
      ItemStack using = player.getUseItem();
      ItemUseAnimation animation = using.getUseAnimation();
      float vanilla = event.getOriginal();
      if (using.isEmpty() || player.isPassenger() || !metadataAnimationAllowed(animation)
              || (METADATA_MAIN_HAND.m_8768() && player.getUsedItemHand() != InteractionHand.MAIN_HAND)
              || !(vanilla > 0.0F && vanilla < 1.0F)) {
         this.resetMetadataUse();
         return;
      }
      if (!this.sameMetadataUse(player)) {
         this.resetMetadataUse();
         this.metadataStack = using;
         this.metadataHand = player.getUsedItemHand();
      }
      this.metadataLastUseTicks = player.getTicksUsingItem();
      float base = METADATA_STRENGTH.m_8768().floatValue();
      int attack = (int)METADATA_RAMP_TICKS.m_8768().floatValue();
      int release = (int)METADATA_RELEASE_TICKS.m_8768().floatValue();
      float ceiling = METADATA_CEILING.m_8768();
      boolean allowed = this.metadataApplies(player);
      float strength;
      if (smoothFood(animation)) {
         ceiling = MetadataNoSlow.foodCeiling(vanilla, ceiling, METADATA_FOOD_LIMIT.m_8768());
         strength = this.metadataEnvelope.updateFood(player.tickCount, this.metadataLastUseTicks,
                 player.getUseItemRemainingTicks(), allowed ? base : 0.0F, attack, release);
      } else {
         strength = this.metadataEnvelope.update(player.tickCount, allowed, base, attack, release);
      }
      float resolved = MetadataNoSlow.multiplier(vanilla, strength, ceiling);
      if (MetadataNoSlow.changes(resolved)) {
         event.setMultiplier(resolved);
      }
   }

   private boolean metadataApplies(LocalPlayer player) {
      if (player.getTicksUsingItem() < (int)METADATA_START_TICKS.m_8768().floatValue()) {
         return false;
      }
      long hurtDelay = (long)METADATA_HURT_DELAY.m_8768().floatValue();
      if (hurtDelay > 0L && !this.f_14789.m_4463(hurtDelay)) {
         return false;
      }
      if (METADATA_GROUND.m_8768() && !player.onGround()) {
         return false;
      }
      return !METADATA_MOVING.m_8768() || player.input.getMoveVector().lengthSquared() > 0.0F;
   }

   private static boolean metadataAnimationAllowed(ItemUseAnimation animation) {
      return switch (animation) {
         case EAT, DRINK -> METADATA_FOOD.m_8768();
         case BLOCK -> METADATA_SHIELD.m_8768();
         case BOW, CROSSBOW, TRIDENT, SPEAR -> METADATA_RANGED.m_8768();
         default -> METADATA_OTHER.m_8768();
      };
   }

   // Sprint checks may run before modifyInput has seen the current item.
   public boolean metadataKeepsSprint() {
      LocalPlayer player = f_11537.player;
      return this.m_776() && isMetadataMode() && METADATA_SPRINT.m_8768()
              && player != null && player.isUsingItem() && !player.isPassenger() && !player.isFallFlying()
              && this.sameMetadataUse(player) && !smoothFood(player.getUseItem().getUseAnimation())
              && this.metadataEnvelope.strength() > 0.0F && this.metadataApplies(player);
   }

   private void applyTest(NoSlowEvent event) {
      var player = f_11537.player;
      if (player == null || f_11537.level == null || !player.isUsingItem()) {
         this.testCycle.reset();
         return;
      }
      ItemUseAnimation animation = player.getUseItem().getUseAnimation();
      // AutoSprint can remain active while consuming. Sprint, jumping and hurtTime
      // must not reset the pulse on every movement update.
      boolean eligible = (animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK)
              && !player.isPassenger() && !player.isFallFlying()
              && !player.getAbilities().flying && !player.isInWater() && !player.isInLava()
              && !player.onClimbable() && !player.isCrouching()
              && player.input.getMoveVector().lengthSquared() > 0.0F;
      if (this.testCycle.shouldPulse(player, player.getUseItem(), player.tickCount, player.getTicksUsingItem(), eligible)) {
         event.m_1582(true);
      }
   }

   /**
    * ReallyWorld2: the drop path of {@link NoSlowReallyWorld2Drop}. On the first tick of a use
    * one item is dropped out of the held stack - the server rewrites the held slot for it, which
    * makes Grim stop believing the use without the use itself ending. Until that write comes
    * back the tick stays vanilla, from the tick the stack size changes the tick runs at full
    * speed, and a use whose drop never took effect falls back to the alternating schedule of
    * {@link NoSlowReallyWorld2Cycle}. Unlike the test mode the path is not limited to food, so
    * shields, bows and totems are covered as well whenever their stack allows a drop.
    */
   private void applyReallyWorld2(NoSlowEvent event) {
      var player = f_11537.player;
      if (player == null || f_11537.level == null || !player.isUsingItem()) {
         this.rw2Drop.endUse();
         this.rw2Cycle.reset();
         return;
      }
      int held = player.getMainHandItem().getCount();
      // The drop packet only ever takes one item out of the selected hotbar slot, so the use has
      // to run from the main hand and leave at least one item behind.
      boolean canDrop = f_11537.getConnection() != null
              && player.getUsedItemHand() == InteractionHand.MAIN_HAND
              && held >= 2;
      if (this.rw2Drop.openUse(player, player.getTicksUsingItem(), player.tickCount, held, rw2ConfirmTimeout(), canDrop)) {
         f_11537.getConnection().send(new ServerboundPlayerActionPacket(Action.DROP_ITEM, BlockPos.ZERO, player.getDirection()));
      }
      switch (this.rw2Drop.phase(player.tickCount, held)) {
         case FULL:
            // Full speed is exactly the movement Grim predicts once it stopped believing the use,
            // so no eligibility gate is needed: every other input stays vanilla.
            event.m_1582(true);
            break;
         case FALLBACK:
            // No point spending a pulse where the speed cannot be used: stationary, riding,
            // flying, climbing, crouching or stuck in liquid all make a full speed tick look out
            // of place.
            boolean eligible = !player.isPassenger() && !player.isFallFlying()
                    && !player.getAbilities().flying && !player.isInWater() && !player.isInLava()
                    && !player.onClimbable() && !player.isCrouching()
                    && player.input.getMoveVector().lengthSquared() > 0.0F;
            if (this.rw2Cycle.shouldPulse(player, player.getUseItem(), player.tickCount, player.getTicksUsingItem(), eligible)) {
               event.m_1582(true);
            }
            break;
         case SLOW:
            break;
      }
   }

   /**
    * How long the held slot write may take to come back after the drop: one round trip plus a
    * few ticks of slack for the server inventory tick, never less than half a second.
    */
   private int rw2ConfirmTimeout() {
      int ping = 100;
      if (f_11537.player != null) {
         var info = f_11537.player.connection.getPlayerInfo(f_11537.player.getUUID());
         if (info != null) {
            ping = Math.max(0, info.getLatency());
         }
      }
      return Math.max(10, (ping + 49) / 50 + 6);
   }

   /**
    * Grim's own "failed NoSlow" alert is the proof that the drop path does not work on this
    * server: from then on ReallyWorld2 stays on the alternating schedule until the module is
    * toggled.
    */
   private void onReallyWorld2Chat(AntiServerSwapEvent event) {
      if (!f_14788.m_7568(REALLY_WORLD_2)) {
         return;
      }
      if (event.m_5619() instanceof ClientboundSystemChatPacket packet && !packet.overlay()) {
         String text = packet.content().getString().toLowerCase(Locale.ROOT);
         if (text.contains("noslow") && text.contains("failed")) {
            this.rw2Drop.revert();
         }
      }
   }

   @Override
   public void m_778() {
      this.testCycle.reset();
      this.rw2Cycle.reset();
      this.rw2Drop.endUse();
      this.rw2Drop.clearRevert();
      this.resetMetadataUse();
   }

   @Override
   public void m_732() {
      this.testCycle.reset();
      this.rw2Cycle.reset();
      this.rw2Drop.endUse();
      this.rw2Drop.clearRevert();
      this.resetMetadataUse();
   }

   private void m_5243(NoSlowEvent var1) {
      if ((f_11537.player.getOffhandItem().getItem() == Items.CROSSBOW || f_11537.player.getMainHandItem().getItem() == Items.CROSSBOW)
              && f_11537.player.getUseItem().getItem() == Items.CROSSBOW) {
         var1.m_1582(true);
      }
   }

   public void m_5244(AhEvent3 var1) {
      boolean pulsingMode = f_14788.m_7568("test") || f_14788.m_7568(REALLY_WORLD_2);
      if (!pulsingMode || f_11537.player == null || f_11537.level == null
              || !f_11537.player.isUsingItem()) {
         this.testCycle.reset();
         this.rw2Cycle.reset();
         this.rw2Drop.endUse();
      }
      if (!isMetadataMode() || f_11537.player == null || f_11537.level == null || !f_11537.player.isUsingItem()
              || f_11537.player.isPassenger() || f_11537.player.isFallFlying() || !this.sameMetadataUse(f_11537.player)) {
         this.resetMetadataUse();
      }
      if (f_11537.player != null && f_11537.level != null) {
         // Edge detection: hurtTime == 10 could be skipped between events, an increase never is.
         if (f_11537.player.hurtTime > this.metadataLastHurt) {
            this.f_14789.m_4459();
         }
         this.metadataLastHurt = f_11537.player.hurtTime;
      }
      if (f_11537.player != null && f_11537.level != null && !f_11537.player.isFallFlying()) {
         this.f_14793 = false;
         if (f_14788.m_7568(f_14798)) {
            this.m_5241();
         }

         if (f_14788.m_7568(f_14799)) {
            if (f_11537.player.isUsingItem()) {
               this.f_14791++;
               int[] var2 = new int[]{2, 3, 3};
               int var3 = var2[f_14792 % 3];
               if (this.f_14791 >= var3) {
                  this.f_14793 = true;
                  this.f_14791 = 0;
                  f_14792++;
               }
            } else {
               this.f_14791 = 0;
               f_14792 = 0;
            }
         } else {
            this.f_14791 = 0;
         }

         if (f_14788.m_7568(f_14800) && f_11537.player.isUsingItem() && this.f_14790.m_4463(f_14801)) {
            this.f_14793 = true;
            f_11537.player.connection.send(new ServerboundUseItemPacket(InteractionHand.MAIN_HAND, 0, f_11537.player.getYRot(), f_11537.player.getXRot()));
            this.f_14790.m_4459();
         }
      }
   }

   public NoSlow() {
      super(f_14796, f_14797, Category.MOVEMENT);
      this.m_795(
              f_14788,
              METADATA_STRENGTH,
              METADATA_CEILING,
              METADATA_FOOD,
              METADATA_SMOOTH_FOOD,
              METADATA_FOOD_LIMIT,
              METADATA_SHIELD,
              METADATA_RANGED,
              METADATA_OTHER,
              METADATA_SPRINT,
              METADATA_MAIN_HAND,
              METADATA_MOVING,
              METADATA_GROUND,
              METADATA_START_TICKS,
              METADATA_RAMP_TICKS,
              METADATA_RELEASE_TICKS,
              METADATA_HURT_DELAY
      );
   }
}
