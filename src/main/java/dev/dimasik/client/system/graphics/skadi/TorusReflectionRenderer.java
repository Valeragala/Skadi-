package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;

/** Toshiba torus geometry and reflection shader through the 26.2 graphics API. */
public final class TorusReflectionRenderer {
    private static final TorusReflectionRenderer INSTANCE = new TorusReflectionRenderer();
    public static TorusReflectionRenderer getInstance() { return INSTANCE; }
    private static final int SLICES = 10;
    private static final int LOOPS = 30;
    private static final int VERTS = SLICES * LOOPS * 6;
    private static final int FLOATS_PER_VERT = 6;
    private final float[] geometry = new float[VERTS * FLOATS_PER_VERT];
    private static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("Normal", GpuFormat.RGB32_FLOAT).build();
    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
            .withSampler("Tex0").withUniform("TorusUniforms", UniformType.UNIFORM_BUFFER).build();
    private static final RenderPipeline DEPTH = pipeline(true);
    private static final RenderPipeline NO_DEPTH = pipeline(false);
    private GpuTexture sceneCopy;
    private GpuTextureView sceneView;
    private GpuBufferSlice projection;
    private boolean active;
    private boolean depth;
    private float camX, camY, camZ, frequency, opacity;

    private static RenderPipeline pipeline(boolean depth) {
        return RenderPipeline.builder()
                .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/torus_" + depth))
                .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/torus_reflection"))
                .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/torus_reflection"))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(depth ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false))
                .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
    }

    public boolean begin(boolean useDepth, GpuBufferSlice proj, double camX, double camY, double camZ, float freq, float opacity) {
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (target == null || target.getColorTexture() == null || target.width <= 0 || target.height <= 0) return false;
        var source = target.getColorTexture();
        var device = RenderSystem.getDevice();
        if (sceneCopy == null || sceneCopy.getWidth(0) != target.width || sceneCopy.getHeight(0) != target.height
                || sceneCopy.getFormat() != source.getFormat()) {
            release();
            sceneCopy = device.createTexture(() -> "TargetESP torus scene",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    source.getFormat(), target.width, target.height, 1, 1);
            sceneView = device.createTextureView(sceneCopy);
        }
        device.createCommandEncoder().copyTextureToTexture(source, sceneCopy, 0, 0, 0, 0, 0, target.width, target.height);
        this.projection = proj;
        this.depth = useDepth;
        this.camX = (float) camX;
        this.camY = (float) camY;
        this.camZ = (float) camZ;
        this.frequency = freq;
        this.opacity = opacity;
        return this.active = true;
    }

    public void renderTorus(Matrix4f modelView, float outerRad, float innerRad) {
        if (!active || innerRad <= 0.0001F || outerRad <= 0.0001F) return;
        buildGeometry(outerRad, innerRad);
        var device = RenderSystem.getDevice();
        var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        ByteBuffer vertexData = MemoryUtil.memAlloc(geometry.length * Float.BYTES);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            vertexData.asFloatBuffer().put(geometry);
            var uniformData = Std140Builder.onStack(stack, 96).putMat4f(modelView)
                    .putVec4(camX, camY, camZ, frequency).putVec4(opacity, 0, 0, 0).get();
            try (GpuBuffer vertices = device.createBuffer(() -> "TargetESP torus vertices", GpuBuffer.USAGE_VERTEX, vertexData);
                 GpuBuffer uniforms = device.createBuffer(() -> "TargetESP torus uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
                var encoder = device.createCommandEncoder();
                try (var pass = target.getDepthTextureView() == null
                        ? encoder.createRenderPass(() -> "TargetESP torus", target.getColorTextureView(), Optional.empty())
                        : encoder.createRenderPass(() -> "TargetESP torus", target.getColorTextureView(), Optional.empty(),
                                target.getDepthTextureView(), OptionalDouble.empty())) {
                    pass.setPipeline(depth ? DEPTH : NO_DEPTH);
                    pass.setUniform("Projection", projection);
                    pass.setUniform("TorusUniforms", uniforms);
                    pass.bindTexture("Tex0", sceneView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                    pass.setVertexBuffer(0, vertices.slice());
                    pass.draw(VERTS, 1, 0, 0);
                }
            }
        } finally {
            MemoryUtil.memFree(vertexData);
        }
    }

    public void end() { active = false; }

    public void release() {
        active = false;
        if (sceneView != null) { sceneView.close(); sceneView = null; }
        if (sceneCopy != null) { sceneCopy.close(); sceneCopy = null; }
    }

    // Geometry below is identical to Toshiba's TorusReflectionRenderer.
    private void buildGeometry(float outerRad, float innerRad) {
        int idx = 0;
        for (int i = 0; i < SLICES; i++) {
            double t0 = 2 * Math.PI * i / SLICES;
            double t1 = 2 * Math.PI * (i + 1) / SLICES;
            for (int j = 0; j < LOOPS; j++) {
                double p0 = 2 * Math.PI * j / LOOPS;
                double p1 = 2 * Math.PI * (j + 1) / LOOPS;
                idx = putVert(idx, t0, p0, outerRad, innerRad);
                idx = putVert(idx, t1, p0, outerRad, innerRad);
                idx = putVert(idx, t1, p1, outerRad, innerRad);
                idx = putVert(idx, t0, p0, outerRad, innerRad);
                idx = putVert(idx, t1, p1, outerRad, innerRad);
                idx = putVert(idx, t0, p1, outerRad, innerRad);
            }
        }
    }

    private int putVert(int idx, double theta, double phi, float outerRad, float innerRad) {
        double cosT = Math.cos(theta), sinT = Math.sin(theta);
        double cosP = Math.cos(phi), sinP = Math.sin(phi);
        float px = (float) ((outerRad + innerRad * cosT) * cosP);
        float py = (float) ((outerRad + innerRad * cosT) * sinP);
        float pz = (float) (innerRad * sinT);
        float nx = (float) (cosT * cosP);
        float ny = (float) (cosT * sinP);
        float nz = (float) sinT;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1.0E-6F) { nx /= len; ny /= len; nz /= len; }
        geometry[idx++] = px; geometry[idx++] = py; geometry[idx++] = pz;
        geometry[idx++] = nx; geometry[idx++] = ny; geometry[idx++] = nz;
        return idx;
    }
}
