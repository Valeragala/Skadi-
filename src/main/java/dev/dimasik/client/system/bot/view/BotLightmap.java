package dev.dimasik.client.system.bot.view;

import dev.dimasik.client.system.bot.world.BotWorld;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

final class BotLightmap {
   public final NativeImage image = new NativeImage(16, 16, false);
   public final DynamicTexture texture = new DynamicTexture(() -> "Zenith bot lightmap", this.image);
   public boolean uploaded;

   GpuTextureView getTextureView() {
      return this.texture.getTextureView();
   }

   void update(BotWorld world, double gamma) {
      float skyBrightness = getSkyBrightness(world);
      double gammaStrength = Math.clamp(gamma, 0.0, 15.0);
      float minimum = (float)Math.clamp((gammaStrength - 1.0) / 4.0, 0.0, 1.0);

      for (int sky = 0; sky < 16; sky++) {
         for (int block = 0; block < 16; block++) {
            float skyLight = lightLevel(sky) * skyBrightness;
            float blockLight = lightLevel(block);
            float red = Math.max(skyLight * 0.95F, blockLight);
            float green = Math.max(skyLight * 0.97F, blockLight * (blockLight * 0.6F + 0.4F));
            float blue = Math.max(skyLight, blockLight * (blockLight * blockLight * 0.6F + 0.4F));
            this.image
               .setPixel(
                  block,
                  sky,
                  ARGB.color(255, channel(red, gammaStrength, minimum), channel(green, gammaStrength, minimum), channel(blue, gammaStrength, minimum))
               );
         }
      }

      this.texture.upload();
      this.uploaded = true;
   }

   private static float lightLevel(int level) {
      float value = level / 15.0F;
      return value / (4.0F - 3.0F * value);
   }

   private static int channel(float light, double gamma, float minimum) {
      double value = light * 0.96 + 0.04;
      double adjusted = 1.0 - Math.pow(1.0 - value, 4.0);
      value += (adjusted - value) * Math.min(gamma, 1.0);
      return (int)Math.round(Math.clamp(Math.max(value, (double)minimum), 0.0, 1.0) * 255.0);
   }

   static float getSkyBrightness(BotWorld var0) {
      float f = (float)Math.floorMod(var0.getDefaultClockTime(), 24000L) / 24000.0F;
      float f1 = 1.0F - (Mth.cos(f * (float) (Math.PI * 2)) * 2.0F + 0.2F);
      f1 = Mth.clamp(f1, 0.0F, 1.0F);
      f1 = 1.0F - f1;
      f1 *= 1.0F - var0.getRainLevel(1.0F) * 5.0F / 16.0F;
      f1 *= 1.0F - var0.getThunderLevel(1.0F) * 5.0F / 16.0F;
      return f1 * 0.8F + 0.2F;
   }

   public void close() {
      this.texture.close();
   }
}
