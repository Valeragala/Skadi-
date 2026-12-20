package dev.dimasik.client.module.misc;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps PvP Sell from searching the auction forever: a lot that could not be sold is retried
 * less and less often, and several failures in a row pause selling altogether.
 */
public final class PvPSellGuard {
   private static final long[] ITEM_RETRY_MS = {60_000L, 300_000L, 900_000L};
   private static final long[] PAUSE_MS = {30_000L, 60_000L, 120_000L, 300_000L};
   private static final int STREAK_LIMIT = 4;
   private final Map<String, Failure> failures = new HashMap<>();
   private int streak;
   private int pauses;
   private long pausedUntil;

   public boolean skips(String key, long now) {
      Failure failure = this.failures.get(key);
      return failure != null && now < failure.retryAt;
   }

   public boolean paused(long now) {
      return now < this.pausedUntil;
   }

   /** This lot could not be sold. Returns the length of the pause this started, or 0. */
   public long failed(String key, long now) {
      Failure previous = this.failures.get(key);
      int count = previous == null ? 1 : previous.count + 1;
      this.failures.put(key, new Failure(count, now + ITEM_RETRY_MS[Math.min(count, ITEM_RETRY_MS.length) - 1]));
      return this.aborted(now);
   }

   /** An attempt broke off through no fault of the lot. Returns the length of the pause this started, or 0. */
   public long aborted(long now) {
      if (++this.streak < STREAK_LIMIT) return 0L;
      // One more failure after a pause starts the next, longer one.
      this.streak = STREAK_LIMIT - 1;
      long pause = PAUSE_MS[Math.min(this.pauses++, PAUSE_MS.length - 1)];
      this.pausedUntil = now + pause;
      return pause;
   }

   public void listed(String key) {
      this.failures.remove(key);
      this.recovered();
   }

   /** A listing or a sale went through, so selling works again. */
   public void recovered() {
      this.streak = 0;
      this.pauses = 0;
      this.pausedUntil = 0L;
   }

   public void reset() {
      this.failures.clear();
      this.recovered();
   }

   private record Failure(int count, long retryAt) {}
}
