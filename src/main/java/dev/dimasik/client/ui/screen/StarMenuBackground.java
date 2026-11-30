package dev.dimasik.client.ui.screen;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.ShaderSource;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.render.PictureAccess;
import dev.dimasik.client.system.visual.AmbienceComponent;
import dev.dimasik.client.system.visual.AmbienceSession3;
import dev.dimasik.client.system.visual.AmbienceUtils2;
import java.nio.ByteBuffer;
import java.util.Optional;
import org.lwjgl.system.MemoryStack;

/** Full-screen "star with eyes" background shader (main menu / loading screen style 3). */
public final class StarMenuBackground implements MinecraftContext, PictureAccess {
   /** Shared so the loading screen and the main menu animate the star in sync. */
   public static final StarMenuBackground INSTANCE = new StarMenuBackground();
   private static final String UNIFORM = "StarMenu";
   // loading pose: star big in the middle; menu pose: the original Excellent spot
   private static final float LOADING_Y = 0.56F;
   private static final float LOADING_SCALE = 1.3F;
   private static final float MENU_Y = 0.8F;
   private static final float FLIGHT_SECONDS = 1.05F;
   private static final float RING_SECONDS = 0.9F;
   private final long startTime = System.nanoTime();
   private long lastUpdate;
   /** 0 = loading pose, 1 = menu pose (linear, eased when used). */
   private float flight = 1.0F;
   private float flightTarget = 1.0F;
   /** Landing shockwave progress, &lt; 0 when inactive. */
   private float ring = -1.0F;

   private StarMenuBackground() {
   }

   /** Puts the star straight into the loading pose (a new loading screen started). */
   public void snapToLoading() {
      this.flight = 0.0F;
      this.flightTarget = 0.0F;
      this.ring = -1.0F;
   }

   /** Lets the star fly up into its main menu spot (loading finished). */
   public void flyToMenu() {
      this.flightTarget = 1.0F;
   }

   /** Eased 0..1 progress from the loading pose to the menu pose. */
   public float menuPose() {
      return easeInOutCubic(this.flight);
   }

   private void update() {
      long now = System.nanoTime();
      float dt = this.lastUpdate == 0L ? 0.0F : Math.min(0.1F, (now - this.lastUpdate) / 1.0E9F);
      this.lastUpdate = now;
      float before = this.flight;
      if (this.flight < this.flightTarget) {
         this.flight = Math.min(this.flightTarget, this.flight + dt / FLIGHT_SECONDS);
      } else if (this.flight > this.flightTarget) {
         this.flight = Math.max(this.flightTarget, this.flight - dt / FLIGHT_SECONDS);
      }
      if (before < 1.0F && this.flight >= 1.0F) {
         this.ring = 0.0F;
      }
      if (this.ring >= 0.0F) {
         this.ring += dt / RING_SECONDS;
         if (this.ring >= 1.0F) {
            this.ring = -1.0F;
         }
      }
   }

   private static float easeInOutCubic(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   private static float easeOutBack(float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      float c1 = 1.5F;
      float c3 = c1 + 1.0F;
      return 1.0F + c3 * (float)Math.pow(t - 1.0F, 3.0) + c1 * (float)Math.pow(t - 1.0F, 2.0);
   }

   /** Compiles the pipeline from the jar before vanilla resources are loaded (loading screen). */
   public void precompile(ShaderSource source) {
      RenderSystem.getDevice().precompilePipeline(this.pipeline(), source);
   }
   private RenderPipeline pipeline;

   private RenderPipeline pipeline() {
      if (this.pipeline == null) {
         this.pipeline = AmbienceComponent.m_2718()
            .m_2726("dimasik/main_menu_star")
            .m_2734(AmbienceUtils2.m_9312("main_menu_star"))
            .m_2740(AmbienceUtils2.m_9312("main_menu_star"))
            .m_2732(BlendFunction.TRANSLUCENT)
            .m_2719(CompareOp.ALWAYS_PASS)
            .m_2737(false)
            .m_2725(false)
            .m_2739(DefaultVertexFormat.POSITION, PrimitiveTopology.QUADS)
            .m_2729(UNIFORM, UniformType.UNIFORM_BUFFER)
            .m_2722();
      }
      return this.pipeline;
   }

   /** @param tint theme color (ARGB), @param fade 0..1 opacity of the whole background */
   public void render(int tint, float fade) {
      if (fade <= 0.0F) {
         return;
      }
      float width = f_11537.getWindow().getScreenWidth();
      float height = f_11537.getWindow().getScreenHeight();
      float time = (float)(System.nanoTime() - this.startTime) / 1.0E9F;
      this.update();
      float eased = easeInOutCubic(this.flight);
      float idle = 1.0F - eased;
      float centerY = LOADING_Y + (MENU_Y - LOADING_Y) * eased;
      float scale = LOADING_SCALE + (1.0F - LOADING_SCALE) * easeOutBack(this.flight);
      scale *= 1.0F + 0.025F * idle * (float)Math.sin(time * 2.2F); // breathing while loading
      float rotation = (float)(-Math.PI * 2.0) * eased;              // one full spin in flight
      float glow = 3.0F * (float)Math.sin(Math.PI * this.flight) + 0.8F * idle * (0.5F + 0.5F * (float)Math.sin(time * 2.2F));
      if (this.ring >= 0.0F) {
         glow += 3.0F * (1.0F - this.ring) * (1.0F - this.ring);
      }
      float red = (tint >>> 16 & 0xFF) / 255.0F * 0.5F;
      float green = (tint >>> 8 & 0xFF) / 255.0F * 0.5F;
      float blue = (tint & 0xFF) / 255.0F * 0.5F;

      RenderPipeline pipeline = this.pipeline();
      BufferBuilder builder = AmbienceSession3.m_4161().m_4162(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION);
      this.m_5999(builder, 0.0F, 0.0F, width, height);
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      RenderPass pass = encoder.createRenderPass(() -> "mainMenuStarPass", f_11537.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty());
      RenderSystem.bindDefaultUniforms(pass);
      GpuBuffer uniforms;
      try (MemoryStack stack = MemoryStack.stackPush()) {
         ByteBuffer data = Std140Builder.onStack(stack, 48)
            .putVec4(width, height, time, Math.min(1.0F, fade))
            .putVec4(red, green, blue, this.ring)
            .putVec4(centerY, scale, glow, rotation)
            .get();
         uniforms = RenderSystem.getDevice().createBuffer(() -> "mainMenuStarUniforms", 128, data);
         pass.setUniform(UNIFORM, uniforms);
      }
      this.m_5998(builder, pass, pipeline);
      uniforms.close();
   }
}
