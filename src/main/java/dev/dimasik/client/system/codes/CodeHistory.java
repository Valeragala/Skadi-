package dev.dimasik.client.system.codes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * История CodesFarm на диске: какие коды уже отправлены и какие посты канала уже видели.
 *
 * <p>Правила, за которые отвечает этот класс: код не уходит на сервер дважды, записи о
 * кодах живут в конфиге не дольше {@link #CODE_RETENTION}, а при первом запуске старые
 * посты только запоминаются. Класс читают из сетевого потока и пишут из главного —
 * все методы синхронизированы.
 *
 * <p>Коды живут недолго и быстро кончаются, поэтому старые записи не копятся. Отпечатки
 * постов хранятся дольше: именно они не дают заново разбирать уже прочитанные посты.
 */
public final class CodeHistory {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   /** Сколько запись о коде живёт в конфиге. */
   public static final Duration CODE_RETENTION = Duration.ofMinutes(5);
   private static final int MAX_CODES = 1000;
   private static final int MAX_POSTS_PER_CHANNEL = 200;
   private static final int MAX_CHANNELS = 20;

   /** Одна запись об активации. */
   public record Entry(String code, String profile, String channel, long time, String status) {
   }

   private static final class ChannelState {
      private boolean primed;
      private final LinkedHashMap<Long, String> posts = new LinkedHashMap<>();
   }

   private final Path file;
   private final LinkedHashMap<String, Entry> codes = new LinkedHashMap<>();
   private final LinkedHashMap<String, ChannelState> channels = new LinkedHashMap<>();
   private String error = "";

   public CodeHistory(Path file) {
      this.file = file;
   }

   public Path file() {
      return this.file;
   }

   public synchronized String error() {
      return this.error;
   }

   public synchronized int size() {
      this.pruneCodes();
      return this.codes.size();
   }

   /** Последние активации, свежие сверху. */
   public synchronized List<Entry> recent(int limit) {
      this.pruneCodes();
      List<Entry> all = new ArrayList<>(this.codes.values());
      all.sort((left, right) -> Long.compare(right.time(), left.time()));
      return List.copyOf(all.subList(0, Math.min(limit, all.size())));
   }

   public synchronized boolean isUsed(String code) {
      if (this.pruneCodes()) {
         this.save();
      }
      return code != null && this.codes.containsKey(key(code));
   }

   /** Запоминает отправленный код. {@code false} — код уже был в истории. */
   public synchronized boolean markUsed(String code, String profile, String channel, String status) {
      if (code == null || code.isBlank()) {
         return false;
      }
      String key = key(code);
      this.pruneCodes();
      if (this.codes.containsKey(key)) {
         return false;
      }
      this.codes.put(key, new Entry(code, profile == null ? "" : profile, channel == null ? "" : channel,
            System.currentTimeMillis(), status == null ? "" : status));
      trimCodes();
      this.save();
      return true;
   }

   /** Канал уже проходил первый запуск, значит новые посты можно активировать. */
   public synchronized boolean isPrimed(String channel) {
      ChannelState state = this.channels.get(key(channel));
      return state != null && state.primed;
   }

   /**
    * Первый запуск канала: старые посты только запоминаем.
    *
    * @return сколько постов запомнили
    */
   public synchronized int prime(String channel, List<ChannelPost> posts) {
      ChannelState state = state(channel);
      state.primed = true;
      for (ChannelPost post : posts) {
         state.posts.put(post.id(), post.fingerprint());
      }
      trimPosts(state);
      this.save();
      return posts.size();
   }

   /**
    * Отбирает посты, которых мы ещё не видели или которые изменились — код могли
    * дописать в старый пост. Отобранные сразу считаются виденными.
    */
   public synchronized List<ChannelPost> selectFresh(String channel, List<ChannelPost> posts) {
      ChannelState state = state(channel);
      List<ChannelPost> fresh = new ArrayList<>();
      for (ChannelPost post : posts) {
         String fingerprint = post.fingerprint();
         String known = state.posts.get(post.id());
         if (!fingerprint.equals(known)) {
            fresh.add(post);
         }
         state.posts.remove(post.id());
         state.posts.put(post.id(), fingerprint);
      }
      if (!fresh.isEmpty()) {
         trimPosts(state);
         this.save();
      }
      return List.copyOf(fresh);
   }

   /** Забывает канал целиком: следующий опрос снова будет первым. */
   public synchronized void forgetChannel(String channel) {
      this.channels.remove(key(channel));
      this.save();
   }

   public synchronized void clear() {
      this.codes.clear();
      this.channels.clear();
      this.save();
   }

   public synchronized void load() {
      this.error = "";
      this.codes.clear();
      this.channels.clear();
      if (!Files.exists(this.file)) {
         return;
      }
      try {
         JsonObject root = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8)).getAsJsonObject();
         if (root.has("codes")) {
            for (JsonElement element : root.getAsJsonArray("codes")) {
               if (!element.isJsonObject()) {
                  continue;
               }
               JsonObject object = element.getAsJsonObject();
               String code = string(object, "code");
               if (code.isEmpty()) {
                  continue;
               }
               this.codes.put(key(code), new Entry(code, string(object, "profile"), string(object, "channel"),
                     number(object, "time"), string(object, "status")));
            }
         }
         if (root.has("channels")) {
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("channels").entrySet()) {
               if (!entry.getValue().isJsonObject()) {
                  continue;
               }
               JsonObject object = entry.getValue().getAsJsonObject();
               ChannelState state = state(entry.getKey());
               state.primed = object.has("primed") && object.get("primed").getAsBoolean();
               if (object.has("posts")) {
                  for (Map.Entry<String, JsonElement> post : object.getAsJsonObject("posts").entrySet()) {
                     try {
                        state.posts.put(Long.parseLong(post.getKey()), post.getValue().getAsString());
                     } catch (RuntimeException skip) {
                        // Битую запись просто пропускаем: пост перечитается как новый.
                     }
                  }
               }
               trimPosts(state);
            }
         }
         if (this.pruneCodes()) {
            this.save();
         }
      } catch (Exception broken) {
         this.error = describe(broken);
         this.codes.clear();
         this.channels.clear();
      }
   }

   public synchronized void save() {
      this.pruneCodes();
      JsonArray codeArray = new JsonArray();
      for (Entry entry : this.codes.values()) {
         JsonObject object = new JsonObject();
         object.addProperty("code", entry.code());
         object.addProperty("profile", entry.profile());
         object.addProperty("channel", entry.channel());
         object.addProperty("time", entry.time());
         object.addProperty("status", entry.status());
         codeArray.add(object);
      }
      JsonObject channelObject = new JsonObject();
      for (Map.Entry<String, ChannelState> entry : this.channels.entrySet()) {
         JsonObject posts = new JsonObject();
         entry.getValue().posts.forEach((id, fingerprint) -> posts.addProperty(String.valueOf(id), fingerprint));
         JsonObject state = new JsonObject();
         state.addProperty("primed", entry.getValue().primed);
         state.add("posts", posts);
         channelObject.add(entry.getKey(), state);
      }
      JsonObject root = new JsonObject();
      root.add("codes", codeArray);
      root.add("channels", channelObject);
      try {
         if (this.file.getParent() != null) {
            Files.createDirectories(this.file.getParent());
         }
         Files.writeString(this.file, GSON.toJson(root), StandardCharsets.UTF_8);
      } catch (Exception broken) {
         this.error = describe(broken);
      }
   }

   private ChannelState state(String channel) {
      String key = key(channel);
      ChannelState state = this.channels.get(key);
      if (state == null) {
         state = new ChannelState();
         this.channels.put(key, state);
         while (this.channels.size() > MAX_CHANNELS) {
            Iterator<String> oldest = this.channels.keySet().iterator();
            oldest.next();
            oldest.remove();
         }
      }
      return state;
   }

   /**
    * Выбрасывает записи о кодах старше {@link #CODE_RETENTION}.
    *
    * @return {@code true}, если что-то удалили и файл стоит перезаписать
    */
   private boolean pruneCodes() {
      long cutoff = System.currentTimeMillis() - CODE_RETENTION.toMillis();
      return this.codes.values().removeIf(entry -> entry.time() < cutoff);
   }

   private void trimCodes() {
      while (this.codes.size() > MAX_CODES) {
         Iterator<String> oldest = this.codes.keySet().iterator();
         oldest.next();
         oldest.remove();
      }
   }

   private static void trimPosts(ChannelState state) {
      while (state.posts.size() > MAX_POSTS_PER_CHANNEL) {
         Iterator<Long> oldest = state.posts.keySet().iterator();
         oldest.next();
         oldest.remove();
      }
   }

   private static String key(String value) {
      return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
   }

   private static String string(JsonObject object, String name) {
      JsonElement value = object.get(name);
      return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
   }

   private static long number(JsonObject object, String name) {
      JsonElement value = object.get(name);
      try {
         return value != null && value.isJsonPrimitive() ? value.getAsLong() : 0L;
      } catch (RuntimeException broken) {
         return 0L;
      }
   }

   private static String describe(Throwable error) {
      String message = error.getMessage();
      return error.getClass().getSimpleName() + (message == null || message.isBlank() ? "" : ": " + message);
   }
}
