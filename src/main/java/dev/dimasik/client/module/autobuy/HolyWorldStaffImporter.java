package dev.dimasik.client.module.autobuy;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;

/** Imports the same public HolyWorld staff list used by Brokke. */
final class HolyWorldStaffImporter {
    private static final URI URL = URI.create("https://mods.holyworld.me/api/proxy/staffs/list");
    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("Skadi/HolyWorldStaff");
    record Result(List<String> names, String source, String apiStatus, String debug) {}

    static CompletableFuture<Result> download() {
        Path gameDirectory = Minecraft.getInstance().gameDirectory.toPath();
        return CompletableFuture.supplyAsync(() -> {
            Path cache = gameDirectory.resolve("config/skadi/holyworld-staff-cache.json");
            StringBuilder debug = new StringBuilder("HolyWorld staff import\nTime: ")
                .append(java.time.Instant.now()).append("\nGET ").append(URL).append('\n');
            long started = System.nanoTime();
            String apiStatus;
            try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build()) {
                HttpRequest request = HttpRequest.newBuilder(URL).timeout(Duration.ofSeconds(8))
                    .header("Accept", "application/json").header("User-Agent", "Brokke/3.0")
                    .header("Referer", "https://mods.holyworld.me/staffs").GET().build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                apiStatus = "API: HTTP " + response.statusCode();
                debug.append("HTTP: ").append(response.statusCode()).append("\nFinal URL: ").append(response.uri())
                    .append("\nProtocol: ").append(response.version()).append("\nElapsed ms: ")
                    .append((System.nanoTime() - started) / 1_000_000).append('\n');
                for (String header : List.of("content-type", "server", "cf-mitigated"))
                    debug.append(header).append(": ").append(response.headers().firstValue(header).orElse("-")).append('\n');
                if (response.statusCode() != 200) {
                    String preview = response.body() == null ? "" : response.body().replaceAll("[\\p{Cntrl}\\s]+", " ");
                    debug.append("Response preview: ").append(preview.substring(0, Math.min(512, preview.length()))).append('\n');
                    throw new IllegalStateException("HTTP " + response.statusCode());
                }
                List<String> names;
                try { names = parse(response.body()); }
                catch (RuntimeException invalid) { throw new IllegalArgumentException("HTTP 200, invalid staff JSON", invalid); }
                try { Files.createDirectories(cache.getParent()); Files.writeString(cache, response.body(), StandardCharsets.UTF_8); }
                catch (Exception cacheError) { debug.append("Cache save failed: ").append(describe(cacheError)).append('\n'); }
                return result(gameDirectory, names, "API", apiStatus + " OK", debug);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                debug.append("Interrupted: ").append(describe(e)).append('\n');
                writeReport(gameDirectory, debug.toString());
                throw new IllegalStateException("Запрос прерван", e);
            } catch (Exception e) {
                apiStatus = "API: " + describe(e);
                debug.append("API failed: ").append(describe(e)).append('\n');
                LOGGER.warn("HolyWorld staff API failed: {}", describe(e));
                try { return result(gameDirectory, parse(Files.readString(cache, StandardCharsets.UTF_8)), "Кэш", apiStatus, debug); }
                catch (Exception cacheError) {
                    debug.append("Cache unavailable: ").append(describe(cacheError)).append('\n');
                    try (var input = HolyWorldStaffImporter.class.getResourceAsStream("/assets/dimasik/holyworld-staff.json")) {
                        if (input == null) throw new IllegalStateException("Missing bundled list");
                        return result(gameDirectory, parse(new String(input.readAllBytes(), StandardCharsets.UTF_8)), "Резерв 21.10.2026", apiStatus, debug);
                    } catch (Exception fallbackError) {
                        debug.append("Bundled list failed: ").append(describe(fallbackError)).append('\n');
                        writeReport(gameDirectory, debug.toString());
                        throw new IllegalStateException(apiStatus + "; нет резервного списка", e);
                    }
                }
            }
        });
    }

    private static Result result(Path directory, List<String> names, String source, String apiStatus, StringBuilder debug) {
        debug.append("Source: ").append(source).append("\nEntries: ").append(names.size()).append('\n');
        String report = debug.toString();
        writeReport(directory, report);
        LOGGER.info("HolyWorld staff import: source={}, entries={}, {}", source, names.size(), apiStatus);
        return new Result(names, source, apiStatus, report);
    }

    private static void writeReport(Path directory, String report) {
        try {
            Path log = directory.resolve("logs/skadi-holyworld-staff-debug.log");
            Files.createDirectories(log.getParent());
            Files.writeString(log, report, StandardCharsets.UTF_8);
        } catch (Exception e) { LOGGER.warn("Cannot write staff debug report", e); }
    }

    static String describe(Throwable error) {
        while (error instanceof java.util.concurrent.CompletionException && error.getCause() != null) error = error.getCause();
        String message = error.getMessage();
        String summary = error instanceof IllegalStateException && message != null ? message : error.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        if (error.getCause() != null) summary += " / " + error.getCause().getClass().getSimpleName();
        return summary.replaceAll("[\\p{Cntrl}]+", " ");
    }

    static List<String> parse(String json) {
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonArray()) throw new IllegalArgumentException("Invalid staff response");
        TreeSet<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (JsonElement entry : root.getAsJsonArray()) {
            if (!entry.isJsonObject()) throw new IllegalArgumentException("Invalid staff entry");
            JsonElement nick = entry.getAsJsonObject().get("nickname");
            if (nick == null || !nick.isJsonPrimitive() || !nick.getAsJsonPrimitive().isString()) throw new IllegalArgumentException("Missing nickname");
            String name = nick.getAsString().trim();
            if (!name.matches("[A-Za-z0-9_]{1,16}")) throw new IllegalArgumentException("Invalid nickname");
            names.add(name);
        }
        if (names.isEmpty()) throw new IllegalArgumentException("Empty staff list");
        return List.copyOf(names);
    }
}
