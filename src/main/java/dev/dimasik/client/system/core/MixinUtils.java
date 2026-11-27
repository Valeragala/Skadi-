package dev.dimasik.client.system.core;

import dev.dimasik.client.system.combat.GhostHitAccess;
import dev.dimasik.client.system.combat.TargetUtils;
import dev.dimasik.client.system.graphics.ShaderComponent2;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.Party;
import dev.dimasik.client.module.render.Ambience;
import dev.dimasik.client.module.render.Atmosphere;
import dev.dimasik.client.module.render.CubeField;
import dev.dimasik.client.module.render.MotionBlur;

public final class MixinUtils {
   public static void m_3892() {
      TargetUtils.m_9271();
      ShaderComponent2.m_1844();
      if (DimasikClient.m_9057() != null && DimasikClient.m_9057().m_9049() != null && DimasikClient.m_9057().m_9049().m_2801() != null) {
         Atmosphere var0 = DimasikClient.m_9057().m_9049().m_2801().m_3485();
         if (var0 != null) {
            var0.m_9235();
         }

         MotionBlur var1 = DimasikClient.m_9057().m_9049().m_2801().m_3526();
         if (var1 != null) {
            var1.m_1358();
         }

         CubeField var2 = DimasikClient.m_9057().m_9049().m_2801().m_3515();
         if (var2 != null) {
            var2.m_8350();
         }

         Party var3 = DimasikClient.m_9057().m_9049().m_2801().m_3573();
         if (var3 != null) {
            var3.m_2086();
         }

         Ambience var4 = DimasikClient.m_9057().m_9049().m_2801().m_3511();
         if (var4 != null) {
            var4.m_3081();
         }
      }
   }

   public static void m_3893() {
      TargetUtils.m_9270();
      ShaderComponent2.m_1855();
      GhostHitAccess.m_885().m_883();
   }

   private MixinUtils() {
   }

   public static void m_3894() {
      m_3892();
      GhostHitAccess.m_885().close();
   }
}
