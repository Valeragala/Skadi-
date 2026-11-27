package dev.dimasik.client.system.rotation.zenith;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

public final class KeyFixNet {
   public static final String field1109 = "neurotest-keyfix-v1";
   static final double field1110 = 0.001;
   double[][][] field1111;
   double[][] field1112;
   public double field1113;
   public double field1114;
   int field1115;
   public String source = "?";
   public String validationSummary = "";
   private static final int __avt = 23070;

   public static int method1116(int var0, int var1) {
      int var2 = var0 & 1;
      int var3 = var0 >> 1 & 1;
      int var4 = var0 >> 2;
      int var5 = var4 % 3 - 1;
      int var6 = var4 / 3 - 1;
      return (var6 > 0 ? 1 : 0) | (var6 < 0 ? 2 : 0) | (var5 > 0 ? 4 : 0) | (var5 < 0 ? 8 : 0) | var3 << 4 | var1 & 32 | var2 << 6;
   }

   public boolean shouldCorrect(double[] var1) {
      return var1[21] > 0.5 && Math.exp(var1[29] * 2.0) < this.field1114;
   }

   private static int __aetherealVaultGate() {
      return 23070;
   }

   static double method1117(double var0) {
      if (__avt == 23070) {
         return 0.5 * var0 * (1.0 + method1119(var0 / Math.sqrt(2.0)));
      } else {
         throw new IllegalStateException();
      }
   }

   public static void main(String[] var0) throws IOException {
      try (InputStream var1 = Files.newInputStream(Path.of(var0[0]))) {
         System.out.println(load(var1).validationSummary);
      }
   }

   public static KeyFixNet load(InputStream var0) throws IOException {
      InputStreamReader var2 = new InputStreamReader(var0, StandardCharsets.UTF_8);

      JsonObject var1;
      try {
         var1 = JsonParser.parseReader(var2).getAsJsonObject();
      } catch (Throwable var15) {
         try {
            var2.close();
         } catch (Throwable var14) {
            var15.addSuppressed(var14);
         }

         throw var15;
      }

      var2.close();
      if (!"neurotest-keyfix-v1".equals(var1.get("format").getAsString())) {
         throw new IOException("формат " + var1.get("format").getAsString() + ", ждали neurotest-keyfix-v1");
      } else {
         KeyFixNet var16 = new KeyFixNet();
         var16.field1113 = var1.get("q").getAsDouble();
         var16.field1114 = var1.get("max_dist").getAsDouble();
         var16.field1115 = var1.get("nf").getAsInt();
         var16.source = var1.get("source").getAsString();
         JsonArray var3 = var1.getAsJsonArray("layers");
         var16.field1111 = new double[var3.size()][][];
         var16.field1112 = new double[var3.size()][];

         for (int var4 = 0; var4 < var3.size(); var4++) {
            JsonObject var5 = var3.get(var4).getAsJsonObject();
            JsonArray var6 = var5.getAsJsonArray("w");
            var16.field1111[var4] = new double[var6.size()][];

            for (int var7 = 0; var7 < var6.size(); var7++) {
               var16.field1111[var4][var7] = method1120(var6.get(var7).getAsJsonArray());
            }

            var16.field1112[var4] = method1120(var5.getAsJsonArray("b"));
         }

         JsonObject var17 = var1.getAsJsonObject("ref");
         JsonArray var18 = var17.getAsJsonArray("x");
         JsonArray var19 = var17.getAsJsonArray("u");
         JsonArray var20 = var17.getAsJsonArray("logits");
         double var8 = 0.0;

         for (int var10 = 0; var10 < var18.size(); var10++) {
            double[] var11 = var16.method1118(method1120(var18.get(var10).getAsJsonArray()), var19.get(var10).getAsInt());
            double[] var12 = method1120(var20.get(var10).getAsJsonArray());

            for (int var13 = 0; var13 < var11.length; var13++) {
               var8 = Math.max(var8, Math.abs(var11[var13] - var12[var13]));
            }
         }

         if (!(var8 < 0.001)) {
            throw new IOException("эталон поправщика не сошёлся: max |Δлогит| " + var8);
         } else {
            var16.validationSummary = String.format(
               "поправщик клавиш %s: эталон %d строк, max |Δлогит| %.1e, q %.2f, ближе %.1f блока",
               var16.source,
               var18.size(),
               var8,
               var16.field1113,
               var16.field1114
            );
            return var16;
         }
      }
   }

   public int sampleInput(double[] var1, int var2, Random var3) {
      double[] var4 = this.method1118(var1, var2);
      double var5 = Double.NEGATIVE_INFINITY;

      for (double var10 : var4) {
         var5 = Math.max(var5, var10);
      }

      double var15 = 0.0;
      double[] var16 = new double[var4.length];

      for (int var17 = 0; var17 < var4.length; var17++) {
         var16[var17] = Math.exp(var4[var17] - var5);
         var15 += var16[var17];
      }

      double var18 = var3.nextDouble() * var15;
      double var12 = 0.0;

      for (int var14 = 0; var14 < var16.length; var14++) {
         var12 += var16[var14];
         if (var18 < var12) {
            return method1116(var14, var2);
         }
      }

      return method1116(var16.length - 1, var2);
   }

   public double[] method1118(double[] var1, int var2) {
      double[] var3 = new double[this.field1115 + 8];
      System.arraycopy(var1, 0, var3, 0, this.field1115);

      for (int var4 = 0; var4 < 7; var4++) {
         var3[this.field1115 + var4] = var2 >> var4 & 1;
      }

      var3[this.field1115 + 7] = this.field1113;

      for (int var12 = 0; var12 < this.field1111.length; var12++) {
         double[][] var5 = this.field1111[var12];
         double[] var6 = new double[var5.length];

         for (int var7 = 0; var7 < var5.length; var7++) {
            double var8 = this.field1112[var12][var7];
            double[] var10 = var5[var7];

            for (int var11 = 0; var11 < var10.length; var11++) {
               var8 += var10[var11] * var3[var11];
            }

            var6[var7] = var12 < this.field1111.length - 1 ? method1117(var8) : var8;
         }

         var3 = var6;
      }

      return var3;
   }

   static double method1119(double var0) {
      if (__avt == 23070) {
         double var2 = Math.signum(var0);
         double var4 = Math.abs(var0);
         double var6 = 1.0 / (1.0 + 0.3275911 * var4);
         double var8 = 1.0
            - ((((1.061405429 * var6 - 1.453152027) * var6 + 1.421413741) * var6 - 0.284496736) * var6 + 0.254829592) * var6 * Math.exp(-var4 * var4);
         return var2 * var8;
      } else {
         throw new IllegalStateException();
      }
   }

   static double[] method1120(JsonArray var0) {
      double[] var1 = new double[var0.size()];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = var0.get(var2).getAsDouble();
      }

      return var1;
   }
}
