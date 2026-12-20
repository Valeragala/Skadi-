package dev.dimasik.client.system.bot.util;

import java.util.Locale;

/**
 * Текстовые помощники бот-системы: перенесены из Brokke (статические методы
 * {@code brokke.cc.core.module.impl.misc.AutoCase}), чтобы модули ботов не тянули за
 * собой весь модуль AutoCase главного клиента.
 */
public final class BotText {
   private BotText() {
   }

   /** Убирает коды цвета §x из строки чата. */
   public static String stripFormatting(String s) {
      if (s == null || s.isEmpty()) {
         return "";
      }

      StringBuilder out = new StringBuilder(s.length());

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         if (c == 167) {
            i++;
         } else {
            out.append(c);
         }
      }

      return out.toString();
   }

   /** Цена с разделителями разрядов, как в чате Brokke ({@code ChatHelper.formatPrice}). */
   public static String formatPrice(long price) {
      return String.format(Locale.GERMANY, "%,d", price);
   }

   /** Все цифры строки как одно число; -1, если цифр нет. */
   public static long parseDigits(String raw) {
      if (raw == null) {
         return -1L;
      }

      long value = 0L;
      boolean has = false;

      for (int i = 0; i < raw.length(); i++) {
         char c = raw.charAt(i);
         if (c >= '0' && c <= '9') {
            value = value * 10L + (c - '0');
            has = true;
         }
      }

      return has ? value : -1L;
   }
}
