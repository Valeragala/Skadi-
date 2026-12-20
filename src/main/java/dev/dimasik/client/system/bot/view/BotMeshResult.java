package dev.dimasik.client.system.bot.view;

import java.util.List;
import net.minecraft.world.level.block.entity.BlockEntity;

record BotMeshResult(long sectionPos, List<BotLayerMesh> layers, List<BlockEntity> blockEntities, boolean chunkMissing) {
}
