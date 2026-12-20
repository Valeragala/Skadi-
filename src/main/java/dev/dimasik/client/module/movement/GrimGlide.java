package dev.dimasik.client.module.movement;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.movement.ElytraMotionEvent;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.CriticalsUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.combat.AimbotEvent2;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

public class GrimGlide extends Module {
   private static final String D2 = "d2";
   private final MultiChoiceSetting mode = new MultiChoiceSetting("Режим", new ModuleEntry("Classic"), new ModuleEntry(D2));
   private final SliderSetting cruiseSpeed = new SliderSetting("Скорость (блок/с)", 20.0F, 5.0F, 35.0F)
      .m_828(1.0F).m_822(() -> isD2() && f_11537.hasSingleplayerServer());
   private enum CruiseState { IDLE, ACTIVE, CORRECTED, PAUSED }
   private volatile CruiseState cruise = CruiseState.IDLE;
   private boolean pullingUp;
   private float flightPitch;
   private LocalPlayer pitchOwner;
   private float viewPitch;
   private float previousViewPitch;
   private final AhEvent2<AhEvent3.Class_07sbU45IoaK910B1> afterPlayerTick = event -> restoreViewPitch();
   private final SliderSetting f_14751;
   private final SliderSetting f_14752;
   private int f_14753;
   private boolean f_14754;
   private int f_14755;
   private boolean f_14756;
   private final AhEvent2<AhEvent3> f_14757;
   private final AhEvent2<AntiServerSwapEvent> f_14758;
   private final AhEvent2<ElytraMotionEvent> f_14759;
   private final AhEvent2<AimbotEvent2> f_14760;
   private static final String f_14761 = "GrimGlide";
   private static final String f_14762 = "Ускоряет полёт на элитрах без фейерверков";
   private static final String f_14763 = "Timer Boost";
   private static final float f_14764 = 1.5F;
   private static final float f_14765 = 5.0F;
   private static final float f_14766 = 0.1F;
   private static final String f_14767 = "Сброс таймера";
   private static final float f_14768 = 0.5F;
   private static final float f_14769 = 0.9F;
   private static final float f_14770 = 0.01F;
   private static final float f_14771 = (float) (Math.PI / 180.0);
   private static final double f_14772 = 0.01;
   private static final double f_14773 = -1.0;
   private static final double f_14774 = 0.75;
   private static final double f_14775 = -0.1;
   private static final double f_14776 = 0.04F;
   private static final double f_14777 = 3.2;
   private static final double f_14778 = 0.1;
   private static final double f_14779 = 0.1;
   private static final double f_14780 = 0.09F;
   private static final double f_14781 = 0.99F;
   private static final double f_14782 = 0.98F;
   private static final double f_14783 = 0.99F;
   private static final double f_14784 = 0.03F;
   private static final double f_14785 = 0.3F;
   private static final double f_14786 = 0.3F;
   private static final double f_14787 = 0.3F;

   @Override
   public void m_778() {
      resetCruise();
      resetClassic();
   }

   private void resetCruise() {
      restoreViewPitch();
      cruise = CruiseState.IDLE;
      pullingUp = false;
      flightPitch = 0.0F;
   }

   private void restoreViewPitch() {
      LocalPlayer player = pitchOwner;
      pitchOwner = null;
      // A different rotation or a new player must keep its own view.
      if (player == null || player != f_11537.player || player.getXRot() != flightPitch) return;
      player.setXRot(viewPitch);
      player.xRotO = previousViewPitch;
   }

   private boolean isD2() {
      return mode.m_7568(D2);
   }

   private void resetClassic() {
      this.releaseTimer();
      this.f_14753 = 0;
      this.f_14754 = false;
      this.f_14755 = 0;
   }

   public GrimGlide() {
      super(f_14761, f_14762, Category.MOVEMENT);
      this.f_14751 = new SliderSetting(f_14763, f_14764, 1.0F, f_14765).m_828(f_14766).m_822(() -> !isD2());
      this.f_14752 = new SliderSetting(f_14767, f_14768, 0.0F, f_14769).m_828(f_14770).m_822(() -> !isD2());
      this.f_14757 = this::m_5240;
      this.f_14758 = this::m_5237;
      this.f_14759 = this::m_5239;
      this.f_14760 = this::m_5238;
      this.m_795(this.mode, this.cruiseSpeed, this.f_14751, this.f_14752);
   }

   private void m_5236() {
      boolean var1 = f_11537.player != null && f_11537.player.isFallFlying();
      if (!var1) {
         this.releaseTimer();
      } else {
         CriticalsUtils.m_5820(this.f_14755 % 2 == 0 ? this.f_14751.m_8768() : this.f_14752.m_8768());
         this.f_14756 = true;
         this.f_14755++;
      }
   }

   public void m_5237(AntiServerSwapEvent var1) {
      if (var1.m_5619() instanceof ClientboundPlayerPositionPacket) {
         if (isD2()) {
            // This callback runs on the network thread. Only signal the client tick.
            if (cruise == CruiseState.ACTIVE) cruise = CruiseState.CORRECTED;
            return;
         }
         this.f_14753 = 2;
         this.f_14754 = true;
         if (this.f_14755 % 2 == 1) {
            this.f_14755++;
         }
      }
   }

   public void m_5238(AimbotEvent2 var1) {
      if (isD2()) return;
      if (var1.m_7532() instanceof ServerboundMovePlayerPacket) {
         if (f_11537.player.isFallFlying() && this.f_14753 == 0 && !this.f_14754) {
            AimbotUtils.m_1293(new StatusOnly(true, true));
            var1.m_1582(true);
         }

         this.f_14754 = false;
      }
   }

   @Override
   public void m_732() {
      resetCruise();
      resetClassic();
   }

   private void releaseTimer() {
      if (this.f_14756) {
         CriticalsUtils.m_5820(1.0F);
         this.f_14756 = false;
      }
   }

   public void m_5239(ElytraMotionEvent var1) {
      if (isD2()) {
         // On multiplayer the original game owns the entire movement vector.
         if (!f_11537.hasSingleplayerServer()) return;
         if (cruise == CruiseState.PAUSED || cruise == CruiseState.CORRECTED) return;
         var player = f_11537.player;
         if (player == null || !player.isFallFlying() || player.onGround() || player.isInWater() || player.isInLava()) return;
         if (cruise == CruiseState.IDLE) cruise = CruiseState.ACTIVE;
         var keys = f_11537.options;
         var1.m_3883(cruiseMotion(player.getDeltaMovement(), player.getYRot(), keys.keyDown.isDown(),
            keys.keyJump.isDown(), keys.keyShift.isDown()));
         return;
      }

      Vec3 var2 = f_11537.player.getDeltaMovement();
      Vec3 var3 = f_11537.player.getLookAngle();
      float var4 = f_11537.player.getXRot() * f_14771;
      double var5 = Math.sqrt(var3.x * var3.x + var3.z * var3.z);
      double var7 = var2.horizontalDistance();
      boolean var9 = f_11537.player.getDeltaMovement().y <= 0.0;
      double var10 = var9 && f_11537.player.hasEffect(MobEffects.SLOW_FALLING) ? Math.min(f_11537.player.getGravity(), f_14772) : f_11537.player.getGravity();
      double var12 = Mth.square(Math.cos(var4));
      var2 = var2.add(0.0, var10 * (f_14773 + var12 * f_14774), 0.0);
      if (var2.y < 0.0 && var5 > 0.0) {
         double var14 = var2.y * f_14775 * var12;
         var2 = var2.add(var3.x * var14 / var5, var14, var3.z * var14 / var5);
      }

      if (var4 < 0.0F && var5 > 0.0) {
         double var25 = var7 * -Mth.sin(var4) * f_14776;
         var2 = var2.add(-var3.x * var25 / var5, var25 * f_14777, -var3.z * var25 / var5);
      }

      if (var5 > 0.0) {
         var2 = var2.add((var3.x / var5 * var7 - var2.x) * f_14778, 0.0, (var3.z / var5 * var7 - var2.z) * f_14779);
      }

      if (this.f_14753 >= 1) {
         double angle = Math.toRadians(f_11537.player.getYRot());
         var1.m_3883(var2.multiply(f_14781, f_14782, f_14783)
            .add(-Math.sin(angle) * f_14780, f_14784, Math.cos(angle) * f_14780));
      } else {
         var1.m_3883(var2.multiply(f_14785, f_14786, f_14787));
      }
   }

   private Vec3 cruiseMotion(Vec3 velocity, float yaw, boolean brake, boolean up, boolean down) {
      // Apply a bounded horizontal acceleration towards the heading, independent of camera pitch.
      double speed = brake ? 0.0 : cruiseSpeed.m_8768() / 20.0;
      double heading = Math.toRadians(yaw);
      double dx = -Math.sin(heading) * speed - velocity.x;
      double dz = Math.cos(heading) * speed - velocity.z;
      double acceleration = brake ? 0.16 : 0.08;
      double scale = acceleration / Math.max(acceleration, Math.hypot(dx, dz));
      double vertical = up == down ? 0.0 : (up ? 0.35 : -0.35);
      return new Vec3(velocity.x + dx * scale, vertical, velocity.z + dz * scale);
   }

   private void tickCruise() {
      var player = f_11537.player;
      if (player == null || player.onGround() || !player.isAlive()) {
         resetCruise();
         return;
      }
      if (cruise == CruiseState.CORRECTED) {
         cruise = CruiseState.PAUSED;
         AiTesterUtils.m_6720("GrimGlide d2: сервер изменил позицию. Обычное планирование до приземления.");
         return;
      }
      if (cruise == CruiseState.PAUSED || f_11537.hasSingleplayerServer()) return;
      if (!player.isFallFlying() || player.isInWater() || player.isInLava() || f_11537.options.keyShift.isDown()) {
         resetCruise();
         return;
      }
      if (cruise == CruiseState.IDLE) cruise = CruiseState.ACTIVE;

      // Trade horizontal momentum for lift, then coast back to the horizon.
      // The two speed thresholds prevent oscillation around a single cutoff.
      double speed = player.getDeltaMovement().horizontalDistance();
      if (speed <= 0.55) {
         pullingUp = false;
      } else if (speed >= 1.20 || (speed >= 0.85 && f_11537.options.keyJump.isDown())) {
         pullingUp = true;
      }
      float target = pullingUp ? -34.0F : 0.0F;
      flightPitch += Math.clamp(target - flightPitch, -4.0F, 1.5F);

      // Use flight pitch only during the player tick. Mouse input and rendering
      // between ticks keep the user's view, and yaw always steers the flight.
      pitchOwner = player;
      viewPitch = player.getXRot();
      previousViewPitch = player.xRotO;
      player.setXRot(flightPitch);
   }

   public void m_5240(AhEvent3 var1) {
      if (isD2()) {
         restoreViewPitch();
         resetClassic();
         tickCruise();
         return;
      }
      resetCruise();
      if (this.f_14753 > 0) {
         this.f_14753--;
      }

      this.m_5236();
   }
}
