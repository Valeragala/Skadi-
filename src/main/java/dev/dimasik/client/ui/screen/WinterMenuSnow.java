package dev.dimasik.client.ui.screen;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.dimasik.client.system.render.PictureAccess;
import dev.dimasik.client.system.visual.AmbienceSession3;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

final class WinterMenuSnow implements PictureAccess {
   private static final int FLAKE_COUNT = 200;
   private static final float GUST_RADIUS = 118.0F;
   private static final float MAX_DRIFT_HEIGHT = 8.5F;
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("dimasik", "core/menu_snow");
   private static final RenderPipeline PIPELINE = RenderPipeline.builder()
      .withLocation(Identifier.fromNamespaceAndPath("dimasik", "menu_snow"))
      .withVertexShader(SHADER)
      .withFragmentShader(SHADER)
      .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(Optional.empty())
      .withCull(false)
      .build();

   private final Random random = new Random();
   private final Flake[] flakes = new Flake[FLAKE_COUNT];
   private final List<Ledge> ledges = new ArrayList<>();
   private final Ledge switchLedge;
   private float left;
   private float top;
   private float width;
   private float height;
   private float elapsed;

   WinterMenuSnow(float switchWidth) {
      this.switchLedge = new Ledge(0.0F, 0.0F, switchWidth);
      this.ledges.add(this.switchLedge);
   }

   void addLedge(float x, float y, float width) {
      this.ledges.add(new Ledge(x, y, width));
   }

   void update(float left, float top, float width, float height, float switchX, float switchY, float mouseX, float mouseY, float seconds) {
      if (this.width != width || this.height != height || this.left != left || this.top != top) {
         this.left = left;
         this.top = top;
         this.width = width;
         this.height = height;
         for (int i = 0; i < this.flakes.length; i++) {
            if (this.flakes[i] == null) {
               this.flakes[i] = new Flake();
            }
            this.spawn(this.flakes[i], true);
         }
      }

      this.switchLedge.x = switchX;
      this.switchLedge.y = switchY;
      this.elapsed += seconds;
      float wind = 17.0F + 18.0F * (float)Math.sin(this.elapsed * 0.53F);
      for (Flake flake : this.flakes) {
         float drift = wind + 33.0F * (float)Math.sin(this.elapsed * 1.7F + flake.phase);
         float dx = flake.x - mouseX;
         float dy = flake.y - mouseY;
         float distanceSquared = dx * dx + dy * dy;
         if (distanceSquared < GUST_RADIUS * GUST_RADIUS) {
            float strength = 1.0F - distanceSquared / (GUST_RADIUS * GUST_RADIUS);
            drift += 3.6F * dx * strength * (0.35F + flake.depth);
         }

         float nextX = flake.x + drift * seconds;
         float nextY = flake.y + flake.speed * seconds;
         if (nextY > this.top + this.height + 12.0F || (flake.foreground() && this.land(flake, nextX, nextY))) {
            this.spawn(flake, false);
         } else {
            flake.y = nextY;
            if (nextX < this.left - 12.0F) {
               nextX += this.width + 24.0F;
            } else if (nextX > this.left + this.width + 12.0F) {
               nextX -= this.width + 24.0F;
            }
            flake.x = nextX;
         }
      }
   }

   private void spawn(Flake flake, boolean fillViewport) {
      flake.x = this.left + this.random.nextFloat() * this.width;
      flake.y = fillViewport ? this.top + this.random.nextFloat() * this.height : this.top - 12.0F - this.random.nextFloat() * 60.0F;
      flake.depth = this.random.nextFloat();
      flake.size = 1.5F + flake.depth * 4.8F;
      flake.speed = 78.0F + flake.depth * 130.0F + this.random.nextFloat() * 34.0F;
      flake.phase = this.random.nextFloat() * 6.283185F;
   }

   private boolean land(Flake flake, float nextX, float nextY) {
      float previousBottom = flake.y + flake.size * 0.5F;
      float nextBottom = nextY + flake.size * 0.5F;
      for (Ledge ledge : this.ledges) {
         if (nextBottom < ledge.y - MAX_DRIFT_HEIGHT || previousBottom >= ledge.y || nextX < ledge.x || nextX > ledge.x + ledge.width) {
            continue;
         }

         int sample = Math.round((nextX - ledge.x) / ledge.width * (ledge.depth.length - 1));
         float landingY = ledge.y - ledge.depth[sample];
         // Only some foreground flakes catch each lip, allowing flakes to reach the buttons below.
         if (previousBottom < landingY && nextBottom >= landingY && this.random.nextFloat() < 0.32F) {
            ledge.deposit(sample, 1.2F + flake.size * 0.21F);
            return true;
         }
      }
      return false;
   }

   void render(boolean foreground, float opacity) {
      BufferBuilder buffer = AmbienceSession3.m_4161().m_4162(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
      if (foreground) {
         this.renderDrifts(buffer, opacity);
      }

      for (int i = 0; i < this.flakes.length; i++) {
         Flake flake = this.flakes[i];
         if (flake.foreground() != foreground || flake.y < this.top - flake.size) {
            continue;
         }

         float radius = flake.size * 0.5F;
         int tint = tint(0xE6F5FF, opacity * (0.27F + 0.54F * flake.depth));
         if (flake.depth > 0.80F && i % 5 == 0) {
            float stem = radius * 0.36F;
            this.quad(buffer, flake.x - radius, flake.x + radius, flake.y - stem, flake.y - stem, flake.y + stem, tint, tint);
            this.quad(buffer, flake.x - stem, flake.x + stem, flake.y - radius, flake.y - radius, flake.y - stem, tint, tint);
            this.quad(buffer, flake.x - stem, flake.x + stem, flake.y + stem, flake.y + stem, flake.y + radius, tint, tint);
         } else {
            this.quad(buffer, flake.x - radius, flake.x + radius, flake.y - radius, flake.y - radius, flake.y + radius, tint, tint);
         }
      }

      var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Main menu snow", target.getColorTextureView(), Optional.empty());
      this.m_5998(buffer, pass, PIPELINE);
   }

   private void renderDrifts(BufferBuilder buffer, float opacity) {
      for (Ledge ledge : this.ledges) {
         float spacing = ledge.width / (ledge.depth.length - 1);
         for (int i = 1; i < ledge.depth.length; i++) {
            float a = ledge.depth[i - 1];
            float b = ledge.depth[i];
            float rise = Math.max(a, b);
            if (rise < 0.15F) {
               continue;
            }
            float x = ledge.x + (i - 1) * spacing;
            float alpha = opacity * Math.min(1.0F, rise * 0.65F);
            this.quad(buffer, x, x + spacing, ledge.y - a, ledge.y - b, ledge.y + Math.min(1.6F, rise * 0.25F),
               tint(0xF0FAFF, alpha), tint(0x84BDDF, alpha * 0.76F));
         }
      }
   }

   private void quad(BufferBuilder buffer, float x0, float x1, float topLeft, float topRight, float bottom, int upperColor, int lowerColor) {
      float left = (x0 - this.left) * 2.0F / this.width - 1.0F;
      float right = (x1 - this.left) * 2.0F / this.width - 1.0F;
      float lower = 1.0F - (bottom - this.top) * 2.0F / this.height;
      buffer.addVertex(left, lower, 0.0F).setColor(lowerColor);
      buffer.addVertex(right, lower, 0.0F).setColor(lowerColor);
      buffer.addVertex(right, 1.0F - (topRight - this.top) * 2.0F / this.height, 0.0F).setColor(upperColor);
      buffer.addVertex(left, 1.0F - (topLeft - this.top) * 2.0F / this.height, 0.0F).setColor(upperColor);
   }

   private static int tint(int rgb, float opacity) {
      return rgb | Math.round(opacity * 255.0F) << 24;
   }

   private static final class Ledge {
      private float x;
      private float y;
      private final float width;
      private final float[] depth;

      private Ledge(float x, float y, float width) {
         this.x = x;
         this.y = y;
         this.width = width;
         this.depth = new float[1 + (int)Math.ceil(width / 15.0F)];
      }

      private void deposit(int sample, float amount) {
         int start = Math.max(0, sample - 1);
         int end = Math.min(this.depth.length - 1, sample + 1);
         for (int i = start; i <= end; i++) {
            float added = i == sample ? amount : amount * 0.42F;
            this.depth[i] = Math.min(MAX_DRIFT_HEIGHT, this.depth[i] + added);
         }
      }
   }

   private static final class Flake {
      private float x;
      private float y;
      private float depth;
      private float size;
      private float speed;
      private float phase;

      private boolean foreground() {
         return this.depth >= 0.31F;
      }
   }
}
