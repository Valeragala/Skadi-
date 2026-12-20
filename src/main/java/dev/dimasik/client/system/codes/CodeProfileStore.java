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
import java.util.ArrayList;
import java.util.List;

/**
 * Файл профилей серверов CodesFarm. При первом запуске создаётся с профилем CobraGrief,
 * дальше его правит владелец клиента: добавляет каналы, адреса и свои шаблоны команд.
 */
public final class CodeProfileStore {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static final String PROFILES = "profiles";

   private final Path file;
   private final List<CodeProfile> profiles = new ArrayList<>();
   private String error = "";

   public CodeProfileStore(Path file) {
      this.file = file;
   }

   public Path file() {
      return this.file;
   }

   public List<CodeProfile> profiles() {
      return List.copyOf(this.profiles);
   }

   /** Текст последней ошибки чтения файла; пустая строка, если всё в порядке. */
   public String error() {
      return this.error;
   }

   public CodeProfile byName(String name) {
      for (CodeProfile profile : this.profiles) {
         if (profile.name().equalsIgnoreCase(name)) {
            return profile;
         }
      }
      return null;
   }

   /** Читает файл, а если его нет — создаёт с профилями по умолчанию. */
   public void load() {
      this.error = "";
      this.profiles.clear();
      try {
         if (!Files.exists(this.file)) {
            this.profiles.addAll(defaults());
            this.save();
            return;
         }
         JsonElement root = JsonParser.parseString(Files.readString(this.file, StandardCharsets.UTF_8));
         JsonArray array = root.isJsonArray()
               ? root.getAsJsonArray()
               : root.getAsJsonObject().has(PROFILES) ? root.getAsJsonObject().getAsJsonArray(PROFILES) : new JsonArray();
         for (JsonElement element : array) {
            CodeProfile profile = read(element);
            if (profile != null && this.byName(profile.name()) == null) {
               this.profiles.add(profile);
            }
         }
         if (this.profiles.isEmpty()) {
            this.profiles.addAll(defaults());
         }
      } catch (Exception broken) {
         this.error = describe(broken);
         this.profiles.clear();
         this.profiles.addAll(defaults());
      }
   }

   public void save() {
      JsonArray array = new JsonArray();
      for (CodeProfile profile : this.profiles) {
         array.add(write(profile));
      }
      JsonObject root = new JsonObject();
      root.add(PROFILES, array);
      try {
         if (this.file.getParent() != null) {
            Files.createDirectories(this.file.getParent());
         }
         Files.writeString(this.file, GSON.toJson(root), StandardCharsets.UTF_8);
      } catch (Exception broken) {
         this.error = describe(broken);
      }
   }

   /** Добавляет или заменяет профиль по имени и сразу пишет файл. */
   public void put(CodeProfile profile) {
      if (profile == null) {
         return;
      }
      this.profiles.removeIf(existing -> existing.name().equalsIgnoreCase(profile.name()));
      this.profiles.add(profile);
      this.save();
   }

   public boolean remove(String name) {
      boolean removed = this.profiles.removeIf(existing -> existing.name().equalsIgnoreCase(name));
      if (removed) {
         this.save();
      }
      return removed;
   }

   public static List<CodeProfile> defaults() {
      return List.of(CodeProfile.cobraGrief());
   }

   private static CodeProfile read(JsonElement element) {
      if (element == null || !element.isJsonObject()) {
         return null;
      }
      JsonObject object = element.getAsJsonObject();
      String name = string(object, "name");
      if (name.isEmpty()) {
         return null;
      }
      List<String> ips = new ArrayList<>();
      if (object.has("ips")) {
         JsonElement raw = object.get("ips");
         if (raw.isJsonArray()) {
            for (JsonElement ip : raw.getAsJsonArray()) {
               if (ip.isJsonPrimitive()) {
                  ips.add(ip.getAsString());
               }
            }
         } else if (raw.isJsonPrimitive()) {
            ips.addAll(CodeProfile.parseAddressList(raw.getAsString()));
         }
      }
      return new CodeProfile(name, string(object, "channel"), ips,
            string(object, "codeRegex"), string(object, "commandTemplate"));
   }

   private static JsonObject write(CodeProfile profile) {
      JsonObject object = new JsonObject();
      object.addProperty("name", profile.name());
      object.addProperty("channel", profile.channel());
      JsonArray ips = new JsonArray();
      profile.ips().forEach(ips::add);
      object.add("ips", ips);
      object.addProperty("codeRegex", profile.codeRegex());
      object.addProperty("commandTemplate", profile.commandTemplate());
      return object;
   }

   private static String string(JsonObject object, String key) {
      JsonElement value = object.get(key);
      return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
   }

   private static String describe(Throwable error) {
      String message = error.getMessage();
      return error.getClass().getSimpleName() + (message == null || message.isBlank() ? "" : ": " + message);
   }
}
