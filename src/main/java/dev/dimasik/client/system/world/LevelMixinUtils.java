package dev.dimasik.client.system.world;


import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.render.Ambience;
import dev.dimasik.client.module.render.Rain;
import lombok.Generated;

public final class LevelMixinUtils {
   private static final String f_25997 = "This is a utility class and cannot be instantiated";

   public static boolean m_7705() {
      if (DimasikClient.m_9057() == null) {
         return false;
      }

      Ambience var0 = DimasikClient.m_9057().m_9049().m_2801().m_3511();
      return Rain.m_6679() || m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP.RAIN) || var0 != null && var0.m_3012();
   }

   @Generated
   private LevelMixinUtils() {
      throw new UnsupportedOperationException(f_25997);
   }

   public static boolean m_7706(LivingEntityMixinEvent3.QfQnMomAbf3hjvZP var0) {
      if (DimasikClient.m_9057() != null && DimasikClient.m_9057().m_9051() != null) {
         LivingEntityMixinEvent3 var1 = new LivingEntityMixinEvent3(var0);
         DimasikClient.m_9057().m_9051().m_9708(var1);
         return var1.m_1581();
      } else {
         return false;
      }
   }
}
