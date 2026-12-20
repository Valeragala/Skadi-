package dev.dimasik.client.system.inventory;

import dev.dimasik.client.module.misc.SwapSettings;
import dev.dimasik.client.system.core.MinecraftContext;
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;

/**
 * Forces the server to resend the inventory after a swap, ported from Brokke's
 * ZenithInventorySwap slot update. The click carries a deliberately wrong item hash, so the
 * server rejects it and answers with the real contents of the slot.
 */
public final class SwapSlotSync implements MinecraftContext {
   private SwapSlotSync() {
   }

   /** Resyncs the slot only when {@link SwapSettings} asks for it. */
   public static void sync() {
      if (SwapSettings.shouldUpdateSlot()) {
         force();
      }
   }

   public static void force() {
      if (f_11537.player == null || f_11537.player.connection == null) {
         return;
      }

      AbstractContainerMenu menu = f_11537.player.containerMenu;
      ItemStack stack = BuiltInRegistries.ITEM.byId(ThreadLocalRandom.current().nextInt(100)).getDefaultInstance();
      HashedStack hash = HashedStack.create(stack, f_11537.player.connection.decoratedHashOpsGenenerator());
      f_11537.player
         .connection
         .send(
            new ServerboundContainerClickPacket(
               menu.containerId, menu.getStateId(), (short)0, (byte)0, ContainerInput.PICKUP_ALL, Int2ObjectMaps.singleton(0, hash), hash
            )
         );
   }
}
