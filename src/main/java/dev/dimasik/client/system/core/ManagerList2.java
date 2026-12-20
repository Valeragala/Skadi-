package dev.dimasik.client.system.core;

import dev.dimasik.client.system.animation.AnimationComponent3;
import dev.dimasik.client.system.chat.ChatComponent6;
import dev.dimasik.client.system.chat.FriendComponent;
import dev.dimasik.client.system.chat.FriendComponent2;
import dev.dimasik.client.system.combat.TargetComponent;
import dev.dimasik.client.system.config.ConfigComponent;
import dev.dimasik.client.system.config.ConfigStorage;
import dev.dimasik.client.system.config.JsonComponent10;
import dev.dimasik.client.system.config.JsonComponent11;
import dev.dimasik.client.system.config.JsonComponent5;
import dev.dimasik.client.system.config.JsonComponent9;
import dev.dimasik.client.system.config.StealerConfigStorage;
import dev.dimasik.client.system.inventory.InventoryComponent;
import dev.dimasik.client.system.inventory.ItemComponent3;
import dev.dimasik.client.system.visual.ColorComponent;

import dev.dimasik.client.DimasikClient;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import lombok.Generated;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStarted;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

public class ManagerList2 extends ArrayList<ConfigStorage> {
   private String f_31802;
   private final FriendComponent f_31803;
   private final AnimationComponent3 f_31804;
   private final JsonComponent9 f_31805;
   private final FriendComponent2 f_31806;
   private final StealerConfigStorage f_31807;
   private final ItemComponent3 f_31808;
   private final InventoryComponent f_31809;
   private final TargetComponent f_31810;
   private final ConfigComponent f_31811;
   private final ColorComponent f_31812;
   private final JsonComponent10 f_31813;
   private final JsonComponent5 f_31814;
   private final JsonComponent11 f_31815;
   private final ClientUserList f_31816;
   private static final String f_31817 = "auto";
   private static final String f_31818 = "Auto Save Thread";
   private static final String f_31821 = "dimasik/configs/custom";
   private static final String f_31822 = "Created configs folder.";
   private static final String f_31823 = "Failed to create configs folder.";
   private static final String f_31824 = ".conf";
   private static final String ACTIVE_CONFIG_FILE = "dimasik/configs/active-config.txt";

   @Generated
   public JsonComponent10 m_8842() {
      return this.f_31813;
   }

   @Generated
   public FriendComponent2 m_8843() {
      return this.f_31806;
   }

   @Generated
   public FriendComponent m_8844() {
      return this.f_31803;
   }

   public boolean saveModuleSettings() {
      boolean saved = this.f_31803.m_5559();
      var bot = dev.dimasik.client.system.bot.net.BotAttach.getModuleOwner();
      if (bot != null && bot.auction != null) saved = bot.auction.saveAuctionSettings() && saved;
      if (this.f_31802 != null) {
         saved = new FriendComponent(f_31821, this.f_31802).m_5559() && saved;
      }
      return saved;
   }

   @Generated
   public ItemComponent3 m_8845() {
      return this.f_31808;
   }

   @Generated
   public StealerConfigStorage m_8846() {
      return this.f_31807;
   }

   public void m_8847() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.getResourceManager() != null) {
         var1.execute(this::m_8855);
      } else {
         ClientLifecycleEvents.CLIENT_STARTED.register((ClientStarted)var1x -> var1x.execute(this::m_8855));
      }
   }

   @Generated
   public ConfigComponent m_8848() {
      return this.f_31811;
   }

   public void m_8849(String var1) {
      this.f_31802 = var1;
      Path marker = this.m_8867();
      try {
         if (var1 == null) {
            Files.deleteIfExists(marker);
         } else {
            Files.createDirectories(marker.getParent());
            Files.writeString(marker, var1);
         }
      } catch (IOException e) {
         LoggerFactory.getLogger(ManagerList2.class).error("Could not store active config {}", var1, e);
      }
   }

   public void m_8851() {
      if (DimasikClient.m_9057() == null
         || DimasikClient.m_9057().m_9049() == null
         || DimasikClient.m_9057().m_9049().m_2805() == null
         || !DimasikClient.m_9057().m_9049().m_2805().m_1652()) {
         for (ConfigStorage var2 : this) {
            var2.m_5559();
         }

         if (this.f_31802 != null) {
            new FriendComponent(f_31821, this.f_31802).m_5559();
         }
      }
   }

   @Generated
   public TargetComponent m_8852() {
      return this.f_31810;
   }

   @Generated
   public InventoryComponent m_8854() {
      return this.f_31809;
   }

   public void m_8855() {
      for (ConfigStorage var2 : this) {
         var2.m_5560();
      }

      this.m_8868();
      this.f_31816.m_1249();
   }

   private Path m_8867() {
      return new File(Minecraft.getInstance().gameDirectory, ACTIVE_CONFIG_FILE).toPath();
   }

   private static String m_8869(String name) {
      if (name == null || name.isBlank()) {
         return null;
      }
      String normalized = name.endsWith(f_31824) ? name.substring(0, name.length() - f_31824.length()) : name;
      if (normalized.isBlank() || normalized.equals(".") || normalized.equals("..")
         || normalized.indexOf('/') >= 0 || normalized.indexOf('\\') >= 0 || normalized.indexOf(':') >= 0) {
         return null;
      }
      return normalized;
   }

   private File m_8870(String name) {
      File directory = new File(Minecraft.getInstance().gameDirectory, f_31821);
      File plain = new File(directory, name);
      return plain.isFile() ? plain : new File(directory, name + f_31824);
   }

   public boolean m_8871(String name) {
      String normalized = m_8869(name);
      if (normalized == null || !this.m_8870(normalized).isFile()) {
         return false;
      }
      if (this.f_31802 != null && !this.f_31802.equals(normalized)
         && !new FriendComponent(f_31821, this.f_31802).m_5559()) {
         return false;
      }
      if (!new FriendComponent(f_31821, normalized).m_5560()) {
         return false;
      }
      this.m_8849(normalized);
      return true;
   }

   public boolean m_8872(String name) {
      String normalized = m_8869(name);
      if (normalized == null) {
         return false;
      }
      if (this.f_31802 != null && !this.f_31802.equals(normalized)
         && !new FriendComponent(f_31821, this.f_31802).m_5559()) {
         return false;
      }
      if (!new FriendComponent(f_31821, normalized).m_5559()) {
         return false;
      }
      this.m_8849(normalized);
      return true;
   }

   public void m_8873(String name) {
      String normalized = m_8869(name);
      if (normalized != null && normalized.equals(this.f_31802)) {
         this.m_8849(null);
      }
   }

   private void m_8868() {
      Path marker = this.m_8867();
      if (!Files.isRegularFile(marker)) {
         this.f_31802 = null;
         return;
      }
      try {
         String name = m_8869(Files.readString(marker).trim());
         this.f_31802 = null;
         if (name == null || !this.m_8870(name).isFile()
            || !new FriendComponent(f_31821, name).m_5560()) {
            this.m_8849(null);
         } else {
            this.f_31802 = name;
         }
      } catch (IOException e) {
         LoggerFactory.getLogger(ManagerList2.class).error("Could not read active config", e);
         this.f_31802 = null;
      }
   }

   @Generated
   public JsonComponent5 m_8856() {
      return this.f_31814;
   }

   @Generated
   public ClientUserList m_8857() {
      return this.f_31816;
   }

   public ManagerList2(ClientUserList var1, ChatComponent6 var2) {
      this.f_31802 = null;
      this.f_31816 = var1;
      this.f_31803 = new FriendComponent();
      this.f_31804 = new AnimationComponent3();
      this.f_31805 = new JsonComponent9();
      this.f_31806 = new FriendComponent2();
      this.f_31807 = new StealerConfigStorage();
      this.f_31808 = new ItemComponent3();
      this.f_31809 = new InventoryComponent();
      this.f_31810 = new TargetComponent();
      this.f_31811 = new ConfigComponent();
      this.f_31812 = new ColorComponent(var1);
      this.f_31813 = new JsonComponent10(var2);
      this.f_31814 = new JsonComponent5();
      this.f_31815 = new JsonComponent11();
      this.add(this.f_31812);
      this.add(this.f_31803);
      this.add(this.f_31804);
      this.add(this.f_31805);
      this.add(this.f_31806);
      this.add(this.f_31807);
      this.add(this.f_31808);
      this.add(this.f_31809);
      this.add(this.f_31810);
      this.add(this.f_31811);
      this.add(this.f_31813);
      this.add(this.f_31814);
      this.add(this.f_31815);
      var1.m_1258(this.f_31812::m_5559);
      var2.m_5532(this.f_31813::m_5559);
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> this.m_8851());
   }

   @Generated
   public ColorComponent m_8858() {
      return this.f_31812;
   }

   @Generated
   public AnimationComponent3 m_8859() {
      return this.f_31804;
   }

   @Generated
   public JsonComponent11 m_8860() {
      return this.f_31815;
   }

   @Generated
   public JsonComponent9 m_8861() {
      return this.f_31805;
   }

   public List<String> m_8862() {
      ArrayList var1 = new ArrayList();
      File var3 = new File(Minecraft.getInstance().gameDirectory, f_31821);
      if (!var3.exists()) {
         if (var3.mkdirs()) {
            System.out.println(f_31822);
         } else {
            System.out.println(f_31823);
         }
      }

      File[] var4 = var3.listFiles();
      if (var4 == null) {
         return var1;
      }

      for (File var8 : var4) {
         if (var8.isFile()) {
            String var9 = var8.getName();
            if (var9.endsWith(f_31824)) {
               var9 = var9.substring(0, var9.length() - f_31824.length());
            }
            if (!var1.contains(var9)) {
               var1.add(var9);
            }
         }
      }

      return var1;
   }

   @Generated
   public String m_8863() {
      return this.f_31802 == null ? f_31817 : this.f_31802;
   }
}
