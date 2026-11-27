package dev.dimasik.client.module.movement;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.combat.AimbotEvent2;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.ui.screen.Screen_7;
import dev.dimasik.client.ui.screen.Screen_8;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Set;
import lombok.Generated;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SignEditScreen;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.ShulkerBoxBlock;

public class GuiMove extends Module {
   private final MultiChoiceSetting f_14588;
   private final MultiChoiceSetting f_14589;
   private final SliderSetting f_14590;
   private boolean f_14591;
   private final Set<Object> f_14592;
   private final AhEvent2<AhEvent3> f_14593;
   private final Deque<QueuedPacket> queuedInventoryClicks;
   private final AhEvent2<AimbotEvent2> outgoingPacketListener;
   private final AhEvent2<AntiServerSwapEvent> incomingPacketListener;
   private final AhEvent2<AuraEvent2> inputListener;
   private volatile boolean awaitingServerClose;
   private int stopTicks;
   private boolean movementKeysSuppressed;
   private static final String BYPASS_FUNTIME_2 = "FunTime_2";
   private static final String BYPASS_ROCK_HW = "HW&RW";
   private final Deque<ServerboundContainerClickPacket> rockHwClicks = new ArrayDeque<>();
   private final RockHwStop rockHwStop = new RockHwStop();
   private int rockHwContainerId = -1;
   private final Deque<ServerboundContainerClickPacket> grimClicks = new ArrayDeque<>();
   private AbstractContainerMenu grimMenu;
   private ContainerInput grimLastAction;
   private boolean grimCaptureNext;
   private boolean grimStationaryClick;
   private Screen grimClosingScreen;
   private boolean grimClosingNow;
   private boolean grimStoppedInput;
   private final CheckboxSetting funtimeNoContainers;
   private final Deque<ServerboundContainerClickPacket> funtimeClicks = new ArrayDeque<>();
   private AbstractContainerMenu funtimeQueuedMenu;
   private Screen funtimeClosingScreen;
   private long funtimeCloseAt;
   private boolean funtimeClosingNow;
   private int funtimeStopTicks;
   private int funtimeStoppedInputs;
   private static final String f_14594 = "GuiMove";
   private static final String f_14595 = "Свободное перемещение в гуишках";
   private static final String f_14596 = "Обход";
   private static final String f_14597 = "Никакой";
   private static final String f_14598 = "Grim";
   private static final String f_14599 = "Режим свапов";
   private static final String f_14600 = "Рейджовый";
   private static final String f_14601 = "Легитный";
   private static final String f_14602 = "Тики остановки";
   private static final float f_14603 = 4.0F;
   private static final float f_14604 = 20.0F;
   private static final String f_14605 = "Легитный";
   private static final String BYPASS_FAST = "Ускоренный";
   private static final String BYPASS_SLOW = "Медленный";

   public boolean m_5148() {
      return this.f_14591 || !this.f_14592.isEmpty();
   }

   @Generated
   public Set<Object> m_5149() {
      return this.f_14592;
   }

   public void m_5150(AhEvent3 var1) {
      if (f_11537.player == null || f_11537.level == null) {
         this.queuedInventoryClicks.clear();
         this.awaitingServerClose = false;
         this.stopTicks = 0;
         this.movementKeysSuppressed = false;
         this.clearFuntimeState();
         this.clearGrimState();
         this.clearRockHw();
         return;
      }

      this.updateFuntimeQueue();
      this.updateGrimQueue();
      this.updateRockHw();
      KeyMapping[] var2 = new KeyMapping[]{
              f_11537.options.keyUp, f_11537.options.keyDown, f_11537.options.keyLeft, f_11537.options.keyRight, f_11537.options.keyJump
      };
      Screen screen = f_11537.gui.screen();
      if (screen instanceof Screen_7 || (screen instanceof Screen_8 clickGui && clickGui.capturesKeyboardInput())
              || this.stopTicks > 0 || this.funtimeStopTicks > 0 || this.grimClosingScreen != null || this.rockHwStop.active()) {
         for (KeyMapping key : var2) {
            key.setDown(false);
         }
         this.movementKeysSuppressed = true;
      } else if (!this.awaitingServerClose && !this.m_5148() && this.queuedInventoryClicks.isEmpty()
              && (screen == null ? this.movementKeysSuppressed : this.allowsMovement(screen))) {
         this.restoreMovementKeys(var2);
         this.movementKeysSuppressed = false;
      }

      // Відправка черги, коли гравець зупинився
      if (!this.isMoving() && !this.queuedInventoryClicks.isEmpty()) {
         if (this.f_14588.m_7568(BYPASS_SLOW)) {
            AimbotUtils.m_1293(this.queuedInventoryClicks.removeFirst().packet());
         } else {
            while (!this.queuedInventoryClicks.isEmpty()) {
               AimbotUtils.m_1293(this.queuedInventoryClicks.removeFirst().packet());
            }
         }
         if (this.queuedInventoryClicks.isEmpty() && f_11537.gui.screen() == null) {
            AimbotUtils.m_1293(new ServerboundContainerClosePacket(f_11537.player.containerMenu.containerId));
         }
      }
   }

   private boolean isMoving() {
      return f_11537.player != null && f_11537.player.input.getMoveVector().lengthSquared() > 0.0F;
   }

   private boolean allowsMovement(Screen screen) {
      return screen instanceof Screen_8 || (!(screen instanceof ChatScreen)
            && !(screen instanceof SignEditScreen)
            && !(screen instanceof AnvilScreen)
            && !(screen instanceof CreativeModeInventoryScreen)
            && (!this.isFuntime2() || this.isFuntimeScreen(screen)));
   }

   private void restoreMovementKeys(KeyMapping[] keys) {
      for (KeyMapping key : keys) {
         key.setDown(InputConstants.isKeyDown(f_11537.getWindow(), key.key.getValue()));
      }
   }

   private void onOutgoingPacket(AimbotEvent2 event) {
      if (f_11537.player == null) {
         return;
      }
      Packet<?> packet = event.m_7532();
      if (this.isRockHw() && !this.m_5148()) {
         if (packet instanceof ServerboundContainerClickPacket click
               && (f_11537.gui.screen() == null
                   || f_11537.gui.screen() instanceof InventoryScreen && (this.isMoving() || !this.rockHwClicks.isEmpty()))) {
            if (this.rockHwClicks.isEmpty()) this.rockHwContainerId = click.containerId();
            if (click.containerId() == this.rockHwContainerId) {
               this.rockHwClicks.addLast(click);
               event.m_1582(true);
               if (f_11537.gui.screen() == null) this.rockHwStop.start(System.nanoTime());
               return;
            }
         }
         if (packet instanceof ServerboundContainerClosePacket && (this.isMoving() || !this.rockHwClicks.isEmpty())) {
            event.m_1582(true);
            if (!this.rockHwClicks.isEmpty()) this.rockHwStop.start(System.nanoTime());
            return;
         }
      }
      if (this.isGrim() && this.grimCaptureNext && packet instanceof ServerboundContainerClickPacket click) {
         this.grimCaptureNext = false;
         if (f_11537.player.containerMenu == f_11537.player.inventoryMenu
               && (!this.grimClicks.isEmpty() || this.grimIsMoving())) {
            if (this.grimClicks.isEmpty()) this.grimMenu = f_11537.player.inventoryMenu;
            this.grimClicks.addLast(click);
            this.grimLastAction = click.containerInput();
            event.m_1582(true);
         }
         return;
      }
      if (this.isFuntime2() && this.isFuntimeScreen(f_11537.gui.screen())
            && packet instanceof ServerboundContainerClickPacket click && click.slotNum() != -1) {
         if (this.isMoving() || f_11537.options.keyJump.isDown() || this.funtimeStopTicks > 0 || !this.funtimeClicks.isEmpty()) {
            if (this.funtimeClicks.isEmpty()) this.funtimeQueuedMenu = f_11537.player.containerMenu;
            if (this.funtimeQueuedMenu == f_11537.player.containerMenu && click.containerId() == this.funtimeQueuedMenu.containerId) {
               this.funtimeClicks.addLast(click);
               this.funtimeStopTicks = Math.max(this.funtimeStopTicks, 2);
               this.funtimeStoppedInputs = 0;
               event.m_1582(true);
            }
         }
         return;
      }
      boolean slow = this.f_14588.m_7568(BYPASS_SLOW);
      boolean inventoryBypass = slow || this.f_14588.m_7568(BYPASS_FAST);

      if (inventoryBypass && f_11537.gui.screen() instanceof InventoryScreen
              && packet instanceof ServerboundContainerClickPacket click
              && this.isMoving()) {
         boolean shulker = click.buttonNum() == 1
                 && f_11537.player.containerMenu.getCarried().getItem() instanceof BlockItem block
                 && block.getBlock() instanceof ShulkerBoxBlock;
         if (shulker) {
            this.stopTicks = Math.max(this.stopTicks, 2);
         }
         int delay = slow ? (this.queuedInventoryClicks.isEmpty() ? 1 : this.queuedInventoryClicks.size() + 1) : 2;
         this.queuedInventoryClicks.addLast(new QueuedPacket(packet, delay, shulker));
         event.m_1582(true);
      }

      if (packet instanceof ServerboundContainerClosePacket) {
         if (!this.queuedInventoryClicks.isEmpty() && this.isMoving() && f_11537.gui.screen() instanceof InventoryScreen) {
            event.m_1582(true);
            for (QueuedPacket queued : this.queuedInventoryClicks) {
               this.stopTicks = Math.max(this.stopTicks, queued.delay());
            }
         }
         this.awaitingServerClose = false;
      }
   }

   private void onIncomingPacket(AntiServerSwapEvent event) {
      if (this.isFuntime2() && f_11537.player != null && this.isFuntimeScreen(f_11537.gui.screen())
            && event.m_5619() instanceof ClientboundContainerClosePacket close
            && close.getContainerId() == f_11537.player.containerMenu.containerId) {
         event.m_1582(true);
         return;
      }
      if (!this.f_14588.m_7568(BYPASS_SLOW)) {
         return;
      }
      if (event.m_5619() instanceof ClientboundOpenScreenPacket) {
         this.awaitingServerClose = true;
      }
      if (event.m_5619() instanceof ClientboundContainerClosePacket) {
         this.awaitingServerClose = false;
      }
   }

   private void onInput(AuraEvent2 event) {
      if (this.stopTicks > 0 || this.funtimeStopTicks > 0 || this.grimClosingScreen != null || this.rockHwStop.active()) {
         event.m_7587(false);
         event.m_7597(false);
         event.m_7599(false);
         event.m_7594(false);
         event.m_7604(false);
         if (this.grimClosingScreen != null || this.rockHwStop.active()) {
            event.m_7592(false);
            event.m_7593(false);
            if (f_11537.player != null) f_11537.player.setSprinting(false);
            if (this.grimClosingScreen != null) this.grimStoppedInput = true;
            if (this.rockHwStop.active()) this.rockHwStop.stoppedInput();
         }
         event.m_7590(0.0F);
         event.m_7596(0.0F);
         if (this.stopTicks > 0) this.stopTicks--;
         if (this.funtimeStopTicks > 0) {
            this.funtimeStopTicks--;
            this.funtimeStoppedInputs++;
         }
      }
   }

   private boolean isRockHw() {
      return this.f_14588.m_7568(BYPASS_ROCK_HW);
   }

   private void updateRockHw() {
      if (!this.rockHwStop.ready(System.nanoTime())) return;
      if (f_11537.player != null && f_11537.getConnection() != null
            && f_11537.player.containerMenu.containerId == this.rockHwContainerId) {
         while (!this.rockHwClicks.isEmpty()) AimbotUtils.m_1293(this.rockHwClicks.removeFirst());
         AimbotUtils.m_1293(new ServerboundContainerClosePacket(this.rockHwContainerId));
      }
      this.clearRockHw();
   }

   private void clearRockHw() {
      this.rockHwClicks.clear();
      this.rockHwStop.reset();
      this.rockHwContainerId = -1;
   }

   private boolean isGrim() {
      return this.f_14588.m_7568(f_14598);
   }

   private boolean grimIsMoving() {
      return this.isMoving() || f_11537.player != null && f_11537.player.input.keyPresses.jump();
   }

   /** Called before vanilla mutates the local inventory and sends the click. */
   public boolean beforeGrimSlotClick(Screen screen, int button, ContainerInput action) {
      if (!this.m_776() || !this.isGrim() || !(screen instanceof InventoryScreen)
            || f_11537.player == null || f_11537.player.containerMenu != f_11537.player.inventoryMenu) return false;
      if (this.grimClosingScreen != null) return true;
      this.grimCaptureNext = false;
      if (this.grimClicks.isEmpty() && !this.grimIsMoving()) {
         this.grimStationaryClick = true;
         return false;
      }
      if (button == 1 && action == ContainerInput.PICKUP
            || this.grimLastAction == ContainerInput.PICKUP && action == ContainerInput.QUICK_MOVE
            || this.grimLastAction == ContainerInput.QUICK_MOVE && action == ContainerInput.PICKUP
            || this.grimLastAction == ContainerInput.QUICK_MOVE && action == ContainerInput.PICKUP_ALL
            || this.grimLastAction == ContainerInput.PICKUP_ALL && action == ContainerInput.QUICK_MOVE) return true;
      this.grimCaptureNext = true;
      return false;
   }

   public boolean deferGrimClose(Screen screen) {
      if (!this.m_776() || !this.isGrim() || this.grimClosingNow || !(screen instanceof InventoryScreen)
            || f_11537.player == null || f_11537.player.containerMenu != f_11537.player.inventoryMenu) return false;
      if (this.grimStationaryClick && this.grimClicks.isEmpty()) {
         this.grimStationaryClick = false;
         return false;
      }
      this.grimStationaryClick = false;
      if (this.grimClicks.isEmpty() && !this.grimIsMoving()) return false;
      this.grimClosingScreen = screen;
      this.grimStoppedInput = false;
      return true;
   }

   private void updateGrimQueue() {
      if (this.grimClosingScreen == null || !this.grimStoppedInput) return;
      Screen closing = this.grimClosingScreen;
      this.grimClosingScreen = null;
      if (f_11537.player != null && f_11537.getConnection() != null
            && f_11537.player.containerMenu == this.grimMenu) {
         while (!this.grimClicks.isEmpty()) AimbotUtils.m_1293(this.grimClicks.removeFirst());
      } else {
         this.grimClicks.clear();
      }
      this.grimMenu = null;
      this.grimLastAction = null;
      this.grimCaptureNext = false;
      this.grimStoppedInput = false;
      if (f_11537.gui.screen() == closing) {
         this.grimClosingNow = true;
         try { closing.onClose(); } finally { this.grimClosingNow = false; }
      }
   }

   private void clearGrimState() {
      this.grimClicks.clear();
      this.grimMenu = null;
      this.grimLastAction = null;
      this.grimCaptureNext = false;
      this.grimStationaryClick = false;
      this.grimClosingScreen = null;
      this.grimStoppedInput = false;
   }

   private boolean isFuntime2() {
      return this.f_14588.m_7568(BYPASS_FUNTIME_2);
   }

   private boolean isFuntimeScreen(Screen screen) {
      return screen instanceof InventoryScreen || (!this.funtimeNoContainers.m_8768() && screen instanceof ContainerScreen);
   }

   /** Called by the container screen before vanilla closes the menu. */
   public boolean deferFuntimeClose(Screen screen) {
      if (!this.m_776() || !this.isFuntime2() || this.funtimeClosingNow
            || f_11537.player == null || !this.isFuntimeScreen(screen)) return false;
      if (this.funtimeClosingScreen == null) {
         this.funtimeClosingScreen = screen;
         this.funtimeCloseAt = System.nanoTime() + 50_000_000L;
         this.funtimeStopTicks = Math.max(this.funtimeStopTicks, 2);
         this.funtimeStoppedInputs = 0;
      }
      return true;
   }

   private void updateFuntimeQueue() {
      if (!this.funtimeClicks.isEmpty() && this.funtimeStoppedInputs > 0) {
         this.flushFuntimeClicks();
      }
      if (this.funtimeClosingScreen != null) {
         if (f_11537.gui.screen() != this.funtimeClosingScreen) {
            this.funtimeClosingScreen = null;
         } else if (System.nanoTime() >= this.funtimeCloseAt && this.funtimeClicks.isEmpty()
               && this.funtimeStoppedInputs > 0) {
            Screen screen = this.funtimeClosingScreen;
            this.funtimeClosingScreen = null;
            this.funtimeClosingNow = true;
            try { screen.onClose(); } finally { this.funtimeClosingNow = false; }
         }
      }
   }

   private void flushFuntimeClicks() {
      boolean valid = f_11537.player != null && f_11537.getConnection() != null
         && this.funtimeQueuedMenu != null && f_11537.player.containerMenu == this.funtimeQueuedMenu;
      while (!this.funtimeClicks.isEmpty()) {
         ServerboundContainerClickPacket click = this.funtimeClicks.removeFirst();
         if (valid && click.containerId() == this.funtimeQueuedMenu.containerId) AimbotUtils.m_1293(click);
      }
      this.funtimeQueuedMenu = null;
   }

   private void clearFuntimeState() {
      this.funtimeClicks.clear();
      this.funtimeQueuedMenu = null;
      this.funtimeClosingScreen = null;
      this.funtimeStopTicks = 0;
      this.funtimeStoppedInputs = 0;
      this.funtimeClosingNow = false;
   }

   @Override
   public void m_732() {
      if (!this.rockHwClicks.isEmpty() && f_11537.player != null && f_11537.getConnection() != null
            && f_11537.player.containerMenu.containerId == this.rockHwContainerId) {
         while (!this.rockHwClicks.isEmpty()) AimbotUtils.m_1293(this.rockHwClicks.removeFirst());
         AimbotUtils.m_1293(new ServerboundContainerClosePacket(this.rockHwContainerId));
      }
      this.clearRockHw();
      if (f_11537.player != null && f_11537.getConnection() != null && f_11537.player.containerMenu == this.grimMenu) {
         while (!this.grimClicks.isEmpty()) AimbotUtils.m_1293(this.grimClicks.removeFirst());
      }
      this.clearGrimState();
      this.flushFuntimeClicks();
      Screen closing = this.funtimeClosingScreen;
      this.clearFuntimeState();
      if (closing != null && f_11537.gui.screen() == closing && f_11537.player != null) closing.onClose();
      if (f_11537.player != null && f_11537.getConnection() != null) {
         while (!this.queuedInventoryClicks.isEmpty()) {
            AimbotUtils.m_1293(this.queuedInventoryClicks.removeFirst().packet());
         }
      }
      this.queuedInventoryClicks.clear();
      this.awaitingServerClose = false;
      this.stopTicks = 0;
      if (this.movementKeysSuppressed && f_11537.player != null) {
         this.restoreMovementKeys(new KeyMapping[]{
                 f_11537.options.keyUp, f_11537.options.keyDown, f_11537.options.keyLeft,
                 f_11537.options.keyRight, f_11537.options.keyJump
         });
      }
      this.movementKeysSuppressed = false;
   }

   @Generated
   public MultiChoiceSetting m_5152() {
      return this.f_14589;
   }

   @Generated
   public SliderSetting m_5153() {
      return this.f_14590;
   }

   public GuiMove() {
      super(f_14594, f_14595, Category.MOVEMENT);
      this.f_14588 = new MultiChoiceSetting(f_14596, 2,
              new ModuleEntry(f_14597), new ModuleEntry(f_14598), new ModuleEntry(BYPASS_FAST), new ModuleEntry(BYPASS_SLOW), new ModuleEntry(BYPASS_FUNTIME_2), new ModuleEntry(BYPASS_ROCK_HW));
      this.funtimeNoContainers = new CheckboxSetting("Не в сундуках", true).m_822(this::isFuntime2);
      this.f_14589 = new MultiChoiceSetting(f_14599, new ModuleEntry(f_14600), new ModuleEntry(f_14601)).m_822(() -> !this.isRockHw());
      this.f_14590 = new SliderSetting(f_14602, f_14603, 0.0F, f_14604).m_828(1.0F).m_822(() -> !this.isRockHw() && this.f_14589.m_7568(f_14605));
      this.f_14591 = false;
      this.f_14592 = Collections.newSetFromMap(new IdentityHashMap<>());
      this.f_14593 = this::m_5150;
      this.queuedInventoryClicks = new ArrayDeque<>();
      this.outgoingPacketListener = this::onOutgoingPacket;
      this.incomingPacketListener = this::onIncomingPacket;
      this.inputListener = this::onInput;
      this.m_795(this.f_14588, this.funtimeNoContainers, this.f_14589, this.f_14590);
   }

   @Generated
   public AhEvent2<AhEvent3> m_5154() {
      return this.f_14593;
   }

   public void m_5155(Object var1) {
      if (var1 != null) {
         this.f_14592.remove(var1);
      }
   }

   public void m_5156(Object var1) {
      if (var1 != null) {
         this.f_14592.add(var1);
      }
   }

   @Generated
   public MultiChoiceSetting m_5157() {
      return this.f_14588;
   }

   @Generated
   public void m_5158(boolean var1) {
      this.f_14591 = var1;
   }

   static final class QueuedPacket {
      private final Packet<?> packet;
      private final int delay;
      private final boolean isShulker;

      QueuedPacket(Packet<?> packet, int delay, boolean isShulker) {
         this.packet = packet;
         this.delay = delay;
         this.isShulker = isShulker;
      }

      public Packet<?> packet() {
         return this.packet;
      }

      public int delay() {
         return this.delay;
      }

      public boolean isShulker() {
         return this.isShulker;
      }
   }
}
