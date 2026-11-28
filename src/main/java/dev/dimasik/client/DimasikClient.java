package dev.dimasik.client;

import dev.dimasik.client.manager.ClientManagerRegistry;
import dev.dimasik.client.system.graphics.ResourceLoader;
import dev.dimasik.client.system.chat.ChatComponent;
import dev.dimasik.client.system.core.ClientScreenState;
import dev.dimasik.client.system.chat.ChatComponent2;
import dev.dimasik.client.system.core.AutoJoinerProfileList;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.core.ClientJsonAdapter;
import dev.dimasik.client.system.social.IrcPacketRegistry;
import dev.dimasik.client.system.integration.MediaUtils;
import dev.dimasik.client.system.social.IrcSession;
import dev.dimasik.client.system.chat.ChatComponent5;
import dev.dimasik.client.system.core.ReflectionFieldUtils;
import dev.dimasik.client.system.inventory.ArrowsComponent;
import dev.dimasik.client.system.world.PendingBlockEntities;
import dev.dimasik.client.system.ui.ScreenComponent12;
import dev.dimasik.mixin.MinecraftMixin_2;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import lombok.Generated;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStarted;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.network.chat.Component;

public class DimasikClient {
   private static DimasikClient f_32383;
   private final ClientManagerRegistry f_32384;
   private final AutoJoinerProfileList f_32385;
   private final ReflectionFieldUtils f_32386;
   private final ClientScreenState f_32387;
   private static final String f_32388 = "jold1k1";
   private static final String f_32389 = "217.60.245.54";
   private static final String f_32390 = "dimasik";
   private static final String f_32391 = "Inited!";

   @Generated
   public ClientManagerRegistry m_9049() {
      return this.f_32384;
   }

   public void m_9050() {
      this.f_32384.m_2802().m_8847();
   }

   @Generated
   public ReflectionFieldUtils m_9051() {
      return this.f_32386;
   }

   @Generated
   public AutoJoinerProfileList m_9052() {
      return this.f_32385;
   }

   @Generated
   public ClientScreenState m_9053() {
      return this.f_32387;
   }

   public DimasikClient() {
      f_32383 = this;
      ClientJsonAdapter.m_7679();
      this.f_32386 = new ReflectionFieldUtils();
      this.f_32384 = new ClientManagerRegistry();
      this.f_32385 = new AutoJoinerProfileList();
      this.f_32387 = new ClientScreenState();
      Object var10004 = null;
      var10004 = null;
      IrcSession var1 = new IrcSession(f_32389, 4892, "Skadi Clienr Recod", f_32390, false);
      var1.m_9319().m_2106().m_2647(new ResourceLoader());
      ArrowsComponent.m_9905().m_9890();
      dev.dimasik.client.system.social.radmin.RadminParty.get().initialize();
      ChatComponent5.m_9420().m_9434();
      IrcPacketRegistry.m_7998(ChatComponent2.class, var1x -> {
         if (this.f_32384.m_2801().m_3416().m_776()) {
            Component var2x = MediaUtils.m_8942(var1x[0], var1x[2]);
            Minecraft.getInstance().execute(() -> AiTesterUtils.m_6731(var2x));
         }
      });
      IrcPacketRegistry.m_7998(ChatComponent.class, var1x -> {
         if (Integer.parseInt(var1x[0]) == 1) {
            this.f_32385.m_6340().m_1752().add(var1x[1]);
         } else if (Integer.parseInt(var1x[0]) == 2) {
            System.out.println(var1x[1]);
         }
      });
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)var1x -> var1.close());
      ClientChunkEvents.CHUNK_LOAD.register((world, chunk) -> PendingBlockEntities.apply(world, chunk.getPos()));
      ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
         net.minecraft.client.multiplayer.ServerData server = handler.getServerData();
         dev.dimasik.client.system.ui.LastServer.save(server);
         if (server != null) {
            net.minecraft.client.multiplayer.ServerData saved = dev.dimasik.client.system.ui.LastServer.load();
            dev.dimasik.client.system.ui.AccountServerHistory.get().recordJoin(client.getUser().getName(),
                  saved != null && saved.ip.equalsIgnoreCase(server.ip) ? saved : server);
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         PendingBlockEntities.clear();
         this.f_32384.m_2801().getAutoMineFT().disconnect();
      });
      ClientLifecycleEvents.CLIENT_STARTED.register((ClientStarted)client -> client.execute(() -> {
         ScreenComponent12 accounts = new ScreenComponent12();
         accounts.m_5560();
         String name = accounts.getSelectedAccount();
         if (name != null && name.matches("[A-Za-z0-9_]{1,16}")) {
            UUID id = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
            ((MinecraftMixin_2)client).dimasik$setSession(new User(name, id, "", Optional.empty(), Optional.empty()));
         }
      }));
      var1.m_9321();
      dev.dimasik.client.system.neural.NeuroTraining.get().initialize();
      dev.dimasik.client.system.neural.v2.NeuroTraining.get().initialize();
      this.m_9050();
      System.out.println(f_32391);
   }

   @Generated
   public static DimasikClient m_9057() {
      return f_32383;
   }
}
