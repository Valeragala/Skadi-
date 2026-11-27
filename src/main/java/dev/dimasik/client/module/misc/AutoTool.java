package dev.dimasik.client.module.misc;

import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.event.AhEvent3;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class AutoTool extends Module {
   private final MultiChoiceSetting mode = new MultiChoiceSetting("Режим", new ModuleEntry("Обычный"), new ModuleEntry("Скрытый"));
   private final AhEvent2<AhEvent3> tickListener = this::onTick;
   private int previousSelected = -1;
   private int equippedSlot = -1;
   private int swappedSource = -1;
   private ItemStack displaced = ItemStack.EMPTY;
   private ItemStack tool = ItemStack.EMPTY;
   private LocalPlayer owner;

   public AutoTool() {
      super("AutoTool", "Автоматически берет в руку лучший инструмент для ломания блока", Category.MISC);
      this.m_795(mode);
   }

   @Override
   public void m_732() {
      restore();
   }

   private void onTick(AhEvent3 event) {
      if (f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) {
         clear();
         return;
      }
      if (owner != null && owner != f_11537.player) clear();
      if (!f_11537.options.keyAttack.isDown() || f_11537.gui.screen() != null
            || !(f_11537.hitResult instanceof BlockHitResult hit) || hit.getType() != Type.BLOCK) {
         restore();
         return;
      }

      BlockState block = f_11537.level.getBlockState(hit.getBlockPos());
      int best = findBestTool(block);
      int selected = f_11537.player.getInventory().selected;
      if (best < 0 || best == selected) {
         if (best < 0) restore();
         return;
      }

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

   private void clear() {
      previousSelected = -1;
      equippedSlot = -1;
      swappedSource = -1;
      displaced = ItemStack.EMPTY;
      tool = ItemStack.EMPTY;
      owner = null;
   }
}
