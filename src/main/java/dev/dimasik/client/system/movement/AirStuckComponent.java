package dev.dimasik.client.system.movement;

import dev.dimasik.client.module.misc.SwapSettings;
import dev.dimasik.client.system.combat.AutoTotemComponent;
import dev.dimasik.client.system.core.MinecraftContext;

import dev.dimasik.client.system.aura.AuraUtils5;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.DimasikClient;
import lombok.Generated;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;

public class AirStuckComponent implements MinecraftContext {
   private static Object f_4507;
   private final AutoTotemComponent f_4508 = new AutoTotemComponent();
   private AirStuckComponent.Class_079opm3QvbaunWwN f_4509 = AirStuckComponent.Class_079opm3QvbaunWwN.ACTIVE;

   public AirStuckComponent.Class_8xzBZ83gOSc56UI6 m_1901(Runnable var1, boolean var2) {
      return this.m_1902(var1, DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5153().m_8768().intValue());
   }

   public AirStuckComponent.Class_8xzBZ83gOSc56UI6 m_1902(Runnable var1, int var2) {
      if (m_1906()) {
         return AirStuckComponent.Class_8xzBZ83gOSc56UI6.WAIT;
      }

      KeyMapping[] var3 = new KeyMapping[]{
         f_11537.options.keyUp, f_11537.options.keyDown, f_11537.options.keyLeft, f_11537.options.keyRight, f_11537.options.keyJump, f_11537.options.keySprint
      };
      boolean stop = SwapSettings.shouldStopMovement();
      boolean immediate = SwapSettings.isImmediate();
      if (stop) {
         for (KeyMapping var7 : var3) {
            var7.setDown(false);
         }

         DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5158(true);
      }

      if (!AuraUtils5.m_4256()) {
         if (this.f_4509 == AirStuckComponent.Class_079opm3QvbaunWwN.ACTIVE) {
            var1.run();
            this.f_4508.m_7442();
            this.f_4509 = AirStuckComponent.Class_079opm3QvbaunWwN.WAIT;
         }

         if (immediate || var2 <= 0 || this.f_4508.m_7443(var2 - 1)) {
            DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5158(false);
            if (f_11537.gui.screen() == null) {
               f_11537.player.connection.send(new ServerboundContainerClosePacket(0));

               if (stop) {
                  for (KeyMapping var12 : var3) {
                     boolean var8 = InputConstants.isKeyDown(f_11537.getWindow(), var12.key.getValue());
                     var12.setDown(var8);
                  }
               }
            }

            this.f_4509 = AirStuckComponent.Class_079opm3QvbaunWwN.ACTIVE;
            return AirStuckComponent.Class_8xzBZ83gOSc56UI6.SUCCESS;
         }
      } else {
         this.f_4508.m_7442();
      }

      return AirStuckComponent.Class_8xzBZ83gOSc56UI6.WAIT;
   }

   @Generated
   public AirStuckComponent.Class_079opm3QvbaunWwN m_1903() {
      return this.f_4509;
   }

   public static synchronized boolean m_1904(Object var0) {
      if (var0 == null) {
         return false;
      }

      if (f_4507 == null) {
         f_4507 = var0;
      }

      return f_4507 == var0;
   }

   public static synchronized void m_1905(Object var0) {
      if (f_4507 == var0) {
         f_4507 = null;
      }
   }

   private static synchronized boolean m_1906() {
      return f_4507 != null;
   }

   public void m_1907() {
      this.f_4509 = AirStuckComponent.Class_079opm3QvbaunWwN.ACTIVE;
   }

   public enum Class_079opm3QvbaunWwN {
      WAIT,
      ACTIVE;
   }

   public enum Class_8xzBZ83gOSc56UI6 {
      ERROR,
      SUCCESS,
      WAIT;
   }
}
