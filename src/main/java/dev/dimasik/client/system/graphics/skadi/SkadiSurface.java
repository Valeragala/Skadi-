package dev.dimasik.client.system.graphics.skadi;

import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;

/**
 * Where the TargetESP effects put their pixels.
 *
 * <p>In the world that is always the main render target. While the ClickGui draws the TargetESP preview the effects run
 * inside a picture-in-picture pass instead, so they have to land on that pass's own colour and depth textures; this
 * holds them for the length of that pass.
 */
public final class SkadiSurface {
   private static GpuTexture previewColor;
   private static GpuTextureView previewColorView;
   private static GpuTextureView previewDepthView;
   private static int previewWidth;
   private static int previewHeight;

   private SkadiSurface() {
   }

   /** Redirects every effect draw to the given textures until {@link #end()}. */
   public static void begin(GpuTexture color, GpuTextureView colorView, GpuTextureView depthView, int width, int height) {
      previewColor = color;
      previewColorView = colorView;
      previewDepthView = depthView;
      previewWidth = width;
      previewHeight = height;
   }

   public static void end() {
      previewColor = null;
      previewColorView = null;
      previewDepthView = null;
      previewWidth = 0;
      previewHeight = 0;
   }

   /** True while the effects are drawing into the menu preview rather than into the world. */
   public static boolean preview() {
      return previewColorView != null;
   }

   /** False when there is nothing to draw on; every effect bails out on it. */
   public static boolean ready() {
      return colorView() != null;
   }

   public static GpuTextureView colorView() {
      if (previewColorView != null) return previewColorView;
      var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      return target == null ? null : target.getColorTextureView();
   }

   public static GpuTextureView depthView() {
      if (previewColorView != null) return previewDepthView;
      var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      return target == null ? null : target.getDepthTextureView();
   }

   public static GpuTexture colorTexture() {
      if (previewColorView != null) return previewColor;
      var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      return target == null ? null : target.getColorTexture();
   }

   public static int width() {
      if (previewColorView != null) return previewWidth;
      var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      return target == null ? 0 : target.width;
   }

   public static int height() {
      if (previewColorView != null) return previewHeight;
      var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      return target == null ? 0 : target.height;
   }
}
