package dev.dimasik.client.system.aura;

import java.util.Objects;

/** Tracks one accepted block action until a normal movement boundary. */
public final class WallHitV3 {
   public enum Phase { PREPARE, WAIT, READY }

   private Object player;
   private Object connection;
   private Object level;
   private Object target;
   private Object block;
   private int preparedTick;
   private long boundary;
   private int lastAttemptTick;
   private boolean attempted;
   private boolean pending;

   public boolean hasPending() {
      return this.pending;
   }

   public Phase phase(Object player, Object connection, Object level, Object target, Object block,
         int tick, long boundary) {
      boolean same = this.pending && this.player == player && this.connection == connection
         && this.level == level && this.target == target && Objects.equals(this.block, block);
      long age = (long) tick - this.preparedTick;
      if (same && age >= 0 && age <= 1) {
         return boundary > this.boundary ? Phase.READY : Phase.WAIT;
      }
      this.clear();
      return this.attempted && this.lastAttemptTick == tick ? Phase.WAIT : Phase.PREPARE;
   }

   public void attempted(int tick) {
      this.attempted = true;
      this.lastAttemptTick = tick;
   }

   public void arm(Object player, Object connection, Object level, Object target, Object block,
         int tick, long boundary) {
      this.player = player;
      this.connection = connection;
      this.level = level;
      this.target = target;
      this.block = block;
      this.preparedTick = tick;
      this.boundary = boundary;
      this.pending = true;
   }

   public void clear() {
      this.pending = false;
      this.player = null;
      this.connection = null;
      this.level = null;
      this.target = null;
      this.block = null;
   }

   public void reset() {
      this.clear();
      this.attempted = false;
   }
}
