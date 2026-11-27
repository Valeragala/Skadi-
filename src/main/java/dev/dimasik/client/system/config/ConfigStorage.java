package dev.dimasik.client.system.config;


import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

public abstract class ConfigStorage {
   private final String f_15977;
   private final String f_15978;
   private final File f_15979;
   private final File f_15980;
   private static final String f_15981 = ".conf";
   private static final String f_15984 = "Could not load config {}";

   protected final Path m_5555() {
      return this.f_15980.toPath();
   }

   private void m_5556() {
      if (!this.f_15979.exists()) {
         boolean var1 = this.f_15979.mkdirs();
         if (!var1) {
            System.out.println(this.f_15979.getAbsolutePath() + "");
         }
      }
   }

   public ConfigStorage(String var1, String var2) {
      this.f_15978 = f_15981;
      this.f_15979 = new File(Minecraft.getInstance().gameDirectory, var1);
      File var3 = new File(this.f_15979, var2);
      if ("dimasik/configs/custom".equals(var1) && !var3.isFile()) {
         var3 = new File(this.f_15979, var2 + f_15981);
      }
      this.f_15980 = var3;
      this.f_15977 = var2;
   }

   protected String m_5557() {
      try {
         return Files.exists(this.f_15980.toPath()) ? Files.readString(this.f_15980.toPath()) : "";
      } catch (IOException var1) {
         throw new IllegalStateException("Could not read config " + this.f_15980, var1);
      }
   }

   protected abstract void m_809();

   protected abstract void m_808();

   protected void m_5558(JsonObject var1) {
      String var2 = new GsonBuilder().setPrettyPrinting().create().toJson(var1);
      Path var3 = this.f_15980.toPath();
      Path var4 = null;

      try {
         Files.createDirectories(var3.getParent());
         var4 = Files.createTempFile(var3.getParent(), this.f_15977 + "-", ".tmp");
         Files.writeString(var4, var2);
         try {
            Files.move(var4, var3, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
         } catch (AtomicMoveNotSupportedException var6) {
            Files.move(var4, var3, StandardCopyOption.REPLACE_EXISTING);
         }
      } catch (IOException var7) {
         throw new IllegalStateException("Could not save config " + var3, var7);
      } finally {
         if (var4 != null) {
            try {
               Files.deleteIfExists(var4);
            } catch (IOException ignored) {
            }
         }
      }
   }

   public boolean m_5559() {
      this.m_5556();

      try {
         this.m_809();
         return true;
      } catch (Exception var2) {
         LoggerFactory.getLogger(ConfigStorage.class).error("Could not save config {}", this.f_15980, var2);
         return false;
      }
   }

   public boolean m_5560() {
      this.m_5556();

      try {
         this.m_808();
         return true;
      } catch (Exception var2) {
         LoggerFactory.getLogger(ConfigStorage.class).error(f_15984, this.f_15980, var2);
         return false;
      }
   }
}
