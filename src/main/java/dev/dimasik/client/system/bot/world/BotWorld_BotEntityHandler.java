package dev.dimasik.client.system.bot.world;

import java.util.Arrays;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.LevelCallback;

final class BotWorld_BotEntityHandler implements LevelCallback<Entity> {
   public final BotWorld this_0;

   public BotWorld_BotEntityHandler(BotWorld var1) {
      this.this_0 = var1;
   }

   public void onCreated(Entity var1) {
   }

   public void onDestroyed(Entity var1) {
   }

   public void onTickingStart(Entity var1) {
      this.this_0.entityList.add(var1);
   }

   public void onTickingEnd(Entity var1) {
      this.this_0.entityList.remove(var1);
   }

   public void onTrackingStart(Entity var1) {
      if (var1 instanceof Player playerentity) {
         this.this_0.players.add(playerentity);
      } else if (var1 instanceof EnderDragon enderdragon) {
         this.this_0.enderDragonParts.addAll(Arrays.asList(enderdragon.getSubEntities()));
      }
   }

   public void onTrackingEnd(Entity var1) {
      var1.stopRiding();
      if (var1 instanceof Player playerentity) {
         this.this_0.players.remove(playerentity);
      } else if (var1 instanceof EnderDragon enderdragon) {
         this.this_0.enderDragonParts.removeAll(Arrays.asList(enderdragon.getSubEntities()));
      }
   }

   public void onSectionChange(Entity var1) {
   }
}
