package dev.dimasik.client.system.visual;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;

/** Bounded, read-only map of loaded terrain. Never creates chunks or changes blocks. */
public final class SeasonalTerrainCache implements AutoCloseable {
    public static final int SIZE = 128;
    private static final float NO_SURFACE = -100000;
    private static final long UPDATE_INTERVAL = 100_000_000L;
    private static final long REFRESH_INTERVAL = 1_500_000_000L;
    private final LevelChunk[] chunks = new LevelChunk[64];
    private final long[] scanned = new long[64];
    private final float[] appeared = new float[64];
    private final BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
    private ClientLevel level;
    private GpuTexture texture;
    private GpuTextureView view;
    private GpuBuffer uploadBuffer;
    private ByteBuffer pixels;
    private long nextUpdate, epoch;
    private int minX, minZ;

    public float seconds() { return (float) ((System.nanoTime() - epoch) * 1e-9); }
    public int minX() { return minX; }
    public int minZ() { return minZ; }
    public GpuTextureView view() { return view; }

    public void update(ClientLevel world, Vec3 camera, int radiusChunks, CommandEncoder encoder) {
        if (level != world) { close(); level = world; }
        if (texture == null) {
            epoch = System.nanoTime();
            pixels = MemoryUtil.memCalloc(SIZE * SIZE * 16);
            texture = RenderSystem.getDevice().createTexture(() -> "Seasonal loaded terrain", 5,
                GpuFormat.RGBA32_FLOAT, SIZE, SIZE, 1, 1);
            view = RenderSystem.getDevice().createTextureView(texture);
            uploadBuffer = RenderSystem.getDevice().createBuffer(() -> "Seasonal terrain upload",
                GpuBuffer.USAGE_COPY_SRC | GpuBuffer.USAGE_COPY_DST, SIZE * SIZE * 16);
            upload(encoder);
        }
        long now = System.nanoTime();
        if (now < nextUpdate || radiusChunks <= 0) return;
        nextUpdate = now + UPDATE_INTERVAL;
        int cx = Mth.floor(camera.x) >> 4, cz = Mth.floor(camera.z) >> 4;
        minX = (cx - 4) << 4;
        minZ = (cz - 4) << 4;
        boolean dirty = false;
        // A slot stores a whole chunk; identity detects unloads, replacements and camera teleports.
        for (int z = cz - 4; z < cz + 4; z++) for (int x = cx - 4; x < cx + 4; x++) {
            int slot = (z & 7) * 8 + (x & 7);
            LevelChunk chunk = Math.abs(x - cx) <= radiusChunks && Math.abs(z - cz) <= radiusChunks
                ? world.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) : null;
            if (chunks[slot] != chunk) {
                chunks[slot] = chunk;
                scanned[slot] = 0;
                appeared[slot] = 0;
                clearTile(x, z);
                dirty = true;
            }
        }
        // At most 768 columns per update, 10 updates/sec. Fill nearby missing tiles first.
        for (int budget = 0; budget < 3; budget++) {
            int best = -1;
            double score = Double.POSITIVE_INFINITY;
            for (int slot = 0; slot < chunks.length; slot++) {
                LevelChunk chunk = chunks[slot];
                if (chunk == null || (scanned[slot] != 0 && now - scanned[slot] < REFRESH_INTERVAL)) continue;
                double candidate = scanned[slot] == 0
                    ? Math.abs(chunk.getPos().x() - cx) + Math.abs(chunk.getPos().z() - cz)
                    : 1000 + (scanned[slot] - now) * 1e-9;
                if (candidate < score) { score = candidate; best = slot; }
            }
            if (best < 0) break;
            if (appeared[best] == 0) appeared[best] = seconds() + 1;
            scan(chunks[best], appeared[best]);
            scanned[best] = now;
            dirty = true;
            // Avoid extending a slow frame with another chunk scan.
            if (System.nanoTime() - now > 1_500_000L) break;
        }
        if (dirty) upload(encoder);
    }

    private void scan(LevelChunk chunk, float visibleSince) {
        int baseX = chunk.getPos().x() << 4, baseZ = chunk.getPos().z() << 4;
        for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
            int wx = baseX + x, wz = baseZ + z;
            int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            int groundY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            var topState = chunk.getBlockState(block.set(wx, topY, wz));
            var topShape = surfaceShape(topState, topY);
            float top = surfaceHeight(topShape, topY);
            boolean snowCap = top != NO_SURFACE && !topState.is(Blocks.SNOW) && !topState.is(Blocks.SNOW_BLOCK)
                && (topState.getBlock() instanceof SlabBlock || Block.isFaceFull(topShape, Direction.UP));
            float canopy = topState.is(BlockTags.LEAVES) ? topY + 1 : NO_SURFACE;
            float ground = top;
            if (groundY != topY) {
                var groundState = chunk.getBlockState(block.set(wx, groundY, wz));
                ground = surfaceHeight(surfaceShape(groundState, groundY), groundY);
            }
            int offset = ((wz & 127) * SIZE + (wx & 127)) * 16;
            // Keep the timestamp for particles and autumn. Its sign marks support for a snow cap.
            pixels.putFloat(offset, top).putFloat(offset + 4, ground)
                .putFloat(offset + 8, canopy).putFloat(offset + 12, snowCap ? visibleSince : -visibleSince);
        }
    }

    private VoxelShape surfaceShape(BlockState state, int y) {
        if (y < level.getMinY() || !state.getFluidState().isEmpty()) return Shapes.empty();
        // Leaf blocks have no collision for some entities but still receive a snow dusting.
        return state.is(BlockTags.LEAVES) ? Shapes.block() : state.getCollisionShape(level, block);
    }

    private static float surfaceHeight(VoxelShape shape, int y) {
        return shape.isEmpty() ? NO_SURFACE : y + (float) shape.max(Direction.Axis.Y);
    }

    private void clearTile(int chunkX, int chunkZ) {
        int x0 = (chunkX & 7) * 16, z0 = (chunkZ & 7) * 16;
        for (int z = z0; z < z0 + 16; z++) for (int x = x0; x < x0 + 16; x++) {
            int offset = (z * SIZE + x) * 16;
            pixels.putFloat(offset, NO_SURFACE).putFloat(offset + 4, NO_SURFACE)
                .putFloat(offset + 8, NO_SURFACE).putFloat(offset + 12, 0);
        }
    }

    private void upload(CommandEncoder encoder) {
        // The direct ByteBuffer texture upload reads unsigned bytes. Buffer copies use
        // the actual RGBA32_FLOAT type, preserving negative and fractional block heights.
        encoder.writeToBuffer(uploadBuffer.slice(), pixels);
        encoder.copyBufferToTexture(uploadBuffer.slice(), 0, 0, SIZE, SIZE,
            texture, 0, 0, SIZE, SIZE, 0, 0);
    }

    @Override public void close() {
        if (view != null) view.close();
        if (texture != null) texture.close();
        if (uploadBuffer != null) uploadBuffer.close();
        if (pixels != null) MemoryUtil.memFree(pixels);
        view = null; texture = null; uploadBuffer = null; pixels = null; level = null;
        nextUpdate = 0;
        Arrays.fill(chunks, null); Arrays.fill(scanned, 0); Arrays.fill(appeared, 0);
    }
}
