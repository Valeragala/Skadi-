package dev.dimasik.client.system.combat.systemaim;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Minecraft 26.2 equivalents of the System AimAssist support checks. */
public final class AimSupport {
   private AimSupport() {}

   public static List<ItemStack> armorItems(LivingEntity entity) {
      return List.of(entity.getItemBySlot(EquipmentSlot.HEAD), entity.getItemBySlot(EquipmentSlot.CHEST),
         entity.getItemBySlot(EquipmentSlot.LEGS), entity.getItemBySlot(EquipmentSlot.FEET));
   }

   public static boolean hasArmor(LivingEntity entity) {
      return armorItems(entity).stream().anyMatch(stack -> !stack.isEmpty());
   }

   public static boolean isWeapon(ItemStack stack) {
      return !stack.isEmpty() && (stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES)
         || stack.is(Items.TRIDENT) || stack.is(Items.MACE));
   }

   public static boolean isBlocked(Vec3 target, Vec3 eye) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || eye.distanceToSqr(target) < 1.0E-4) return false;
      return mc.level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
         ClipContext.Fluid.NONE, mc.player)).getType() != HitResult.Type.MISS;
   }
}
