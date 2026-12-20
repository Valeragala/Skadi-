package dev.dimasik.client.system.bot.view;

import dev.dimasik.client.system.bot.world.BotWorld;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.PrimitiveTopology;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.core.SectionPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;

final class BotSectionMesher {
   public BotSectionMesher() {
   }

   static BotMeshResult build(BotWorld var0, long var1) {
      int i = SectionPos.x(var1);
      int j = SectionPos.y(var1);
      int k = SectionPos.z(var1);
      LevelChunk worldchunk = var0.getChunkSource().getChunk(i, k, false);
      if (worldchunk == null) {
         return new BotMeshResult(var1, List.of(), List.of(), true);
      } else {
         int l = var0.getSectionIndexFromSectionY(j);
         if (l >= 0 && l < worldchunk.getSections().length) {
            LevelChunkSection chunksection = worldchunk.getSections()[l];
            if (chunksection.hasOnlyAir()) {
               return new BotMeshResult(var1, List.of(), List.of(), false);
            } else {
               ModelBlockRenderer modelBlockRenderer = new ModelBlockRenderer(false, false, Minecraft.getInstance().getBlockColors());
               BlockStateModelSet blockModels = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
               FluidRenderer fluidRenderer = new FluidRenderer(Minecraft.getInstance().getModelManager().getFluidStateModelSet());
               int startX = i << 4;
               int startY = j << 4;
               int startZ = k << 4;
               Map<ChunkSectionLayer, BufferBuilder> hashmap = new HashMap<>();
               Map<ChunkSectionLayer, ByteBufferBuilder> hashmap1 = new HashMap<>();
               List<BlockEntity> arraylist = new ArrayList<>();
               MutableBlockPos mutablePos = new MutableBlockPos();

               for (int y = 0; y < 16; y++) {
                  for (int z = 0; z < 16; z++) {
                     for (int x = 0; x < 16; x++) {
                        BlockState blockstate = chunksection.getBlockState(x, y, z);
                        if (!blockstate.isAir()) {
                           int wx = startX + x;
                           int wy = startY + y;
                           int wz = startZ + z;
                           mutablePos.set(wx, wy, wz);
                           if (blockstate.hasBlockEntity()) {
                              BlockEntity blockentity = var0.getBlockEntity(mutablePos);
                              if (blockentity != null) {
                                 arraylist.add(blockentity);
                              }
                           }

                           FluidState fluidstate = blockstate.getFluidState();
                           if (!fluidstate.isEmpty()) {
                              fluidRenderer.tesselate(var0, mutablePos, layer -> beginLayer(hashmap, hashmap1, layer), blockstate, fluidstate);
                           }

                           if (blockstate.getRenderShape() == RenderShape.MODEL) {
                              BlockStateModel model = blockModels.get(blockstate);
                              modelBlockRenderer.tesselateBlock((fx, fy, fz, quad, instance) -> {
                                 ChunkSectionLayer layer = quad.materialInfo().layer();
                                 BufferBuilder builder = beginLayer(hashmap, hashmap1, layer);
                                 builder.putBlockBakedQuad(fx, fy, fz, quad, instance);
                              }, x, y, z, var0, mutablePos, blockstate, model, blockstate.getSeed(mutablePos));
                           }
                        }
                     }
                  }
               }

               ArrayList<BotLayerMesh> var25 = new ArrayList<>(hashmap.size());

               for (Entry<ChunkSectionLayer, BufferBuilder> entry : hashmap.entrySet()) {
                  MeshData builtbuffer = entry.getValue().build();
                  ByteBufferBuilder bufferallocator = hashmap1.get(entry.getKey());
                  if (builtbuffer != null) {
                     var25.add(new BotLayerMesh(entry.getKey(), builtbuffer, bufferallocator));
                  } else {
                     bufferallocator.close();
                  }
               }

               return new BotMeshResult(var1, var25, arraylist, false);
            }
         } else {
            return new BotMeshResult(var1, List.of(), List.of(), false);
         }
      }
   }

   public static BufferBuilder beginLayer(Map<ChunkSectionLayer, BufferBuilder> var0, Map<ChunkSectionLayer, ByteBufferBuilder> var1, ChunkSectionLayer var2) {
      BufferBuilder bufferbuilder = var0.get(var2);
      if (bufferbuilder == null) {
         ByteBufferBuilder bufferallocator = new ByteBufferBuilder(var2.bufferSize());
         var1.put(var2, bufferallocator);
         bufferbuilder = new BufferBuilder(bufferallocator, PrimitiveTopology.QUADS, var2.vertexFormat());
         var0.put(var2, bufferbuilder);
      }

      return bufferbuilder;
   }
}
