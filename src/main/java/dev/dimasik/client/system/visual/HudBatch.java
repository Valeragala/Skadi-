package dev.dimasik.client.system.visual;

import com.mojang.blaze3d.textures.FilterMode;
import dev.dimasik.client.module.misc.Optimization;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArrowsUtils2;
import dev.dimasik.client.system.ui.ScreenComponent5;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.joml.Vector4i;

/**
 * Collects consecutive direct draws ({@link AimbotComponent5}) of the HUD phase into one render pass. The draw order stays
 * the same: any other render pass or scene copy flushes the collected part first, see CommandEncoderMixin.
 *
 * <p>Each method returns false when the draw has to go the usual way.
 */
public final class HudBatch {
   private static ColorComponent4 batch;
   private static boolean frame;
   private static boolean pending;
   private static boolean flushing;

   private HudBatch() {
   }

   public static void begin() {
      flush();
      frame = Optimization.batchHud();
   }

   public static void end() {
      flush();
      frame = false;
   }

   /** Cheap enough to be asked before every render pass. */
   public static void flush() {
      if (pending && !flushing) {
         flushing = true;
         pending = false;
         try {
            batch.flush();
         } finally {
            flushing = false;
         }
      }
   }

   private static ColorComponent4 batch() {
      if (batch == null) {
         batch = ArrowsUtils2.createDirectBatch();
      }

      return batch;
   }

   /** The batch shader has no scissor, so clipped draws stay direct. */
   private static boolean collecting() {
      return frame && !flushing && !AimbotComponent5.m_4812();
   }

   private static void added() {
      pending = true;
      if (!frame) {
         flush();
      }
   }

   private static boolean uniform(Vector4f v) {
      return v.x == v.y && v.x == v.z && v.x == v.w;
   }

   public static boolean rect(float x, float y, float width, float height, Vector4f radius, Vector4i colors) {
      if (!collecting() || !uniform(radius) || !ColorComponent4.fitsExact(width, height, radius.x)) {
         return false;
      }

      batch().exactShape(ColorComponent4.EXACT_RECT, x, y, width, height, radius.x, 0.0F, colors);
      added();
      return true;
   }

   public static boolean outline(float x, float y, float width, float height, float thickness, Vector4f radius, Vector4i colors) {
      // Without rounding the border falls exactly between pixel centres and depends on the original shader.
      if (!collecting()
         || !uniform(radius)
         || !(radius.x > 0.0F)
         || !ColorComponent4.fitsExact(width, height, radius.x)
         || !(thickness >= 0.0F && thickness <= 400.0F)) {
         return false;
      }

      batch().exactShape(ColorComponent4.EXACT_OUTLINE, x, y, width, height, radius.x, thickness, colors);
      added();
      return true;
   }

   public static boolean texture(
      float x, float y, float width, float height, Vector4f radius, Vector4f uv, Vector4i colors, Identifier texture, FilterMode filter
   ) {
      if (!collecting()
         || !uniform(radius)
         || !ColorComponent4.fitsExact(width, height, radius.x)
         || !(uv.x >= 0.0F && uv.y >= 0.0F && uv.z >= 0.0F && uv.w >= 0.0F && uv.x + uv.z <= 1.0F && uv.y + uv.w <= 1.0F)) {
         return false;
      }

      batch().exactTexture(x, y, width, height, radius.x, uv, colors, texture, filter);
      added();
      return true;
   }

   public static boolean text(ScreenComponent5 font, String text, float x, float y, float size, int color, float thickness, float smoothness) {
      if (!collecting() || thickness != 0.0F || smoothness != 0.5F) {
         return false;
      }

      if (!text.isEmpty()) {
         batch().directText(font, text, x, y, size, color);
         added();
      }

      return true;
   }

   public static boolean text(ScreenComponent5 font, Component text, float x, float y, int size, int color) {
      if (!collecting()) {
         return false;
      }

      batch().directText(font, text, x, y, size, color);
      added();
      return true;
   }

   /** One quad for the whole layered shadow; works outside the HUD phase too. */
   public static boolean shadow(float x, float y, float width, float height, Vector4f radius, float spread, int color) {
      if (!Optimization.fastHudShadows() || flushing || AimbotComponent5.m_4812()) {
         return false;
      }

      batch().shadow(x, y, width, height, radius, spread, color, true);
      added();
      return true;
   }

   /** Blur shows what is already drawn below it, so it starts a new pass. */
   public static boolean blur(float x, float y, float width, float height, float strength, Vector4f radius, Vector4i colors) {
      if (!Optimization.fastBlur() || flushing || AimbotComponent5.m_4812()) {
         return false;
      }

      flush();
      batch().m_4424(x, y, width, height, strength, 9, radius, new Vector4i(colors.x, colors.z, colors.w, colors.y));
      added();
      return true;
   }
}
