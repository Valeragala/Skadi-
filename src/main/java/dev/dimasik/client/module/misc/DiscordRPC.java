package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.system.integration.DiscordComponent;
import dev.dimasik.client.system.integration.DiscordComponent2;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class DiscordRPC extends Module {
   private final DiscordComponent2 f_11513 = new DiscordComponent2(DiscordComponent.f_7068, f_11537);
   private static final String f_11515 = "DiscordRPC";
   private static final String f_11516 = "Отображает клиент в активности дискорда";

   @Override
   public void m_732() {
      this.f_11513.m_4576();
      super.m_732();
   }

   @Override
   public void m_778() {
      super.m_778();
      this.f_11513.m_4575();
   }

   public DiscordRPC() {
      super(f_11515, f_11516, Category.MISC);
      // Keep RPC current in menus too, so leaving a server clears its small image.
      ClientTickEvents.END_CLIENT_TICK.register(client -> this.f_11513.m_4573());
   }
}
