package dev.dimasik.client.module.misc;

import dev.dimasik.client.system.core.MinecraftContext;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

final class AncientSupplies implements MinecraftContext {
   private final LocalPlayer player;
   private final int original;
   private int consuming = -1, elapsed, wait;
   private boolean holding;
   int tnt, flint, pickaxe;

   AncientSupplies(LocalPlayer player) {
      this.player = player;
      original = player.getInventory().getSelectedSlot();
   }

   private int find(Predicate<ItemStack> test) {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (!stack.isEmpty() && test.test(stack)) return i;
      }
      return -1;
   }

   private static boolean buildingBlock(ItemStack stack) {
      return stack.is(Items.NETHERRACK) || stack.is(Items.COBBLESTONE) || stack.is(Items.BLACKSTONE)
         || stack.is(Items.COBBLED_DEEPSLATE) || stack.is(Items.BASALT) || stack.is(Items.STONE) || stack.is(Items.DIRT);
   }

   int buildingSlot() {
      int nether = find(stack -> stack.is(Items.NETHERRACK));
      return nether >= 0 ? nether : find(AncientSupplies::buildingBlock);
   }

   int blocks() {
      int count = 0;
      for (int i = 0; i < 9; i++) {
         ItemStack stack = player.getInventory().getItem(i);
         if (buildingBlock(stack)) count += stack.getCount();
      }
      return count;
   }

   private static boolean firePotion(ItemStack stack) {
      if (!stack.is(Items.POTION) && !stack.is(Items.SPLASH_POTION)) return false;
      var contents = stack.get(DataComponents.POTION_CONTENTS);
      if (contents != null) {
         for (var effect : contents.getAllEffects()) if (effect.getEffect().equals(MobEffects.FIRE_RESISTANCE)) return true;
      }
      return false;
   }

   String check(boolean needTnt, boolean needFlint) {
      pickaxe = find(s -> s.is(ItemTags.PICKAXES) && s.isCorrectToolForDrops(Blocks.ANCIENT_DEBRIS.defaultBlockState())
         && (!s.isDamageableItem() || s.getMaxDamage() - s.getDamageValue() > s.getMaxDamage() * 0.05));
      if (pickaxe == -1) return "Нужна кирка для древних обломков с прочностью выше 5% в хотбаре.";
      tnt = find(s -> s.is(Items.TNT));
      flint = find(s -> s.is(Items.FLINT_AND_STEEL));
      if (needTnt && tnt == -1) return "В хотбаре нет динамита.";
      if (needFlint && flint == -1) return "В хотбаре нет огнива.";
      var inv = player.getInventory();
      if (inv.getFreeSlot() < 0 && inv.getSlotWithRemainingSpace(new ItemStack(Items.ANCIENT_DEBRIS)) < 0)
         return "Нет места для древних обломков.";
      if (consuming >= 0 || wait > 0) return null;
      var fire = player.getEffect(MobEffects.FIRE_RESISTANCE);
      if (fire == null || !fire.isInfiniteDuration() && fire.getDuration() <= 100) {
         consuming = find(AncientSupplies::firePotion);
         if (consuming == -1) return "Нужно зелье огнестойкости в хотбаре.";
      } else if (player.getFoodData().getFoodLevel() <= 17) {
         consuming = find(s -> s.has(DataComponents.FOOD) && !s.is(Items.CHORUS_FRUIT));
         if (consuming == -1) return "Нужна еда в хотбаре.";
      }
      return null;
   }

   boolean busy(AncientPilot pilot) {
      if (wait > 0) {
         wait--;
         return true;
      }
      if (consuming == -1) return player.isUsingItem();
      if (elapsed == 0 && player.getInventory().getItem(consuming).is(Items.SPLASH_POTION) && !pilot.lookingDown()) return true;
      if (++elapsed == 1) {
         player.getInventory().setSelectedSlot(consuming);
      } else if (player.getInventory().getSelectedSlot() != consuming || elapsed > 80) {
         interrupt();
      } else if (elapsed == 2) {
         if (!player.getMainHandItem().is(Items.SPLASH_POTION) && !f_11537.options.keyUse.isDown()) {
            holding = true;
            f_11537.options.keyUse.setDown(true);
         }
         f_11537.gameMode.useItem(player, InteractionHand.MAIN_HAND);
      } else if (!player.isUsingItem()) {
         interrupt();
         wait = 6;
      }
      return true;
   }

   void interrupt() {
      if (holding) {
         f_11537.options.keyUse.setDown(false);
         if (player == f_11537.player && player.isUsingItem() && f_11537.gameMode != null) {
            f_11537.gameMode.releaseUsingItem(player);
         }
      }
      holding = false;
      consuming = -1;
      elapsed = 0;
   }

   void restore() {
      interrupt();
      if (player == f_11537.player) player.getInventory().setSelectedSlot(original);
   }
}
