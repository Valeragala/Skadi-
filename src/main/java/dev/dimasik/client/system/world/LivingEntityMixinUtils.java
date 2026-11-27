package dev.dimasik.client.system.world;


import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import dev.dimasik.client.DimasikClient;
import lombok.Generated;

public final class LivingEntityMixinUtils {
   private static final String f_15484 = "This is a utility class and cannot be instantiated";

   @Generated
   private LivingEntityMixinUtils() {
      throw new UnsupportedOperationException(f_15484);
   }

   public static ProtocolVersion m_5424() {
      return DimasikClient.m_9057().m_9049().m_2806().m_4507() ? ViaFabricPlus.getImpl().getTargetVersion() : null;
   }
}
