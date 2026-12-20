package dev.dimasik.client.system.codes;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;

/**
 * Пост публичного канала в том виде, в каком его отдаёт любой {@link CodeSource}.
 *
 * @param id      номер сообщения в канале (для отслеживания новых и правок)
 * @param text    текст поста; спойлеры читаются как обычный текст, {@code <br>} — как перенос строки
 * @param photos  ссылки на картинки поста
 * @param time    время публикации, если источник его отдаёт
 */
public record ChannelPost(long id, String text, List<String> photos, Instant time) {
   public ChannelPost {
      text = text == null ? "" : text;
      photos = photos == null ? List.of() : List.copyOf(photos);
   }

   public boolean hasText() {
      return !this.text.isBlank();
   }

   public boolean hasPhoto() {
      return !this.photos.isEmpty();
   }

   /**
    * Отпечаток содержимого. Код могут дописать в старый пост, поэтому новым считается
    * не только новый id, но и изменившийся отпечаток уже виденного сообщения.
    */
   public String fingerprint() {
      StringBuilder payload = new StringBuilder(this.text);
      for (String photo : this.photos) {
         payload.append('\n').append(photo);
      }
      try {
         MessageDigest digest = MessageDigest.getInstance("SHA-256");
         byte[] hash = digest.digest(payload.toString().getBytes(StandardCharsets.UTF_8));
         return HexFormat.of().formatHex(hash, 0, 8);
      } catch (Exception noDigest) {
         return Integer.toHexString(payload.toString().hashCode());
      }
   }
}
