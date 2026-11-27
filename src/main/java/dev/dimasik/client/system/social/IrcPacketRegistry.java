package dev.dimasik.client.system.social;


import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public interface IrcPacketRegistry {
   Map<Class<? extends IrcDataPacket>, IrcPacketListener> f_28046 = new ConcurrentHashMap<>();

   default void m_7997(String... var1) {
      IrcPacketListener var2 = f_28046.get(this.getClass());
      if (var2 != null) {
         var2.m_4111(var1);
      }
   }

   static <T extends IrcDataPacket> void m_7998(Class<T> var0, IrcPacketListener var1) {
      f_28046.put(var0, var1);
   }
}
