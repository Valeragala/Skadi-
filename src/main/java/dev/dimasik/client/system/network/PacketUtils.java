package dev.dimasik.client.system.network;

import dev.dimasik.client.system.core.CustomBase;
import dev.dimasik.client.system.social.IrcPacket;
import dev.dimasik.client.system.social.IrcSession;

import lombok.Generated;

public final class PacketUtils {
   @Generated
   private PacketUtils() {
      throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
   }

   public static void m_3889(Object var0) {
      if (!(var0 instanceof IrcPacket) && !(var0 instanceof CustomBase)) {
         System.out.println("Cannot send not packet!");
      } else {
         IrcSession.m_9320().m_9322().m_5922().writeAndFlush(var0);
      }
   }
}
