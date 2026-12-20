package dev.dimasik.client.system.bot.client;


import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.util.BotAnarchyUtil;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;

public final class BotRctService {
   public final BotClient client;
   public int anarchy;
   private long startedAt;
   private long lastAction;
   private long lastHub;
   private long lastTabClick;
   private boolean fallback;
   private boolean selectionSent;
   private int attempts;
   private int stableMenu = -1;
   private long stableRevision = -1L;

   public BotRctService(BotClient client) {
      this.client = client;
   }

   public boolean isActive() {
      return this.anarchy > 0;
   }

   public int getTargetAnarchy() {
      return this.anarchy;
   }

   public boolean isHolyWorldHere() {
      BotPlayHandler handler = this.client.getPlayHandler();
      return handler != null && handler.getBrand() != null && handler.getBrand().toLowerCase(Locale.ROOT).contains("holyworld");
   }

   public int currentAnarchyHere() {
      BotPlayHandler handler = this.client.getPlayHandler();
      if (handler == null) {
         return -1;
      } else {
         int number = BotAnarchyUtil.getAnarchy(handler.getScoreboard());
         if (number < 0 && handler.playerListHeader != null) {
            number = BotAnarchyUtil.parseNumber(handler.playerListHeader.getString());
         }

         if (number < 0 && handler.playerListFooter != null) {
            number = BotAnarchyUtil.parseNumber(handler.playerListFooter.getString());
         }

         return number;
      }
   }

   public void reconnect(int number) {
      if (number >= 1 && number <= 36) {
         this.stop();
         this.anarchy = number;
         this.startedAt = System.currentTimeMillis();
      }
   }

   public void stop() {
      this.anarchy = 0;
      this.lastAction = this.lastHub = this.lastTabClick = 0L;
      this.fallback = this.selectionSent = false;
      this.attempts = 0;
      this.stableMenu = -1;
      this.stableRevision = -1L;
   }

   public void tick() {
      this.tick(this.client.getWorld(), this.client.getPlayer());
   }

   public void tick(BotWorld world, BotPlayer player) {
      if (this.isActive()) {
         BotPlayHandler handler = this.client.getPlayHandler();
         if (handler != null && player != null) {
            long now = System.currentTimeMillis();
            if (now - this.startedAt > 10000L) {
               this.client.systemMessage("RCT: не удалось войти на анархию " + this.anarchy);
               this.stop();
            } else if (this.currentAnarchyHere() == this.anarchy && now - this.startedAt >= 150L) {
               this.stop();
            } else if (!this.selectionSent) {
               String title = handler.getCurrentScreenTitle().getString().toLowerCase(Locale.ROOT);
               if (handler.hasOpenScreen()
                  && player.containerMenu instanceof ChestMenu menu
                  && (title.contains("лайт") || title.contains("lite") || title.contains("выбор сервера") || title.contains("анарх"))) {
                  int size = menu.getContainer().getContainerSize();
                  boolean stable = this.stableMenu == menu.containerId && this.stableRevision == handler.containerContentRevision;
                  this.stableMenu = menu.containerId;
                  this.stableRevision = handler.containerContentRevision;
                  if (stable && now - this.lastAction >= 80L) {
                     int group = BotAnarchyUtil.getGroupIndex(this.anarchy);
                     int expected = 18 + this.anarchy - BotAnarchyUtil.getGroupStart(this.anarchy);
                     int slot = -1;

                     for (int i = 18; i < Math.min(36, size); i++) {
                        if (BotAnarchyUtil.isTargetAnarchyStack(menu.getSlot(i).getItem(), this.anarchy)) {
                           slot = i;
                           break;
                        }
                     }

                     if (slot < 0 && group < size && menu.getSlot(group).getItem().hasFoil() && expected < size && !menu.getSlot(expected).getItem().isEmpty()) {
                        slot = expected;
                     }

                     if (slot >= 0 && handler.gameMode != null) {
                        handler.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.PICKUP, player);
                        player.closeScreen();
                        handler.currentScreenSyncId = -1;
                        handler.currentScreenTitle = Component.empty();
                        this.selectionSent = true;
                        this.lastAction = now;
                     } else if (handler.gameMode != null && group < size && now - this.lastTabClick >= 400L) {
                        handler.gameMode.handleContainerInput(menu.containerId, group, 0, ContainerInput.PICKUP, player);
                        this.lastTabClick = this.lastAction = now;
                        this.stableMenu = -1;
                     }
                  }
               } else if (this.lastAction == 0L) {
                  handler.sendCommand("an" + this.anarchy);
                  this.lastAction = now;
               } else if (this.fallback || now - this.lastAction >= 600L) {
                  if (this.fallback && now - this.lastHub < 2000L) {
                     if (now - this.lastAction >= 250L) {
                        handler.sendCommand("lite");
                        this.lastAction = now;
                     }
                  } else {
                     if (this.attempts >= 3) {
                        this.stop();
                        return;
                     }

                     handler.sendCommand("hub");
                     this.fallback = true;
                     this.lastHub = this.lastAction = now;
                     this.attempts++;
                  }
               }
            }
         }
      }
   }

   public void onGameMessage(Component message) {
      if (this.isActive()) {
         String text = message.getString().toLowerCase(Locale.ROOT);
         if (text.contains("не удалось") || text.contains("нельзя зайти") || text.contains("already connecting")) {
            this.stop();
         }
      }
   }
}
