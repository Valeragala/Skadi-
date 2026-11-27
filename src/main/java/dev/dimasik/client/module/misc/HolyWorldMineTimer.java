package dev.dimasik.client.module.misc;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

final class HolyWorldMineTimer {
   private static final long SCAN_INTERVAL_MS = 250L;
   private static final int TEXT_FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.MULTILINE;
   private static final Pattern NEXT_MINE = Pattern.compile("Следующая\\s+шахта\\s*:\\s*([^\\r\\n]*)", TEXT_FLAGS);
   private static final Pattern TIME = Pattern.compile(
      "(?:^\\s*|осталось\\s*:\\s*)(?:(\\d{1,4})\\s*мин\\.?\\s*)?(\\d{1,2})\\s*сек\\.?(?=\\s|$)", TEXT_FLAGS);

   private long scanAt = Long.MIN_VALUE;
   private long resetAt;
   private long duration;
   private Reading lastReading;

   Countdown update(ClientLevel level, Vec3 playerPosition) {
      long now = Util.getMillis();
      if (now >= this.scanAt) {
         this.scanAt = now + SCAN_INTERVAL_MS;
         Reading reading = readMine(level, playerPosition);
         if (reading != null && !reading.equals(this.lastReading)) {
            long remaining = reading.seconds() * 1_000L;
            if (this.lastReading == null || !reading.type().equals(this.lastReading.type()) || reading.seconds() > this.lastReading.seconds()) {
               this.duration = remaining;
            }
            this.lastReading = reading;
            this.resetAt = now + remaining;
         }
      }

      long remaining = this.resetAt - now;
      if (this.lastReading == null || remaining <= 0L) {
         return null;
      }
      return new Countdown(this.lastReading.type(), (remaining + 999L) / 1_000L, Math.min(1.0F, (float) remaining / this.duration));
   }

   void clear() {
      this.scanAt = Long.MIN_VALUE;
      this.resetAt = 0L;
      this.duration = 0L;
      this.lastReading = null;
   }

   private static Reading readMine(ClientLevel level, Vec3 playerPosition) {
      List<HologramLine> lines = new ArrayList<>();
      for (var entity : level.entitiesForRendering()) {
         if (!(entity instanceof ArmorStand stand)) {
            continue;
         }
         Component name = stand.getCustomName();
         if (name == null) {
            continue;
         }
         String text = ChatFormatting.stripFormatting(name.getString()).replace('\u00a0', ' ').replace('\u202f', ' ').strip();
         lines.add(new HologramLine(stand.position(), text));
      }

      Reading nearest = null;
      double nearestDistance = Double.POSITIVE_INFINITY;
      for (HologramLine line : lines) {
         double distance = line.position().distanceToSqr(playerPosition);
         var label = NEXT_MINE.matcher(line.text());
         if (distance < nearestDistance && label.find()) {
            Reading reading = readHologram(line.position(), readType(label.group(1)), lines);
            if (reading != null) {
               nearest = reading;
               nearestDistance = distance;
            }
         }
      }
      return nearest;
   }

   private static Reading readHologram(Vec3 labelPosition, String inlineType, List<HologramLine> lines) {
      String type = inlineType;
      int seconds = -1;
      double typeDistance = Double.POSITIVE_INFINITY;
      double timeDistance = Double.POSITIVE_INFINITY;
      for (HologramLine line : lines) {
         Vec3 offset = line.position().subtract(labelPosition);
         if (offset.horizontalDistanceSqr() > 0.5 * 0.5) {
            continue;
         }
         double distance = offset.lengthSqr();
         if (offset.y >= 0.0 && offset.y <= 4.0 && distance < timeDistance) {
            int time = readSeconds(line.text());
            if (time >= 0) {
               seconds = time;
               timeDistance = distance;
            }
         }
         if (inlineType == null && offset.y < 0.0 && offset.y >= -1.0 && distance < typeDistance) {
            type = readType(line.text());
            typeDistance = distance;
         }
      }
      return type == null || seconds < 0 ? null : new Reading(type, seconds);
   }

   private static String readType(String text) {
      String type = text.strip();
      return !type.isEmpty() && Character.isLetter(type.codePointAt(0)) && !type.contains(":") ? type : null;
   }

   private static int readSeconds(String text) {
      var timer = TIME.matcher(text);
      if (!timer.find()) {
         return -1;
      }
      int minutes = timer.group(1) == null ? 0 : Integer.parseInt(timer.group(1));
      return minutes * 60 + Integer.parseInt(timer.group(2));
   }

   record Countdown(String type, long seconds, float progress) {
      Component title() {
         long minutes = this.seconds / 60L;
         String time = (minutes > 0L ? minutes + " мин. " : "") + this.seconds % 60L + " сек.";
         return Component.literal("Следующая шахта: ")
            .append(Component.literal(this.type).withStyle(ChatFormatting.LIGHT_PURPLE))
            .append(" - ")
            .append(Component.literal(time).withStyle(ChatFormatting.YELLOW));
      }
   }

   private record HologramLine(Vec3 position, String text) {
   }

   private record Reading(String type, int seconds) {
   }
}
