package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class AutoTool extends Module {
   private final MultiChoiceSetting mode = new MultiChoiceSetting("Режим", new ModuleEntry("Обычный"), new ModuleEntry("Скрытый"));
   private final SliderSetting holdDelay = new SliderSetting("Задержка зажатия (мс)", 250.0F, 0.0F, 1000.0F).m_828(25.0F);
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private BlockPos holdPos;
   private long holdStart;
   private int previousSelected = -1;
   private int equippedSlot = -1;
   private int swappedSource = -1;
   private ItemStack displaced = ItemStack.EMPTY;
   private ItemStack tool = ItemStack.EMPTY;
   private LocalPlayer owner;

   public AutoTool() {
      super("AutoTool", "Автоматически берет в руку лучший инструмент для ломания блока", Category.MISC);
      this.m_795(mode, holdDelay);
   }

   @Override
   public void m_732() {
      resetHold();
      restore();
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) {
         resetHold();
         clear();
         return;
      }
      if (owner != null && owner != f_11537.player) clear();
      if (!f_11537.options.keyAttack.isDown() || f_11537.gui.screen() != null
            || !(f_11537.hitResult instanceof BlockHitResult hit) || hit.getType() != Type.BLOCK) {
         resetHold();
         restore();
         return;
      }

      // Only count time while the block is actually being mined, so a quick tap or an
      // instantly broken block never triggers a swap.
      if (!f_11537.gameMode.isDestroying()) {
         resetHold();
         return;
      }
      long now = System.currentTimeMillis();
      if (!hit.getBlockPos().equals(holdPos)) {
         holdPos = hit.getBlockPos();
         holdStart = now;
      }

      BlockState block = f_11537.level.getBlockState(hit.getBlockPos());
      int best = findBestTool(block);
      int selected = f_11537.player.getInventory().selected;
      if (best < 0 || best == selected) {
         if (best < 0) restore();
         return;
      }
      if (now - holdStart < (long) holdDelay.m_8768().floatValue()) return;

      // A different block may require another tool while the attack key is held.
      if (previousSelected >= 0) {
         restore();
         if (previousSelected >= 0) return;
         best = findBestTool(block);
         selected = f_11537.player.getInventory().selected;
         if (best < 0 || best == selected) return;
      }

      previousSelected = selected;
      equippedSlot = selected;
      owner = f_11537.player;
      if (best < 9 && mode.m_7568("Обычный")) {
         equippedSlot = best;
         f_11537.player.getInventory().setSelectedSlot(best);
      } else if (canSwap()) {
         swappedSource = best;
         displaced = f_11537.player.getInventory().getItem(selected).copy();
         tool = f_11537.player.getInventory().getItem(best).copy();
         int menuSlot = best < 9 ? best + 36 : best;
         f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
               menuSlot, selected, ContainerInput.SWAP, f_11537.player);
      } else {
         clear();
      }
   }

   private int findBestTool(BlockState block) {
      var inventory = f_11537.player.getInventory();
      int best = -1;
      float speed = 1.0F;
      // Prefer the selected tool on a tie, then a hotbar tool over an inventory swap.
      int selected = inventory.selected;
      for (int i = 0; i < 36; i++) {
         int slot = i == 0 ? selected : i <= selected ? i - 1 : i;
         ItemStack stack = inventory.getItem(slot);
         float candidate = stack.getDestroySpeed(block);
         if (candidate > speed) {
            speed = candidate;
            best = slot;
         }
      }
      return best;
   }

   private boolean canSwap() {
      return f_11537.player.containerMenu == f_11537.player.inventoryMenu
            && f_11537.player.inventoryMenu.getCarried().isEmpty();
   }

   private void restore() {
      if (previousSelected < 0) return;
      if (f_11537.player == owner) {
         var inventory = f_11537.player.getInventory();
         if (swappedSource >= 0) {
            if (f_11537.gameMode == null || !canSwap()) return;
            if (ItemStack.matches(inventory.getItem(swappedSource), displaced)
                  && inventory.getItem(equippedSlot).is(tool.getItem())) {
               int menuSlot = swappedSource < 9 ? swappedSource + 36 : swappedSource;
               f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
                     menuSlot, equippedSlot, ContainerInput.SWAP, f_11537.player);
            }
         }
         if (inventory.selected == equippedSlot) inventory.setSelectedSlot(previousSelected);
      }
      clear();
   }

   private void resetHold() {
      holdPos = null;
      holdStart = 0L;
   }

   private void clear() {
      previousSelected = -1;
      equippedSlot = -1;
      swappedSource = -1;
      displaced = ItemStack.EMPTY;
      tool = ItemStack.EMPTY;
      owner = null;
   }
}
