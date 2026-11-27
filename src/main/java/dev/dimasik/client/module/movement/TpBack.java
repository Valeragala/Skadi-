package dev.dimasik.client.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.combat.CriticalsUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.combat.AimbotEvent2;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.movement.AirStuckEvent2;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;

public class TpBack extends Module {
   public int f_28181;
   public boolean f_28182;
   private boolean f_28183;
   private final ElapsedTimer f_28184 = new ElapsedTimer();
   private final AhEvent2<AntiServerSwapEvent> f_28185 = this::m_8048;
   private final AhEvent2<AhEvent3> f_28186 = this::m_8050;
   private final AhEvent2<AuraEvent2> f_28187 = this::m_8047;
   private final AhEvent2<AirStuckEvent2> f_28188 = this::m_8054;
   private final AhEvent2<AimbotEvent2> f_28189 = this::m_8051;
   private static final String f_28190 = "TpBack";
   private static final String f_28191 = "Возвращает назад после падения";
   private static final double f_28192 = 3.0;
   private static final float f_28193 = 0.5F;
   private static final double f_28194 = 300.0;

   @Override
   public void m_732() {
      this.m_8052();
      CriticalsUtils.m_5820(1.0F);
      this.m_8053();
      super.m_732();
   }

   private void m_8047(AuraEvent2 var1) {
      if (this.f_28183) {
         var1.m_7604(false);
      }

      if (this.f_28181 == 2) {
         var1.m_7604(false);
      }

      if (this.f_28181 == 1) {
         var1.m_7604(true);
      }
   }

   private void m_8048(AntiServerSwapEvent var1) {
      if (var1.m_5619() instanceof ClientboundLoginPacket
         || var1.m_5619() instanceof ClientboundDisconnectPacket
         || var1.m_5619() instanceof ClientboundRespawnPacket) {
         this.m_8052();
         CriticalsUtils.m_5820(1.0F);
         this.m_8053();
      }

      if (var1.m_5619() instanceof ClientboundPlayerPositionPacket && this.f_28183) {
         this.f_28181 = 2;
         this.f_28183 = false;
      }
   }

   public TpBack() {
      super(f_28190, f_28191, Category.MOVEMENT);
   }

   private void m_8049() {
      if (f_11537.options != null && f_11537.gui.screen() == null) {
         f_11537.options.keyUp.setDown(true);
         f_11537.options.keyJump.setDown(true);
      }
   }

   @Override
   public void m_778() {
      this.m_8052();
      this.m_8049();
   }

   private void m_8050(AhEvent3 var1) {
      if (f_11537.player != null) {
         this.m_8049();
         this.f_28182 = f_11537.player.fallDistance > f_28192;
         if (this.f_28181 == 2) {
            CriticalsUtils.m_5820(f_28193);
         } else if (this.f_28181 <= 1) {
            CriticalsUtils.m_5820(1.0F);
         }

         if (this.f_28181 > 0) {
            this.f_28181--;
         }

         if (this.f_28184.m_4458(f_28194)) {
            this.f_28183 = false;
            this.f_28181 = 0;
         }
      }
   }

   private void m_8051(AimbotEvent2 var1) {
      if (var1.m_7532() instanceof ServerboundMovePlayerPacket var2 && this.f_28182 && var2.isOnGround() && this.f_28181 == 0) {
         AimbotUtils.m_1293(new StatusOnly(true, false));
         this.f_28184.m_4459();
         this.f_28183 = true;
      }
   }

   public void m_8052() {
      this.f_28181 = 0;
      this.f_28182 = false;
      this.f_28183 = false;
   }

   private void m_8053() {
      if (f_11537.options != null && f_11537.getWindow() != null) {
         f_11537.options.keyUp.setDown(InputConstants.isKeyDown(f_11537.getWindow(), f_11537.options.keyUp.key.getValue()));
         f_11537.options.keyJump.setDown(InputConstants.isKeyDown(f_11537.getWindow(), f_11537.options.keyJump.key.getValue()));
      }
   }

   private void m_8054(AirStuckEvent2 var1) {
      this.m_8049();
   }
}
