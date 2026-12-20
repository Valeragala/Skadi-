package dev.dimasik.client.system.bot.net;

import io.netty.handler.proxy.ProxyHandler;
import io.netty.handler.proxy.Socks5ProxyHandler;
import java.net.InetSocketAddress;
import java.util.Arrays;

public record BotProxy(BotProxy_Type type, String host, int port, String username, String password) {
   public static BotProxy parse(String var0) {
      if (var0 != null && !var0.isBlank()) {
         String s = var0.trim();
         if (s.contains("://")) {
            s = s.substring(s.indexOf("://") + 3);
         }

         String user = null;
         String pass = null;
         int atIdx = s.lastIndexOf(64);
         if (atIdx >= 0) {
            String userInfo = s.substring(0, atIdx);
            s = s.substring(atIdx + 1);
            int colon = userInfo.indexOf(58);
            if (colon >= 0) {
               user = userInfo.substring(0, colon);
               pass = userInfo.substring(colon + 1);
            } else {
               user = userInfo;
            }
         }

         String[] parts = s.split(":", -1);
         if (parts.length < 2) {
            throw new IllegalArgumentException("Invalid proxy address: " + var0);
         } else {
            int port;
            String host;
            if (parts.length >= 4 && user == null) {
               boolean part1IsPort = isPort(parts[1].trim());
               boolean part3IsPort = isPort(parts[parts.length - 1].trim());
               if (!part1IsPort && part3IsPort) {
                  user = parts[0].trim();
                  pass = parts[1].trim();
                  host = parts[2].replaceAll("[\\[\\]]", "").trim();
                  port = validatePort(Integer.parseInt(parts[3].trim()));
               } else {
                  host = parts[0].replaceAll("[\\[\\]]", "").trim();
                  port = validatePort(Integer.parseInt(parts[1].trim()));
                  user = parts[2].trim();
                  pass = String.join(":", Arrays.copyOfRange(parts, 3, parts.length)).trim();
               }
            } else if (parts.length == 3 && user == null) {
               host = parts[0].replaceAll("[\\[\\]]", "").trim();
               port = validatePort(Integer.parseInt(parts[1].trim()));
               user = parts[2].trim();
            } else {
               host = parts[0].replaceAll("[\\[\\]]", "").trim();
               port = validatePort(Integer.parseInt(parts[1].trim()));
            }

            return new BotProxy(BotProxy_Type.SOCKS5, host, port, user, pass);
         }
      } else {
         return null;
      }
   }

   private static boolean isPort(String s) {
      try {
         int p = Integer.parseInt(s);
         return p >= 1 && p <= 65535;
      } catch (Exception var2) {
         return false;
      }
   }

   public ProxyHandler createHandler() {
      InetSocketAddress inetsocketaddress = new InetSocketAddress(this.host, this.port);
      boolean flag = this.username != null && !this.username.isBlank();
      String s = this.password == null ? "" : this.password;
      return flag ? new Socks5ProxyHandler(inetsocketaddress, this.username, s) : new Socks5ProxyHandler(inetsocketaddress);
   }

   public static int validatePort(int var0) {
      if (var0 >= 1 && var0 <= 65535) {
         return var0;
      } else {
         throw new IllegalArgumentException("Invalid proxy port");
      }
   }
}
