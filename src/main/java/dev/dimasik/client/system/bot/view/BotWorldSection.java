package dev.dimasik.client.system.bot.view;

import com.mojang.blaze3d.buffers.GpuBuffer;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;

final class BotWorldSection {
   final long pos;
   final int originX;
   final int originY;
   final int originZ;
   final Map<ChunkSectionLayer, BotWorldSection.TerrainBuffer> buffers = new EnumMap<>(ChunkSectionLayer.class);
   List<BlockEntity> blockEntities = List.of();
   boolean building;

   BotWorldSection(long var1) {
      this.pos = var1;
      this.originX = SectionPos.x(var1) << 4;
      this.originY = SectionPos.y(var1) << 4;
      this.originZ = SectionPos.z(var1) << 4;
   }

   int originX() {
      return this.originX;
   }

   int originY() {
      return this.originY;
   }

   int originZ() {
      return this.originZ;
   }

   double squaredDistanceTo(double var1, double var3, double var5) {
      double d0 = this.originX + 8.0 - var1;
      double d1 = this.originY + 8.0 - var3;
      double d2 = this.originZ + 8.0 - var5;
      return d0 * d0 + d1 * d1 + d2 * d2;
   }

   void closeBuffers() {
      for (BotWorldSection.TerrainBuffer buffer : this.buffers.values()) {
         buffer.close();
      }

      this.buffers.clear();
      this.blockEntities = List.of();
   }

   record TerrainBuffer(GpuBuffer vertexBuffer, int indexCount) implements AutoCloseable {
      @Override
      public void close() {
         this.vertexBuffer.close();
      }
   }
}
