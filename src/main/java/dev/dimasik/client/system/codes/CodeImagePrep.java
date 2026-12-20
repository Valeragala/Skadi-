package dev.dimasik.client.system.codes;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Подготовка картинки перед OCR: увеличение в три раза, оттенки серого, бинаризация
 * по Оцу и тот же результат в инверсии — светлый код на тёмном фоне встречается чаще.
 *
 * <p>Без Minecraft и без Tess4J: вызывается из фонового потока и проверяется тестом.
 */
public final class CodeImagePrep {
   /** Во сколько раз увеличиваем картинку перед распознаванием. */
   public static final int SCALE = 3;
   /** Потолок по пикселям результата, чтобы большой скрин не съел память. */
   private static final long MAX_PIXELS = 32_000_000L;

   /** Один вариант картинки для OCR. */
   public record Variant(String name, BufferedImage image) {
   }

   private CodeImagePrep() {
   }

   /** Варианты в порядке проверки: сначала обычная бинаризация, затем инверсия. */
   public static List<Variant> variants(BufferedImage source) {
      if (source == null) {
         return List.of();
      }
      BufferedImage gray = grayscale(upscale(source, SCALE));
      int threshold = otsuThreshold(gray);
      List<Variant> variants = new ArrayList<>(2);
      variants.add(new Variant("бинаризация", binarize(gray, threshold, false)));
      variants.add(new Variant("инверсия", binarize(gray, threshold, true)));
      return List.copyOf(variants);
   }

   /** Увеличение с бикубической интерполяцией; коэффициент снижается, если картинка огромная. */
   public static BufferedImage upscale(BufferedImage source, int factor) {
      int scale = Math.max(1, factor);
      long width = (long)source.getWidth() * scale;
      long height = (long)source.getHeight() * scale;
      while (scale > 1 && width * height > MAX_PIXELS) {
         scale--;
         width = (long)source.getWidth() * scale;
         height = (long)source.getHeight() * scale;
      }
      if (scale == 1) {
         return source;
      }
      BufferedImage scaled = new BufferedImage((int)width, (int)height, BufferedImage.TYPE_INT_RGB);
      Graphics2D graphics = scaled.createGraphics();
      try {
         graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         graphics.setColor(Color.WHITE);
         graphics.fillRect(0, 0, (int)width, (int)height);
         graphics.drawImage(source, 0, 0, (int)width, (int)height, null);
      } finally {
         graphics.dispose();
      }
      return scaled;
   }

   public static BufferedImage grayscale(BufferedImage source) {
      BufferedImage gray = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
      Graphics2D graphics = gray.createGraphics();
      try {
         graphics.setColor(Color.WHITE);
         graphics.fillRect(0, 0, gray.getWidth(), gray.getHeight());
         graphics.drawImage(source, 0, 0, null);
      } finally {
         graphics.dispose();
      }
      return gray;
   }

   /** Порог Оцу по гистограмме яркости. */
   public static int otsuThreshold(BufferedImage gray) {
      int[] histogram = new int[256];
      int width = gray.getWidth();
      int height = gray.getHeight();
      for (int y = 0; y < height; y++) {
         for (int x = 0; x < width; x++) {
            histogram[luminance(gray.getRGB(x, y))]++;
         }
      }
      long total = (long)width * height;
      if (total == 0L) {
         return 128;
      }
      long sum = 0L;
      for (int level = 0; level < 256; level++) {
         sum += (long)level * histogram[level];
      }
      long backgroundSum = 0L;
      long backgroundCount = 0L;
      double best = -1.0;
      int threshold = 128;
      for (int level = 0; level < 256; level++) {
         backgroundCount += histogram[level];
         if (backgroundCount == 0L) {
            continue;
         }
         long foregroundCount = total - backgroundCount;
         if (foregroundCount == 0L) {
            break;
         }
         backgroundSum += (long)level * histogram[level];
         double backgroundMean = (double)backgroundSum / backgroundCount;
         double foregroundMean = (double)(sum - backgroundSum) / foregroundCount;
         double between = (double)backgroundCount * foregroundCount
               * (backgroundMean - foregroundMean) * (backgroundMean - foregroundMean);
         if (between > best) {
            best = between;
            threshold = level;
         }
      }
      return threshold;
   }

   /** Чёрно-белая картинка по порогу; {@code invert} меняет чёрное и белое местами. */
   public static BufferedImage binarize(BufferedImage gray, int threshold, boolean invert) {
      BufferedImage result = new BufferedImage(gray.getWidth(), gray.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
      for (int y = 0; y < gray.getHeight(); y++) {
         for (int x = 0; x < gray.getWidth(); x++) {
            boolean dark = luminance(gray.getRGB(x, y)) <= threshold;
            boolean black = invert != dark;
            result.setRGB(x, y, black ? 0xFF000000 : 0xFFFFFFFF);
         }
      }
      return result;
   }

   private static int luminance(int argb) {
      int red = argb >> 16 & 0xFF;
      int green = argb >> 8 & 0xFF;
      int blue = argb & 0xFF;
      return Math.clamp(Math.round(0.299F * red + 0.587F * green + 0.114F * blue), 0, 255);
   }
}
