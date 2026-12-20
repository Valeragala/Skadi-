package dev.dimasik.client.system.bot.util;

import net.minecraft.client.Minecraft;

/** Таймер модулей ботов: перенесён из Brokke ({@code brokke.cc.utils.math.Timer}). */
public class BotTimer {
   private static final Minecraft mc = Minecraft.getInstance();
   private long startTime = System.currentTimeMillis();
   private long millis;

   public BotTimer() {
      this.reset();
   }

   public static BotTimer create() {
      return new BotTimer();
   }

   public boolean finished(long delay) {
      return System.currentTimeMillis() - delay >= this.millis;
   }

   public void reset() {
      this.millis = System.currentTimeMillis();
   }

   public long getElapsedTime() {
      return System.currentTimeMillis() - this.millis;
   }

   public double deltaTime() {
      return mc.getFps() > 0 ? 1.0 / mc.getFps() : 1.0;
   }

   public boolean every(long ms) {
      boolean passed = this.getMillis(System.nanoTime() - this.millis) >= ms;
      if (passed) {
         this.reset();
      }

      return passed;
   }

   public boolean passed(long time) {
      return System.currentTimeMillis() - this.startTime > time;
   }

   public long getMillis(long time) {
      return time / 1000000L;
   }

   public long getTime() {
      return System.currentTimeMillis() - this.startTime;
   }

   public void setTime(long time) {
      this.startTime = time;
   }

   public long getMillis() {
      return this.millis;
   }

   public void setMillis(long millis) {
      this.millis = millis;
   }

   public long getStartTime() {
      return this.startTime;
   }

   public void setStartTime(long startTime) {
      this.startTime = startTime;
   }
}
