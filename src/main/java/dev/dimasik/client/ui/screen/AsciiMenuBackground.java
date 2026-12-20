package dev.dimasik.client.ui.screen;

import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.inventory.ArmorDurabilityUtils;
import dev.dimasik.client.system.ui.ScreenComponent5;

/**
 * Full-screen "ASCII animation" background for main menu / loading screen style 4.
 *
 * <p>A dark terminal with a themed matrix-rain of monospace glyphs streaming down, and an
 * original {@code SKADI} word-mark drawn out of ASCII characters that materialises top-to-bottom
 * behind a bright scan line (the same reveal trick the reference clip uses, but built for the
 * client instead of a photo). Everything is drawn through {@link AimbotComponent5} in screen-pixel
 * space, so the exact same renderer serves both the menu ({@link Screen_1}) and the loading screen.
 */
public final class AsciiMenuBackground {
   /** Shared so the loading screen and the menu keep one continuous rain. */
   public static final AsciiMenuBackground INSTANCE = new AsciiMenuBackground();

   private static final String GLYPHS = "ABCDEFGHJKLMNPQRTUVWXYZ0123456789<>[]{}()/\\|=+-*#%&$@;:.?!";
   private static final String DENSE = "########%&@08$";
   private static final int BG_BASE = 0xFF05070A;
   private static final float CELL = 20.0F;      // rain cell size (px)
   private static final int MIN_TRAIL = 7;
   private static final int MAX_TRAIL = 17;

   // the word-mark, one 5-row block letter per character of "SKADI"
   private static final String[][] LETTERS = {
      {"#####", "#    ", "#####", "    #", "#####"}, // S
      {"#   #", "#  # ", "###  ", "#  # ", "#   #"}, // K
      {" ### ", "#   #", "#####", "#   #", "#   #"}, // A
      {"#### ", "#   #", "#   #", "#   #", "#### "}, // D
      {"#####", "  #  ", "  #  ", "  #  ", "#####"}  // I
   };
   private static final int BANNER_ROWS = 5;

   private final long startTime = System.nanoTime();
   private long lastUpdate;
   private int columns;
   private float[] head;     // head position of each column, in cell rows (float)
   private float[] speed;    // rows per second
   private int[] trail;      // trail length of each column
   private int[] seed;       // per-column glyph seed, re-rolled on wrap

   private AsciiMenuBackground() {
   }

   private void ensureColumns(float width) {
      int count = Math.max(1, (int)Math.ceil(width / CELL) + 1);
      if (this.head != null && this.columns == count) {
         return;
      }
      this.columns = count;
      this.head = new float[count];
      this.speed = new float[count];
      this.trail = new int[count];
      this.seed = new int[count];
      for (int c = 0; c < count; c++) {
         this.reroll(c, -rand(c * 911 + 7) * 40.0F);
      }
   }

   private void reroll(int c, float startRow) {
      this.head[c] = startRow;
      this.speed[c] = 9.0F + rand(hash(c * 2654435761L + 17)) * 18.0F;
      this.trail[c] = MIN_TRAIL + (int)(rand(hash(c * 40503L + 3)) * (MAX_TRAIL - MIN_TRAIL));
      this.seed[c] = hash(c * 374761393L + System.nanoTime());
   }

   private void update(float rows) {
      long now = System.nanoTime();
      float dt = this.lastUpdate == 0L ? 0.0F : Math.min(0.1F, (now - this.lastUpdate) / 1.0E9F);
      this.lastUpdate = now;
      for (int c = 0; c < this.columns; c++) {
         this.head[c] += this.speed[c] * dt;
         if (this.head[c] - this.trail[c] > rows + 2.0F) {
            this.reroll(c, -2.0F - rand(hash(c * 668265263L + now)) * 30.0F);
         }
      }
   }

   /**
    * @param width  screen width in px
    * @param height screen height in px
    * @param accent theme accent colour (ARGB)
    * @param fade   0..1 overall opacity of the whole background
    * @param reveal 0..1 how far the SKADI word-mark has materialised
    */
   public void render(float width, float height, int accent, float fade, float reveal) {
      if (fade <= 0.0F || width <= 0.0F || height <= 0.0F) {
         return;
      }
      fade = Math.min(1.0F, fade);
      this.ensureColumns(width);
      float rows = height / CELL;
      this.update(rows);
      float time = (float)(System.nanoTime() - this.startTime) / 1.0E9F;

      AimbotComponent5.m_4817(0.0F, 0.0F, width, height, 0.0F, applyFade(BG_BASE, fade));

      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();
      float glyphSize = CELL * 0.92F;
      int maxRow = (int)rows + 2;

      // baseline for every row, computed once
      float[] drawY = new float[maxRow + 1];
      for (int r = 0; r <= maxRow; r++) {
         drawY[r] = AimbotComponent5.m_4839(font, (r + 0.5F) * CELL, glyphSize);
      }

      int ar = accent >>> 16 & 0xFF;
      int ag = accent >>> 8 & 0xFF;
      int ab = accent & 0xFF;
      int bucket = (int)(time * 7.0F);

      // matrix rain
      for (int c = 0; c < this.columns; c++) {
         float x = c * CELL + CELL * 0.18F;
         int headRow = (int)Math.floor(this.head[c]);
         int len = this.trail[c];
         for (int d = 0; d < len; d++) {
            int row = headRow - d;
            if (row < 0 || row > maxRow) {
               continue;
            }
            float t = d / (float)len;                 // 0 head .. 1 tail
            float bright = (1.0F - t) * (1.0F - t);
            float a = bright * 0.55F * fade;
            if (a < 0.03F) {
               continue;
            }
            int color;
            if (d == 0) {
               color = applyFade(0xFFFFFFFF, 0.95F * fade);          // bright head
            } else if (d == 1) {
               color = argb(a, mix(ar, 255, 0.6F), mix(ag, 255, 0.6F), mix(ab, 255, 0.6F));
            } else {
               color = argb(a, ar, ag, ab);
            }
            int gi = Math.floorMod(hash(c * 92821L + row * 2246822519L + bucket), GLYPHS.length());
            AimbotComponent5.m_4857(font, GLYPHS.substring(gi, gi + 1), x, drawY[row], glyphSize, color, 0.0F, 0.5F, 1.0F);
         }
      }

      this.renderBanner(width, height, accent, fade, clamp01(reveal), time);
   }

   private void renderBanner(float width, float height, int accent, float fade, float reveal, float time) {
      int cols = 0;
      for (String[] letter : LETTERS) {
         cols += letter[0].length() + 1;
      }
      cols -= 1;
      float cell = Math.min(34.0F, width * 0.6F / cols);
      float bannerW = cols * cell;
      float startX = width * 0.5F - bannerW * 0.5F;
      float startY = height * 0.30F - BANNER_ROWS * cell * 0.5F;

      ScreenComponent5 font = ArmorDurabilityUtils.m_9589();
      float glyphSize = cell * 1.02F;
      // a scan line sweeps down as reveal grows; rows below it are still forming
      float frontRow = reveal * (BANNER_ROWS + 1.0F);

      int ar = accent >>> 16 & 0xFF;
      int ag = accent >>> 8 & 0xFF;
      int ab = accent & 0xFF;

      for (int row = 0; row < BANNER_ROWS; row++) {
         float rowReveal = clamp01(frontRow - row);
         if (rowReveal <= 0.0F) {
            continue;
         }
         boolean front = frontRow - row < 1.0F;
         float cx = startX;
         for (String[] letter : LETTERS) {
            String line = letter[row];
            for (int ci = 0; ci < line.length(); ci++) {
               if (line.charAt(ci) == '#') {
                  float x = cx + ci * cell;
                  float a = rowReveal * fade;
                  int color;
                  if (front) {
                     color = applyFade(0xFFFFFFFF, a);                 // bright forming edge
                  } else {
                     float shimmer = 0.78F + 0.22F * (float)Math.sin(time * 2.0F + row + ci);
                     color = argb(a * 0.95F,
                        mix(ar, 255, 0.35F * shimmer), mix(ag, 255, 0.35F * shimmer), mix(ab, 255, 0.35F * shimmer));
                  }
                  int gi = Math.floorMod(hash(row * 131071L + ci * 97L + (long)(cx)), DENSE.length());
                  AimbotComponent5.m_4857(font, DENSE.substring(gi, gi + 1), x,
                     AimbotComponent5.m_4839(font, startY + (row + 0.5F) * cell, glyphSize), glyphSize, color, 0.0F, 0.5F, 1.0F);
               }
            }
            cx += (line.length() + 1) * cell;
         }
      }

      // subtitle under the word-mark, typed look
      float subAlpha = clamp01((reveal - 0.65F) / 0.35F) * fade;
      if (subAlpha > 0.01F) {
         ScreenComponent5 sub = ArmorDurabilityUtils.m_9589();
         String text = "> R E C O D E";
         float size = cell * 0.5F;
         float w = AimbotComponent5.m_4826(sub, text, size, 1.0F);
         AimbotComponent5.m_4857(sub, text, width * 0.5F - w * 0.5F,
            AimbotComponent5.m_4839(sub, startY + BANNER_ROWS * cell + size * 1.1F, size), size,
            argb(subAlpha, ar, ag, ab), 0.0F, 0.5F, 1.0F);
      }
   }

   // ---- helpers ----

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static int mix(int from, int to, float t) {
      t = clamp01(t);
      return Math.round(from + (to - from) * t);
   }

   private static int argb(float alpha, int r, int g, int b) {
      int a = Math.round(255.0F * clamp01(alpha));
      return a << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
   }

   private static int applyFade(int color, float fade) {
      int a = Math.round((color >>> 24 & 0xFF) * clamp01(fade));
      return color & 0xFFFFFF | a << 24;
   }

   private static int hash(long x) {
      x ^= x >>> 33;
      x *= 0xFF51AFD7ED558CCDL;
      x ^= x >>> 33;
      x *= 0xC4CEB9FE1A85EC53L;
      x ^= x >>> 33;
      return (int)x;
   }

   /** Deterministic 0..1 from an int seed. */
   private static float rand(int seed) {
      return (hash(seed & 0xFFFFFFFFL) >>> 8 & 0xFFFFFF) / (float)0x1000000;
   }
}
