package dev.dimasik.client.system.visual;

import net.minecraft.client.renderer.texture.AbstractTexture;
import com.mojang.blaze3d.textures.GpuSampler;
import dev.dimasik.client.system.graphics.TextureComponent8;
import dev.dimasik.client.system.graphics.TextureComponent;
import dev.dimasik.client.module.misc.Optimization;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.core.MinecraftContext;
import dev.dimasik.client.system.graphics.TextureComponent5;
import dev.dimasik.client.system.graphics.TextureSession;
import dev.dimasik.client.system.render.PictureAccess;
import dev.dimasik.client.system.ui.ScreenComponent5;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector4f;
import org.joml.Vector4i;

public class ColorComponent4 implements MinecraftContext, PictureAccess {
   public static final int WATERMARK_GLASS = 13;
   public static final int HUD_GLASS = 14;
   public static final int HUD_BADGE_GLASS = 15;
   public static final int HUD_AMBER = 16;
   public static final int HUD_VOLT = 17;
   public static final int HUD_NEBULA = 18;
   public static final int HUD_NEBULA_GLASS = 19;
   /** Жидкое стекло: блюр + преломление сцены, захват кадра обновляется на каждом сбросе. */
   public static final int LIQUID_GLASS = 20;
   public static final int MENU_WAVES = 21;
   public static final int MENU_TOPO = 22;
   /** Layered panel shadow in one quad: {@link #SOFT_SHADOW} has a layer per pixel, {@link #SPARSE_SHADOW} per two. */
   public static final int SOFT_SHADOW = 23;
   public static final int SPARSE_SHADOW = 26;
   /** Same edges as core/rect and core/outline: fractional size and radius, no smoothing without rounding. */
   public static final int EXACT_RECT = 24;
   public static final int EXACT_OUTLINE = 25;
   private static final float EXACT_SIZE_SCALE = 8.0F;
   private static final float EXACT_RADIUS_SCALE = 64.0F;
   private static final float EXACT_TEXTURE_OFFSET = 64.0F;
   private static final int SHARP_TEXT = 256;
   private final Map<ScreenComponent5, Integer> f_12249 = new HashMap<>();
   private final VertexFormat f_12250;
   private final RenderPipeline f_12251;
   private final RenderPipeline f_12252;
   private RenderPipeline f_12253;
   private final TextureComponent5 f_12254;
   private final TextureSession f_12255;
   private final Supplier<TextureTarget> f_12256;
   private final RenderTarget f_12257;
   private final List<GpuTextureView> f_12258;
   private final List<GpuSampler> f_12259;
   private int f_12260;
   private boolean f_12261;
   private boolean f_12262;
   private boolean f_12263;
   /** Liquid glass refracts fine detail and needs the full-size scene copy. */
   private boolean fullSceneNeeded;
   private boolean quarterSceneReady;
   private boolean flushing;
   /** True for the batch of {@link HudBatch}: it never draws items or atlas sprites. */
   private final boolean direct;
   private GpuTextureView f_12264;
   private final AmbienceSession3 f_12265;
   private BufferBuilder f_12266;
   private static final String f_12267 = "Position";
   private static final String f_12268 = "Color";
   private static final String f_12269 = "UV0";
   private static final String f_12270 = "UV1";
   private static final String f_12271 = "UV2";
   private static final String f_12272 = "dimasik/batch";
   private static final String f_12273 = "dimasik/batch_lightning";
   private static final String f_12274 = "dimasik";
   private static final String f_12275 = "batching";
   private static final int f_12276 = 2097152;
   private static final String f_12277 = "batch";
   private static final String f_12278 = "batch";
   private static final String f_12279 = "Sampler0";
   private static final String f_12280 = "Sampler1";
   private static final String f_12281 = "Sampler2";
   private static final String f_12282 = "Sampler3";
   private static final String f_12283 = "Sampler4";
   private static final String f_12284 = "Sampler5";
   private static final String f_12285 = "Sampler6";
   private static final String f_12286 = "Sampler10";
   private static final String f_12287 = "Sampler11";
   private static final String f_12288 = "Sampler12";
   private static final String f_12289 = "Sampler13";
   private static final float f_12290 = -1.0F;
   private static final float f_12291 = 255.0F;
   private static final float f_12292 = 255.0F;
   private static final float f_12293 = 255.0F;
   private static final float f_12294 = 255.0F;
   private static final float f_12295 = 32767.0F;
   private static final float f_12296 = 32767.0F;
   private static final float f_12297 = -1.0F;
   private static final float f_12298 = 255.0F;
   private static final float f_12299 = 255.0F;
   private static final float f_12300 = 255.0F;
   private static final float f_12301 = 255.0F;
   private static final float f_12302 = 32767.0F;
   private static final float f_12303 = 32767.0F;
   private static final float f_12304 = 0.5F;
   private static final float f_12305 = 0.5F;
   private static final float f_12306 = -1.0F;
   private static final float f_12307 = 255.0F;
   private static final float f_12308 = 32767.0F;
   private static final float f_12309 = 32767.0F;
   private static final float f_12310 = 30.0F;
   private static final float f_12311 = -1.0F;
   private static final float f_12312 = 255.0F;
   private static final float f_12313 = 32767.0F;
   private static final float f_12314 = 32767.0F;
   private static final float f_12315 = 4.0F;
   private static final float f_12316 = 20.0F;
   private static final float f_12317 = 4.0F;
   private static final float f_12318 = 4.0F;
   private static final float f_12319 = 4.0F;
   private static final float f_12320 = 4.0F;
   private static final String f_12321 = "Sampler10";
   private static final String f_12322 = "Sampler11";
   private static final String f_12323 = "Sampler12";
   private static final String f_12324 = "Sampler13";
   private static final int f_12325 = 16777215;
   private static final String f_12326 = "batchPass";
   private static final String f_12327 = "temp";

   public void m_4410(ScreenComponent5... var1) {
      if (this.f_12260 <= 0) {
         this.f_12260 = 1;
         this.f_12263 = false;
         this.quarterSceneReady = false;
         this.f_12249.clear();
         this.f_12255.m_5058();
         int var7 = 0;

         for (ScreenComponent5 var15 : var1) {
            this.f_12249.put(var15, var7++);
         }
      } else {
         this.f_12260++;
         boolean var2 = false;

         for (ScreenComponent5 var6 : var1) {
            if (!this.f_12249.containsKey(var6)) {
               var2 = true;
               break;
            }
         }

         if (var2 && (!this.f_12258.isEmpty() || this.f_12264 != null)) {
            this.m_4436(this.m_4412());
         }

         for (ScreenComponent5 var14 : var1) {
            this.f_12249.putIfAbsent(var14, this.f_12249.size());
         }
      }
   }

   public void m_4411(ScreenComponent5... var1) {
      if (this.f_12260 > 0) {
         this.f_12260--;
      }

      if (this.f_12260 <= 0) {
         this.m_4436(this.m_4412());
         this.f_12249.clear();
      }
   }

   private ScreenComponent5[] m_4412() {
      return this.f_12249.entrySet().stream().sorted(Entry.comparingByValue()).map(Entry::getKey).toArray(ScreenComponent5[]::new);
   }

   public void flush() {
      this.m_4436(this.m_4412());
   }

   public void m_4413(float var1, float var2, float var3, float var4, Vector4f var5, Vector4i var6, GpuTextureView var7) {
      this.m_4439(var1, var2, var3, var4, var5, new Vector4f(0.0F, 0.0F, 1.0F, 1.0F), var6, var7, false, FilterMode.LINEAR);
   }

   private void m_4414(float var1, float var2, float var3, float var4, Vector4f var5, Vector4i var6, TextureSession.RP0DX1n0YDZ43moC var7) {
      float var8 = Minecraft.getInstance().getWindow().getScreenWidth();
      float var9 = Minecraft.getInstance().getWindow().getScreenHeight();
      float var10 = 2.0F * var3 / var8;
      float var11 = 2.0F * var4 / var9;
      float var12 = f_12306 + var1 * 2.0F / var8;
      float var13 = 1.0F - var2 * 2.0F / var9 - var11;
      Vector4f var14 = AmbienceUtils.m_2298(var6.x);
      Vector4f var15 = AmbienceUtils.m_2298(var6.y);
      Vector4f var16 = AmbienceUtils.m_2298(var6.z);
      Vector4f var17 = AmbienceUtils.m_2298(var6.w);
      float var18 = AimbotComponent5.m_4821() / f_12307;
      var14.w *= var18;
      var15.w *= var18;
      var16.w *= var18;
      var17.w *= var18;
      int var19 = Math.round(Math.clamp(var3, 0.0F, f_12308));
      int var20 = Math.round(Math.clamp(var4, 0.0F, f_12309));
      int var21 = this.m_4440(var5.x, var5.y);
      int var22 = this.m_4440(var5.z, var5.w);
      float var23 = f_12310;
      float var24 = var7.m_5055();
      float var25 = var7.m_5056();
      float var26 = var7.vTop();
      float var27 = var7.vBottom();
      this.f_12266
         .addVertex(AimbotComponent5.m_4853(), var12, var13, 0.0F)
         .setUv(var23 + var24, var23 + var27)
         .setColor(var14.x, var14.y, var14.z, var14.w)
         .setUv1(var21, var22)
         .setUv2(var20, var19);
      this.f_12266
         .addVertex(AimbotComponent5.m_4853(), var12 + var10, var13, 0.0F)
         .setUv(var23 + var25, var23 + var27)
         .setColor(var15.x, var15.y, var15.z, var15.w)
         .setUv1(var21, var22)
         .setUv2(var20, var19);
      this.f_12266
         .addVertex(AimbotComponent5.m_4853(), var12 + var10, var13 + var11, 0.0F)
         .setUv(var23 + var25, var23 + var26)
         .setColor(var16.x, var16.y, var16.z, var16.w)
         .setUv1(var21, var22)
         .setUv2(var20, var19);
      this.f_12266
         .addVertex(AimbotComponent5.m_4853(), var12, var13 + var11, 0.0F)
         .setUv(var23 + var24, var23 + var26)
         .setColor(var17.x, var17.y, var17.z, var17.w)
         .setUv1(var21, var22)
         .setUv2(var20, var19);
   }

   public void m_4415(float var1, float var2, float var3, float var4, Vector4f var5, Vector4f var6, Vector4i var7, GpuTextureView var8) {
      this.m_4439(var1, var2, var3, var4, var5, var6, var7, var8, true, FilterMode.LINEAR);
   }

   public void m_4416(float var1, float var2, float var3, float var4, Vector4f var5, Vector4f var6, Vector4i var7, GpuTextureView var8) {
      this.m_4439(var1, var2, var3, var4, var5, var6, var7, var8, true, FilterMode.NEAREST);
   }

   public void m_4417(boolean var1) {
      RenderPipeline var2 = var1 ? this.f_12252 : this.f_12251;
      if (this.f_12253 != var2) {
         if (this.f_12266.vertices > 0) {
            this.m_4436(this.m_4412());
         }

         this.f_12253 = var2;
      }
   }

   public void m_4418(
      float var1, float var2, float var3, float var4, Vector4f var5, Vector4i var6, ItemStack var7, TextureSession.Class_6SoEwLZCu5bs5f6U var8
   ) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(AimbotComponent5.m_4821() <= 0.0F) && (var6.x | var6.y | var6.z | var6.w) >>> 24 != 0) {
         TextureSession.RP0DX1n0YDZ43moC var9 = this.f_12255.m_5063(var7, var8);
         if (var9 != null) {
            this.m_4414(var1, var2, var3, var4, var5, var6, var9);
         }
      }
   }

   public void m_4420(float var1, float var2, float var3, float var4, Vector4f var5, Vector4i var6, ItemStack var7) {
      this.m_4422(var1, var2, var3, var4, var5, var6, var7, null);
   }

   public void m_4421(ScreenComponent5 var1, String var2, float var3, float var4, int var5, int var6) {
      Integer var7 = this.f_12249.get(var1);
      if (var7 != null) {
         var1.m_7383().m_2148(this.f_12266, var2, var5, var1.m_7383().m_2149().m_4101(), var7, 0.0F, var3, var4 + var1.m_7383().m_2151().m_4106() * var5, var6);
      }
   }

   public void m_4422(
      float var1, float var2, float var3, float var4, Vector4f var5, Vector4i var6, ItemStack var7, TextureSession.Class_6SoEwLZCu5bs5f6U var8
   ) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(AimbotComponent5.m_4821() <= 0.0F) && (var6.x | var6.y | var6.z | var6.w) >>> 24 != 0) {
         TextureSession.RP0DX1n0YDZ43moC var9 = var8 == null ? this.f_12255.m_5067(var7) : this.f_12255.m_5063(var7, var8);
         if (var9 != null) {
            GpuTextureView var10 = this.f_12255.m_5062();
            float var11 = f_12304 / var10.getWidth(0);
            float var12 = f_12305 / var10.getHeight(0);
            Vector4f var13 = new Vector4f(
               var9.m_5055() + var11, var9.vTop() - var12, var9.m_5056() - var9.m_5055() - var11 * 2.0F, var9.vBottom() - var9.vTop() + var12 * 2.0F
            );
            this.m_4439(var1, var2, var3, var4, var5, var13, var6, var10, true, FilterMode.LINEAR);
         }
      }
   }

   private BufferBuilder m_4423() {
      return this.f_12265.m_4162(PrimitiveTopology.QUADS, this.f_12250);
   }

   public void m_4424(float var1, float var2, float var3, float var4, float var5, int var6, Vector4f var7, Vector4i var8) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(AimbotComponent5.m_4821() <= 0.0F) && (var8.x | var8.y | var8.z | var8.w) >>> 24 != 0) {
         this.f_12261 |= var6 == 9 || var6 == LIQUID_GLASS;
         this.fullSceneNeeded |= var6 == LIQUID_GLASS;
         this.f_12262 |= var6 == 11 || (var6 >= WATERMARK_GLASS && var6 <= HUD_BADGE_GLASS && var5 > 0.0F) || var6 == HUD_NEBULA_GLASS;
         float var9 = 2.0F / Minecraft.getInstance().getWindow().getScreenWidth() * var3;
         float var10 = 2.0F / Minecraft.getInstance().getWindow().getScreenHeight() * var4;
         float var11 = f_12290 + var1 * 2.0F / Minecraft.getInstance().getWindow().getScreenWidth();
         float var12 = 1.0F - var2 * 2.0F / Minecraft.getInstance().getWindow().getScreenHeight() - var10;
         Vector4f var13 = AmbienceUtils.m_2298(var8.x);
         Vector4f var14 = AmbienceUtils.m_2298(var8.y);
         Vector4f var15 = AmbienceUtils.m_2298(var8.z);
         Vector4f var16 = AmbienceUtils.m_2298(var8.w);
         var13.w = var13.w * (AimbotComponent5.m_4821() / f_12291);
         var14.w = var14.w * (AimbotComponent5.m_4821() / f_12292);
         var15.w = var15.w * (AimbotComponent5.m_4821() / f_12293);
         var16.w = var16.w * (AimbotComponent5.m_4821() / f_12294);
         int var17 = Math.round(Math.clamp(var3, 0.0F, f_12295));
         int var18 = Math.round(Math.clamp(var4, 0.0F, f_12296));
         int var19 = this.m_4440(var7.x, var7.y);
         int var20 = this.m_4440(var7.z, var7.w);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var11, var12, 0.0F)
            .setUv(var5, var6)
            .setColor(var13.x, var13.y, var13.z, var13.w)
            .setUv1(var19, var20)
            .setUv2(var18, var17);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var11 + var9, var12, 0.0F)
            .setUv(var5, var6)
            .setColor(var14.x, var14.y, var14.z, var14.w)
            .setUv1(var19, var20)
            .setUv2(var18, var17);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var11 + var9, var12 + var10, 0.0F)
            .setUv(var5, var6)
            .setColor(var15.x, var15.y, var15.z, var15.w)
            .setUv1(var19, var20)
            .setUv2(var18, var17);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var11, var12 + var10, 0.0F)
            .setUv(var5, var6)
            .setColor(var16.x, var16.y, var16.z, var16.w)
            .setUv1(var19, var20)
            .setUv2(var18, var17);
      }
   }

   private float m_4425(
      ScreenComponent5 var1, BufferBuilder var2, String var3, float var4, float var5, float var6, int var7, int var8, float var9, float var10
   ) {
      if (var3.isEmpty()) {
         return var4;
      }

      if (Float.isFinite(var9) && Float.isFinite(var10)) {
         var1.m_7383().m_2155(var2, var3, var6, var1.m_7383().m_2149().m_4101(), var7, 0.0F, var4, var5, var8, var9, var10);
      } else {
         var1.m_7383().m_2148(var2, var3, var6, var1.m_7383().m_2149().m_4101(), var7, 0.0F, var4, var5, var8);
      }

      return var4 + var1.m_7383().m_2153(var3, var6, 0.0F, 1.0F);
   }

   private int m_4426(int var1, int var2) {
      return var2 << 24 | var1 & f_12325;
   }

   public void m_4427(float var1, float var2, float var3, float var4, float var5, int var6, Vector4f var7, int var8) {
      this.m_4424(var1, var2, var3, var4, var5, var6, var7, new Vector4i(var8));
   }

   private RenderPipeline m_4428(String var1, BlendFunction var2) {
      return AmbienceComponent.m_2718()
         .m_2726(var1)
         .m_2734(AmbienceUtils2.m_9312(f_12277))
         .m_2740(AmbienceUtils2.m_9312(f_12278))
         .m_2719(CompareOp.ALWAYS_PASS)
         .m_2739(this.f_12250, PrimitiveTopology.QUADS)
         .m_2732(var2)
         .m_2741(f_12279)
         .m_2741(f_12280)
         .m_2741(f_12281)
         .m_2741(f_12282)
         .m_2741(f_12283)
         .m_2741(f_12284)
         .m_2741(f_12285)
         .m_2741(f_12286)
         .m_2741(f_12287)
         .m_2741(f_12288)
         .m_2741(f_12289)
         .m_2725(false)
         .m_2722();
   }

   private float m_4429(
      ScreenComponent5 var1, BufferBuilder var2, String var3, float var4, float var5, float var6, int var7, int var8, int var9, float var10, float var11
   ) {
      int var12 = var8;
      int var13 = 0;

      for (int var14 = 0; var14 < var3.length() - 1; var14++) {
         if (var3.charAt(var14) == 167) {
            if (var13 < var14) {
               var4 = this.m_4425(var1, var2, var3.substring(var13, var14), var4, var5, var6, var7, var12, var10, var11);
            }

            ChatFormatting var15 = ChatFormatting.getByCode(Character.toLowerCase(var3.charAt(var14 + 1)));
            if (var15 != null) {
               if (TextColor.fromLegacyFormat(var15) != null) {
                  Integer var16 = TextColor.fromLegacyFormat(var15).getValue();
                  if (var16 != null) {
                     var12 = this.m_4426(var16, var9);
                  }
               } else if (var15 == ChatFormatting.RESET) {
                  var12 = var8;
               }
            }

            var13 = ++var14 + 1;
         }
      }

      if (var13 < var3.length()) {
         var4 = this.m_4425(var1, var2, var13 == 0 ? var3 : var3.substring(var13), var4, var5, var6, var7, var12, var10, var11);
      }

      return var4;
   }

   public void m_4431() {
      try {
         if (this.f_12266.vertices > 0) {
            this.m_4436(this.m_4412());
         }
      } finally {
         this.f_12260 = 0;
         this.f_12261 = false;
         this.f_12262 = false;
         this.f_12263 = false;
         this.fullSceneNeeded = false;
         this.quarterSceneReady = false;
         this.f_12249.clear();
         this.f_12264 = null;
         this.f_12258.clear();
         this.f_12259.clear();
         this.f_12253 = this.f_12251;
         if (this.f_12266.vertices > 0) {
            this.m_4432();
         }
      }
   }

   private void m_4432() {
      MeshData var1 = this.f_12266.build();
      if (var1 != null) {
         var1.close();
      }

      this.f_12266 = this.m_4423();
   }

   public void m_4433(float var1, float var2, float var3, float var4, Vector4f var5, Vector4f var6, Vector4i var7, Identifier var8) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(AimbotComponent5.m_4821() <= 0.0F) && (var7.x | var7.y | var7.z | var7.w) >>> 24 != 0) {
         TextureComponent5.RPbo2rllLQHpk88Z var9 = this.f_12254.m_7316(var8);
         if (var9 != null) {
            float var10 = 2.0F / Minecraft.getInstance().getWindow().getScreenWidth() * var3;
            float var11 = 2.0F / Minecraft.getInstance().getWindow().getScreenHeight() * var4;
            float var12 = f_12297 + var1 * 2.0F / Minecraft.getInstance().getWindow().getScreenWidth();
            float var13 = 1.0F - var2 * 2.0F / Minecraft.getInstance().getWindow().getScreenHeight() - var11;
            Vector4f var14 = AmbienceUtils.m_2298(var7.x);
            Vector4f var15 = AmbienceUtils.m_2298(var7.y);
            Vector4f var16 = AmbienceUtils.m_2298(var7.z);
            Vector4f var17 = AmbienceUtils.m_2298(var7.w);
            var14.w = var14.w * (AimbotComponent5.m_4821() / f_12298);
            var15.w = var15.w * (AimbotComponent5.m_4821() / f_12299);
            var16.w = var16.w * (AimbotComponent5.m_4821() / f_12300);
            var17.w = var17.w * (AimbotComponent5.m_4821() / f_12301);
            int var18 = Math.round(Math.clamp(var3, 0.0F, f_12302));
            int var19 = Math.round(Math.clamp(var4, 0.0F, f_12303));
            int var20 = this.m_4440(var5.x, var5.y);
            int var21 = this.m_4440(var5.z, var5.w);
            float var22 = var9.m_7308() - var9.m_7309();
            float var23 = var9.m_7310() - var9.m_7311();
            float var24 = var9.m_7309() + var6.x * var22;
            float var25 = var9.m_7311() + var6.y * var23;
            float var26 = var24 + var6.z * var22;
            float var27 = var25 + var6.w * var23;
            this.f_12266
               .addVertex(AimbotComponent5.m_4853(), var12, var13, 0.0F)
               .setUv(2.0F + var24, 2.0F + var27)
               .setColor(var14.x, var14.y, var14.z, var14.w)
               .setUv1(var20, var21)
               .setUv2(var19, var18);
            this.f_12266
               .addVertex(AimbotComponent5.m_4853(), var12 + var10, var13, 0.0F)
               .setUv(2.0F + var26, 2.0F + var27)
               .setColor(var15.x, var15.y, var15.z, var15.w)
               .setUv1(var20, var21)
               .setUv2(var19, var18);
            this.f_12266
               .addVertex(AimbotComponent5.m_4853(), var12 + var10, var13 + var11, 0.0F)
               .setUv(2.0F + var26, 2.0F + var25)
               .setColor(var16.x, var16.y, var16.z, var16.w)
               .setUv1(var20, var21)
               .setUv2(var19, var18);
            this.f_12266
               .addVertex(AimbotComponent5.m_4853(), var12, var13 + var11, 0.0F)
               .setUv(2.0F + var24, 2.0F + var25)
               .setColor(var17.x, var17.y, var17.z, var17.w)
               .setUv1(var20, var21)
               .setUv2(var19, var18);
         }
      }
   }

   public void m_4435() {
      this.f_12260 = 0;
      this.f_12261 = false;
      this.f_12262 = false;
      this.f_12263 = false;
      this.fullSceneNeeded = false;
      this.quarterSceneReady = false;
      this.f_12249.clear();
      this.f_12264 = null;
      this.f_12258.clear();
      this.f_12259.clear();
      this.f_12253 = this.f_12251;
      if (this.f_12266.vertices > 0) {
         this.m_4432();
      }
   }

   public void m_4436(ScreenComponent5... var1) {
      // Opening a render pass flushes HudBatch, which may be this very batch.
      if (!this.flushing) {
         this.flushing = true;
         try {
            this.flushVertices(var1);
         } finally {
            this.flushing = false;
         }
      }
   }

   private void flushVertices(ScreenComponent5... var1) {
      if (this.f_12266.vertices > 0) {
         if (!this.direct) {
            // Items are rendered into the atlas with the game's own renderer, which must not be interrupted by another flush.
            HudBatch.flush();
            this.f_12255.m_5060();
            this.f_12254.m_7320(4);
         }

         CommandEncoder var2 = RenderSystem.getDevice().createCommandEncoder();
         GpuTextureView var3 = this.f_12254.m_7318().getTextureView();
         if ((this.f_12261 || this.f_12262) && !this.fullSceneNeeded && Optimization.fastBlur()) {
            if (this.f_12261 || !this.quarterSceneReady) {
               SceneBlur.capture(var2, this.f_12257);
               this.quarterSceneReady = true;
            }

            var3 = SceneBlur.view();
         } else if (this.f_12261 || this.f_12262) {
            TextureTarget var4 = this.f_12256.get();
            if (var4.width != this.f_12257.width || var4.height != this.f_12257.height) {
               var4.resize(this.f_12257.width, this.f_12257.height);
               this.f_12263 = false;
            }

            if (this.f_12261 || !this.f_12263) {
               var2.copyTextureToTexture(this.f_12257.getColorTexture(), var4.getColorTexture(), 0, 0, 0, 0, 0, this.f_12257.width, this.f_12257.height);
               this.f_12263 = true;
            }

            var3 = var4.getColorTextureView();
         }

         RenderPass var13 = var2.createRenderPass(() -> f_12326, f_11537.gameRenderer.mainRenderTarget().getColorTextureView(), Optional.empty());
         RenderSystem.bindDefaultUniforms(var13);
         int var5 = 0;

         for (ScreenComponent5 var9 : var1) {
            var13.bindTexture("Sampler" + var5, var9.m_7383().m_2145().getTextureView(), var9.m_7383().m_2145().getSampler());
            var5++;
         }

         for (int var14 = 0; var14 < this.f_12258.size(); var14++) {
            var13.bindTexture("Sampler" + var5, this.f_12258.get(var14), this.f_12259.get(var14));
            var5++;
         }

         while (var5 < 7) {
            var13.bindTexture("Sampler" + var5, this.f_12254.m_7318().getTextureView(), this.f_12254.m_7318().getSampler());
            var5++;
         }

         var13.bindTexture(f_12321, var3, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
         var13.bindTexture(f_12322, this.f_12254.m_7318().getTextureView(), this.f_12254.m_7318().getSampler());
         var13.bindTexture(
            f_12323,
            this.f_12264 == null ? this.f_12254.m_7318().getTextureView() : this.f_12264,
            RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
         );
         var13.bindTexture(f_12324, this.f_12255.m_5062(), RenderSystem.getSamplerCache().getRepeat(FilterMode.NEAREST));

         try {
            this.m_5998(this.f_12266, var13, this.f_12253);
         } finally {
            this.f_12266 = this.m_4423();
            this.f_12261 = false;
            this.f_12262 = false;
            this.fullSceneNeeded = false;
            this.f_12264 = null;
            this.f_12258.clear();
            this.f_12259.clear();
         }
      }
   }

   public void m_4437(ScreenComponent5 var1, Component var2, float var3, float var4, int var5, int var6, float var7, float var8) {
      Integer slot = this.f_12249.get(var1);
      if (slot != null) {
         this.styledText(var1, var2, var3, var4, var5, var6, var7, var8, slot);
      }
   }

   private void styledText(ScreenComponent5 var1, Component var2, float var3, float var4, int var5, int var6, float var7, float var8, int var9) {
      float var10 = var4 + var1.m_7383().m_2151().m_4106() * var5;
      float[] var11 = new float[]{var3};
      int var12 = var6 >>> 24;
      float var13 = var3 + var7;
      float var14 = Math.max(var3, var13 - var8);
      var2.visit((var10x, var11x) -> {
         if (!var11x.isEmpty()) {
            int var12x = var10x.getColor() == null ? var6 : this.m_4426(var10x.getColor().getValue(), var12);
            var11[0] = this.m_4429(var1, this.f_12266, var11x, var11[0], var10, var5, var9, var12x, var12, var14, var13);
         }

         return Optional.empty();
      }, Style.EMPTY);
   }

   public void m_4438(float var1, float var2, float var3, float var4, float var5, int var6, float var7, int var8) {
      this.m_4427(var1, var2, var3, var4, var5, var6, new Vector4f(var7), var8);
   }

   private void m_4439(
      float var1, float var2, float var3, float var4, Vector4f var5, Vector4f var6, Vector4i var7, GpuTextureView var8, boolean var9, FilterMode var10
   ) {
      if (var8 != null && !(var3 <= 0.0F) && !(var4 <= 0.0F) && !(AimbotComponent5.m_4821() <= 0.0F) && var7.x >>> 24 != 0) {
         int var11 = -1;
         int var12 = Math.max(0, 7 - this.f_12249.size());
         if (var12 > 0) {
            for (int var13 = 0; var13 < this.f_12258.size(); var13++) {
               if (this.f_12258.get(var13) == var8) {
                  var11 = this.f_12249.size() + var13;
                  break;
               }
            }

            if (var11 < 0) {
               if (this.f_12258.size() >= var12) {
                  this.m_4436(this.m_4412());
               }

               this.f_12258.add(var8);
               this.f_12259.add(RenderSystem.getSamplerCache().getClampToEdge(var10));
               var11 = this.f_12249.size() + this.f_12258.size() - 1;
            }
         } else {
            if (this.f_12264 != null && this.f_12264 != var8) {
               this.m_4436(this.m_4412());
            }

            this.f_12264 = var8;
         }

         float var29 = 2.0F / Minecraft.getInstance().getWindow().getScreenWidth() * var3;
         float var14 = 2.0F / Minecraft.getInstance().getWindow().getScreenHeight() * var4;
         float var15 = f_12311 + var1 * 2.0F / Minecraft.getInstance().getWindow().getScreenWidth();
         float var16 = 1.0F - var2 * 2.0F / Minecraft.getInstance().getWindow().getScreenHeight() - var14;
         Vector4f var17 = AmbienceUtils.m_2298(var7.x);
         var17.w = var17.w * (AimbotComponent5.m_4821() / f_12312);
         int var18 = Math.round(Math.clamp(var3, 0.0F, f_12313));
         int var19 = Math.round(Math.clamp(var4, 0.0F, f_12314));
         int var20 = this.m_4440(var5.x, var5.y);
         int var21 = this.m_4440(var5.z, var5.w);
         float var22 = var11 < 0 ? f_12315 : f_12316 + var11 * 2.0F;
         float var23 = var6.x;
         float var24 = var6.y;
         float var25 = var23 + var6.z;
         float var26 = var24 + var6.w;
         float var27 = var9 ? var26 : var24;
         float var28 = var9 ? var24 : var26;
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var15, var16, 0.0F)
            .setUv(var22 + var23, f_12317 + var27)
            .setColor(var17.x, var17.y, var17.z, var17.w)
            .setUv1(var20, var21)
            .setUv2(var19, var18);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var15 + var29, var16, 0.0F)
            .setUv(var22 + var25, f_12318 + var27)
            .setColor(var17.x, var17.y, var17.z, var17.w)
            .setUv1(var20, var21)
            .setUv2(var19, var18);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var15 + var29, var16 + var14, 0.0F)
            .setUv(var22 + var25, f_12319 + var28)
            .setColor(var17.x, var17.y, var17.z, var17.w)
            .setUv1(var20, var21)
            .setUv2(var19, var18);
         this.f_12266
            .addVertex(AimbotComponent5.m_4853(), var15, var16 + var14, 0.0F)
            .setUv(var22 + var23, f_12320 + var28)
            .setColor(var17.x, var17.y, var17.z, var17.w)
            .setUv1(var20, var21)
            .setUv2(var19, var18);
      }
   }

   private int m_4440(float var1, float var2) {
      int var3 = Math.clamp(Math.round(var1), 0, 255);
      int var4 = Math.clamp(Math.round(var2), 0, 255);
      return var3 & 0xFF | (var4 & 0xFF) << 8;
   }

   /** A second batch over the same atlases and pipelines; it is flushed by {@link HudBatch}. */
   public ColorComponent4(ColorComponent4 shared) {
      this.direct = true;
      this.f_12250 = shared.f_12250;
      this.f_12251 = shared.f_12251;
      this.f_12252 = shared.f_12252;
      this.f_12253 = this.f_12251;
      this.f_12254 = shared.f_12254;
      this.f_12255 = shared.f_12255;
      this.f_12256 = shared.f_12256;
      this.f_12257 = shared.f_12257;
      this.f_12258 = new ArrayList<>();
      this.f_12259 = new ArrayList<>();
      this.f_12265 = new AmbienceSession3(f_12276 / 4);
      this.f_12266 = this.m_4423();
   }

   /** Whether size and radius survive the packing of the exact shapes. */
   public static boolean fitsExact(float width, float height, float radius) {
      return width * EXACT_SIZE_SCALE <= 32767.0F && height * EXACT_SIZE_SCALE <= 32767.0F && radius >= 0.0F && radius * EXACT_RADIUS_SCALE <= 32767.0F;
   }

   public void exactShape(int shape, float x, float y, float width, float height, float radius, float thickness, Vector4i colors) {
      this.exactQuad(x, y, width, height, radius, thickness, 0.0F, shape, 0.0F, shape, colors);
   }

   public void exactTexture(
      float x, float y, float width, float height, float radius, Vector4f uv, Vector4i colors, Identifier id, FilterMode filter
   ) {
      AbstractTexture texture = TextureComponent8.m_5288(id);
      GpuTextureView view = texture.getTextureView();
      GpuSampler sampler = filter == null ? texture.getSampler() : RenderSystem.getSamplerCache().getClampToEdge(filter);
      int index = -1;
      for (int i = 0; i < this.f_12258.size(); i++) {
         if (this.f_12258.get(i) == view && this.f_12259.get(i) == sampler) {
            index = i;
            break;
         }
      }

      if (index < 0) {
         if (this.f_12249.size() + this.f_12258.size() >= 7) {
            this.flush();
         }

         index = this.f_12258.size();
         this.f_12258.add(view);
         this.f_12259.add(sampler);
      }

      float base = EXACT_TEXTURE_OFFSET + (this.f_12249.size() + index) * 2.0F;
      this.exactQuad(x, y, width, height, radius, 0.0F, base + uv.x, 4.0F + uv.y, base + uv.x + uv.z, 4.0F + uv.y + uv.w, colors);
   }

   /** Colours keep the corner order of core/rect, which differs from the vertex order of the batch. */
   private void exactQuad(
      float x, float y, float width, float height, float radius, float thickness, float u0, float v0, float u1, float v1, Vector4i colors
   ) {
      float alpha = AimbotComponent5.m_4821() / 255.0F;
      if (!(width > 0.0F) || !(height > 0.0F) || !(alpha > 0.0F) || (colors.x | colors.y | colors.z | colors.w) >>> 24 == 0) {
         return;
      }

      float screenWidth = f_11537.getWindow().getScreenWidth();
      float screenHeight = f_11537.getWindow().getScreenHeight();
      float left = x * 2.0F / screenWidth - 1.0F;
      float right = left + width * 2.0F / screenWidth;
      float top = 1.0F - y * 2.0F / screenHeight;
      float bottom = top - height * 2.0F / screenHeight;
      int packedRadius = Math.round(radius * EXACT_RADIUS_SCALE);
      int packedThickness = Math.round(thickness * EXACT_RADIUS_SCALE);
      int packedWidth = Math.round(width * EXACT_SIZE_SCALE);
      int packedHeight = Math.round(height * EXACT_SIZE_SCALE);
      this.exactVertex(left, bottom, u0, v1, colors.x, alpha, packedRadius, packedThickness, packedHeight, packedWidth);
      this.exactVertex(right, bottom, u1, v1, colors.z, alpha, packedRadius, packedThickness, packedHeight, packedWidth);
      this.exactVertex(right, top, u1, v0, colors.w, alpha, packedRadius, packedThickness, packedHeight, packedWidth);
      this.exactVertex(left, top, u0, v0, colors.y, alpha, packedRadius, packedThickness, packedHeight, packedWidth);
   }

   private void exactVertex(
      float x, float y, float u, float v, int color, float alpha, int radius, int thickness, int height, int width
   ) {
      Vector4f rgba = AmbienceUtils.m_2298(color);
      this.f_12266
         .addVertex(AimbotComponent5.m_4853(), x, y, 0.0F)
         .setUv(u, v)
         .setColor(rgba.x, rgba.y, rgba.z, rgba.w * alpha)
         .setUv1(radius, thickness)
         .setUv2(height, width);
   }

   /** {@code spread} is the distance covered by the old stack of layers, whose sum the shader evaluates directly. */
   public void shadow(float x, float y, float width, float height, Vector4f radius, float spread, int color, boolean sparse) {
      this.m_4427(
         x - spread,
         y - spread,
         width + spread * 2.0F,
         height + spread * 2.0F,
         spread,
         sparse ? SPARSE_SHADOW : SOFT_SHADOW,
         radius,
         color
      );
   }

   private int fontSlot(ScreenComponent5 font) {
      Integer slot = this.f_12249.get(font);
      if (slot == null) {
         // Texture slots follow the fonts, so a new font cannot join while textures are collected.
         if (!this.f_12258.isEmpty() || this.f_12249.size() >= 5) {
            this.flush();
         }

         if (this.f_12249.size() >= 5) {
            this.f_12249.clear();
         }

         slot = this.f_12249.size();
         this.f_12249.put(font, slot);
      }

      return slot;
   }

   /** Text with the edges of core/font, which are sharper than those of the batch. */
   public void directText(ScreenComponent5 font, String text, float x, float y, float size, int color) {
      int slot = this.fontSlot(font) | SHARP_TEXT;
      TextureComponent glyphs = font.m_7383();
      glyphs.m_2148(this.f_12266, text, size, glyphs.m_2149().m_4101(), slot, 0.0F, x, y + glyphs.m_2151().m_4106() * size, color);
   }

   public void directText(ScreenComponent5 font, Component text, float x, float y, int size, int color) {
      this.styledText(font, text, x, y, size, color, Float.NaN, Float.NaN, this.fontSlot(font) | SHARP_TEXT);
   }

   public ColorComponent4() {
      this.direct = false;
      this.f_12250 = VertexFormat.builder(0)
         .addAttribute(f_12267, GpuFormat.RGB32_FLOAT)
         .addAttribute(f_12268, GpuFormat.RGBA8_UNORM)
         .addAttribute(f_12269, GpuFormat.RG32_FLOAT)
         .addAttribute(f_12270, GpuFormat.RG16_SINT)
         .addAttribute(f_12271, GpuFormat.RG16_SINT)
         .build();
      this.f_12251 = this.m_4428(f_12272, BlendFunction.TRANSLUCENT);
      this.f_12252 = this.m_4428(f_12273, BlendFunction.LIGHTNING);
      this.f_12253 = this.f_12251;
      this.f_12254 = new TextureComponent5(Identifier.fromNamespaceAndPath(f_12274, f_12275), 4096);
      this.f_12255 = new TextureSession();
      this.f_12256 = Suppliers.memoize(() -> new TextureTarget(f_12327, 1920, 1024, false, GpuFormat.RGBA8_UNORM));
      this.f_12257 = f_11537.gameRenderer.mainRenderTarget();
      this.f_12258 = new ArrayList<>();
      this.f_12259 = new ArrayList<>();
      this.f_12265 = new AmbienceSession3(f_12276);
      this.f_12266 = this.f_12265.m_4162(PrimitiveTopology.QUADS, this.f_12250);
   }

   public void m_4442(float var1, float var2, float var3, float var4, Vector4f var5, Vector4i var6, ItemStack var7) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && !(AimbotComponent5.m_4821() <= 0.0F) && (var6.x | var6.y | var6.z | var6.w) >>> 24 != 0) {
         TextureSession.RP0DX1n0YDZ43moC var8 = this.f_12255.m_5067(var7);
         if (var8 != null) {
            this.m_4414(var1, var2, var3, var4, var5, var6, var8);
         }
      }
   }

   public void m_4443(ScreenComponent5 var1, Component var2, float var3, float var4, int var5, int var6) {
      this.m_4437(var1, var2, var3, var4, var5, var6, Float.NaN, Float.NaN);
   }
}
