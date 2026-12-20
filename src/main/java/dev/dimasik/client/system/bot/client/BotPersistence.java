package dev.dimasik.client.system.bot.client;

import dev.dimasik.client.system.bot.BotLog;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import net.fabricmc.loader.api.FabricLoader;

public final class BotPersistence {
   public static JsonObject load() {
      File file1 = file();
      if (!file1.exists()) {
         return null;
      } else {
         try {
            String s = Files.readString(file1.toPath(), StandardCharsets.UTF_8).trim();
            return s.isBlank() ? null : JsonParser.parseString(s).getAsJsonObject();
         } catch (Exception var2) {
            return null;
         }
      }
   }

   public static void save(JsonObject var0) {
      if (var0 != null) {
         try {
            File file1 = file();
            File file2 = file1.getParentFile();
            if (file2 != null) {
               file2.mkdirs();
            }

            String s = new GsonBuilder().setPrettyPrinting().create().toJson((JsonElement)var0);
            Files.writeString(file1.toPath(), s, StandardCharsets.UTF_8);
         } catch (Exception var4) {
            BotLog.swallow(var4);
         }
      }
   }

   /** Список ботов живёт рядом с остальными конфигами клиента: {@code config/skadi/bots.json}. */
   public static File file() {
      return FabricLoader.getInstance().getConfigDir().resolve("skadi").resolve("bots.json").toFile();
   }
}
