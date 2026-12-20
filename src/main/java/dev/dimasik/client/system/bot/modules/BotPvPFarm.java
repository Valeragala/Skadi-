package dev.dimasik.client.system.bot.modules;

import dev.dimasik.client.system.bot.event.BotEventTarget;
import dev.dimasik.client.system.bot.event.BotPacketEvent;
import dev.dimasik.client.system.bot.event.BotTickEvent;
import dev.dimasik.client.system.bot.modules.api.BotModule;
import dev.dimasik.client.system.bot.net.BotPlayHandler;
import dev.dimasik.client.system.bot.world.BotPlayer;
import dev.dimasik.client.system.bot.world.BotWorld;
import dev.dimasik.client.system.bot.util.BotAnarchyUtil;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket.Handler;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

public final class BotPvPFarm extends BotModule {
   private BotPvPFarm.Stage stage = BotPvPFarm.Stage.WARP;
   private long stageSince;
   private long arrivedAt;
   private long lastAction;
   private long nextDirectionAt;
   private long lastDirectionAt;
   private int anarchy = -1;
   private BotWorld previousWorld;
   private boolean teleported;
   private boolean changedServer;
   private final Set<UUID> pvpBars = new HashSet<>();

   public BotPvPFarm() {
      super("PvPFarm", "Бег и прыжки на /warp zako по 40 секунд с перезаходом на анархию");
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.stage = BotPvPFarm.Stage.WARP;
      this.stageSince = System.currentTimeMillis();
      this.arrivedAt = 0L;
      this.lastAction = 0L;
      this.nextDirectionAt = 0L;
      this.lastDirectionAt = 0L;
      this.anarchy = -1;
      this.previousWorld = null;
      this.teleported = false;
      this.changedServer = false;
      this.pvpBars.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.previousWorld = null;
      this.pvpBars.clear();
      if (this.bot != null && this.bot.getPlayer() != null) {
         this.setMovement(this.bot.getPlayer(), false);
      }
   }

   @BotEventTarget(4)
   public void onTick(BotTickEvent event) {
      if (this.isEnabled() && this.bot != null) {
         BotPlayer player = event.getPlayer();
         BotPlayHandler handler = this.bot.getPlayHandler();
         if (player != null && event.getWorld() != null && handler != null) {
            long now = System.currentTimeMillis();
            if (this.stage != BotPvPFarm.Stage.FARM || handler.hasOpenScreen()) {
               this.setMovement(player, false);
            }

            if (!player.isAlive()) {
               this.stopWithMessage("Игрок погиб, PvPFarm отключён.");
            } else {
               int current = this.currentAnarchy(handler);
               switch (this.stage) {
                  case WARP:
                     if (handler.hasOpenScreen() || this.bot.getRct().isActive()) {
                        return;
                     }

                     if (current >= 1 && current <= 36) {
                        this.anarchy = current;
                        this.teleported = false;
                        this.arrivedAt = 0L;
                        this.stage = BotPvPFarm.Stage.WAIT_WARP;
                        this.stageSince = now;
                        handler.sendCommand("warp zako");
                        break;
                     }

                     if (now - this.stageSince >= 10000L) {
                        this.stopWithMessage("Не удалось определить анархию 1–36 для PvPFarm.");
                     }

                     return;
                  case WAIT_WARP:
                     if (now - this.stageSince >= 30000L) {
                        this.stopWithMessage("Телепортация на /warp zako не завершилась.");
                        return;
                     }

                     if (!this.teleported || handler.hasOpenScreen() || current != this.anarchy) {
                        return;
                     }

                     if (this.arrivedAt == 0L) {
                        this.arrivedAt = now;
                     }

                     if (now - this.arrivedAt >= 1000L) {
                        this.stage = BotPvPFarm.Stage.FARM;
                        this.stageSince = now;
                        this.changeDirection(player, now);
                     }
                     break;
                  case FARM:
                     if (current != this.anarchy || this.bot.getRct().isActive()) {
                        this.stopWithMessage("Анархия изменилась, PvPFarm отключён.");
                        return;
                     }

                     if (now - this.stageSince >= 40000L) {
                        this.setMovement(player, false);
                        this.stage = BotPvPFarm.Stage.REJOIN;
                        return;
                     }

                     if (handler.hasOpenScreen()) {
                        return;
                     }

                     if (now >= this.nextDirectionAt || player.horizontalCollision && now - this.lastDirectionAt >= 500L) {
                        this.changeDirection(player, now);
                     }

                     this.setMovement(player, true);
                     break;
                  case REJOIN:
                     if (handler.hasOpenScreen() || !this.pvpBars.isEmpty() || this.bot.getRct().isActive()) {
                        return;
                     }

                     this.previousWorld = event.getWorld();
                     this.changedServer = false;
                     this.arrivedAt = 0L;
                     this.stage = BotPvPFarm.Stage.WAIT_HUB;
                     this.stageSince = now;
                     this.lastAction = now;
                     handler.sendCommand("hub");
                     break;
                  case WAIT_HUB:
                     if (event.getWorld() != this.previousWorld || current != this.anarchy) {
                        this.changedServer = true;
                     }

                     if (now - this.stageSince >= 30000L) {
                        this.stopWithMessage("Не удалось перейти в хаб для перезахода.");
                        return;
                     }

                     if (this.changedServer && current != this.anarchy && now - this.lastAction >= 1000L) {
                        this.stage = BotPvPFarm.Stage.WAIT_JOIN;
                        this.stageSince = now;
                        this.lastAction = now;
                        handler.sendCommand("an" + this.anarchy);
                     } else if (now - this.lastAction >= 5000L) {
                        this.lastAction = now;
                        handler.sendCommand("hub");
                     }
                     break;
                  case WAIT_JOIN:
                     if (now - this.stageSince >= 30000L) {
                        this.stopWithMessage("Перезаход на анархию не завершился.");
                        return;
                     }

                     if (current == this.anarchy && !handler.hasOpenScreen()) {
                        if (this.arrivedAt == 0L) {
                           this.arrivedAt = now;
                        }

                        if (now - this.arrivedAt >= 2000L) {
                           this.previousWorld = null;
                           this.stage = BotPvPFarm.Stage.WARP;
                           this.stageSince = now;
                        }

                        return;
                     }

                     this.arrivedAt = 0L;
                     if (now - this.lastAction < 1000L) {
                        return;
                     }

                     this.lastAction = now;
                     if (handler.hasOpenScreen()) {
                        this.selectAnarchy(handler, player);
                     } else {
                        handler.sendCommand("lite");
                     }
               }
            }
         }
      }
   }

   @BotEventTarget
   public void onPacket(BotPacketEvent event) {
      if (this.isEnabled() && this.bot != null) {
         if (event.packet instanceof ClientboundPlayerPositionPacket
            || event.packet instanceof ClientboundRespawnPacket
            || event.packet instanceof ClientboundBossEventPacket) {
            this.bot.execute(() -> this.handlePacket(event));
         }
      }
   }

   private void handlePacket(BotPacketEvent event) {
      if (this.isEnabled()) {
         if (this.stage == BotPvPFarm.Stage.WAIT_WARP && event.packet instanceof ClientboundPlayerPositionPacket) {
            this.teleported = true;
         }

         if (event.packet instanceof ClientboundRespawnPacket) {
            this.pvpBars.clear();
            if (this.stage == BotPvPFarm.Stage.WAIT_HUB) {
               this.changedServer = true;
            }
         }

         if (event.packet instanceof ClientboundBossEventPacket packet) {
            packet.dispatch(
               new Handler() {
                  {
                     Objects.requireNonNull(BotPvPFarm.this);
                  }

                  @Override
                  public void add(
                     UUID id, Component name, float progress, BossBarColor color, BossBarOverlay overlay, boolean darken, boolean music, boolean fog
                  ) {
                     this.updateName(id, name);
                  }

                  @Override
                  public void remove(UUID id) {
                     BotPvPFarm.this.pvpBars.remove(id);
                  }

                  @Override
                  public void updateName(UUID id, Component name) {
                     String text = name.getString().toLowerCase(Locale.ROOT);
                     if (!text.contains("pvp") && !text.contains("пвп")) {
                        BotPvPFarm.this.pvpBars.remove(id);
                     } else {
                        BotPvPFarm.this.pvpBars.add(id);
                     }
                  }
               }
            );
         }
      }
   }

   private int currentAnarchy(BotPlayHandler handler) {
      int current = BotAnarchyUtil.getAnarchy(handler.getScoreboard());
      if (current == -1 && handler.playerListHeader != null) {
         current = BotAnarchyUtil.parseNumber(handler.playerListHeader.getString());
      }

      if (current == -1 && handler.playerListFooter != null) {
         current = BotAnarchyUtil.parseNumber(handler.playerListFooter.getString());
      }

      return current;
   }

   private void selectAnarchy(BotPlayHandler handler, BotPlayer player) {
      String title = handler.getCurrentScreenTitle().getString().toLowerCase(Locale.ROOT);
      if (title.contains("лайт") || title.contains("lite") || title.contains("выбор сервера") || title.contains("анарх")) {
         AbstractContainerMenu menu = player.containerMenu;
         if (menu != null && menu != player.inventoryMenu && handler.gameMode != null) {
            int group = this.anarchy <= 9 ? 0 : (this.anarchy <= 19 ? 1 : (this.anarchy <= 29 ? 2 : 3));
            int end = Math.max(0, menu.slots.size() - 36);

            for (int slot = 18; slot < Math.min(36, end); slot++) {
               ItemStack stack = menu.slots.get(slot).getItem();
               if (!stack.isEmpty() && (stack.getCount() == this.anarchy || BotAnarchyUtil.parseNumber(stack.getHoverName().getString()) == this.anarchy)) {
                  handler.gameMode.handleContainerInput(menu.containerId, slot, 0, ContainerInput.PICKUP, player);
                  player.closeContainer();
                  return;
               }
            }

            int base = group == 0 ? 1 : (group == 1 ? 10 : (group == 2 ? 20 : 30));
            int expectedSlot = 18 + this.anarchy - base;
            if (group < end && menu.slots.get(group).getItem().hasFoil() && expectedSlot < end && !menu.slots.get(expectedSlot).getItem().isEmpty()) {
               handler.gameMode.handleContainerInput(menu.containerId, expectedSlot, 0, ContainerInput.PICKUP, player);
               player.closeContainer();
            } else {
               if (group < end) {
                  handler.gameMode.handleContainerInput(menu.containerId, group, 0, ContainerInput.PICKUP, player);
               }
            }
         }
      }
   }

   private void setMovement(BotPlayer player, boolean moving) {
      if (player.input != null) {
         player.input.keyPresses = moving ? new Input(true, false, false, false, true, false, true) : Input.EMPTY;
         player.input.movementForward = moving ? 1.0F : 0.0F;
         player.input.movementSideways = 0.0F;
         if (!moving) {
            player.setSprinting(false);
         }
      }
   }

   private void changeDirection(BotPlayer player, long now) {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      float turn = random.nextFloat(45.0F, 135.0F) * (random.nextBoolean() ? 1.0F : -1.0F);
      player.setYRot(Mth.wrapDegrees(player.getYRot() + turn));
      this.lastDirectionAt = now;
      this.nextDirectionAt = now + random.nextLong(1500L, 3501L);
   }

   private void stopWithMessage(String message) {
      this.bot.systemMessage(message);
      this.disableSelf();
   }

   private static enum Stage {
      WARP,
      WAIT_WARP,
      FARM,
      REJOIN,
      WAIT_HUB,
      WAIT_JOIN;
   }
}
