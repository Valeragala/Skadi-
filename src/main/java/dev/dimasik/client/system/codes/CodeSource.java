package dev.dimasik.client.system.codes;

import java.util.List;

/**
 * Источник постов канала. Сейчас реализация одна — веб-превью Telegram
 * ({@link TelegramWebSource}); интерфейс оставлен узким, чтобы позже поставить рядом
 * TDLib-источник с мгновенными апдейтами и не трогать парсер, историю и модуль.
 */
public interface CodeSource extends AutoCloseable {
   /** Короткое имя для логов и уведомлений. */
   String name();

   /**
    * Последние посты канала, от старых к новым.
    *
    * @throws CodeSourceException сеть, лимит запросов или нечитаемый ответ
    */
   List<ChannelPost> poll(String channel) throws CodeSourceException;

   /**
    * Картинка поста целиком в память — её разбирает {@link CodeOcr}.
    *
    * @throws CodeSourceException сеть, лимит запросов или слишком большой файл
    */
   byte[] download(String url) throws CodeSourceException;

   /** Долгоживущие источники (TDLib) закрывают здесь соединение. */
   @Override
   default void close() {
   }
}
