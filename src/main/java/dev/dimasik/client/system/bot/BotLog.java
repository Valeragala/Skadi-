package dev.dimasik.client.system.bot;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Журнал бот-системы: перенесён из Brokke ({@code brokke.cc.util.Log}) один в один,
 * только имя логгера стало «Skadi».
 *
 * <p>{@link #swallow(Throwable)} глушит повторяющиеся ошибки: первая попадает в лог
 * предупреждением, дальше — только на степенях двойки и только в debug.
 */
public final class BotLog {
   private static final Logger LOGGER = LoggerFactory.getLogger("Skadi");
   private static final Map<String, AtomicLong> SWALLOWED = new ConcurrentHashMap<>();

   private BotLog() {
   }

   public static Logger get() {
      return LOGGER;
   }

   public static void info(String message, Object... args) {
      LOGGER.info(message, args);
   }

   public static void warn(String message, Object... args) {
      LOGGER.warn(message, args);
   }

   public static void error(String message, Throwable throwable) {
      LOGGER.error(message, throwable);
   }

   public static void error(Throwable throwable) {
      LOGGER.error("[{}] {}", callSite(), String.valueOf(throwable), throwable);
   }

   public static void swallow(Throwable throwable) {
      String site = callSite();
      long count = SWALLOWED.computeIfAbsent(site, key -> new AtomicLong()).incrementAndGet();
      if (count == 1L) {
         LOGGER.warn("[{}] suppressed: {}", site, String.valueOf(throwable), throwable);
      } else if (LOGGER.isDebugEnabled() && Long.bitCount(count) == 1) {
         LOGGER.debug("[{}] suppressed x{}: {}", site, count, String.valueOf(throwable));
      }
   }

   private static String callSite() {
      StackTraceElement[] stack = Thread.currentThread().getStackTrace();

      for (int i = 1; i < stack.length; i++) {
         StackTraceElement element = stack[i];
         String className = element.getClassName();
         if (!className.equals(BotLog.class.getName()) && !className.startsWith("java.lang.Thread")) {
            String simple = className.substring(className.lastIndexOf(46) + 1);
            return simple + ":" + element.getLineNumber();
         }
      }

      return "unknown";
   }
}
