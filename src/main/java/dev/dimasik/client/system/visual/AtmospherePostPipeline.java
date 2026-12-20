package dev.dimasik.client.system.visual;

import dev.dimasik.client.module.misc.Optimization;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.dimasik.client.module.render.Atmosphere;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.nio.ByteBuffer;
import java.util.Optional;

/** Atmosphere post effect using the client's managed render passes and depth convention. */
public final class AtmospherePostPipeline implements AutoCloseable {
    private static final int UNIFORM_BYTES = 288;
    private final RenderPipeline pipeline = AmbienceComponent.m_2718()
        .m_2726("dimasik/atmosphere")
        .m_2734(AmbienceUtils2.m_9312("atmosphere"))
        .m_2740(AmbienceUtils2.m_9312("atmosphere"))
        .m_2719(CompareOp.ALWAYS_PASS).m_2737(false).m_2725(false).m_2727()
        .m_2739(AmbienceComponent.f_7670, PrimitiveTopology.TRIANGLES)
        .m_2729("AtmosphereUniforms", UniformType.UNIFORM_BUFFER)
        .m_2741("uScene").m_2741("uDepth").m_2741("uTerrain").m_2722();
    private final SeasonalTerrainCache terrain = new SeasonalTerrainCache();
    private final Matrix4f viewProjection = new Matrix4f();
    private final Matrix4f inverseViewProjection = new Matrix4f();
    private final Vector4f sunScreen = new Vector4f();
    private long lastFrameNanos;
    private double particleTime;
    private TextureTarget sceneCopy;
    private GpuBuffer uniforms;
    private boolean failed;

    public void reset() {
        close();
        failed = false;
        lastFrameNanos = 0;
    }

    public void render(Camera camera, Matrix4f view, Matrix4f projection, Atmosphere.VisualState state, Atmosphere.PostSettings settings) {
        Minecraft client = Minecraft.getInstance();
        if (failed || client.level == null) return;
        RenderTarget target = client.gameRenderer.mainRenderTarget();
        if (target == null || target.width < 2 || target.height < 2
            || target.getColorTexture() == null || target.getColorTexture().isClosed()
            || target.getDepthTexture() == null || target.getDepthTexture().isClosed()
            || target.getColorTextureView() == null || target.getDepthTextureView() == null) return;

        try {
            long now = System.nanoTime();
            if (lastFrameNanos != 0 && !client.isPaused()) {
                // Integrate speed instead of multiplying absolute time: slider changes must not teleport flakes.
                particleTime += Math.min((now - lastFrameNanos) * 1e-9, .1) * state.speed();
            }
            lastFrameNanos = now;
            if (sceneCopy == null) {
                sceneCopy = new TextureTarget("Atmosphere scene", target.width, target.height, false, GpuFormat.RGBA8_UNORM);
            } else if (sceneCopy.width != target.width || sceneCopy.height != target.height) {
                sceneCopy.resize(target.width, target.height);
            }
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            int radiusChunks = settings.atmosphereEnabled() && (state.mode() == 1 || state.mode() == 2)
                ? Math.min(settings.seasonalChunks(), client.options.getEffectiveRenderDistance()) : 0;
            terrain.update(client.level, camera.position(), radiusChunks, encoder);
            encoder.copyTextureToTexture(target.getColorTexture(), sceneCopy.getColorTexture(),
                0, 0, 0, 0, 0, target.width, target.height);
            viewProjection.set(projection).mul(view);
            inverseViewProjection.set(viewProjection).invert();
            var position = camera.position();
            float outside = client.level.getBrightness(LightLayer.SKY, BlockPos.containing(position)) / 15.0F;
            float[] sun = state.sunDirection();
            sunScreen.set(sun[0] * 1000, sun[1] * 1000, sun[2] * 1000, 1);
            viewProjection.transform(sunScreen);
            float sunX = .5F, sunY = .5F, sunVisible = 0;
            if (sunScreen.w > .1F) {
                sunX = sunScreen.x / sunScreen.w * .5F + .5F;
                sunY = sunScreen.y / sunScreen.w * .5F + .5F;
                sunVisible = Atmosphere.clamp(sunScreen.w * .004F, 0, 1);
            }
            try (MemoryStack stack = MemoryStack.stackPush()) {
                Std140Builder data = Std140Builder.onStack(stack, UNIFORM_BYTES)
                    .putMat4f(inverseViewProjection)
                    .putVec4((float) position.x, (float) position.y, (float) position.z, (float) particleTime)
                    .putVec4(target.width, target.height, Math.max(32, client.options.getEffectiveRenderDistance() * 16), outside);
                rgb(data, state.skyTop(), state.mode());
                rgb(data, state.skyHorizon(), state.density());
                rgb(data, state.fogCool(), state.scatterHeight());
                rgb(data, state.fogWarm(), state.godRays());
                rgb(data, state.sunColor(), state.softness());
                rgb(data, sun, state.amount());
                int fogColor = settings.fogColor();
                ByteBuffer bytes = data.putVec4(sunX, sunY, sunVisible, state.speed())
                    .putVec4(state.haze(), state.grade(), state.vignette(), settings.atmosphereEnabled() ? 1 : 0)
                    .putVec4((fogColor >> 16 & 255) / 255F, (fogColor >> 8 & 255) / 255F,
                        (fogColor & 255) / 255F, settings.fogDistance())
                    .putVec4(settings.wind(), settings.snowSize(), settings.fogStrength(), settings.surfaceCoverage())
                    .putVec4(terrain.minX(), terrain.minZ(), SeasonalTerrainCache.SIZE, radiusChunks * 16)
                    .putVec4(terrain.seconds(), settings.fallingLeaves() ? 1 : 0, settings.volumetricSnow() ? 1 : 0, Optimization.lightPost() ? 1 : 0).get();
                if (uniforms == null || uniforms.isClosed()) {
                    uniforms = RenderSystem.getDevice().createBuffer(() -> "Atmosphere uniforms", 136, UNIFORM_BYTES);
                }
                encoder.writeToBuffer(uniforms.slice(), bytes);
            }
            try (RenderPass pass = encoder.createRenderPass(() -> "Atmosphere", target.getColorTextureView(), Optional.empty())) {
                pass.setPipeline(pipeline);
                pass.setUniform("AtmosphereUniforms", uniforms);
                pass.bindTexture("uScene", sceneCopy.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                pass.bindTexture("uDepth", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.bindTexture("uTerrain", terrain.view(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.draw(3, 1, 0, 0);
            }
        } catch (Exception error) {
            failed = true;
            close();
            org.slf4j.LoggerFactory.getLogger(AtmospherePostPipeline.class).error("Atmosphere rendering failed", error);
        }
    }

    private static void rgb(Std140Builder builder, float[] color, float value) {
        builder.putVec4(color[0], color[1], color[2], value);
    }

    @Override
    public void close() {
        terrain.close();
        if (sceneCopy != null) {
            sceneCopy.destroyBuffers();
            sceneCopy = null;
        }
        if (uniforms != null) {
            if (!uniforms.isClosed()) uniforms.close();
            uniforms = null;
        }
    }
}
