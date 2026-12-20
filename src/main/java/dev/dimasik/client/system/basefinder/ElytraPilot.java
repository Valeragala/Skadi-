package dev.dimasik.client.system.basefinder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/** Uses ordinary player rotation, jumps, glide requests and inventory actions. Never holds movement keys. */
final class ElytraPilot {
   private final Minecraft mc = Minecraft.getInstance();
   private long lastBoost, lastJump, lastEquip, lastGlide;
   private double nearest = Double.MAX_VALUE;
   private long lastProgress;
   private BlockPos landingSite;

   int rockets() {
      var inv = mc.player.getInventory();
      int count = 0;
      for (int i = 0; i < inv.getContainerSize(); i++) {
         if (inv.getItem(i).is(Items.FIREWORK_ROCKET)) count += inv.getItem(i).getCount();
      }
      return count;
   }

   private int slot(Item item) {
      for (int i = 0; i < 36; i++) {
         var stack = mc.player.getInventory().getItem(i);
         if (stack.is(item) && (item != Items.ELYTRA || LivingEntity.canGlideUsing(stack, EquipmentSlot.CHEST))) return i;
      }
      return -1;
   }

   private void swap(int slot, int hotbar) {
      mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId, slot, hotbar, ContainerInput.SWAP, mc.player);
   }

   boolean ready(long now) {
      var player = mc.player;
      if (LivingEntity.canGlideUsing(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)) return true;
      if (now - lastEquip < 1000 || player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) return false;
      int slot = slot(Items.ELYTRA);
      if (slot < 0) return false;
      int hotbar = slot < 9 ? slot : player.getInventory().getSelectedSlot();
      if (slot >= 9) swap(slot, hotbar);
      swap(6, hotbar);
      if (slot >= 9) swap(slot, hotbar);
      lastEquip = now;
      return false;
   }

   private void boost(long now) {
      LocalPlayer player = mc.player;
      if (!player.isFallFlying() || player.containerMenu != player.inventoryMenu || player.isUsingItem()
         || !player.inventoryMenu.getCarried().isEmpty() || now - lastBoost < 1600) return;
      if (player.getOffhandItem().is(Items.FIREWORK_ROCKET)) {
         mc.gameMode.useItem(player, InteractionHand.OFF_HAND);
      } else {
         int slot = slot(Items.FIREWORK_ROCKET);
         if (slot < 0) return;
         int original = player.getInventory().getSelectedSlot();
         if (slot >= 9) swap(slot, original);
         else player.getInventory().setSelectedSlot(slot);
         try {
            mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
         } finally {
            if (slot >= 9) swap(slot, original);
            else player.getInventory().setSelectedSlot(original);
         }
      }
      lastBoost = now;
   }

   void next(long now) {
      nearest = Double.MAX_VALUE;
      lastProgress = now;
      landingSite = null;
   }

   boolean stuck(long now) {
      return now - lastProgress > 15_000;
   }

   private void steer(double dx, double dz, float pitch) {
      LocalPlayer p = mc.player;
      float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90;
      p.setYRot(Mth.approachDegrees(p.getYRot(), yaw, 18));
      p.setXRot(Mth.approachDegrees(p.getXRot(), pitch, 10));
   }

   private void glide(long now) {
      LocalPlayer p = mc.player;
      if (!p.onGround() && !p.isFallFlying() && p.getDeltaMovement().y <= 0 && now - lastGlide > 300 && p.tryToStartFallFlying()) {
         p.connection.send(new ServerboundPlayerCommandPacket(p, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
         lastGlide = now;
      }
   }

   boolean fly(BlockPos target, long now) {
      LocalPlayer p = mc.player;
      double dx = target.getX() + .5 - p.getX(), dz = target.getZ() + .5 - p.getZ();
      double distance = Math.hypot(dx, dz);
      if (distance <= 6 || nearest <= 15 && distance > nearest + 3) return true;
      if (distance < nearest - 1) {
         nearest = distance;
         lastProgress = now;
      }
      if (!p.isFallFlying()) {
         steer(dx, dz, -45);
         if (p.onGround() && now - lastJump > 600) {
            p.jumpFromGround();
            lastJump = now;
         } else glide(now);
         if (p.isFallFlying()) boost(now);
         return false;
      }
      double desired = 130;
      for (int ahead = 4; ahead <= 36; ahead += 4) {
         int x = Mth.floor(p.getX() + ahead * dx / distance), z = Mth.floor(p.getZ() + ahead * dz / distance);
         if (mc.level.hasChunk(x >> 4, z >> 4)) {
            desired = Math.max(desired, mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 12);
         }
      }
      desired = Math.min(desired, Math.min(195, mc.level.getMaxY() - 8));
      float pitch = (float)Math.toDegrees(Math.atan2(p.getY() - desired, Math.clamp(distance, 15, 45)));
      boolean climb = p.horizontalCollision || desired - p.getY() > 36;
      steer(dx, dz, climb ? -45 : Math.clamp(pitch, -25, 12));
      double speed = p.getDeltaMovement().horizontalDistance();
      if (p.getY() < 195 && (climb || speed < .85 || p.getY() < desired - 12 && speed < .95)) boost(now);
      return false;
   }

   boolean land(long now) {
      LocalPlayer p = mc.player;
      if (p.onGround() && !p.isInWater()) return true;
      glide(now);
      if (!p.isFallFlying()) return false;
      if (landingSite == null || p.tickCount % 20 == 0) landingSite = findLand(p);
      if (landingSite == null) {
         p.setXRot(-12);
         if (p.getDeltaMovement().length() < .45) boost(now);
         return false;
      }
      double dx = landingSite.getX() + .5 - p.getX(), dz = landingSite.getZ() + .5 - p.getZ();
      double above = p.getY() - landingSite.getY();
      steer(dx, dz, above <= 5 ? -12 : above < 13 ? 3 : 18);
      return false;
   }

   private BlockPos findLand(LocalPlayer p) {
      for (int r = 0; r <= 96; r += 4) {
         for (int dx = -r; dx <= r; dx += 4) {
            for (int dz = -r; dz <= r; dz += 4) {
               if (Math.abs(dx) < r && Math.abs(dz) < r) continue;
               int x = p.getBlockX() + dx, z = p.getBlockZ() + dz;
               if (!mc.level.hasChunk(x >> 4, z >> 4)) continue;
               int y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
               BlockPos ground = new BlockPos(x, y - 1, z);
               if (mc.level.getWorldBorder().isWithinBounds(ground) && mc.level.getFluidState(ground).isEmpty()
                   && !mc.level.getBlockState(ground).isAir()) return ground.above();
            }
         }
      }
      return null;
   }
}
