package dev.dimasik.client.system.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.dimasik.client.module.misc.Optimization;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Render-thread uploads. Keep each draw's data separate for at least three frames. */
public final class VisualUpload implements AutoCloseable {
    private static final int LIMIT = 24 * 1024 * 1024;
    private static final Map<Integer, ArrayDeque<VisualUpload>> free = new HashMap<>();
    private static int allocated;
    private static long frame;
    private final GpuBuffer buffer;
    private final int capacity;
    private final ArrayDeque<VisualUpload> owner;
    private long lastUsed;
    private int length;
    private boolean closed;

    private VisualUpload(GpuBuffer buffer, int capacity, ArrayDeque<VisualUpload> owner) {
        this.buffer = buffer;
        this.capacity = capacity;
        this.owner = owner;
        this.length = capacity;
    }

    public static void beginFrame() {
        frame++;
        if (free.isEmpty()) return;
        if (!Optimization.optimizeVisuals()) {
            clear();
        } else if (frame % 60 == 0) {
            for (var queue : free.values()) {
                while (!queue.isEmpty() && frame - queue.peekFirst().lastUsed >= 120) {
                    queue.removeFirst().destroy();
                }
            }
            free.values().removeIf(ArrayDeque::isEmpty);
        }
    }

    public static void clear() {
        for (var queue : free.values()) {
            while (!queue.isEmpty()) queue.removeFirst().destroy();
        }
        free.clear();
    }

    public static VisualUpload upload(Supplier<String> label, int usage, ByteBuffer data) {
        int size = data.remaining();
        var device = RenderSystem.getDevice();
        if (Optimization.optimizeVisuals() && size > 0 && size <= 4 * 1024 * 1024) {
            // Uniform bindings need their exact range. Vertices use a slice of a size class.
            boolean vertex = usage == GpuBuffer.USAGE_VERTEX;
            int capacity = vertex ? Integer.highestOneBit(Math.max(255, size - 1)) * 2 : size;
            var queue = free.computeIfAbsent(vertex ? capacity : -capacity, ignored -> new ArrayDeque<>());
            VisualUpload slot = null;
            if (!queue.isEmpty() && frame - queue.peekFirst().lastUsed >= 3) {
                slot = queue.removeFirst();
            } else if (allocated + capacity <= LIMIT) {
                slot = new VisualUpload(device.createBuffer(label, usage | GpuBuffer.USAGE_COPY_DST, capacity), capacity, queue);
                allocated += capacity;
            }
            if (slot != null) {
                slot.length = size;
                slot.closed = false;
                try {
                    device.createCommandEncoder().writeToBuffer(slot.slice(), data);
                    return slot;
                } catch (RuntimeException | Error error) {
                    slot.destroy();
                    throw error;
                }
            }
        }
        return new VisualUpload(device.createBuffer(label, usage, data), size, null);
    }

    public GpuBuffer buffer() { return buffer; }
    public GpuBufferSlice slice() { return buffer.slice(0, length); }

    private void destroy() {
        allocated -= capacity;
        buffer.close();
    }

    @Override public void close() {
        // A slot returned twice would be handed out to two draws at once.
        if (closed) return;
        closed = true;
        if (owner == null) {
            buffer.close();
        } else {
            lastUsed = frame;
            owner.addLast(this);
        }
    }
}
