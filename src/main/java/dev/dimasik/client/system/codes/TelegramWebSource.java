package dev.dimasik.client.system.codes;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

/**
 * Публичное веб-превью канала: {@code https://t.me/s/<channel>}. Ни токенов, ни входа —
 * ровно то же, что видит браузер, поэтому читается только открытый канал.
 *
 * <p>Отдаёт последние посты страницы. Мгновенных апдейтов тут нет by design: за ними
 * ставится второй {@link CodeSource} на TDLib, остальной код от этого не меняется.
 */
public final class TelegramWebSource implements CodeSource {
   private static final String BASE = "https://t.me/s/";
   private static final int MAX_IMAGE_BYTES = 8 * 1024 * 1024;
   private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
   private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);
   private static final Duration IMAGE_TIMEOUT = Duration.ofSeconds(25);
   /** Картинки качаем только с хостов Telegram, а не по любой ссылке из поста. */
   private static final List<String> IMAGE_HOSTS =
         List.of("t.me", "telegram.org", "telegram.me", "cdn-telegram.org", "telesco.pe", "telegram-cdn.org");
   private static final Pattern BACKGROUND_URL = Pattern.compile("url\\(['\"]?(.+?)['\"]?\\)");
   private static final Pattern POST_ID = Pattern.compile("/(\\d+)$");

   private final HttpClient client;

   public TelegramWebSource() {
      this.client = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
   }

   @Override
   public String name() {
      return "t.me/s";
   }

   @Override
   public List<ChannelPost> poll(String channel) throws CodeSourceException {
      String normalized = CodeProfile.normalizeChannel(channel);
      if (normalized.isEmpty()) {
         throw new CodeSourceException("Юзернейм канала не задан или неверный");
      }
      String html = get(URI.create(BASE + normalized));
      Document document = Jsoup.parse(html, BASE + normalized);
      List<ChannelPost> posts = new ArrayList<>();
      for (Element message : document.select("div.tgme_widget_message[data-post]")) {
         ChannelPost post = readPost(message);
         if (post != null) {
            posts.add(post);
         }
      }
      if (posts.isEmpty() && document.select("div.tgme_page_additional, div.tgme_channel_info").isEmpty()) {
         throw new CodeSourceException("Страница канала без постов: канал закрыт или переименован");
      }
      posts.sort(Comparator.comparingLong(ChannelPost::id));
      return posts;
   }

   @Override
   public byte[] download(String url) throws CodeSourceException {
      URI uri;
      try {
         uri = URI.create(url);
      } catch (RuntimeException broken) {
         throw new CodeSourceException("Неверная ссылка на картинку", broken);
      }
      if (!"https".equalsIgnoreCase(uri.getScheme()) || !allowedImageHost(uri.getHost())) {
         throw new CodeSourceException("Картинка не с домена Telegram: " + uri.getHost());
      }
      HttpRequest request = HttpRequest.newBuilder(uri)
            .timeout(IMAGE_TIMEOUT)
            .header("User-Agent", userAgent())
            .header("Accept", "image/*")
            .GET()
            .build();
      try {
         HttpResponse<InputStream> response = this.client.send(request, HttpResponse.BodyHandlers.ofInputStream());
         if (response.statusCode() == 429) {
            throw CodeSourceException.rateLimited("Telegram: слишком много запросов картинок", retryAfter(response));
         }
         if (response.statusCode() != 200) {
            response.body().close();
            throw new CodeSourceException("Картинка: HTTP " + response.statusCode());
         }
         try (InputStream body = response.body()) {
            byte[] bytes = body.readNBytes(MAX_IMAGE_BYTES);
            if (bytes.length >= MAX_IMAGE_BYTES) {
               throw new CodeSourceException("Картинка больше " + MAX_IMAGE_BYTES / (1024 * 1024) + " МБ");
            }
            if (bytes.length == 0) {
               throw new CodeSourceException("Пустой ответ на запрос картинки");
            }
            return bytes;
         }
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
         throw new CodeSourceException("Загрузка картинки прервана", interrupted);
      } catch (CodeSourceException rethrow) {
         throw rethrow;
      } catch (Exception failed) {
         throw new CodeSourceException("Картинка: " + describe(failed), failed);
      }
   }

   @Override
   public void close() {
      this.client.close();
   }

   private String get(URI uri) throws CodeSourceException {
      HttpRequest request = HttpRequest.newBuilder(uri)
            .timeout(REQUEST_TIMEOUT)
            .header("User-Agent", userAgent())
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "ru,en;q=0.8")
            .GET()
            .build();
      try {
         HttpResponse<String> response = this.client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
         int status = response.statusCode();
         if (status == 429) {
            throw CodeSourceException.rateLimited("Telegram: слишком много запросов", retryAfter(response));
         }
         if (status == 404) {
            throw new CodeSourceException("Канал не найден (HTTP 404)");
         }
         if (status != 200) {
            throw new CodeSourceException("Telegram: HTTP " + status);
         }
         String body = response.body();
         if (body == null || body.isBlank()) {
            throw new CodeSourceException("Telegram вернул пустую страницу");
         }
         return body;
      } catch (InterruptedException interrupted) {
         Thread.currentThread().interrupt();
         throw new CodeSourceException("Запрос прерван", interrupted);
      } catch (CodeSourceException rethrow) {
         throw rethrow;
      } catch (Exception failed) {
         throw new CodeSourceException(describe(failed), failed);
      }
   }

   private static ChannelPost readPost(Element message) {
      long id = postId(message.attr("data-post"));
      if (id <= 0) {
         return null;
      }
      Element textElement = message.selectFirst(".tgme_widget_message_text.js-message_text");
      if (textElement == null) {
         textElement = message.selectFirst(".tgme_widget_message_text");
      }
      String text = textElement == null ? "" : plainText(textElement);
      List<String> photos = new ArrayList<>();
      for (Element photo : message.select("a.tgme_widget_message_photo_wrap, i.tgme_widget_message_video_thumb, i.link_preview_image")) {
         String url = backgroundUrl(photo.attr("style"));
         if (!url.isEmpty() && !photos.contains(url)) {
            photos.add(url);
         }
      }
      return new ChannelPost(id, text, photos, postTime(message));
   }

   private static long postId(String dataPost) {
      Matcher matcher = POST_ID.matcher(dataPost);
      if (!matcher.find()) {
         return -1L;
      }
      try {
         return Long.parseLong(matcher.group(1));
      } catch (NumberFormatException broken) {
         return -1L;
      }
   }

   private static Instant postTime(Element message) {
      Element time = message.selectFirst(".tgme_widget_message_date time[datetime]");
      if (time == null) {
         time = message.selectFirst("time[datetime]");
      }
      if (time == null) {
         return null;
      }
      try {
         return OffsetDateTime.parse(time.attr("datetime")).toInstant();
      } catch (Exception unparsed) {
         return null;
      }
   }

   private static String backgroundUrl(String style) {
      if (style == null || style.isBlank()) {
         return "";
      }
      Matcher matcher = BACKGROUND_URL.matcher(style);
      return matcher.find() ? matcher.group(1).trim() : "";
   }

   /**
    * Текст поста без разметки: {@code <br>} становится переносом строки, а текст
    * спойлера ({@code tg-spoiler}) читается как обычный — код часто прячут именно там.
    */
   static String plainText(Element element) {
      StringBuilder out = new StringBuilder();
      append(element, out);
      return normalizeText(out.toString());
   }

   private static void append(Node node, StringBuilder out) {
      for (Node child : node.childNodes()) {
         if (child instanceof TextNode text) {
            out.append(text.getWholeText());
            continue;
         }
         if (!(child instanceof Element element)) {
            continue;
         }
         String tag = element.normalName();
         if ("br".equals(tag)) {
            out.append('\n');
            continue;
         }
         if ("style".equals(tag) || "script".equals(tag)) {
            continue;
         }
         append(element, out);
         if ("p".equals(tag) || "div".equals(tag) || "blockquote".equals(tag) || "li".equals(tag) || "pre".equals(tag)) {
            out.append('\n');
         }
      }
   }

   static String normalizeText(String raw) {
      String text = raw.replace("\r\n", "\n").replace('\r', '\n')
            .replace('\u00a0', ' ').replace('\u202f', ' ').replace('\u200b', ' ');
      text = text.replaceAll("[ \\t]+", " ");
      text = text.replaceAll(" *\n *", "\n");
      text = text.replaceAll("\n{3,}", "\n\n");
      return text.strip();
   }

   private static boolean allowedImageHost(String host) {
      if (host == null || host.isBlank()) {
         return false;
      }
      String value = host.toLowerCase(Locale.ROOT);
      for (String allowed : IMAGE_HOSTS) {
         if (value.equals(allowed) || value.endsWith("." + allowed)) {
            return true;
         }
      }
      return false;
   }

   private static Duration retryAfter(HttpResponse<?> response) {
      return response.headers().firstValue("retry-after")
            .map(value -> {
               try {
                  return Duration.ofSeconds(Math.clamp(Long.parseLong(value.strip()), 1L, 900L));
               } catch (NumberFormatException notSeconds) {
                  return null;
               }
            })
            .orElse(null);
   }

   /** Нейтральный User-Agent: ни ника, ни пути, ни чего-либо о владельце клиента. */
   private static String userAgent() {
      return "Mozilla/5.0 (compatible; SkadiCodesFarm/1.0)";
   }

   private static String describe(Throwable error) {
      String message = error.getMessage();
      return error.getClass().getSimpleName() + (message == null || message.isBlank() ? "" : ": " + message);
   }
}
