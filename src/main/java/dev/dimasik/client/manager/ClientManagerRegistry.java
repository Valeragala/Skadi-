package dev.dimasik.client.manager;

import dev.dimasik.client.system.core.ClientUserList;
import dev.dimasik.client.system.core.UnhookManager;
import dev.dimasik.client.system.combat.AutoAnchorList;
import dev.dimasik.client.system.world.BlockComponent3;
import dev.dimasik.client.system.core.Manager2;
import dev.dimasik.client.system.core.ManagerList3;
import dev.dimasik.client.system.rotation.RotationRegistry;
import dev.dimasik.client.system.hud.BetterHudElement;
import dev.dimasik.client.system.chat.ChatComponent6;
import dev.dimasik.client.system.command.SaveallCommand;
import dev.dimasik.client.system.core.Manager;
import dev.dimasik.client.system.core.ManagerList;
import dev.dimasik.client.system.core.ManagerList2;
import lombok.Generated;

public class ClientManagerRegistry {
   private final BlockComponent3 f_7764 = new BlockComponent3();
   private final ModuleManager f_7765 = new ModuleManager();
   private final SaveallCommand f_7766 = new SaveallCommand();
   private final ManagerList2 f_7767;
   private final RotationRegistry f_7768 = new RotationRegistry();
   private final AutoAnchorList f_7769 = new AutoAnchorList();
   private final ClientUserList f_7770;
   private final Manager2 f_7771;
   private final BetterHudElement f_7772;
   private final ManagerList f_7773;
   private final ManagerList3 f_7774 = new ManagerList3();
   private final Manager f_7775;
   private final ChatComponent6 f_7776;
   private final UnhookManager f_7777;

   @Generated
   public ModuleManager m_2801() {
      return this.f_7765;
   }

   @Generated
   public ManagerList2 m_2802() {
      return this.f_7767;
   }

   @Generated
   public ChatComponent6 m_2803() {
      return this.f_7776;
   }

   @Generated
   public AutoAnchorList m_2804() {
      return this.f_7769;
   }

   public ClientManagerRegistry() {
      this.f_7770 = new ClientUserList();
      this.f_7771 = new Manager2();
      this.f_7772 = new BetterHudElement(
         this.f_7765.m_3433().m_6169(),
         this.f_7765.m_3433().m_6184(),
         this.f_7765.m_3433().m_6180(),
         this.f_7765.m_3433().m_6170(),
         this.f_7765.m_3433().m_6186(),
         this.f_7765.m_3433().m_6164(),
         this.f_7765.m_3433().m_6181(),
         this.f_7765.m_3433().m_6168(),
         this.f_7765.m_3433().m_6156(),
         this.f_7765.m_3433().m_6160(),
         this.f_7765.m_3433().m_6175(),
         this.f_7765.m_3433().m_6188(),
         this.f_7765.m_3433().m_6159(),
         this.f_7765.m_3433().m_6192(),
         this.f_7765.m_3433().m_6193(),
         this.f_7765.m_3433()
      );
      this.f_7773 = new ManagerList();
      this.f_7776 = new ChatComponent6();
      this.f_7777 = new UnhookManager();
      this.f_7767 = new ManagerList2(this.f_7770, this.f_7776);
      this.f_7765.m_3514().m_8543(this.f_7767.m_8854()::m_6152);
      this.f_7775 = new Manager();
   }

   @Generated
   public UnhookManager m_2805() {
      return this.f_7777;
   }

   @Generated
   public Manager2 m_2806() {
      return this.f_7771;
   }

   @Generated
   public ManagerList m_2807() {
      return this.f_7773;
   }

   @Generated
   public BetterHudElement m_2808() {
      return this.f_7772;
   }

   @Generated
   public SaveallCommand m_2809() {
      return this.f_7766;
   }

   @Generated
   public BlockComponent3 m_2810() {
      return this.f_7764;
   }

   @Generated
   public Manager m_2811() {
      return this.f_7775;
   }

   @Generated
   public ClientUserList m_2812() {
      return this.f_7770;
   }

   @Generated
   public RotationRegistry m_2813() {
      return this.f_7768;
   }

   @Generated
   public ManagerList3 m_2814() {
      return this.f_7774;
   }
}
