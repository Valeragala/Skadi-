package dev.dimasik.client.module.misc;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.system.core.MinecraftStartupUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.feature.AntiServerSwapComponent;
import dev.dimasik.client.system.movement.AirStuckEvent2;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.BlastFurnaceBlock;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CartographyTableBlock;
import net.minecraft.world.level.block.CopperChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LoomBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class OpenWalls extends Module {
   private final Set<Class<?>> f_15557 = Set.of(
      AbstractChestBlock.class,
      FurnaceBlock.class,
      CraftingTableBlock.class,
      CopperChestBlock.class,
      ShulkerBoxBlock.class,
      BaseEntityBlock.class,
      AnvilBlock.class,
      BeaconBlock.class,
      BlastFurnaceBlock.class,
      BrewingStandBlock.class,
      CampfireBlock.class,
      CartographyTableBlock.class,
      GrindstoneBlock.class,
      LecternBlock.class,
      LoomBlock.class,
      SmokerBlock.class,
      StonecutterBlock.class,
      LeverBlock.class
   );
   private static final String f_15558 = "Open Walls";
   private static final String f_15559 = "Позволяет открывать сундуки через стены";
   private static final double ERIDA_REACH = 1.0;
   private final CheckboxSetting swapErida = new CheckboxSetting("Свап Эриды", false);
   private final AntiServerSwapComponent swaps = new AntiServerSwapComponent();
   private final AhEvent2<AirStuckEvent2> tick = event -> this.updateOpen();
   private PendingOpen pending;

   private record PendingOpen(LocalPlayer player, BlockPos pos, double range, int selected, int deadline) {}

   public OpenWalls() {
      super(f_15558, f_15559, Category.MISC);
      this.m_795(this.swapErida);
   }

   public BlockHitResult trace(LocalPlayer player, double range) {
      return MinecraftStartupUtils.m_888(player, range, block -> this.f_15557.stream().anyMatch(type -> type.isInstance(block)));
   }

   private static boolean isErida(ItemStack stack) {
      if (!stack.is(Items.PLAYER_HEAD)) return false;
      String name = StringUtil.stripColor(stack.getHoverName().getString()).toLowerCase(Locale.ROOT)
         .replace('\u00a0', ' ').replaceAll("\\s+", " ").trim();
      if (!name.endsWith("сфера эрида")) return false;
      for (var entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
         if (entry.attribute().equals(Attributes.BLOCK_INTERACTION_RANGE) && entry.slot().test(EquipmentSlot.OFFHAND)
            && entry.modifier().operation() == AttributeModifier.Operation.ADD_VALUE && entry.modifier().amount() == ERIDA_REACH) {
            return true;
         }
      }
      return false;
   }

   private boolean canOpen(LocalPlayer player) {
      return this.m_776() && this.swapErida.m_8768() && player != null && player == f_11537.player
         && player.level() == f_11537.level && player.isAlive() && !player.isSpectator()
         && f_11537.gameMode != null && !f_11537.gameMode.isDestroying() && f_11537.gui.screen() == null
         && player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty()
         && !player.isUsingItem() && !player.isHandsBusy() && !player.getMainHandItem().is(Items.EXPERIENCE_BOTTLE);
   }

   public boolean trySwapErida(LocalPlayer player) {
      if (!this.canOpen(player)) return false;
      double range = player.blockInteractionRange();
      BlockHitResult hit = this.trace(player, range + ERIDA_REACH);
      if (hit.getType() != HitResult.Type.BLOCK || player.getEyePosition().distanceToSqr(hit.getLocation()) <= range * range) {
         return false;
      }
      if (this.pending != null) return this.pending.pos().equals(hit.getBlockPos());
      if (isErida(player.getOffhandItem())) return false;

      for (int slot = InventoryMenu.INV_SLOT_START; slot < InventoryMenu.USE_ROW_SLOT_END; slot++) {
         if (!isErida(player.inventoryMenu.getSlot(slot).getItem())) continue;
         this.pending = new PendingOpen(player, hit.getBlockPos(), range, player.getInventory().getSelectedSlot(), player.tickCount + 20);
         int source = slot;
         if (DimasikClient.m_9057().m_9049().m_2801().m_3455().m_5152().m_7568("Легитный")) {
            this.swaps.m_918("openWalls", () -> this.equipErida(source));
         } else {
            this.equipErida(source);
         }
         return true;
      }
      return false;
   }

   private void equipErida(int slot) {
      LocalPlayer player = f_11537.player;
      if (this.pending == null || !this.canOpen(player) || player != this.pending.player()
         || !isErida(player.inventoryMenu.getSlot(slot).getItem()) || isErida(player.getOffhandItem())) {
         this.pending = null;
         return;
      }
      this.swaps.m_925(Inventory.SLOT_OFFHAND, slot);
      this.swaps.m_921();
   }

   // Wait for the equipped item's attribute to reach the client before using the block.
   private void updateOpen() {
      if (this.pending == null) return;
      LocalPlayer player = this.pending.player();
      if (!this.canOpen(player) || player.tickCount >= this.pending.deadline()
         || player.getInventory().getSelectedSlot() != this.pending.selected()) {
         this.cancelOpen();
         return;
      }
      double range = player.blockInteractionRange();
      BlockHitResult hit = this.trace(player, this.pending.range() + ERIDA_REACH);
      if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(this.pending.pos())) {
         this.cancelOpen();
         return;
      }
      if (!isErida(player.getOffhandItem()) || player.getEyePosition().distanceToSqr(hit.getLocation()) > range * range) return;
      this.cancelOpen();
      f_11537.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
      player.swing(InteractionHand.MAIN_HAND);
   }

   private void cancelOpen() {
      this.pending = null;
      this.swaps.m_914().clear();
   }

   @Override
   public void m_732() {
      this.cancelOpen();
   }
}
