package dev.dimasik.client.system.inventory;

import dev.dimasik.client.module.misc.SwapSettings;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Visible, tick-separated item use, with the same inventory-input pause as Funtime Helper. */
public final class LegitItemUse implements MinecraftContext {
   private enum Stage { IDLE, ACQUIRE, USE, RETURN, RESTORE }
   private Stage stage = Stage.IDLE;
   private LocalPlayer player;
   private Item item;
   private int source = -1, original = -1, selected = -1;
   private boolean paused, swapped, used, swing;
   private final int delayTicks;
   private int nextTick, restoreDeadline;
   private static final int RESTORE_WAIT_TICKS = 10;

   public LegitItemUse() { this(1); }
   public LegitItemUse(int delayTicks) { this.delayTicks = Math.max(1, delayTicks); }
   private ItemStack displaced = ItemStack.EMPTY, requested = ItemStack.EMPTY;

   public boolean busy() { return stage != Stage.IDLE; }
   public boolean used() { return used; }
   public boolean begin(Item item, int source, boolean swing) {
      if (busy() || f_11537.player == null || f_11537.gameMode == null || source < 0 || source > 35
         || f_11537.gui.screen() != null || f_11537.player.containerMenu != f_11537.player.inventoryMenu
         || !f_11537.player.inventoryMenu.getCarried().isEmpty() || f_11537.player.isUsingItem()) return false;
      if (!ItemUseCoordinator.acquire(this)) return false;
      this.player = f_11537.player;
      this.item = item;
      this.swing = swing;
      this.source = source;
      this.original = player.getInventory().selected;
      this.selected = source < 9 ? source : original;
      this.used = this.swapped = this.paused = false;
      this.nextTick = player.tickCount;
      this.stage = Stage.ACQUIRE;
      return true;
   }
   private boolean valid() { return player != null && f_11537.player == player && f_11537.level != null && f_11537.gameMode != null && player.isAlive(); }
   private boolean canClick() { return valid() && f_11537.gui.screen() == null && player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty(); }
   private boolean stopped() {
      if (!SwapSettings.shouldStopMovement()) return true;
      return paused && player.input.getMoveVector().lengthSquared() == 0 && !player.input.keyPresses.jump();
   }
   private void select(int slot) { player.getInventory().selected = slot; ((MultiPlayerGameModeMixin)f_11537.gameMode).syncSelectedSlot$drug(); }
   private void swap() { f_11537.gameMode.handleContainerInput(player.inventoryMenu.containerId, source, original, ContainerInput.SWAP, player); }
   /**
    * Compares by item type only: servers behind ViaVersion or with item plugins (HolyWorld) resend
    * swapped slots with slightly different components, which made an exact match fail and left the
    * displaced item (the sword) stuck in the inventory.
    */
   private boolean safeRestore() {
      ItemStack inSource = player.getInventory().getItem(source);
      ItemStack current = player.getInventory().getItem(original);
      boolean sourceOk = displaced.isEmpty() ? inSource.isEmpty() : inSource.is(displaced.getItem());
      return sourceOk && (current.isEmpty() || current.is(requested.getItem()));
   }
   private void enterRestore() { paused = false; stage = Stage.RESTORE; restoreDeadline = player.tickCount + RESTORE_WAIT_TICKS; }
   private void finish() {
      if (valid() && player.getInventory().selected == selected && selected != original) select(original);
      stage = Stage.IDLE; player = null; paused = false; swapped = false;
      ItemUseCoordinator.release(this);
   }
   public void cancel() {
      if (swapped && canClick() && safeRestore()) swap();
      else if (swapped && valid()) warn();
      finish();
   }
   private void warn() { f_11537.gui.hud.getChat().addClientSystemMessage(Component.literal("Legit: предметы изменились, проверьте инвентарь")); }
   public void onInput(AuraEvent2 event) {
      if (!SwapSettings.shouldStopMovement()) { paused = false; return; }
      if (!canClick() || !(stage == Stage.ACQUIRE && source >= 9 || stage == Stage.RESTORE)) { paused = false; return; }
      event.m_7590(0.0F); event.m_7596(0.0F); event.m_7587(false); event.m_7597(false);
      event.m_7599(false); event.m_7594(false); event.m_7604(false); event.m_7593(false);
      paused = !event.m_1581();
   }
   public void tick() {
      if (!busy()) return;
      if (!valid()) { finish(); return; }
      if (player.tickCount < nextTick) return;
      if (stage == Stage.RESTORE) {
         if (!canClick() || !stopped()) return;
         if (safeRestore()) swap();
         else if (player.tickCount < restoreDeadline) return; // server slot updates may still be in flight
         else warn();
         finish(); return;
      }
      if (stage == Stage.RETURN) {
         if (swapped) enterRestore(); else finish();
         return;
      }
      if (!canClick() || player.isUsingItem()) { if (swapped) enterRestore(); else finish(); return; }
      if (stage == Stage.ACQUIRE) {
         if (player.getInventory().selected != original || !player.getInventory().getItem(source).is(item)
            || player.getCooldowns().isOnCooldown(player.getInventory().getItem(source))) { finish(); return; }
         requested = player.getInventory().getItem(source).copy();
         if (source >= 9) {
            if (!stopped()) return;
            displaced = player.getInventory().getItem(original).copy(); swap(); swapped = true;
         } else if (selected != original) select(selected);
         stage = Stage.USE; nextTick = player.tickCount + delayTicks; return;
      }
      if (player.getInventory().selected == selected && player.getMainHandItem().is(item)
         && ItemStack.isSameItemSameComponents(player.getMainHandItem(), requested)
         && !player.getCooldowns().isOnCooldown(player.getMainHandItem())) {
         InteractionResult result = f_11537.gameMode.useItem(player, InteractionHand.MAIN_HAND);
         used = result.consumesAction();
         if (result instanceof InteractionResult.Success success) {
            if (swing && success.swingSource() == InteractionResult.SwingSource.CLIENT) player.swing(InteractionHand.MAIN_HAND);
            f_11537.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
         }
      }
      stage = Stage.RETURN; nextTick = player.tickCount + delayTicks;
   }
}
