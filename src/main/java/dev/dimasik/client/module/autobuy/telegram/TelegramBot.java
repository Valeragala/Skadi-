package dev.dimasik.client.module.autobuy.telegram;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Telegram bot of the AutoBuy: sends notifications and accepts commands from one paired private chat.
 * The token and the paired chat live in their own file so they never travel with shared module configs.
 */
public final class TelegramBot {
    /** Game side of the bot; futures complete once the client thread has handled the request. */
    public interface Host {
        CompletableFuture<String> sendToChat(String text);
        CompletableFuture<String> balance();
    }

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("Dimasik/Telegram");
    private static final String BUTTON_CHAT = "💬 Ввести в чат";
    private static final String BUTTON_BALANCE = "💰 Баланс";
    private static final Pattern TOKEN = Pattern.compile("\\d{5,20}:[A-Za-z0-9_-]{30,}");
    private static final long INPUT_TIMEOUT_MS = 120_000L;
    private static final long STALE_MESSAGE_SECONDS = 300L;
    private static final int MAX_PAIR_ATTEMPTS = 5;

    private final Path file;
    private final String api;
    private final Host host;
    private final SecureRandom random = new SecureRandom();
    private final LinkedBlockingQueue<String> outbox = new LinkedBlockingQueue<>(100);
    private volatile boolean enabled;
    private volatile String token = "";
    private volatile long chatId;
    private volatile String pairingCode = "";
    private volatile String status = "Выключен";
    private volatile int generation;
    private int pairAttempts;
    private long awaitingInputUntil;
    private Thread poller;
    private Thread sender;

    public TelegramBot(Path file, String api, Host host) {
        this.file = file;
        this.api = api;
        this.host = host;
        load();
        newPairingCode();
    }

    public boolean isEnabled() { return enabled; }
    public boolean hasToken() { return !token.isEmpty(); }
    public boolean isPaired() { return chatId != 0L; }
    public String pairingCode() { return pairingCode; }
    public String status() { return status; }
    public String maskedToken() {
        String value = token;
        return value.isEmpty() ? "не задан" : value.substring(0, value.indexOf(':') + 1) + "••••••";
    }

    public synchronized void setEnabled(boolean value) {
        enabled = value;
        save();
        start();
    }

    /** Returns false when the text is not a bot token. A new token always needs a new pairing. */
    public synchronized boolean setToken(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!TOKEN.matcher(trimmed).matches()) {
            status = "В буфере нет токена бота";
            return false;
        }
        token = trimmed;
        chatId = 0L;
        newPairingCode();
        save();
        start();
        return true;
    }

    public synchronized void unpair() {
        chatId = 0L;
        newPairingCode();
        outbox.clear();
        save();
    }

    public void notify(String text) {
        if (enabled && chatId != 0L && !outbox.offer(text)) LOGGER.warn("Telegram queue is full; message dropped");
    }

    public synchronized void start() {
        stop();
        if (!enabled) { status = "Выключен"; return; }
        if (token.isEmpty()) { status = "Вставьте токен бота"; return; }
        int current = generation;
        String key = token;
        status = "Подключение...";
        poller = Thread.ofPlatform().daemon().name("Skadi-Telegram-Poll").start(() -> poll(current, key));
        sender = Thread.ofPlatform().daemon().name("Skadi-Telegram-Send").start(() -> send(current, key));
    }

    public synchronized void stop() {
        generation++;
        if (poller != null) poller.interrupt();
        if (sender != null) sender.interrupt();
        poller = sender = null;
        awaitingInputUntil = 0L;
    }

    private void poll(int current, String key) {
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            long offset = 0L;
            String name = null;
            boolean backlogSkipped = false;
            while (current == generation) {
                try {
                    if (name == null) {
                        JsonObject me = call(http, key, "getMe", new JsonObject(), 15);
                        if (!accepted(current, me)) continue;
                        name = me.getAsJsonObject("result").get("username").getAsString();
                    }
                    JsonObject request = new JsonObject();
                    // Commands queued while the game was closed must never run later.
                    request.addProperty("offset", backlogSkipped ? offset : -1L);
                    request.addProperty("timeout", backlogSkipped ? 25 : 0);
                    JsonObject response = call(http, key, "getUpdates", request, 40);
                    if (!accepted(current, response)) continue;
                    if (current == generation) status = "Подключён @" + name;
                    for (var element : response.getAsJsonArray("result")) {
                        JsonObject update = element.getAsJsonObject();
                        offset = update.get("update_id").getAsLong() + 1L;
                        if (backlogSkipped && current == generation) handle(update);
                    }
                    backlogSkipped = true;
                } catch (IOException | RuntimeException failure) {
                    // Exception messages may contain the request URL with the token: log the type only.
                    LOGGER.warn("Telegram polling failed: {}", failure.getClass().getSimpleName());
                    if (current == generation) status = "Нет связи с Telegram";
                    Thread.sleep(5000L);
                }
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean accepted(int current, JsonObject response) throws InterruptedException {
        if (response.get("ok").getAsBoolean()) return true;
        int code = response.has("error_code") ? response.get("error_code").getAsInt() : 0;
        if (code == 401 || code == 404) {
            if (current == generation) status = "Неверный токен";
            throw new InterruptedException();
        }
        if (current == generation) status = code == 409 ? "Бот уже занят другим клиентом" : "Ошибка Telegram " + code;
        Thread.sleep(retryMillis(response, 10_000L));
        return false;
    }

    private void send(int current, String key) {
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build()) {
            while (current == generation) {
                String text = outbox.poll(1, TimeUnit.SECONDS);
                if (text == null || chatId == 0L) continue;
                for (int attempt = 0; attempt < 3 && current == generation; attempt++) {
                    try {
                        JsonObject response = call(http, key, "sendMessage", message(chatId, text), 15);
                        if (response.get("ok").getAsBoolean()) break;
                        Thread.sleep(retryMillis(response, 3000L));
                    } catch (IOException | RuntimeException failure) {
                        LOGGER.warn("Telegram send failed: {}", failure.getClass().getSimpleName());
                        Thread.sleep(3000L);
                    }
                }
                // Telegram allows about one message per second into a chat.
                Thread.sleep(1050L);
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        }
    }

    private static long retryMillis(JsonObject response, long fallback) {
        if (response.get("parameters") instanceof JsonObject parameters && parameters.has("retry_after")) {
            return Math.min(60L, parameters.get("retry_after").getAsLong()) * 1000L;
        }
        return fallback;
    }

    private static JsonObject message(long chat, String text) {
        JsonObject body = new JsonObject();
        body.addProperty("chat_id", chat);
        body.addProperty("text", text.length() > 4000 ? text.substring(0, 4000) : text);
        JsonArray row = new JsonArray();
        for (String label : new String[] {BUTTON_CHAT, BUTTON_BALANCE}) {
            JsonObject button = new JsonObject();
            button.addProperty("text", label);
            row.add(button);
        }
        JsonArray rows = new JsonArray();
        rows.add(row);
        JsonObject keyboard = new JsonObject();
        keyboard.add("keyboard", rows);
        keyboard.addProperty("resize_keyboard", true);
        keyboard.addProperty("is_persistent", true);
        body.add("reply_markup", keyboard);
        return body;
    }

    private JsonObject call(HttpClient http, String key, String method, JsonObject body, int timeoutSeconds)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(api + "/bot" + key + "/" + method))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    private void handle(JsonObject update) {
        if (!(update.get("message") instanceof JsonObject message) || !message.has("text")) return;
        JsonObject chat = message.getAsJsonObject("chat");
        // Only a private chat: in a group every member could control the account.
        if (!chat.get("type").getAsString().equals("private")) return;
        long from = chat.get("id").getAsLong();
        String text = message.get("text").getAsString().trim();
        if (chatId == 0L) {
            pair(from, text);
            return;
        }
        if (from != chatId) return;
        if (System.currentTimeMillis() / 1000L - message.get("date").getAsLong() > STALE_MESSAGE_SECONDS) return;

        if (text.equals(BUTTON_BALANCE)) {
            awaitingInputUntil = 0L;
            reply(host.balance());
        } else if (text.equals(BUTTON_CHAT)) {
            awaitingInputUntil = System.currentTimeMillis() + INPUT_TIMEOUT_MS;
            notify("Отправьте сообщение или команду, например /pay ник 100k. Отмена: /cancel");
        } else if (text.equals("/cancel")) {
            awaitingInputUntil = 0L;
            notify("Отменено");
        } else if (System.currentTimeMillis() < awaitingInputUntil) {
            awaitingInputUntil = 0L;
            String clean = sanitize(text);
            if (clean.isEmpty()) notify("Пустое сообщение не отправлено");
            else if (clean.length() > 256) notify("Слишком длинно: максимум 256 символов");
            else reply(host.sendToChat(clean));
        } else if (text.equals("/balance")) {
            reply(host.balance());
        } else {
            notify("Выберите кнопку: «Ввести в чат» или «Баланс»");
        }
    }

    private synchronized void pair(long from, String text) {
        if (text.equals(pairingCode)) {
            chatId = from;
            save();
            notify("✅ Чат привязан к авто-баю");
        } else if (!text.startsWith("/start") && ++pairAttempts >= MAX_PAIR_ATTEMPTS) {
            newPairingCode();
        }
    }

    private void reply(CompletableFuture<String> answer) {
        answer.whenComplete((text, error) -> notify(error == null ? text : "Не удалось выполнить"));
    }

    static String sanitize(String text) {
        StringBuilder out = new StringBuilder();
        text.chars().filter(c -> c >= ' ' && c != 127 && c != '§').forEach(c -> out.append((char)c));
        return out.toString().trim();
    }

    private void newPairingCode() {
        pairAttempts = 0;
        pairingCode = String.format("%06d", random.nextInt(1_000_000));
    }

    private void load() {
        try {
            if (!Files.isRegularFile(file)) return;
            JsonObject data = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            enabled = data.has("enabled") && data.get("enabled").getAsBoolean();
            token = data.has("token") ? data.get("token").getAsString() : "";
            if (!TOKEN.matcher(token).matches()) token = "";
            chatId = !token.isEmpty() && data.has("chatId") ? data.get("chatId").getAsLong() : 0L;
        } catch (IOException | RuntimeException failure) {
            LOGGER.warn("Cannot read Telegram settings: {}", failure.getClass().getSimpleName());
        }
    }

    private void save() {
        JsonObject data = new JsonObject();
        data.addProperty("enabled", enabled);
        data.addProperty("token", token);
        data.addProperty("chatId", chatId);
        try {
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.writeString(file, data.toString(), StandardCharsets.UTF_8);
        } catch (IOException failure) {
            LOGGER.warn("Cannot save Telegram settings: {}", failure.getClass().getSimpleName());
        }
    }
}
