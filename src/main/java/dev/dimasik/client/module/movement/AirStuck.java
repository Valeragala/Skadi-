package dev.dimasik.client.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimbotEvent2;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.event.AutoLeaveEvent;
import dev.dimasik.client.system.combat.PvEvent;
import dev.dimasik.client.system.movement.AirStuckComponent;
import dev.dimasik.client.system.movement.AirStuckComponent2;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.movement.AirStuckComponent3;
import dev.dimasik.client.system.movement.AirStuckEvent;
import dev.dimasik.client.system.combat.AimbotEvent;
import dev.dimasik.client.system.movement.AirStuckEvent2;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class AirStuck extends Module {
   private final CheckboxSetting spookyMode = new CheckboxSetting("SpookyTime", true);
   private final SliderSetting spookyRelease = new SliderSetting("Отпускать (SpookyTime)", 4.4F, 1.0F, 10.0F).m_828(0.1F).m_822(spookyMode::m_8768);
   private final CheckboxSetting improveCrits = new CheckboxSetting("Улучшить криты", true).m_822(spookyMode::m_8768);
   private final CheckboxSetting maceAntiFlag = new CheckboxSetting("Булава (Анти-Флаг)", true).m_822(spookyMode::m_8768);
   private final AhEvent2<AimbotEvent2> spookyPacketListener = this::onSpookyPacket;
   private final AhEvent2<AntiServerSwapEvent> spookyCorrectionListener = this::onSpookyCorrection;
   private final AhEvent2<AutoLeaveEvent> spookyAttackListener = this::onSpookyAttack;
   private boolean spookyFrozen;
   private boolean spookyReleaseTick;
   private long spookyFrozenAt;
   private Vec3 spookyAnchor;
   private Vec3 spookyVelocity = Vec3.ZERO;
   private Vec3 spookyBeforeFall = Vec3.ZERO;
   private double spookyFallDistance;
   private final CheckboxSetting rotation360;
   private final CheckboxSetting descendForCritical;
   private final CheckboxSetting f_15678;
   private Vec3 f_15679;
   private final AirStuckComponent f_15680;
   private LocalPlayer f_15681;
   private int f_15682;
   private int f_15683;
   private boolean f_15684;
   private boolean f_15685;
   private final AirStuck.t9uvkqJAxnnbD7G6 f_15686;
   private final AhEvent2<AimbotEvent> f_15687;
   private final AhEvent2<AirStuckEvent> f_15688;
   private final AhEvent2<AhEvent3> f_15689;
   private final AhEvent2<PvEvent> movementSentListener = this::onMovementSent;
   private int descentRequestTick = -1;
   private int descentTick = -1;
   private double descentStartY;
   private Vec3 sentDescent;
   private static final String f_15690 = "AirStuck";
   private static final String f_15691 = "Замораживает модель игрока в воздухе";
   private static final String MODE_360 = "360";
   private static final String f_15693 = "Свап нагрудника";
   private static final String f_15694 = "Легитный";

   @Override
   public void m_778() {
      this.spookyFrozen = false;
      this.spookyReleaseTick = false;
      this.spookyBeforeFall = Vec3.ZERO;
      this.resetDescent();
      this.m_5471();
      this.m_5475();
      if (f_11537.player != this.f_15681 || f_11537.player == null || f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
         this.f_15683 = -1;
      }

      this.f_15681 = f_11537.player;
      this.f_15679 = f_11537.player == null ? Vec3.ZERO : f_11537.player.getDeltaMovement();
      if (this.f_15678.m_8768() && f_11537.player != null && f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
         this.f_15682 = AirStuckComponent3.m_7070();
         this.m_5470();
      }
   }

   @Override
   public void m_732() {
      if (this.spookyFrozen && f_11537.player == this.f_15681 && f_11537.player != null) {
         f_11537.player.setDeltaMovement(this.spookyVelocity);
         f_11537.player.fallDistance = this.spookyFallDistance;
      }
      this.spookyFrozen = false;
      this.resetDescent();
      this.m_5471();
      if (!this.spookyMode.m_8768() && f_11537.player != null && f_11537.player == this.f_15681) {
         f_11537.player.setDeltaMovement(this.f_15679);
      }

      this.f_15679 = Vec3.ZERO;
      if (this.f_15683 >= 0 && f_11537.player != null && f_11537.player == this.f_15681) {
         if (!this.f_15685) {
            this.f_15685 = true;
            DimasikClient.m_9057().m_9051().m_9713(this.f_15686);
         }

         this.m_5470();
      } else {
         this.m_5474();
      }
   }

   public boolean is360Mode() {
      return this.m_776() && !this.spookyMode.m_8768() && this.rotation360.m_8768();
   }

   public boolean blocksMovementInput() {
      return this.m_776() && (!this.spookyMode.m_8768() || this.spookyFrozen);
   }

   public boolean isSpookyFrozen() {
      return this.m_776() && this.spookyMode.m_8768() && this.spookyFrozen;
   }

   private void onSpookyPacket(AimbotEvent2 event) {
      if (this.spookyMode.m_8768() && this.spookyFrozen && event.m_7532() instanceof ServerboundMovePlayerPacket) event.m_1582(true);
   }

   private void onSpookyCorrection(AntiServerSwapEvent event) {
      if (this.spookyMode.m_8768() && (event.m_5619() instanceof ClientboundPlayerPositionPacket
            || event.m_5619() instanceof ClientboundRespawnPacket || event.m_5619() instanceof ClientboundLoginPacket)) {
         f_11537.execute(() -> {
            if (this.m_776() && this.spookyMode.m_8768()) {
               this.spookyFrozen = false;
               this.m_777();
            }
         });
      }
   }

   private void onSpookyAttack(AutoLeaveEvent event) {
      if (this.spookyMode.m_8768() && this.maceAntiFlag.m_8768() && f_11537.player != null
            && f_11537.player.getMainHandItem().is(Items.MACE)) this.m_777();
   }

   public boolean usesAuraDescent() {
      return this.is360Mode() && this.descendForCritical.m_8768();
   }

   public boolean canRequestAuraDescent() {
      LocalPlayer player = f_11537.player;
      return this.usesAuraDescent() && player != null && player == this.f_15681 && player.isAlive()
         && !player.onGround() && !player.isInWater() && !player.isInLava() && !player.onClimbable()
         && !player.isPassenger() && !player.isFallFlying() && !player.getAbilities().flying
         && !player.isMobilityRestricted() && !player.hasEffect(MobEffects.BLINDNESS)
         && !player.hasEffect(MobEffects.LEVITATION);
   }

   public void requestAuraDescent() {
      if (this.canRequestAuraDescent()) {
         LocalPlayer player = f_11537.player;
         this.descentRequestTick = player.tickCount;
         player.setSprinting(false);
      }
   }

   public boolean isAuraDescentRequested() {
      LocalPlayer player = f_11537.player;
      return this.canRequestAuraDescent() && this.descentRequestTick == player.tickCount;
   }

   public boolean hasSyncedAuraDescent() {
      LocalPlayer player = f_11537.player;
      return this.canRequestAuraDescent() && (long) player.tickCount - this.descentTick == 1
         && this.sentDescent != null && this.sentDescent.equals(player.position())
         && player.getDeltaMovement().y < 0.0 && !player.isSprinting() && !player.wasSprinting;
   }

   private void onPositionSync(AimbotEvent event) {
      if (!this.spookyMode.m_8768() && !this.is360Mode()) event.m_1582(true);
   }

   private void onMove(AirStuckEvent event) {
      if (this.spookyMode.m_8768()) {
         LocalPlayer player = f_11537.player;
         if (player == null || player != this.f_15681 || f_11537.level == null) return;
         Vec3 move = event.movement();
         boolean landing = move.y < 0 && !player.onGround() && player.fallDistance > 0
            && !f_11537.level.noCollision(player, player.getBoundingBox().move(0, move.y, 0));
         if (!this.spookyFrozen && !this.spookyReleaseTick && player.fallDistance > 0
               && player.getDeltaMovement().y < 0 && (player.fallDistance >= 0.45F || landing)) {
            this.spookyAnchor = player.position();
            this.spookyVelocity = this.spookyBeforeFall;
            this.spookyFallDistance = player.fallDistance;
            this.spookyFrozenAt = System.nanoTime();
            this.spookyFrozen = true;
         }
         if (this.spookyFrozen) {
            event.setMovement(Vec3.ZERO);
            player.setPos(this.spookyAnchor);
            player.setDeltaMovement(Vec3.ZERO);
            if (this.improveCrits.m_8768()) player.fallDistance = Math.max(player.fallDistance, this.spookyFallDistance);
         }
         return;
      }
      if (!this.is360Mode()) {
         event.setMovement(Vec3.ZERO);
         return;
      }
      LocalPlayer player = f_11537.player;
      // Keep horizontal position fixed and let gravity supply this tick's vertical motion.
      if (this.isAuraDescentRequested() && this.descentTick != player.tickCount && event.movement().y < 0.0) {
         this.descentTick = player.tickCount;
         this.descentStartY = player.getY();
         this.sentDescent = null;
         event.setMovement(new Vec3(0.0, event.movement().y, 0.0));
         return;
      }
      event.setMovement(Vec3.ZERO);
      if (this.descentTick != player.tickCount) player.setDeltaMovement(Vec3.ZERO);
   }

   private void onMovementSent(PvEvent event) {
      LocalPlayer player = f_11537.player;
      if (!this.is360Mode() || player != this.f_15681 || player == null || !f_11537.isSameThread()
            || this.descentTick != player.tickCount || !(event.packet() instanceof ServerboundMovePlayerPacket packet)) return;
      if (packet.isOnGround()) {
         this.sentDescent = null;
      } else if (packet.hasPosition()) {
         // Only a transmitted position matching the real airborne descent can open the attack window.
         Vec3 position = player.position();
         this.sentDescent = position.y < this.descentStartY && packet.getY(0.0) == position.y
            && packet.getX(0.0) == position.x && packet.getZ(0.0) == position.z ? position : null;
      }
   }

   private void onTick(AhEvent3 event) {
      if (this.spookyMode.m_8768()) {
         LocalPlayer player = f_11537.player;
         if (player == null || player != this.f_15681 || f_11537.level == null || !player.isAlive() || player.isPassenger()) {
            this.spookyFrozen = false;
            this.m_777();
            return;
         }
         if (this.spookyReleaseTick) {
            this.spookyReleaseTick = false;
            if (!player.onGround()) {
               this.spookyAnchor = player.position();
               this.spookyVelocity = player.getDeltaMovement();
               this.spookyFallDistance = player.fallDistance;
               this.spookyFrozenAt = System.nanoTime();
               this.spookyFrozen = true;
            }
         } else if (this.spookyFrozen && System.nanoTime() - this.spookyFrozenAt >= (long)(this.spookyRelease.m_8768() * 1_000_000_000L)) {
            this.spookyFrozen = false;
            this.spookyReleaseTick = true;
            player.setDeltaMovement(this.spookyVelocity);
            player.fallDistance = this.spookyFallDistance;
         }
         if (!this.spookyFrozen) this.spookyBeforeFall = player.getDeltaMovement();
      }
      if (f_11537.player != this.f_15681 && this.is360Mode()) {
         this.resetDescent();
         this.m_5474();
         this.f_15681 = f_11537.player;
         this.f_15679 = this.f_15681 == null ? Vec3.ZERO : this.f_15681.getDeltaMovement();
      }
      this.m_5470();
   }

   private void resetDescent() {
      this.descentRequestTick = -1;
      this.descentTick = -1;
      this.sentDescent = null;
   }

   private void m_5470() {
      if (this.f_15682 >= 0 || this.f_15684 || this.f_15685) {
         if (f_11537.player == null || f_11537.player != this.f_15681 || f_11537.level == null || f_11537.gameMode == null || !f_11537.player.isAlive()) {
            this.m_5474();
         } else if (!this.f_15685 && !this.f_15678.m_8768()) {
            this.m_5471();
         } else if (f_11537.gui.screen() == null && f_11537.player.containerMenu == f_11537.player.inventoryMenu) {
            GuiMove var1 = DimasikClient.m_9057().m_9049().m_2801().m_3455();
            if (!this.f_15684) {
               if (var1.m_5148()) {
                  return;
               }

               if (this.f_15685) {
                  if (f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA) || this.m_5472() < 0) {
                     this.m_5474();
                     return;
                  }
               } else {
                  if (!f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
                     this.m_5471();
                     return;
                  }

                  this.f_15682 = AirStuckComponent3.m_7070();
                  if (this.f_15682 < 0) {
                     return;
                  }
               }
            }

            if (!this.f_15684 && !var1.m_5152().m_7568(f_15694)) {
               this.m_5473();
               if (this.f_15685) {
                  this.m_5474();
               }
            } else {
               boolean var2 = this.f_15680.m_1901(this::m_5473, true) == AirStuckComponent.Class_8xzBZ83gOSc56UI6.SUCCESS;
               this.f_15684 = !var2 && var1.m_5148();
               if (var2 && this.f_15685) {
                  this.m_5474();
               }
            }
         } else {
            if (this.f_15684) {
               this.m_5471();
            }
         }
      }
   }

   private void m_5471() {
      if (this.f_15684) {
         GuiMove var1 = DimasikClient.m_9057().m_9049().m_2801().m_3455();
         var1.m_5158(false);
         if (f_11537.gui.screen() == null && !var1.m_5148()) {
            KeyMapping[] var2 = new KeyMapping[]{
               f_11537.options.keyUp,
               f_11537.options.keyDown,
               f_11537.options.keyLeft,
               f_11537.options.keyRight,
               f_11537.options.keyJump,
               f_11537.options.keySprint
            };

            for (KeyMapping var6 : var2) {
               var6.setDown(InputConstants.isKeyDown(f_11537.getWindow(), var6.key.getValue()));
            }
         }
      }

      this.f_15680.m_1907();
      this.f_15684 = false;
      this.f_15682 = -1;
   }

   private int m_5472() {
      return this.f_15683 >= 0 && f_11537.player.inventoryMenu.getSlot(this.f_15683).getItem().is(Items.ELYTRA)
         ? this.f_15683
         : AirStuckComponent2.m_2128(Items.ELYTRA);
   }

   public AirStuck() {
      super(f_15690, f_15691, Category.MOVEMENT);
      this.rotation360 = new CheckboxSetting(MODE_360, true);
      this.descendForCritical = new CheckboxSetting("Снижение для крита Aura", false).m_822(this.rotation360::m_8768);
      this.f_15678 = new CheckboxSetting(f_15693, false);
      this.f_15679 = Vec3.ZERO;
      this.f_15680 = new AirStuckComponent();
      this.f_15682 = -1;
      this.f_15683 = -1;
      this.f_15686 = new AirStuck.t9uvkqJAxnnbD7G6();
      this.f_15687 = this::onPositionSync;
      this.f_15688 = this::onMove;
      this.f_15689 = this::onTick;
      this.m_795(this.spookyMode, this.spookyRelease, this.improveCrits, this.maceAntiFlag, this.rotation360, this.descendForCritical, this.f_15678);
   }

   private void m_5473() {
      this.f_15682 = -1;
      boolean var1 = f_11537.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
      if (this.f_15685 != var1) {
         int var2 = this.f_15685 ? this.m_5472() : AirStuckComponent3.m_7070();
         if (var2 >= 0) {
            if (AirStuckComponent2.m_2126(var2)) {
               AirStuckComponent2.m_2129(AirStuckComponent2.m_2127(var2), 6);
            } else {
               AirStuckComponent2.m_2129(8, var2);
               AirStuckComponent2.m_2129(8, 6);
               AirStuckComponent2.m_2129(8, var2);
            }

            if (!this.f_15685) {
               this.f_15683 = var2;
            }
         }
      }
   }

   private void m_5474() {
      this.m_5471();
      this.m_5475();
      this.f_15683 = -1;
      if (!this.m_776()) {
         this.f_15681 = null;
      }
   }

   private void m_5475() {
      if (this.f_15685) {
         DimasikClient.m_9057().m_9051().m_9715(this.f_15686);
         this.f_15685 = false;
      }
   }

   private final class t9uvkqJAxnnbD7G6 {
      public final AhEvent2<AirStuckEvent2> f_15675 = var1x -> {
         if (AirStuck.this.f_15685) {
            AirStuck.this.m_5470();
         }
      };

      public t9uvkqJAxnnbD7G6() {
      }
   }
}
