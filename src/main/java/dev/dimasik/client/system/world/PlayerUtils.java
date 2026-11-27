package dev.dimasik.client.system.world;

import dev.dimasik.client.system.core.MinecraftContext;

import java.util.UUID;
import lombok.Generated;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class PlayerUtils implements MinecraftContext {
   private static final String f_164 = "This is a utility class and cannot be instantiated";

   public static int m_683(UUID var0) {
      ClientPacketListener var1 = f_11537.getConnection();
      if (var1 == null) {
         return -1;
      }

      PlayerInfo var2 = var1.getPlayerInfo(var0);
      return var2 == null ? -1 : var2.getLatency();
   }

   @Generated
   private PlayerUtils() {
      throw new UnsupportedOperationException(f_164);
   }
}
