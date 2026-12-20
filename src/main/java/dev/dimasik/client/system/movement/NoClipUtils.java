package dev.dimasik.client.system.movement;


import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;

public final class NoClipUtils {
   public static final Set<BlockPos> f_30302 = ConcurrentHashMap.newKeySet();

   public static boolean m_8451(BlockPos var0) {
      // Asked for every block collision, the set is empty unless NoClip is working.
      return var0 != null && !f_30302.isEmpty() && f_30302.contains(var0);
   }

   private NoClipUtils() {
   }
}
