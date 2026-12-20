package dev.dimasik.client.system.basefinder;

import dev.dimasik.client.system.bot.util.BotAnarchyUtil;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerInput;

/** One flight cycle. Dropping the instance cancels the remaining route, commands and auction steps. */
public final class BaseFlight {
   public record Options(String pattern, int minX, int maxX, int minZ, int maxZ, int radius,
                         boolean rtp, boolean multi, int maxAnarchy, int priceCap) {}

   private enum Phase { PREPARE, REFILL, RTP, WAIT_RTP, START, FLY, LAND, SWITCH, DONE }
   private final Minecraft mc = Minecraft.getInstance();
   private final ElytraPilot pilot = new ElytraPilot();
   private final Consumer<String> message;
   private final Runnable resetScan;
   private final Set<Integer> visited = new HashSet<>();
   private Phase phase = Phase.PREPARE;
   private Phase resume;
   private FireworkShop shop;
   private List<BlockPos> route = List.of();
   private int index, grounded, active, target;
   private long since, lastAction, retryShop, equipSince;
   private boolean teleported, sentHub, selected;
   private String error;

   public BaseFlight(Consumer<String> message, Runnable resetScan) {
      this.message = message;
      this.resetScan = resetScan;
   }

   public boolean scanning() {
      return phase == Phase.FLY;
   }

   public boolean finished() {
      return phase == Phase.DONE;
   }

   public String error() {
      return error;
   }

   public boolean expectsTransition() {
      return phase == Phase.SWITCH || phase == Phase.WAIT_RTP || phase == Phase.START || phase == Phase.PREPARE;
   }

   public void onChat(String text) {
      if (phase != Phase.WAIT_RTP) return;
      String line = text.toLowerCase(Locale.ROOT);
      if (line.contains("телепортированы") || line.contains("телепортация")) teleported = true;
   }

   private void enter(Phase next, long now) {
      phase = next;
      since = now;
      grounded = 0;
      pilot.next(now);
   }

   public void tick(Options options, int anarchy, long now) {
      if (since == 0) since = now;
      var player = mc.player;
      if (!player.isAlive() || player.isPassenger() || player.isSpectator()) {
         error = "Для облёта нужен живой игрок без транспорта.";
         return;
      }
      if (phase == Phase.SWITCH) {
         switchServer(now, anarchy);
         return;
      }
      if (phase == Phase.REFILL) {
         if (shop.tick(now, pilot.rockets(), options.priceCap)) {
            if (shop.failure != null) message.accept(shop.failure);
            retryShop = now + 60_000;
            shop = null;
            if (pilot.rockets() <= 0) error = "Нет ракет для облёта.";
            else enter(resume, now);
         }
         return;
      }
      if (mc.gui.screen() != null || player.containerMenu != player.inventoryMenu) {
         pilot.next(now);
         return;
      }
      if (phase == Phase.FLY || phase == Phase.PREPARE) {
         if (!pilot.ready(now)) {
            if (equipSince == 0) equipSince = now;
            if (now - equipSince > 2500) error = "Нужны исправные элитры.";
            return;
         }
         equipSince = 0;
      }
      switch (phase) {
         case PREPARE -> {
            if ((options.rtp && !mc.hasSingleplayerServer() || options.priceCap > 0) && !pilot.land(now)) {
               if (now - since > 60_000) error = "Не удалось приземлиться перед стартом.";
               return;
            }
            if (++grounded < 10) return;
            Phase next = options.rtp && !mc.hasSingleplayerServer() ? Phase.RTP : Phase.START;
            if (needsRefill(options, now, 191)) refill(next, now);
            else if (pilot.rockets() == 0) error = "Нет ракет для облёта.";
            else enter(next, now);
         }
         case RTP -> {
            if (!player.onGround()) {
               enter(Phase.PREPARE, now);
               return;
            }
            teleported = false;
            message.accept("Отправляю /rtp...");
            player.connection.sendCommand("rtp");
            enter(Phase.WAIT_RTP, now);
         }
         case WAIT_RTP -> {
            if (teleported || now - since >= 8000 && player.onGround()) enter(Phase.START, now);
            else if (now - since > 30_000) error = "Не удалось дождаться /rtp.";
         }
         case START -> {
            if (now - since < 1500) return;
            if (options.rtp && !mc.hasSingleplayerServer() && !player.onGround()) {
               if (now - since > 30_000) error = "Не удалось дождаться посадки после /rtp.";
               return;
            }
            route = FlightRoute.plan(options.pattern, options.minX, options.maxX, options.minZ, options.maxZ,
               options.radius, mc.level.getWorldBorder(), player.getX(), player.getZ());
            if (route.isEmpty()) {
               error = "Зона облёта за границей мира.";
               return;
            }
            active = anarchy;
            if (active > 0) visited.add(active);
            resetScan.run();
            index = 0;
            enter(Phase.FLY, now);
            announce();
         }
         case FLY -> {
            if (pilot.stuck(now)) {
               error = "Нет продвижения к точке маршрута. Облёт остановлен.";
            } else if (needsRefill(options, now, 24)) {
               resume = Phase.FLY;
               enter(Phase.LAND, now);
            } else if (pilot.rockets() == 0 && !player.isFallFlying()) {
               error = "Закончились ракеты.";
            } else if (pilot.fly(route.get(index), now)) {
               pilot.next(now);
               if (++index < route.size()) announce();
               else {
                  resume = Phase.SWITCH;
                  enter(Phase.LAND, now);
               }
            }
         }
         case LAND -> {
            if (now - since > 90_000) {
               error = "Не удалось найти место для посадки.";
               return;
            }
            if (!pilot.land(now)) {
               grounded = 0;
               return;
            }
            if (++grounded < 10) return;
            if (resume == Phase.FLY) {
               refill(Phase.FLY, now);
               return;
            }
            int limit = Math.clamp(options.maxAnarchy, 1, 100);
            target = nextAnarchy(active, limit, visited);
            if (mc.hasSingleplayerServer() || !options.multi || active < 1 || target == -1) {
               message.accept("§aОблёт завершён.");
               enter(Phase.DONE, now);
               return;
            }
            message.accept("Переход на анархию " + target + "...");
            sentHub = selected = false;
            player.connection.sendCommand("an" + target);
            lastAction = now;
            enter(Phase.SWITCH, now);
         }
         default -> {}
      }
   }

   static int nextAnarchy(int current, int limit, Set<Integer> visited) {
      for (int offset = 0; offset < limit; offset++) {
         int candidate = Math.floorMod(current + offset, limit) + 1;
         if (!visited.contains(candidate)) return candidate;
      }
      return -1;
   }

   private boolean needsRefill(Options options, long now, int threshold) {
      return options.priceCap > 0 && !mc.hasSingleplayerServer() && now >= retryShop && pilot.rockets() <= threshold;
   }

   private void refill(Phase next, long now) {
      resume = next;
      shop = new FireworkShop();
      message.accept("Пополнение запаса ракет на аукционе...");
      enter(Phase.REFILL, now);
   }

   private void announce() {
      BlockPos pos = route.get(index);
      message.accept("Точка " + (index + 1) + "/" + route.size() + " §7(X " + pos.getX() + ", Z " + pos.getZ() + ")");
   }

   private void switchServer(long now, int current) {
      if (current == target) {
         enter(Phase.PREPARE, now);
         return;
      }
      if (now - since > 15_000) {
         error = "Не удалось перейти на анархию " + target + ".";
         return;
      }
      if (selected || now - lastAction < 600) return;
      if (mc.gui.screen() instanceof ContainerScreen screen) {
         String title = screen.getTitle().getString().toLowerCase(Locale.ROOT);
         if (!(title.contains("лайт") || title.contains("lite") || title.contains("выбор сервера") || title.contains("анарх"))) return;
         var menu = screen.getMenu();
         int size = menu.getRowCount() * 9;
         int group = BotAnarchyUtil.getGroupIndex(target);
         if (size <= 18 || group >= size || menu != mc.player.containerMenu || !menu.getCarried().isEmpty()) return;
         int slot = -1;
         for (int i = 18; i < Math.min(size, 36); i++) {
            if (BotAnarchyUtil.isTargetAnarchyStack(menu.getSlot(i).getItem(), target)) {
               slot = i;
               break;
            }
         }
         int expected = 18 + target - BotAnarchyUtil.getGroupStart(target);
         if (slot < 0 && expected < size && menu.getSlot(group).getItem().hasFoil()
             && !menu.getSlot(expected).getItem().isEmpty()) slot = expected;
         mc.gameMode.handleContainerInput(menu.containerId, slot >= 0 ? slot : group, 0, ContainerInput.PICKUP, mc.player);
         if (slot >= 0) {
            selected = true;
            mc.player.closeContainer();
         }
      } else if (mc.gui.screen() == null) {
         if (!sentHub && now - since < 1500) return;
         mc.player.connection.sendCommand(sentHub ? "lite" : "hub");
         sentHub = true;
      }
      lastAction = now;
   }
}
