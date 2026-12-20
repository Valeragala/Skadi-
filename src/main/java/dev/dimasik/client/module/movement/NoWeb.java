package dev.dimasik.client.module.movement;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.movement.NoWebEvent;
import dev.dimasik.client.system.aura.AuraUtils5;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.combat.CriticalsAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.WebBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;

public class NoWeb extends Module {
   private final MultiChoiceSetting f_23570;
   private final SliderSetting f_23571;
   private final SliderSetting f_23572;
   private final AhEvent2<AhEvent3> f_23573;
   private final AhEvent2<NoWebEvent> f_23574;
   private static final String f_23575 = "NoWeb";
   private static final String f_23576 = "Свободное перемещение в паутине";
   private static final String f_23577 = "Мод";
   private static final String f_23578 = "ReallyWorld";
   private static final String f_23579 = "Break";
   private static final String f_23580 = "Custom";
   private static final String f_23581 = "Скорость";
   private static final float f_23582 = 0.21F;
   private static final float f_23583 = 0.1F;
   private static final float f_23584 = 0.01F;
   private static final String f_23585 = "Скорсть по Y";
   private static final float f_23586 = 0.9F;
   private static final float f_23587 = 0.1F;
   private static final float f_23588 = 0.01F;
   private static final String f_23589 = "ReallyWorld";
   private static final double f_23590 = 0.9F;
   private static final double f_23591 = -0.9F;
   private static final double f_23592 = 0.21F;
   private static final String f_23593 = "Custom";
   private static final String f_23594 = "Break";
   private static final String f_23595 = "Custom";
   private static final String f_23596 = "Custom";
   private static final String MODE_BREAK2 = "Break2";
   // Vanilla waits 5 ticks after a finished break; Grim FastBreak wants ~300ms between FINISH and next START.
   private static final int BREAK2_COOLDOWN_TICKS = 6;

   // Break2 state: we drive START -> progress -> STOP ourselves so vanilla's continueAttack never aborts it.
   private BlockPos b2Pos;
   private Direction b2Face;
   private float b2Progress;
   private int b2Cooldown;
   private int b2PrevSlot = -1;

   public void m_7242(NoWebEvent var1) {
      if (this.f_23570.m_7568(f_23594)) {
         f_11537.gameMode
            .startPrediction(f_11537.level, var1x -> new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, var1.m_2104(), Direction.UP, var1x));
         var1.m_1582(true);
      }
      // Break2 never cancels the web slowdown: the server still has the web until it is really broken,
      // so faking free movement is exactly what trips Grim Simulation/GroundSpoof.
   }

   public NoWeb() {
      super(f_23575, f_23576, Category.MOVEMENT);
      this.f_23570 = new MultiChoiceSetting(
         f_23577, new ModuleEntry(f_23578), new ModuleEntry(f_23579), new ModuleEntry(MODE_BREAK2), new ModuleEntry(f_23580)
      );
      this.f_23571 = new SliderSetting(f_23581, f_23582, f_23583, 1.0F).m_828(f_23584).m_822(() -> this.f_23570.m_7568(f_23596));
      this.f_23572 = new SliderSetting(f_23585, f_23586, f_23587, 2.0F).m_828(f_23588).m_822(() -> this.f_23570.m_7568(f_23595));
      this.f_23573 = this::m_7245;
      this.f_23574 = this::m_7242;
      this.m_795(this.f_23570, this.f_23571, this.f_23572);
   }

   @Override
   public void m_732() {
      super.m_732();
      this.break2Reset(true);
   }

   public void m_7245(AhEvent3 var1) {
      if (f_11537.player != null && f_11537.level != null) {
         if (this.f_23570.m_7568(MODE_BREAK2)) {
            this.break2Tick();
            return;
         }

         if (this.b2Pos != null || this.b2PrevSlot != -1) {
            this.break2Reset(true);
         }

         if (this.f_23570.m_7568(f_23589) && ((CriticalsAccess)f_11537.player).dimas$isInWeb()) {
            f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().x, 0.0, f_11537.player.getDeltaMovement().z);
            if (f_11537.options.keyJump.isDown()) {
               f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().x, f_23590, f_11537.player.getDeltaMovement().z);
            }

            if (f_11537.options.keyShift.isDown()) {
               f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().x, f_23591, f_11537.player.getDeltaMovement().z);
            }

            AuraUtils5.m_4264(f_23592);
         } else if (this.f_23570.m_7568(f_23593) && ((CriticalsAccess)f_11537.player).dimas$isInWeb()) {
            f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().x, 0.0, f_11537.player.getDeltaMovement().z);
            if (f_11537.options.keyJump.isDown()) {
               f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().x, this.f_23572.m_8768().floatValue(), f_11537.player.getDeltaMovement().z);
            }

            if (f_11537.options.keyShift.isDown()) {
               f_11537.player.setDeltaMovement(f_11537.player.getDeltaMovement().x, -this.f_23572.m_8768(), f_11537.player.getDeltaMovement().z);
            }

            AuraUtils5.m_4264(this.f_23571.m_8768().floatValue());
         }
      }
   }

   private void break2Tick() {
      if (this.b2Cooldown > 0) {
         this.b2Cooldown--;
      }

      if (f_11537.player.isCreative() || f_11537.player.isSpectator() || f_11537.gameMode.isDestroying()) {
         // The player is mining something by hand (or can't break): don't fight vanilla's dig state.
         this.break2Reset(true);
         return;
      }

      if (this.b2Pos != null) {
         BlockState state = f_11537.level.getBlockState(this.b2Pos);
         if (!(state.getBlock() instanceof WebBlock) || !this.isTouching(this.b2Pos)) {
            // Left the web or it vanished: properly cancel so Grim's WrongBreak state stays consistent.
            this.break2Reset(true);
            return;
         }

         f_11537.player.swing(InteractionHand.MAIN_HAND);
         this.b2Progress += state.getDestroyProgress(f_11537.player, f_11537.level, this.b2Pos);
         if (this.b2Progress >= 1.0F) {
            BlockPos pos = this.b2Pos;
            Direction face = this.b2Face;
            f_11537.gameMode.startPrediction(f_11537.level, seq -> {
               f_11537.gameMode.destroyBlock(pos);
               return new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, pos, face, seq);
            });
            this.b2Pos = null;
            this.b2Progress = 0.0F;
            this.b2Cooldown = BREAK2_COOLDOWN_TICKS;
            this.restoreSlot();
         }
         return;
      }

      BlockPos target = this.findWeb();
      if (target == null) {
         this.restoreSlot();
         return;
      }

      if (this.b2Cooldown > 0) {
         return;
      }

      BlockState state = f_11537.level.getBlockState(target);
      Inventory inv = f_11537.player.getInventory();
      int best = this.bestToolSlot(state);
      if (best != -1 && best != inv.getSelectedSlot()) {
         if (this.b2PrevSlot == -1) {
            this.b2PrevSlot = inv.getSelectedSlot();
         }
         inv.setSelectedSlot(best);
         // Let gameMode.tick() send the held-item packet first; the server scores STOP with the held item.
         return;
      }

      Direction face = this.faceFor(target);
      f_11537.player.swing(InteractionHand.MAIN_HAND);
      f_11537.gameMode.startPrediction(f_11537.level, seq -> new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, target, face, seq));
      this.b2Pos = target;
      this.b2Face = face;
      this.b2Progress = 0.0F;
   }

   private void break2Reset(boolean abort) {
      if (abort && this.b2Pos != null && f_11537.getConnection() != null) {
         f_11537.getConnection().send(new ServerboundPlayerActionPacket(Action.ABORT_DESTROY_BLOCK, this.b2Pos, this.b2Face));
      }
      this.b2Pos = null;
      this.b2Progress = 0.0F;
      if (f_11537.player != null) {
         this.restoreSlot();
      } else {
         this.b2PrevSlot = -1;
      }
   }

   private void restoreSlot() {
      if (this.b2PrevSlot != -1) {
         f_11537.player.getInventory().setSelectedSlot(this.b2PrevSlot);
         this.b2PrevSlot = -1;
      }
   }

   private boolean isTouching(BlockPos pos) {
      return f_11537.player.getBoundingBox().intersects(new AABB(pos));
   }

   // Prefer the web at eye level: Grim PositionBreak/RotationBreak exempt blocks the eye is inside of.
   private BlockPos findWeb() {
      AABB box = f_11537.player.getBoundingBox().deflate(1.0E-4);
      Vec3 eye = f_11537.player.getEyePosition();
      BlockPos eyePos = BlockPos.containing(eye);
      BlockPos best = null;
      double bestDist = Double.MAX_VALUE;
      for (BlockPos p : BlockPos.betweenClosed(
         BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ)
      )) {
         if (!(f_11537.level.getBlockState(p).getBlock() instanceof WebBlock)) {
            continue;
         }
         if (p.equals(eyePos)) {
            return p.immutable();
         }
         double d = eye.distanceToSqr(Vec3.atCenterOf(p));
         if (d < bestDist) {
            bestDist = d;
            best = p.immutable();
         }
      }
      return best;
   }

   // A face that is visible from the eye, so Grim PositionBreakA can't call it impossible.
   private Direction faceFor(BlockPos pos) {
      Vec3 eye = f_11537.player.getEyePosition();
      if (eye.y >= pos.getY() + 1) {
         return Direction.UP;
      }
      if (eye.y <= pos.getY()) {
         return Direction.DOWN;
      }
      double dx = eye.x - (pos.getX() + 0.5);
      double dz = eye.z - (pos.getZ() + 0.5);
      if (Math.abs(dx) > Math.abs(dz)) {
         return dx > 0 ? Direction.EAST : Direction.WEST;
      }
      return dz > 0 ? Direction.SOUTH : Direction.NORTH;
   }

   private int bestToolSlot(BlockState state) {
      Inventory inv = f_11537.player.getInventory();
      int best = -1;
      float bestSpeed = inv.getItem(inv.getSelectedSlot()).getDestroySpeed(state);
      for (int i = 0; i < 9; i++) {
         float speed = inv.getItem(i).getDestroySpeed(state);
         if (speed > bestSpeed) {
            bestSpeed = speed;
            best = i;
         }
      }
      return best;
   }
}
