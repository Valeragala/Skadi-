package dev.dimasik.client.system.bot.world;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class BotPendingUpdateManager_PendingUpdate {
   final Vec3 playerPos;
   int sequence;
   BlockState blockState;

   BotPendingUpdateManager_PendingUpdate(int var1, BlockState var2, Vec3 var3) {
      this.sequence = var1;
      this.blockState = var2;
      this.playerPos = var3;
   }

   BotPendingUpdateManager_PendingUpdate withSequence(int var1) {
      this.sequence = var1;
      return this;
   }

   void setBlockState(BlockState var1) {
      this.blockState = var1;
   }
}
