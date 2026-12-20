package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import dev.dimasik.client.system.render.VisualUpload;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.*;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.*;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.util.Optional;

import net.minecraft.world.phys.Vec3;
import java.util.List;

/** Upright field anchored at the interpolated target center. The menu and world keep separate movement history and scene copies. */
public final class TargetFieldRenderer {
    // Order matches the branches in target_field.fsh.
    private static final List<String> MODES = List.of("Abyss", "Bubble", "Venom", "Mirage", "Rift",
            "Ink", "Butterfly", "Fracture", "Corruption", "Solar Flare");

    public static boolean supports(String mode) { return mode != null && MODES.contains(mode); }

    private static final float[] QUAD = {-1,-1, 1,-1, 1,1, -1,-1, 1,1, -1,1};
    private static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RG32_FLOAT).build();
    private static final BindGroupLayout LAYOUT = BindGroupLayout.builder()
            .withSampler("Tex0").withSampler("SceneDepth").withUniform("FieldUniforms", UniformType.UNIFORM_BUFFER).build();
    private static final RenderPipeline PIPELINE = pipeline("target_field");
    private static final RenderPipeline ABYSS = pipeline("abyss_volume");
    private GpuTexture sceneCopy;
    private GpuTextureView sceneView;
    private Vec3 lag;
    private long lastFrame;

    private static RenderPipeline pipeline(String shader) {
        return RenderPipeline.builder()
                .withLocation(Identifier.parse("dimasik:skadi/pipeline/targetesp/" + shader))
                .withVertexShader(Identifier.parse("dimasik:skadi/core/targetesp/" + shader))
                .withFragmentShader(Identifier.parse("dimasik:skadi/core/targetesp/" + shader))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION).withBindGroupLayout(LAYOUT)
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withVertexBinding(0, FORMAT).withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false).build();
    }

    private void snapshot(GpuTexture source) {
        var device = RenderSystem.getDevice();
        if (sceneCopy == null || sceneCopy.getWidth(0) != SkadiSurface.width() || sceneCopy.getHeight(0) != SkadiSurface.height()
                || sceneCopy.getFormat() != source.getFormat()) {
            closeScene();
            sceneCopy = device.createTexture(() -> "TargetESP field scene",
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    source.getFormat(), SkadiSurface.width(), SkadiSurface.height(), 1, 1);
            sceneView = device.createTextureView(sceneCopy);
        }
        device.createCommandEncoder().copyTextureToTexture(source, sceneCopy, 0, 0, 0, 0, 0, SkadiSurface.width(), SkadiSurface.height());
    }

    public void draw(String mode, GpuBufferSlice projection, Matrix4f model, Vec3 center, boolean depth,
                     boolean throughTarget, int a, int b, float time, float env, float hit, boolean red,
                     float height, float width, float size, float opacity, float glow) {
        var source = SkadiSurface.colorTexture();
        if (source == null || !SkadiSurface.ready() || projection == null || env <= 0.001F || opacity <= 0.001F
                || SkadiSurface.width() <= 0 || SkadiSurface.height() <= 0) return;
        int id = MODES.indexOf(mode);
        boolean sample = id == 0 || id == 1 || id == 3 || id == 7 || id == 8;
        if (sample) snapshot(source);
        var texture = sample ? sceneView : Minecraft.getInstance().getTextureManager()
                .getTexture(Identifier.parse("dimasik:skadi/textures/targetesp/glow.png")).getTextureView();
        // Read depth without attaching it as a writable target in this pass.
        var sceneDepth = SkadiSurface.depthView();
        var device = RenderSystem.getDevice();
        long now = System.nanoTime();
        if (lag == null || lag.distanceToSqr(center) > 9) lag = center;
        lag = lag.lerp(center, 1.0 - Math.exp(-8.0E-9 * (now - lastFrame)));
        lastFrame = now;
        Vec3 delta = lag.subtract(center);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var vertexData = stack.malloc(QUAD.length * Float.BYTES);
            vertexData.asFloatBuffer().put(QUAD);
            var uniformData = Std140Builder.onStack(stack, 160).putMat4f(model)
                    .putVec4((a >> 16 & 255)/255f, (a >> 8 & 255)/255f, (a & 255)/255f, opacity)
                    .putVec4((b >> 16 & 255)/255f, (b >> 8 & 255)/255f, (b & 255)/255f, time)
                    .putVec4(id, env, hit, red ? hit : 0)
                    .putVec4(height, size, glow, throughTarget ? 1 : 0)
                    .putVec4((float)delta.x, (float)delta.y, (float)delta.z, SkadiSurface.preview() ? 1 : 0)
                    .putVec4(width, depth ? 1 : 0, sceneDepth == null ? 0 : 1,
                            device.getDeviceInfo().isZZeroToOne() ? 1 : 0).get();
            try (VisualUpload vertices = VisualUpload.upload(() -> "TargetESP field vertices", GpuBuffer.USAGE_VERTEX, vertexData);
                 VisualUpload uniforms = VisualUpload.upload(() -> "TargetESP field uniforms", GpuBuffer.USAGE_UNIFORM, uniformData)) {
                var encoder = device.createCommandEncoder();
                try (var pass = encoder.createRenderPass(() -> "TargetESP field", SkadiSurface.colorView(), Optional.empty())) {
                    pass.setPipeline(id == 0 ? ABYSS : PIPELINE);
                    pass.bindTexture("SceneDepth", sceneDepth == null ? texture : sceneDepth,
                            RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                    pass.setUniform("Projection", projection);
                    pass.setUniform("FieldUniforms", uniforms.buffer());
                    pass.bindTexture("Tex0", texture, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                    pass.setVertexBuffer(0, vertices.slice());
                    pass.draw(6, 1, 0, 0);
                }
            }
        }
    }

    public void release() {
        lag = null;
        closeScene();
    }

    private void closeScene() {
        if (sceneView != null) { sceneView.close(); sceneView = null; }
        if (sceneCopy != null) { sceneCopy.close(); sceneCopy = null; }
    }
}
