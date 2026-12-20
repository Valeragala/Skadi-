package dev.dimasik.client.system.bot.gui;

import net.minecraft.network.chat.Component;

class BotControlScreen_1SidebarRow {
   public Component name;
   public Component score;
   public int scoreWidth;

   BotControlScreen_1SidebarRow(Component var1, Component var2, int var3) {
      this.name = var1;
      this.score = var2;
      this.scoreWidth = var3;
   }

   public int scoreWidth() {
      return this.scoreWidth;
   }

   public Component name() {
      return this.name;
   }

   public Component score() {
      return this.score;
   }
}
