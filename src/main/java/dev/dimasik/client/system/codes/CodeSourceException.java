package dev.dimasik.client.system.codes;

import java.time.Duration;

/** Ошибка источника. Несёт паузу, которую просит сам сервис (HTTP 429 Retry-After). */
public class CodeSourceException extends Exception {
   private final Duration retryAfter;
   private final boolean rateLimited;

   public CodeSourceException(String message) {
      this(message, null, null, false);
   }

   public CodeSourceException(String message, Throwable cause) {
      this(message, cause, null, false);
   }

   public CodeSourceException(String message, Throwable cause, Duration retryAfter, boolean rateLimited) {
      super(message, cause);
      this.retryAfter = retryAfter;
      this.rateLimited = rateLimited;
   }

   public static CodeSourceException rateLimited(String message, Duration retryAfter) {
      return new CodeSourceException(message, null, retryAfter, true);
   }

   /** Пауза, которую запросил сервис, или {@code null}, если её не было. */
   public Duration retryAfter() {
      return this.retryAfter;
   }

   public boolean rateLimited() {
      return this.rateLimited;
   }
}
