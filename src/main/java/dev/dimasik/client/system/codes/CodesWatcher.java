package dev.dimasik.client.system.codes;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Фоновый опрос канала. Весь сетевой код и OCR живут в этом потоке, а наружу уходят
 * только готовые коды и строки состояния — отправку команды делает главный поток клиента.
 *
 * <p>Поток демонский и останавливается при выключении модуля. Интервал никогда не
 * меньше трёх секунд, при ошибках растёт по экспоненте, а HTTP 429 уважает Retry-After.
 */
public final class CodesWatcher implements AutoCloseable {
   /** Минимальный интервал опроса: ниже не опускаемся ни настройкой, ни таймером слива. */
   public static final long MIN_INTERVAL_MILLIS = 3_000L;
   private static final long MAX_BACKOFF_MILLIS = 300_000L;
   private static final long RATE_LIMIT_MILLIS = 60_000L;
   private static final long IDLE_MILLIS = 30_000L;
   private static final int MAX_PHOTOS_PER_POST = 3;
   private static final int MAX_FAILURE_STEPS = 5;

   /** Что слушатель получает из фонового потока. */
   public interface Listener {
      void onCodes(List<CodeAnnouncement> codes);

      void onStatus(String message, boolean error);

      void onDrop(Instant dropAt);
   }

   /**
    * Настройки опроса, снимаются с модуля перед каждым циклом.
    *
    * @param intervalMillis     обычный интервал
    * @param fastIntervalMillis интервал, пока идёт анонсированный слив
    * @param ocr                разбирать картинки
    * @param language           язык tessdata
    * @param minConfidence      порог уверенности OCR
    */
   public record Settings(long intervalMillis, long fastIntervalMillis, boolean ocr, String language, float minConfidence) {
      public Settings {
         intervalMillis = Math.max(MIN_INTERVAL_MILLIS, intervalMillis);
         fastIntervalMillis = Math.clamp(fastIntervalMillis, MIN_INTERVAL_MILLIS, intervalMillis);
         language = language == null || language.isBlank() ? "eng" : language.strip();
         minConfidence = Math.clamp(minConfidence, 0.0F, 100.0F);
      }
   }

   private final CodeSource source;
   private final CodeHistory history;
   private final CodeOcr ocr;
   private final Supplier<CodeProfile> profile;
   private final Supplier<Settings> settings;
   private final Listener listener;
   private final Object sleepLock = new Object();

   private volatile Thread worker;
   private volatile boolean running;
   private volatile Instant dropAt;
   private int failures;

   public CodesWatcher(CodeSource source, CodeHistory history, CodeOcr ocr,
         Supplier<CodeProfile> profile, Supplier<Settings> settings, Listener listener) {
      this.source = source;
      this.history = history;
      this.ocr = ocr;
      this.profile = profile;
      this.settings = settings;
      this.listener = listener;
   }

   public boolean isRunning() {
      return this.running;
   }

   /** Момент обещанного слива кода или {@code null}. */
   public Instant dropAt() {
      return this.dropAt;
   }

   public synchronized void start() {
      if (this.running) {
         return;
      }
      this.running = true;
      this.failures = 0;
      Thread thread = new Thread(this::run, "Skadi-CodesFarm");
      thread.setDaemon(true);
      thread.setPriority(Thread.MIN_PRIORITY + 1);
      this.worker = thread;
      thread.start();
   }

   /** Останавливает опрос, не блокируя вызывающий поток. */
   public synchronized void stop() {
      this.running = false;
      this.dropAt = null;
      Thread thread = this.worker;
      this.worker = null;
      synchronized (this.sleepLock) {
         this.sleepLock.notifyAll();
      }
      if (thread != null) {
         thread.interrupt();
      }
   }

   /** Будит поток для внеочередного опроса. */
   public void pollNow() {
      synchronized (this.sleepLock) {
         this.sleepLock.notifyAll();
      }
   }

   @Override
   public void close() {
      this.stop();
      try {
         this.source.close();
      } catch (Exception ignored) {
         // Источник закрывается best-effort.
      }
      this.ocr.close();
   }

   private void run() {
      while (this.running) {
         long delay;
         try {
            delay = this.pollOnce();
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return;
         } catch (Throwable unexpected) {
            this.failures++;
            this.listener.onStatus("Сбой опроса: " + describe(unexpected), true);
            delay = this.backoff();
         }
         if (!this.running) {
            return;
         }
         this.sleep(delay);
      }
   }

   private long pollOnce() throws InterruptedException {
      Settings current = this.settings.get();
      this.ocr.setLanguage(current.language());
      this.ocr.setMinConfidence(current.minConfidence());
      CodeProfile active = this.profile.get();
      if (active == null || !active.hasChannel()) {
         this.listener.onStatus("Канал не задан: впиши юзернейм канала в настройках или в profiles.json", true);
         return IDLE_MILLIS;
      }

      List<ChannelPost> posts;
      try {
         posts = this.source.poll(active.channel());
      } catch (CodeSourceException failed) {
         if (failed.rateLimited()) {
            Duration wait = failed.retryAfter() == null ? Duration.ofMillis(RATE_LIMIT_MILLIS) : failed.retryAfter();
            this.listener.onStatus("Лимит запросов, пауза " + wait.toSeconds() + " с", true);
            return Math.max(MIN_INTERVAL_MILLIS, wait.toMillis());
         }
         this.failures++;
         this.listener.onStatus(failed.getMessage(), true);
         return this.backoff();
      }
      this.failures = 0;

      if (!this.history.isPrimed(active.channel())) {
         int remembered = this.history.prime(active.channel(), posts);
         this.listener.onStatus("Первый запуск @" + active.channel() + ": запомнил " + remembered
               + " постов, старые коды не активируются", false);
         return this.interval(current);
      }

      List<ChannelPost> fresh = this.history.selectFresh(active.channel(), posts);
      if (fresh.isEmpty()) {
         return this.interval(current);
      }

      List<CodeAnnouncement> codes = new ArrayList<>();
      for (ChannelPost post : fresh) {
         if (!this.running) {
            return this.interval(current);
         }
         CodeParser.Result parsed = CodeParser.parse(active, post);
         if (parsed.dropIn() != null) {
            // Слив обещан через N минут с момента публикации поста, а не с момента,
            // когда мы его увидели: пост могли выложить до нашего опроса. Отсчитываем от
            // времени публикации, если источник его отдаёт, иначе — от «сейчас».
            Instant anchor = post.time() != null ? post.time() : Instant.now();
            Instant moment = anchor.plus(parsed.dropIn());
            this.dropAt = moment;
            this.listener.onDrop(moment);
         }
         for (CodeAnnouncement announcement : parsed.codes()) {
            if (!this.history.isUsed(announcement.code())) {
               codes.add(announcement);
            }
         }
         // Фото разбираем только если в тексте кода не было.
         if (parsed.codes().isEmpty() && current.ocr() && post.hasPhoto()) {
            codes.addAll(this.fromPhotos(active, post));
         }
      }
      if (!codes.isEmpty()) {
         // Код уже пришёл — анонсированный слив состоялся: сбрасываем таймер, чтобы не
         // держать ускоренный опрос ради кода, который мы и так забрали.
         this.dropAt = null;
         this.listener.onCodes(List.copyOf(codes));
      }
      return this.interval(current);
   }

   private List<CodeAnnouncement> fromPhotos(CodeProfile active, ChannelPost post) {
      List<CodeAnnouncement> found = new ArrayList<>();
      int handled = 0;
      int activations = CodeParser.activations(post.text());
      String reward = CodeParser.reward(post.text());
      List<String> ips = CodeParser.addresses(post.text());
      for (String photo : post.photos()) {
         if (handled >= MAX_PHOTOS_PER_POST || !this.running) {
            break;
         }
         handled++;
         byte[] image;
         try {
            image = this.source.download(photo);
         } catch (CodeSourceException failed) {
            this.listener.onStatus("Фото не скачалось: " + failed.getMessage(), true);
            continue;
         }
         CodeOcr.Result result = this.ocr.recognize(image, active);
         if (!result.status().isEmpty()) {
            this.listener.onStatus(result.status(), !result.engineReady());
         }
         for (CodeOcr.Candidate candidate : result.candidates()) {
            if (this.history.isUsed(candidate.code())) {
               continue;
            }
            String server = CodeParser.server(post.text(), candidate.code(), active.name());
            CodeAnnouncement announcement = new CodeAnnouncement(candidate.code(), server, activations, reward, ips,
                  post.time(), post.id(), active.channel(), true, candidate.confidence(),
                  candidate.needsConfirmation(), candidate.reason());
            found.add(announcement);
         }
      }
      return found;
   }

   private long interval(Settings current) {
      Instant moment = this.dropAt;
      if (moment != null) {
         // Пока идёт анонсированный слив — опрашиваем чаще; минута после срока на запас.
         if (Instant.now().isBefore(moment.plusSeconds(60L))) {
            return current.fastIntervalMillis();
         }
         this.dropAt = null;
      }
      return current.intervalMillis();
   }

   private long backoff() {
      long base = this.settings.get().intervalMillis();
      int step = Math.min(this.failures, MAX_FAILURE_STEPS);
      return Math.min(MAX_BACKOFF_MILLIS, base * (1L << step));
   }

   private void sleep(long millis) {
      long wait = Math.max(MIN_INTERVAL_MILLIS, millis);
      synchronized (this.sleepLock) {
         try {
            this.sleepLock.wait(wait);
         } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            this.running = false;
         }
      }
   }

   private static String describe(Throwable error) {
      String message = error.getMessage();
      return error.getClass().getSimpleName() + (message == null || message.isBlank() ? "" : ": " + message);
   }
}
