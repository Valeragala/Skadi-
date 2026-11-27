package dev.dimasik.client.system.integration;

import dev.dimasik.client.system.chat.ChatUtils;
import dev.dimasik.client.system.config.JsonComponent4;
import dev.dimasik.client.system.core.ElapsedTimer;
import dev.dimasik.client.system.world.PlayerComponent3;
import java.util.Objects;

import net.minecraft.client.Minecraft;

public final class DiscordComponent2 {
   private final PlayerComponent3 f_12654;
   private final Minecraft f_12655;
   private final ElapsedTimer f_12656 = new ElapsedTimer();
   private final ElapsedTimer f_12657 = new ElapsedTimer();
   private boolean f_12658;
   private boolean f_12659;
   private long f_12660;
   private DiscordServerIcon.ServerAsset lastServerAsset;
   private static final long f_12661 = 1000L;

   private void m_4571() {
      if (this.f_12658 && this.f_12654.m_4117() && ChatUtils.m_7299()) {
         ChatUtils.m_7305(new JsonComponent4(this.f_12654, this.f_12655, this.f_12660));
         this.lastServerAsset = DiscordServerIcon.current(this.f_12655);
         this.f_12659 = true;
         this.f_12656.m_4459();
      }
   }

   public DiscordComponent2(PlayerComponent3 var1, Minecraft var2) {
      this.f_12654 = var1;
      this.f_12655 = var2;
   }

   public void m_4573() {
      if (this.f_12658 && this.f_12654.m_4117()) {
         if (!ChatUtils.m_7299()) {
            this.f_12659 = false;
            if (this.f_12657.m_4461(this.f_12654.m_4119(), true)) {
               this.m_4574();
            }
         } else {
            boolean serverChanged = !Objects.equals(this.lastServerAsset, DiscordServerIcon.current(this.f_12655));
            if (!this.f_12659 || this.f_12656.m_4461(this.f_12654.m_4118(), false)
                  || serverChanged && this.f_12656.m_4461(f_12661, false)) {
               this.m_4571();
            }
         }
      }
   }

   private void m_4574() {
      if (this.f_12658 && this.f_12654.m_4117() && !ChatUtils.m_7299()) {
         ChatUtils.m_7298((var1, var2) -> this.f_12659 = false);
         this.f_12659 = ChatUtils.m_7306(this.f_12654.m_4124(), this::m_4571);
         if (this.f_12659) {
            this.m_4571();
         }
      }
   }

   public void m_4575() {
      this.f_12658 = true;
      this.f_12659 = false;
      this.f_12660 = System.currentTimeMillis() / f_12661;
      this.f_12656.m_4459();
      this.f_12657.m_4459();
      this.m_4574();
   }

   public void m_4576() {
      this.f_12658 = false;
      this.f_12659 = false;
      ChatUtils.m_7298(null);
      if (ChatUtils.m_7299()) {
         ChatUtils.m_7307();
      }
   }
}
