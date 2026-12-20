package dev.dimasik.client.system.codes;

import java.time.Instant;
import java.util.List;

/**
 * Найденный код со всем, что удалось вытащить из поста.
 *
 * @param code              сам код, уже проверенный по белому списку символов
 * @param server            имя сервера: из поста, из префикса кода или из профиля
 * @param activations       сколько активаций обещано, 0 — не нашли
 * @param reward            награда как написано в посте, пустая строка — не нашли
 * @param ips               адреса, упомянутые в посте
 * @param posted            время поста
 * @param postId            номер сообщения в канале
 * @param channel           канал, из которого пришёл код
 * @param fromPhoto         код распознан с картинки, а не взят из текста
 * @param confidence        уверенность OCR в процентах; 100 для текста
 * @param needsConfirmation код сомнительный: активируется только вручную
 * @param note              почему код сомнительный (для чата)
 */
public record CodeAnnouncement(
      String code,
      String server,
      int activations,
      String reward,
      List<String> ips,
      Instant posted,
      long postId,
      String channel,
      boolean fromPhoto,
      float confidence,
      boolean needsConfirmation,
      String note) {

   public CodeAnnouncement {
      code = code == null ? "" : code.strip();
      server = server == null ? "" : server.strip();
      reward = reward == null ? "" : reward.strip();
      ips = ips == null ? List.of() : List.copyOf(ips);
      channel = channel == null ? "" : channel;
      note = note == null ? "" : note;
   }

   public static CodeAnnouncement fromText(String code, String server, int activations, String reward,
         List<String> ips, ChannelPost post, String channel) {
      return new CodeAnnouncement(code, server, activations, reward, ips, post.time(), post.id(), channel,
            false, 100.0F, false, "");
   }

   public CodeAnnouncement withChannel(String value) {
      return new CodeAnnouncement(this.code, this.server, this.activations, this.reward, this.ips, this.posted,
            this.postId, value, this.fromPhoto, this.confidence, this.needsConfirmation, this.note);
   }

   public CodeAnnouncement asPhoto(float confidence, boolean needsConfirmation, String note) {
      return new CodeAnnouncement(this.code, this.server, this.activations, this.reward, this.ips, this.posted,
            this.postId, this.channel, true, confidence, needsConfirmation, note);
   }

   /** Одна строка для чата и уведомлений. */
   public String describe() {
      StringBuilder out = new StringBuilder(this.code);
      if (!this.server.isEmpty()) {
         out.append(" | ").append(this.server);
      }
      if (this.activations > 0) {
         out.append(" | ").append(this.activations).append(" актив.");
      }
      if (!this.reward.isEmpty()) {
         out.append(" | ").append(this.reward);
      }
      if (this.fromPhoto) {
         out.append(" | с фото ").append(Math.round(this.confidence)).append('%');
      }
      return out.toString();
   }
}
