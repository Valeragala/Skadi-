package dev.dimasik.client.system.basefinder;

import com.mojang.logging.LogUtils;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;

/** Serialized file operations keep a menu refresh behind outstanding writes, away from the render thread. */
public final class BaseReports {
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
   private static final Pattern LINE = Pattern.compile(
      "^\\[([^]]+)]\\s*\\[(?:Анархия\\s*)?(\\d+|N/A)]\\s*([^:]+):\\s*(.*?)\\s*\\|\\s*X:\\s*(-?\\d+)[,\\s]+Y:\\s*(-?\\d+)[,\\s]+Z:\\s*(-?\\d+)");
   private static final Pattern LITE = Pattern.compile("basefinder_lite(\\d{1,3})\\.txt");
   private static final ExecutorService IO = Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().name("BaseFinder reports").factory());
   private final Path directory = FabricLoader.getInstance().getConfigDir().resolve("dimasik/basefinder");
   private final List<Finding> top = new ArrayList<>();
   private volatile boolean failed;

   public record Finding(String time, int anarchy, String type, String name, BlockPos pos, int tier) {
      public String coords() {
         return pos.getX() + " " + pos.getY() + " " + pos.getZ();
      }

      String line() {
         return "[" + time + "] [Анархия " + (anarchy > 0 ? anarchy : "N/A") + "] " + type + ": " + name
            + " | X: " + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ();
      }
   }

   public record Report(Path file, String name, long bytes, long modified, int anarchy) {}

   public static String time() {
      return TIME.format(LocalDateTime.now());
   }

   public void clearCycle() {
      top.clear();
   }

   public boolean takeError() {
      if (!failed) return false;
      failed = false;
      return true;
   }

   public void save(List<Finding> batch, boolean inFlight) {
      if (batch.isEmpty()) return;
      if (inFlight) {
         for (Finding hit : batch) if (hit.tier >= 85) top.add(hit);
      }
      int an = batch.getFirst().anarchy;
      Path file = directory.resolve("basefinder_lite" + (an > 0 ? an : "") + ".txt");
      List<Finding> snapshot = List.copyOf(batch);
      IO.execute(() -> {
         try {
            Files.createDirectories(directory);
            boolean header = !Files.exists(file) || Files.size(file) == 0;
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
               if (header) writer.write("=== BASE FINDER - ОТЧЕТ О НАХОДКАХ ===\n");
               for (Finding hit : snapshot) {
                  writer.write(hit.line());
                  writer.newLine();
               }
            }
         } catch (IOException e) {
            failed = true;
            LogUtils.getLogger().warn("Cannot append BaseFinder report {}", file, e);
         }
      });
   }

   public void finishCycle() {
      if (top.isEmpty()) return;
      var snapshot = new ArrayList<>(top);
      top.clear();
      IO.execute(() -> {
         snapshot.sort(Comparator.comparingInt(Finding::anarchy).thenComparing(Comparator.comparingInt(Finding::tier).reversed())
            .thenComparing(Finding::time));
         try {
            Files.createDirectories(directory);
            int index = 1;
            Path file;
            do {
               file = directory.resolve("basefinder_result" + index++ + ".txt");
            } while (Files.exists(file));
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardOpenOption.CREATE_NEW)) {
               writer.write("=== BASE FINDER - ИТОГОВЫЙ РЕЗУЛЬТАТ ОБЛЕТА ===\nВсего найдено топовых находок: " + snapshot.size() + "\n");
               int previous = Integer.MIN_VALUE;
               for (Finding hit : snapshot) {
                  if (previous != hit.anarchy) {
                     previous = hit.anarchy;
                     writer.write(previous > 0 ? "--- АНАРХИЯ #" + previous + " ---\n" : "--- ОБЩИЙ ---\n");
                  }
                  writer.write(hit.line());
                  writer.newLine();
               }
            }
         } catch (IOException e) {
            failed = true;
            LogUtils.getLogger().warn("Cannot write BaseFinder flight results", e);
         }
      });
   }

   public CompletableFuture<List<Report>> files() {
      return CompletableFuture.supplyAsync(() -> {
         var reports = new ArrayList<Report>();
         try {
            Files.createDirectories(directory);
            try (var paths = Files.newDirectoryStream(directory, "*.txt")) {
               for (Path path : paths) {
                  if (!Files.isRegularFile(path)) continue;
                  String filename = path.getFileName().toString();
                  Matcher match = LITE.matcher(filename);
                  int an = match.matches() ? Integer.parseInt(match.group(1)) : Integer.MAX_VALUE;
                  String name = filename.substring(0, filename.length() - 4)
                     .replace("basefinder_result", "Результат облёта №").replace("basefinder_lite", "Общий отчёт");
                  if (an != Integer.MAX_VALUE) name = "Анархия №" + an;
                  reports.add(new Report(path, name, Files.size(path), Files.getLastModifiedTime(path).toMillis(), an));
               }
            }
         } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
         }
         reports.sort(Comparator.comparingInt(Report::anarchy).thenComparing(Comparator.comparingLong(Report::modified).reversed()));
         return List.copyOf(reports);
      }, IO);
   }

   static Finding parse(String line) {
      Matcher m = LINE.matcher(line);
      if (!m.find()) return null;
      try {
         int an = m.group(2).equals("N/A") ? -1 : Integer.parseInt(m.group(2));
         BlockPos pos = new BlockPos(Integer.parseInt(m.group(5)), Integer.parseInt(m.group(6)), Integer.parseInt(m.group(7)));
         return new Finding(m.group(1), an, m.group(3), m.group(4), pos, 0);
      } catch (NumberFormatException ignored) {
         return null;
      }
   }

   public static final int PAGE_SIZE = 1000;

   public CompletableFuture<List<Finding>> read(Report report, String query, int page) {
      return CompletableFuture.supplyAsync(() -> {
         try (var lines = Files.lines(report.file)) {
            return lines.map(BaseReports::parse).filter(hit -> hit != null && (query.isEmpty()
               || (hit.name + " " + hit.coords() + " " + hit.type + " " + hit.time + " " + hit.anarchy).toLowerCase(Locale.ROOT).contains(query)))
               .skip((long)page * PAGE_SIZE).limit(PAGE_SIZE + 1).toList();
         } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
         }
      }, IO);
   }
}
