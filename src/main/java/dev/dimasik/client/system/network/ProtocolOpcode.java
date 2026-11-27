package dev.dimasik.client.system.network;


public enum ProtocolOpcode {
   Handshake,
   Frame,
   Close,
   Ping,
   Pong;

   private static final ProtocolOpcode[] f_506 = values();

   public static ProtocolOpcode m_852(int var0) {
      return f_506[var0];
   }
}
