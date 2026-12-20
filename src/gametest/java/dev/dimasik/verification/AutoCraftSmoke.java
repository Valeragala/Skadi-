package dev.dimasik.verification;

import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.module.misc.AutoCraft;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/** Runs AutoCraft in a real survival world: 96 emeralds must become one Protection 5 piece of each kind. */
public final class AutoCraftSmoke implements FabricClientGameTest {
   @Override
   public void runTest(ClientGameTestContext ctx) {
      for (int run = 0; run < 5; run++) {
         // Like FunTime: the client keeps showing levels that the server has already taken.
         boolean staleLevel = run == 4;
         String mode = run % 2 == 0 ? "Книга рецептов" : "Сам выкладывает";
         int lag = run < 2 ? 0 : staleLevel ? 60 : 120;
         try (var session = ctx.worldBuilder().create()) {
            var server = session.getServer();
            server.runCommand("gamemode survival @a");
            server.runCommand("execute as @a at @s run tp @s ~ ~ ~ 180 0");
            server.runCommand("execute at @a run setblock ~2 ~ ~1 crafting_table");
            // Anvils wear out while merging; the module has to carry on with the next one.
            for (int z = -1; z < 2; z++) server.runCommand("execute at @a run setblock ~-2 ~ ~" + z + " damaged_anvil");
            server.runCommand("execute at @a run setblock ~2 ~ ~-1 anvil");
            server.runCommand("execute at @a run setblock ~ ~ ~2 anvil");
            server.runCommand("recipe give @a *");
            server.runCommand("item replace entity @a hotbar.0 with diamond_sword");
            for (int slot = 1; slot < 9; slot++) server.runCommand("item replace entity @a hotbar." + slot + " with stone");
            server.runCommand("item replace entity @a inventory.0 with emerald 64");
            server.runCommand("item replace entity @a inventory.1 with emerald 32");
            for (int slot = 2; slot < 5; slot++) server.runCommand("item replace entity @a inventory." + slot + " with experience_bottle 64");
            // The player's own emerald-trimmed gear must survive untouched.
            for (int slot = 5; slot < 7; slot++) {
               server.runCommand("item replace entity @a inventory." + slot + " with diamond_helmet[trim={material:emerald,pattern:dune},"
                  + "enchantments={protection:4,unbreaking:3}]");
            }
            // Leaves fewer than 16 free slots, so crafting has to alternate with the anvil.
            for (int slot = 7; slot < 20; slot++) server.runCommand("item replace entity @a inventory." + slot + " with stone");
            ctx.waitTicks(40);
            if (lag > 0) ctx.runOnClient(mc -> delayServer(mc, lag, staleLevel));
            if (staleLevel) ctx.runOnClient(mc -> mc.player.experienceLevel = 30);
            ctx.runOnClient(mc -> {
               AutoCraft module = module();
               ((MultiChoiceSetting)module.m_784().get(0)).m_1766(mode);
               mc.player.getInventory().selected = 0;
               module.m_792();
            });
            int ticks = ctx.waitFor(mc -> !module().m_776(), 4000);
            ctx.waitTicks(20);
            String report = ctx.computeOnClient(mc -> "bottles=" + count(mc, Items.EXPERIENCE_BOTTLE) + " level=" + mc.player.experienceLevel
               + " selected=" + mc.player.getInventory().selected + " emeralds=" + count(mc, Items.EMERALD) + " menu=" + mc.player.containerMenu + dump(mc));
            System.out.println("[AutoCraftSmoke] " + mode + " lag=" + lag + " stale=" + staleLevel + " ticks=" + ticks + " " + report);
            ctx.takeScreenshot("autocraft-" + (mode.startsWith("К") ? "book" : "manual"));
            ctx.runOnClient(mc -> {
               var inventory = mc.player.getInventory();
               for (var item : new net.minecraft.world.item.Item[]{
                  Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS}) {
                  int best = 0, others = 0, own = 0;
                  for (int slot = 0; slot < 36; slot++) {
                     ItemStack stack = inventory.getItem(slot);
                     if (!stack.is(item)) continue;
                     if (stack.getEnchantments().size() == 2) own++;
                     else if (level(stack) == 5) best++;
                     else others++;
                  }
                  check(best == 1 && others == 0, item + ": level5=" + best + " other=" + others + report);
                  check(own == (item == Items.DIAMOND_HELMET ? 2 : 0), "Own armour was touched" + report);
               }
               check(count(mc, Items.EMERALD) == 0, "Emeralds left" + report);
               check(inventory.selected == 0 && inventory.getItem(0).is(Items.DIAMOND_SWORD), "Hotbar was not restored" + report);
            });
         }
      }
      ctx.runOnClient(mc -> {
         var title = new net.minecraft.client.gui.screens.TitleScreen();
         mc.gui.screen = title;
         title.added();
         title.init(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      });
   }

   /** Holds back every packet from the server to reproduce the stale menu states of a real ping. */
   private static void delayServer(Minecraft mc, int millis, boolean staleLevel) {
      for (var field : net.minecraft.network.Connection.class.getDeclaredFields()) {
         if (field.getType() != io.netty.channel.Channel.class) continue;
         field.setAccessible(true);
         io.netty.channel.Channel channel;
         try {
            channel = (io.netty.channel.Channel)field.get(mc.getConnection().getConnection());
         } catch (IllegalAccessException error) {
            throw new AssertionError(error);
         }
         channel.pipeline().addBefore("packet_handler", "test_lag", new io.netty.channel.ChannelInboundHandlerAdapter() {
            private int lastLevel;

            @Override
            public void channelRead(io.netty.channel.ChannelHandlerContext context, Object packet) {
               Object message = packet;
               if (staleLevel && packet instanceof net.minecraft.network.protocol.game.ClientboundSetExperiencePacket xp) {
                  if (xp.getExperienceLevel() < this.lastLevel) {
                     message = new net.minecraft.network.protocol.game.ClientboundSetExperiencePacket(
                        xp.getExperienceProgress(), xp.getTotalExperience(), this.lastLevel);
                  }
                  this.lastLevel = xp.getExperienceLevel();
               }
               this.deliver(context, message);
            }

            private void deliver(io.netty.channel.ChannelHandlerContext context, Object message) {
               context.executor().schedule(() -> context.fireChannelRead(message), millis, java.util.concurrent.TimeUnit.MILLISECONDS);
            }
         });
         return;
      }
      throw new AssertionError("No channel");
   }

   private static AutoCraft module() {
      return DimasikClient.m_9057().m_9049().m_2801().stream()
         .filter(AutoCraft.class::isInstance).map(AutoCraft.class::cast).findFirst().orElseThrow();
   }

   private static int level(ItemStack stack) {
      return stack.getEnchantments().entrySet().stream().filter(e -> e.getKey().is(Enchantments.PROTECTION)).mapToInt(e -> e.getIntValue()).sum();
   }

   private static int count(Minecraft mc, net.minecraft.world.item.Item item) {
      int total = 0;
      for (int slot = 0; slot < 36; slot++) if (mc.player.getInventory().getItem(slot).is(item)) total += mc.player.getInventory().getItem(slot).getCount();
      return total;
   }

   private static String dump(Minecraft mc) {
      StringBuilder text = new StringBuilder();
      for (int slot = 0; slot < 36; slot++) {
         ItemStack stack = mc.player.getInventory().getItem(slot);
         if (!stack.isEmpty() && !stack.is(Items.STONE)) text.append("\n  ").append(slot).append(": ").append(stack).append(" P").append(level(stack));
      }
      return text.toString();
   }

   private static void check(boolean ok, String message) {
      if (!ok) throw new AssertionError(message);
   }
}
