package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.PrimitiveTopology;
import dev.dimasik.client.system.render.VisualUpload;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

/** Render-layer adapter: effect vertices and timing stay in Toshiba's original methods. */
public final class ToshibaRender {
    private ToshibaRender() { }

    public static final class RenderFrame {
        private final PoseStack matrices = new PoseStack();
        private final float tickDelta;
        private final GpuBufferSlice projection;

        public RenderFrame(float tickDelta, GpuBufferSlice projection) {
            this.tickDelta = tickDelta;
            this.projection = projection;
            matrices.mulPose(Minecraft.getInstance().gameRenderer.mainCamera().rotation().invert(new Quaternionf()));
        }

        /**
         * Frame for the ClickGui preview: {@code base} already carries the whole way from a block around the dummy to a
         * pixel in the preview box, so the camera rotation is not applied on top of it.
         */
        public RenderFrame(float tickDelta, GpuBufferSlice projection, org.joml.Matrix4f base) {
            this.tickDelta = tickDelta;
            this.projection = projection;
            matrices.mulPose(base);
        }
        public PoseStack getPoseStack() { return matrices; }
        public float getTickDelta() { return tickDelta; }
        public GpuBufferSlice getProjectionMatrix() { return projection; }
    }
    private record PipelineKey(PrimitiveTopology mode, boolean textured, boolean depth, boolean additive) { }
    private static final Map<PipelineKey, RenderPipeline> PIPELINES = new HashMap<>();

    public record RenderLayer(String name, PrimitiveTopology mode, Identifier texture,
                              boolean depth, boolean additive, int capacity) {
        VertexFormat format() {
            return texture == null ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION_TEX_COLOR;
        }

        RenderPipeline pipeline(boolean throughWalls) {
            PipelineKey key = new PipelineKey(mode, texture != null, depth && !throughWalls, additive);
            return PIPELINES.computeIfAbsent(key, k -> {
                String id = "dimasik:skadi/core/" + (k.textured ? "aura_bloom" : "aura_filled");
                var builder = RenderPipeline.builder()
                        .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/" + k.mode.name().toLowerCase()
                                + "_" + k.textured + "_" + k.depth + "_" + k.additive))
                        .withVertexShader(Identifier.parse(id)).withFragmentShader(Identifier.parse(id))
                        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                        .withColorTargetState(new ColorTargetState(k.additive ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT))
                        // 26.2 uses reversed depth; this is equivalent to Toshiba's LEQUAL.
                        .withDepthStencilState(new DepthStencilState(k.depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
                        .withVertexBinding(0, format()).withPrimitiveTopology(mode).withCull(false);
                if (k.textured) builder.withBindGroupLayout(BindGroupLayouts.SAMPLER0);
                return builder.build();
            });
        }
    }

    public static final class Immediate implements AutoCloseable {
        private final Map<RenderLayer, Batch> batches = new LinkedHashMap<>();
        private final boolean throughWalls;

        private final RenderFrame frame;
        public Immediate(RenderFrame frame, boolean throughWalls) { this.frame = frame; this.throughWalls = throughWalls; }

        public VertexConsumer getBuffer(RenderLayer layer) {
            return batches.computeIfAbsent(layer, Batch::new).builder;
        }

        public void draw() {
            try {
                for (var entry : batches.entrySet()) {
                    RenderLayer layer = entry.getKey();
                    try (MeshData mesh = entry.getValue().builder.build()) {
                        if (mesh == null) continue;
                        upload(layer, mesh, throughWalls, frame);
                    }
                }
            } finally {
                close();
            }
        }

        @Override public void close() {
            for (Batch batch : batches.values()) batch.bytes.close();
            batches.clear();
        }
    }

    private static final class Batch {
        final ByteBufferBuilder bytes;
        final BufferBuilder builder;
        Batch(RenderLayer layer) {
            bytes = new ByteBufferBuilder(layer.capacity);
            builder = new BufferBuilder(bytes, layer.mode, layer.format());
        }
    }

    private static void upload(RenderLayer layer, MeshData mesh, boolean throughWalls, RenderFrame frame) {
        Minecraft mc = Minecraft.getInstance();
        if (!SkadiSurface.ready()) return;
        var texture = layer.texture == null ? null : mc.getTextureManager().getTexture(layer.texture);
        var device = RenderSystem.getDevice();
        try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP " + layer.name,
                GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer())) {
            var encoder = device.createCommandEncoder();
            try (var pass = SkadiSurface.depthView() == null
                    ? encoder.createRenderPass(() -> "TargetESP", SkadiSurface.colorView(), Optional.empty())
                    : encoder.createRenderPass(() -> "TargetESP", SkadiSurface.colorView(), Optional.empty(),
                            SkadiSurface.depthView(), OptionalDouble.empty())) {
                pass.setPipeline(layer.pipeline(throughWalls));
                pass.setUniform("Projection", frame.getProjectionMatrix());
                if (texture != null) {
                    pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
                }
                pass.setVertexBuffer(0, vertices.slice());
                if (layer.mode == PrimitiveTopology.QUADS) {
                    var indices = RenderSystem.getSequentialBuffer(layer.mode);
                    int count = mesh.drawState().indexCount();
                    pass.setIndexBuffer(indices.getBuffer(count), indices.type());
                    pass.drawIndexed(count, 1, 0, 0, 0);
                } else {
                    pass.draw(mesh.drawState().vertexCount(), 1, 0, 0);
                }
            }
        }
    }
}
