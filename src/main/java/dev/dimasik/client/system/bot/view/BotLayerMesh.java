package dev.dimasik.client.system.bot.view;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;

record BotLayerMesh(ChunkSectionLayer layer, MeshData buffer, ByteBufferBuilder allocator) {
}
