package dev.dimasik.client.system.rotation.zenith;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.Random;

public final class BcCameraNet {
   public static final String FORMAT = "neurotest-bc-camera-v1";
   static final double field693 = 1.0E-4;
   static final double field694 = 0.002;
   int featureCount;
   int hiddenSize;
   int layers;
   int embeddingSize;
   int binCount;
   int classCount;
   int clip;
   int windowSize;
   public boolean includeKeys;
   public boolean includeIntent;
   public int[] field695 = new int[0];
   double field696;
   public volatile double holdFraction = -1.0;
   double[] field697;
   double[] field698;
   public double field699;
   public double field700 = 45.0;
   public boolean maskGuard;
   double[][] field701;
   public BcCameraNet.MotionLimits motionLimits;
   public double samplingTemperature = 1.0;
   double[] field702;
   static final double field703 = 1.62;
   static final double field704 = 1.27;
   static final double field705 = 0.6;
   static final double field706 = 1.8;
   static final double field707 = 1.5;
   static final double field708 = 10.0;
   double[][] inp0Weight;
   double[] inp0Bias;
   double[] pemb0;
   double[][][] rnnWeightIhL;
   double[][][] rnnWeightHhL;
   double[][] rnnBiasIhL;
   double[][] rnnBiasHhL;
   double[][] yaw0Weight;
   double[][] yaw2Weight;
   double[][] pitch0Weight;
   double[][] pitch2Weight;
   double[][] yembWeight;
   double[] yaw0Bias;
   double[] yaw2Bias;
   double[] pitch0Bias;
   double[] pitch2Bias;
   public String validationSummary = "";
   public String source = "?";
   BcCameraNet.GuideNetwork[] field709 = new BcCameraNet.GuideNetwork[0];
   public int field710;
   public double field711;
   private static final int __avt = 23070;

   public double[] yawLogits(double[] var1) {
      double[] var2 = affine(this.yaw0Weight, this.yaw0Bias, var1);

      for (int var3 = 0; var3 < var2.length; var3++) {
         var2[var3] = gelu(var2[var3]);
      }

      return affine(this.yaw2Weight, this.yaw2Bias, var2);
   }

   static double gelu(double var0) {
      return 0.5 * var0 * (1.0 + erf(var0 / Math.sqrt(2.0)));
   }

   public double[] pitchLogits(double[] var1, int var2) {
      double[] var3 = new double[var1.length + this.yembWeight[var2].length];
      System.arraycopy(var1, 0, var3, 0, var1.length);
      System.arraycopy(this.yembWeight[var2], 0, var3, var1.length, this.yembWeight[var2].length);
      double[] var4 = affine(this.pitch0Weight, this.pitch0Bias, var3);

      for (int var5 = 0; var5 < var4.length; var5++) {
         var4[var5] = gelu(var4[var5]);
      }

      return affine(this.pitch2Weight, this.pitch2Bias, var4);
   }

   public double[] sampleMasked(BcCameraNet.History var1, double[] var2, double[] var3, double var4, Random var6) {
      double[] var7 = this.guardBounds(var2);
      double[] var8 = this.encodeHistory(var1, var3);
      int var9 = this.sampleClass(this.maskBins(this.yawLogits(var8), var7[0], var7[1]), var6.nextDouble());
      int var10 = this.sampleClass(this.maskBins(this.pitchLogits(var8, var9), var7[2], var7[3]), var6.nextDouble());
      double var11 = Math.max(var7[0], Math.min(var7[1], this.sampleBin(var9, var4, var6)));
      double var13 = Math.max(var7[2], Math.min(var7[3], this.sampleBin(var10, var4, var6)));
      return new double[]{var11, var13};
   }

   public double[] sampleWithLimits(BcCameraNet.History var1, double[] var2, double[] var3, double var4, Random var6) {
      BcCameraNet.MotionLimits var7 = this.motionLimits;
      if (var1.field676 == null) {
         var1.field676 = var7.field682[var6.nextInt(var7.field682.length)];
         var1.field677 = new double[var7.field689];
         var1.field678 = new double[var7.field689];
         var1.field679 = new boolean[var7.field689];
      }

      if (var1.field680 == var7.field689) {
         System.arraycopy(var1.field677, 1, var1.field677, 0, var7.field689 - 1);
         System.arraycopy(var1.field678, 1, var1.field678, 0, var7.field689 - 1);
         System.arraycopy(var1.field679, 1, var1.field679, 0, var7.field689 - 1);
         var1.field680--;
      }

      var1.field677[var1.field680] = Math.sinh(var2[1] * 4.0) * 0.5;
      var1.field678[var1.field680] = Math.sinh(var2[3] * 4.0) * 0.5;
      var1.field679[var1.field680] = var2[4] > 0.5;
      var1.field680++;
      double[] var8 = var7.method692(var1.field677, var1.field678, var1.field679, var1.field680, var1.field676, var6.nextDouble(), var6.nextDouble());
      double[] var9 = this.encodeHistory(var1, var3);
      int var10 = this.sampleClass(this.limitBins(this.yawLogits(var9), var8[0], var8[1]), var6.nextDouble());
      int var11 = this.sampleClass(this.limitBins(this.pitchLogits(var9, var10), var8[2], var8[3]), var6.nextDouble());
      double var12 = this.sampleBin(var10, var4, var6);
      double var14 = this.sampleBin(var11, var4, var6);
      double var16 = Math.max(var8[0], Math.min(var8[1], var12));
      double var18 = Math.max(var8[2], Math.min(var8[3], var14));
      var7.field690++;
      if (Math.abs(var16 - var12) > 1.0E-9 || Math.abs(var18 - var14) > 1.0E-9) {
         var7.field691++;
      }

      return new double[]{var16, var18};
   }

   public double[] sampleWithGuide(BcCameraNet.History var1, double[] var2, double[] var3, double var4, Random var6) {
      for (int var7 = 0; var7 < this.field709.length; var7++) {
         var1.field675[var7] = this.field709[var7].method670(var1.field675[var7], this.field709[var7].method672(var2));
      }

      double[] var25 = this.encodeHistory(var1, var3);
      double[] var8 = this.yawLogits(var25);
      int var9 = this.field710;
      double[][] var10 = new double[var9][];
      double[] var11 = new double[var9];
      double var12 = Double.NEGATIVE_INFINITY;

      for (int var14 = 0; var14 < var9; var14++) {
         int var15 = this.sampleClass(var8, var6.nextDouble());
         int var16 = this.sampleClass(this.pitchLogits(var25, var15), var6.nextDouble());
         double var17 = this.sampleBin(var15, var4, var6);
         double var19 = this.sampleBin(var16, var4, var6);
         var10[var14] = new double[]{var17, var19};
         double[] var21 = featuresAfterMovement(var2, var17, var19);
         double var22 = 0.0;

         for (int var24 = 0; var24 < this.field709.length; var24++) {
            var22 += this.field709[var24].method671(this.field709[var24].method670(var1.field675[var24], this.field709[var24].method672(var21)));
         }

         var11[var14] = this.field711 * var22;
         var12 = Math.max(var12, var11[var14]);
      }

      double var26 = 0.0;

      for (int var27 = 0; var27 < var9; var27++) {
         var11[var27] = Math.exp(var11[var27] - var12);
         var26 += var11[var27];
      }

      double var28 = var6.nextDouble() * var26;
      double var18 = 0.0;

      for (int var20 = 0; var20 < var9; var20++) {
         var18 += var11[var20];
         if (var28 < var18) {
            return var10[var20];
         }
      }

      return var10[var9 - 1];
   }

   public double sampleBin(int var1, double var2, Random var4) {
      if (var1 == 0) {
         return 0.0;
      } else {
         boolean var5 = var1 <= this.binCount;
         int var6 = Math.max(0, Math.min(this.binCount - 1, var5 ? var1 - 1 : var1 - 1 - this.binCount));
         double var7 = Math.log(this.field702[var6]);
         double var9 = Math.log(this.field702[var6 + 1]);
         if (this.field701 != null) {
            double[] var11 = this.field701[var1];
            double var12 = var4.nextDouble();
            double var14 = 0.0;
            int var16 = var11.length - 1;

            for (int var17 = 0; var17 < var11.length; var17++) {
               var14 += var11[var17];
               if (var12 < var14) {
                  var16 = var17;
                  break;
               }
            }

            double var22 = (var9 - var7) / var11.length;
            var7 += var22 * var16;
            var9 = var7 + var22;
         }

         double var21 = Math.exp(var7 + (var9 - var7) * var4.nextDouble());
         double var13 = Math.ceil(Math.exp(var7) / var2);
         double var15 = Math.ceil(Math.exp(var9) / var2) - 1.0;
         double var23 = var4.nextDouble();
         double var19 = var15 >= var13 ? (var13 + Math.floor(var23 * (var15 - var13 + 1.0))) * var2 : var21;
         return var5 ? var19 : -var19;
      }
   }

   static double asinh(double var0) {
      double var2 = Math.abs(var0);
      return Math.copySign(Math.log(var2 + Math.sqrt(var2 * var2 + 1.0)), var0);
   }

   double[] guardBounds(double[] var1) {
      if (__avt == 23070) {
         double var2 = 1.0E9;
         if (this.field699 > 0.0 && !(var1[21] <= 0.5) && Math.abs(decodeAngle(var1[23])) < this.field700) {
            double var4 = decodeAngle(var1[23]);
            double var6 = decodeAngle(var1[26]);
            double var8 = decodeAngle(var1[27]);
            double var10 = Math.max(Math.abs(var4), Math.exp(var1[28] * 3.0) + this.field699);
            return new double[]{var4 - var10, var4 + var10, Math.min(var6 - this.field699, 0.0), Math.max(var8 + this.field699, 0.0)};
         } else {
            return new double[]{-var2, var2, -var2, var2};
         }
      } else {
         throw new IllegalStateException();
      }
   }

   static double[] featuresAfterMovement(double[] var0, double var1, double var3) {
      double[] var5 = (double[])var0.clone();
      var5[0] = clamp(var1 / 10.0, -6.0, 6.0);
      var5[1] = asinh(var1 / 0.5) / 4.0;
      var5[2] = clamp(var3 / 10.0, -6.0, 6.0);
      var5[3] = asinh(var3 / 0.5) / 4.0;
      var5[4] = 1.0;
      double var6 = clamp(var0[5] * 90.0 + var3, -90.0, 90.0);
      var5[5] = var6 / 90.0;
      boolean var8 = var0[21] > 0.5;
      double var9 = Math.sinh(var0[23] * 3.0) * 2.0 - var1;
      double var11 = Math.sinh(var0[25] * 3.0) * 2.0 - var3;
      var5[22] = var8 ? clamp(var9 / 30.0, -6.0, 6.0) : 0.0;
      var5[23] = var8 ? asinh(var9 / 2.0) / 3.0 : 0.0;
      var5[24] = var8 ? clamp(var11 / 30.0, -6.0, 6.0) : 0.0;
      var5[25] = var8 ? asinh(var11 / 2.0) / 3.0 : 0.0;

      for (int var13 = 26; var13 <= 27; var13++) {
         double var14 = Math.sinh(var0[var13] * 3.0) * 2.0 - var3;
         var5[var13] = var8 ? asinh(var14 / 2.0) / 3.0 : 0.0;
      }

      double var19 = Math.exp(var0[28] * 3.0);
      double var15 = Math.sinh(var5[26] * 3.0) * 2.0;
      double var17 = Math.sinh(var5[27] * 3.0) * 2.0;
      var5[30] = var8 && Math.abs(var9) < var19 && var15 <= 0.0 && var17 >= 0.0 ? 1.0 : 0.0;
      return var5;
   }

   static double decodeAngle(double var0) {
      return Math.sinh(var0 * 3.0) * 2.0;
   }

   static double nanToZero(double var0) {
      return Double.isNaN(var0) ? 0.0 : var0;
   }

   static double erf(double var0) {
      double var2 = Math.abs(var0);
      double var4 = 1.0 / (1.0 + 0.5 * var2);
      double var6 = var4
         * Math.exp(
            -var2 * var2
               - 1.26551223
               + var4
                  * (
                     1.00002368
                        + var4
                           * (
                              0.37409196
                                 + var4
                                    * (
                                       0.09678418
                                          + var4
                                             * (
                                                -0.18628806
                                                   + var4
                                                      * (0.27886807 + var4 * (-1.13520398 + var4 * (1.48851587 + var4 * (-0.82215223 + var4 * 0.17087277))))
                                             )
                                    )
                           )
                  )
         );
      return var0 >= 0.0 ? 1.0 - var6 : var6 - 1.0;
   }

   static double[] lookDirection(double var0, double var2) {
      double var4 = Math.toRadians(var0);
      double var6 = Math.toRadians(var2);
      return new double[]{-Math.sin(var4) * Math.cos(var6), -Math.sin(var6), Math.cos(var4) * Math.cos(var6)};
   }

   public double[] encodeHistory(BcCameraNet.History var1, double[] var2) {
      return this.encodeHistory(var1, var2, 0);
   }

   static double[] eyePosition(BcCameraNet.TickSample var0) {
      boolean var1 = (var0.inputMask >> 5 & 1) != 0;
      return new double[]{var0.playerX, var0.playerY + (var1 ? 1.27 : 1.62), var0.playerZ};
   }

   static BcCameraNet unusedLoader(InputStream var0) {
      return null;
   }

   String verifyReferenceRows(JsonArray var1) throws IOException {
      double var2 = 0.0;
      double var4 = 0.0;
      int var6 = 0;

      for (JsonElement var8 : var1) {
         JsonObject var9 = var8.getAsJsonObject();
         double var10 = var9.get("grid").getAsDouble();
         double[] var12 = readDoubles(var9.getAsJsonArray("yaw"));
         double[] var13 = readDoubles(var9.getAsJsonArray("pitch"));
         double[] var14 = readDoubles(var9.getAsJsonArray("my"));
         double[] var15 = readDoubles(var9.getAsJsonArray("mp"));
         double[] var16 = readDoubles(var9.getAsJsonArray("ok"));
         JsonObject var17 = var9.getAsJsonObject("rec");
         JsonArray var18 = var17.getAsJsonArray("pos");
         JsonArray var19 = var17.getAsJsonArray("tgt");
         double[] var20 = readDoubles(var17.getAsJsonArray("keys"));
         double[] var21 = readDoubles(var17.getAsJsonArray("attack"));
         double[] var22 = readDoubles(var17.getAsJsonArray("tgt_id"));
         double[] var23 = readDoubles(var17.getAsJsonArray("n_cand"));
         double[] var24 = readDoubles(var17.getAsJsonArray("tgt_sneak"));
         double[] var25 = readDoubles(var17.getAsJsonArray("on_ground"));
         double[] var26 = readDoubles(var17.getAsJsonArray("hcoll"));
         JsonArray var27 = var9.getAsJsonArray("G");
         int var28 = var9.get("start").getAsInt();
         JsonArray var29 = var9.getAsJsonArray("ly");
         JsonArray var30 = var9.getAsJsonArray("lp");
         double[] var31 = readDoubles(var9.getAsJsonArray("yc"));
         BcCameraNet.History var32 = this.createHistory();

         for (int var33 = 0; var33 < var12.length; var33++) {
            BcCameraNet.TickSample var34 = new BcCameraNet.TickSample();
            JsonArray var35 = var18.get(var33).getAsJsonArray();
            JsonArray var36 = var19.get(var33).getAsJsonArray();
            var34.playerX = missingToNaN(var35.get(0).getAsDouble());
            var34.playerY = missingToNaN(var35.get(1).getAsDouble());
            var34.playerZ = missingToNaN(var35.get(2).getAsDouble());
            var34.targetX = missingToNaN(var36.get(0).getAsDouble());
            var34.targetY = missingToNaN(var36.get(1).getAsDouble());
            var34.targetZ = missingToNaN(var36.get(2).getAsDouble());
            var34.inputMask = (int)var20[var33];
            var34.attacked = var21[var33] > 0.0;
            var34.targetId = (int)var22[var33];
            var34.candidateCount = (int)var23[var33];
            var34.targetSneaking = var24[var33] > 0.0;
            var34.onGround = var25[var33] > 0.0;
            var34.horizontalCollision = var26[var33] > 0.0;
            var34.yaw = var12[var33];
            var34.pitch = var13[var33];
            var34.yawDelta = var14[var33];
            var34.pitchDelta = var15[var33];
            var34.validDelta = var16[var33] > 0.0;
            var32.appendSample(var34);
            double[] var37 = this.buildFeatures(var32, var10);
            double[] var38 = readDoubles(var27.get(var33).getAsJsonArray());

            for (int var39 = 0; var39 < this.featureCount; var39++) {
               var2 = Math.max(var2, Math.abs(var37[var39] - var38[var39]));
            }

            if (var33 >= var28) {
               double[] var47 = this.appendInputFeatures(
                  var33 == 0 ? new double[this.featureCount] : readDoubles(var27.get(var33 - 1).getAsJsonArray()), (int)var20[var33]
               );
               double[] var40 = this.encodeHistory(var32, var47);
               double[] var41 = this.yawLogits(var40);
               double[] var42 = this.pitchLogits(var40, (int)var31[var33 - var28]);
               double[] var43 = readDoubles(var29.get(var33 - var28).getAsJsonArray());
               double[] var44 = readDoubles(var30.get(var33 - var28).getAsJsonArray());

               for (int var45 = 0; var45 < this.classCount; var45++) {
                  var4 = Math.max(var4, Math.max(Math.abs(var41[var45] - var43[var45]), Math.abs(var42[var45] - var44[var45])));
               }
            }

            var6++;
         }
      }

      String var46 = String.format("эталон: %d тиков, признаки макс. расхождение %.2e, логиты %.2e", var6, var2, var4);
      if (var2 <= 1.0E-4 && var4 <= 0.002) {
         return var46;
      } else {
         throw new IOException("ЭТАЛОН НЕ СОШЁЛСЯ — " + var46);
      }
   }

   static double[] relativeAngles(double var0, double var2, double var4) {
      return new double[]{Math.toDegrees(Math.atan2(-var0, var4)), -Math.toDegrees(Math.atan2(var2, Math.hypot(var0, var4)))};
   }

   static double[] targetPoint(BcCameraNet.TickSample var0, boolean var1) {
      if (!var1) {
         return new double[]{0.0, 0.0, 1.0};
      } else {
         double var2 = var0.targetSneaking ? 1.5 : 1.8;
         double[] var4 = eyePosition(var0);
         return new double[]{var0.targetX - var4[0], var0.targetY + var2 / 2.0 - var4[1], var0.targetZ - var4[2]};
      }
   }

   static boolean validPosition(double var0, double var2, double var4) {
      return !Double.isNaN(var0) && !Double.isNaN(var2) && !Double.isNaN(var4);
   }

   double normalizeAge(double var1) {
      return Math.log1p(var1) / Math.log1p(this.clip);
   }

   static boolean intersectsTarget(double[] var0, double[] var1, double[] var2, double var3) {
      double[] var5 = new double[]{var2[0] - 0.3, var2[1], var2[2] - 0.3};
      double[] var6 = new double[]{var2[0] + 0.3, var2[1] + var3, var2[2] + 0.3};
      double var7 = Double.NEGATIVE_INFINITY;
      double var9 = Double.POSITIVE_INFINITY;
      boolean var11 = false;
      boolean var12 = false;

      for (int var13 = 0; var13 < 3; var13++) {
         double var14 = 1.0 / var1[var13];
         double var16 = (var5[var13] - var0[var13]) * var14;
         double var18 = (var6[var13] - var0[var13]) * var14;
         double var20 = !Double.isNaN(var16) && !Double.isNaN(var18) ? Math.min(var16, var18) : Double.NaN;
         double var22 = !Double.isNaN(var16) && !Double.isNaN(var18) ? Math.max(var16, var18) : Double.NaN;
         if (!Double.isNaN(var20)) {
            var7 = var11 ? Math.max(var7, var20) : var20;
            var11 = true;
         }

         if (!Double.isNaN(var22)) {
            var9 = var12 ? Math.min(var9, var22) : var22;
            var12 = true;
         }
      }

      return var11 && var12 ? var9 >= Math.max(var7, 0.0) && var7 < 6.0 : false;
   }

   double intentFeature(double[] var1) {
      if (this.holdFraction >= 0.0) {
         return var1[21] > 0.5 ? this.holdFraction : 0.0;
      } else if (this.field698 == null) {
         return 1.0;
      } else if (var1[21] <= 0.5) {
         return 0.0;
      } else {
         double var2 = Math.abs(Math.sinh(var1[23] * 3.0) * 2.0);
         int var4 = 0;

         while (var4 + 1 < this.field697.length && this.field697[var4 + 1] <= var2) {
            var4++;
         }

         var4 = Math.min(var4, this.field698.length - 1);
         return Math.min(1.0, this.field696 * this.field698[var4]);
      }
   }

   public boolean hasGuide() {
      return this.field709.length > 0 && this.field710 > 1;
   }

   static double[] readWeights(JsonObject var0, String var1) {
      JsonObject var2 = var0.getAsJsonObject(var1);
      byte[] var3 = Base64.getDecoder().decode(var2.get("b64").getAsString());
      ByteBuffer var4 = ByteBuffer.wrap(var3).order(ByteOrder.LITTLE_ENDIAN);
      double[] var5 = new double[var3.length / 4];

      for (int var6 = 0; var6 < var5.length; var6++) {
         var5[var6] = var4.getFloat();
      }

      return var5;
   }

   public double[] appendInputFeatures(double[] var1, int var2) {
      double[] var3 = new double[this.featureCount + this.extraFeatureCount()];
      System.arraycopy(var1, 0, var3, 0, this.featureCount);

      for (int var7 : this.field695) {
         var3[var7] = 0.0;
      }

      int var8 = this.featureCount;
      if (this.includeKeys) {
         for (int var9 = 0; var9 < 7; var9++) {
            var3[var8++] = var2 >> var9 & 1;
         }
      }

      if (this.includeIntent) {
         var3[var8] = this.intentFeature(var1);
      }

      return var3;
   }

   public double[] buildFeatures(BcCameraNet.History var1, double var2) {
      int var4 = var1.size();
      BcCameraNet.TickSample[] var5 = new BcCameraNet.TickSample[var4];

      for (int var6 = 0; var6 < var4; var6++) {
         var5[var6] = var1.sampleAgo(var4 - 1 - var6);
      }

      double[] var53 = new double[this.featureCount];
      BcCameraNet.TickSample var7 = var5[var4 - 1];
      double var8 = var7.validDelta ? var7.yawDelta : 0.0;
      double var10 = var7.validDelta ? var7.pitchDelta : 0.0;
      var53[0] = clamp(var8 / 10.0, -6.0, 6.0);
      var53[1] = asinh(var8 / 0.5) / 4.0;
      var53[2] = clamp(var10 / 10.0, -6.0, 6.0);
      var53[3] = asinh(var10 / 0.5) / 4.0;
      var53[4] = var7.validDelta ? 1.0 : 0.0;
      var53[5] = var7.pitch / 90.0;
      var53[6] = Math.log(var2 / 0.15);
      boolean[] var12 = new boolean[var4];
      boolean[] var13 = new boolean[var4];

      for (int var14 = 0; var14 < var4; var14++) {
         double var15 = var5[var14].validDelta ? var5[var14].yawDelta : 0.0;
         double var17 = var5[var14].validDelta ? var5[var14].pitchDelta : 0.0;
         var13[var14] = var15 != 0.0 || var17 != 0.0;
         var12[var14] = !var13[var14];
      }

      var53[7] = this.normalizeAge(this.ticksSinceTrue(var12));
      var53[8] = this.normalizeAge(this.ticksSinceTrue(var13));
      var53[9] = var7.onGround ? 1.0 : 0.0;
      var53[10] = var7.horizontalCollision ? 1.0 : 0.0;

      for (int var54 = 0; var54 < 7; var54++) {
         var53[11 + var54] = var7.inputMask >> var54 & 1;
      }

      double var55 = Math.toRadians(var7.yaw);
      double[] var16 = new double[]{-Math.sin(var55), 0.0, Math.cos(var55)};
      double[] var56 = new double[]{-Math.cos(var55), 0.0, -Math.sin(var55)};
      BcCameraNet.TickSample var18 = var4 > 1 ? var5[var4 - 2] : null;
      double var19 = var18 == null ? 0.0 : nanToZero(var7.playerX - var18.playerX);
      double var21 = var18 == null ? 0.0 : nanToZero(var7.playerY - var18.playerY);
      double var23 = var18 == null ? 0.0 : nanToZero(var7.playerZ - var18.playerZ);
      var53[18] = clamp((var19 * var16[0] + var23 * var16[2]) / 0.3, -3.0, 3.0);
      var53[19] = clamp((var19 * var56[0] + var23 * var56[2]) / 0.3, -3.0, 3.0);
      var53[20] = clamp(var21 / 0.3, -3.0, 3.0);
      boolean[] var25 = new boolean[var4];
      double[] var26 = new double[var4];
      double[] var27 = new double[var4];

      for (int var28 = 0; var28 < var4; var28++) {
         BcCameraNet.TickSample var29 = var5[var28];
         var25[var28] = var29.targetId >= 0
            && validPosition(var29.targetX, var29.targetY, var29.targetZ)
            && validPosition(var29.playerX, var29.playerY, var29.playerZ);
         double[] var30 = targetPoint(var29, var25[var28]);
         double[] var31 = relativeAngles(var30[0], var30[1], var30[2]);
         var26[var28] = var31[0];
         var27[var28] = var31[1];
      }

      boolean var57 = var25[var4 - 1];
      double[] var58 = targetPoint(var7, var57);
      double var59 = var7.targetSneaking ? 1.5 : 1.8;
      double var32 = var57 ? wrapDegrees(var26[var4 - 1] - var7.yaw) : 0.0;
      double var34 = var57 ? var27[var4 - 1] - var7.pitch : 0.0;
      double var36 = relativeAngles(var58[0], var58[1] + var59 / 2.0, var58[2])[1];
      double var38 = relativeAngles(var58[0], var58[1] - var59 / 2.0, var58[2])[1];
      double var40 = Math.max(Math.hypot(var58[0], var58[2]), 0.05);
      double var42 = Math.max(Math.sqrt(var58[0] * var58[0] + var58[1] * var58[1] + var58[2] * var58[2]), 0.05);
      var53[21] = var57 ? 1.0 : 0.0;
      var53[22] = clamp(var32 / 30.0, -6.0, 6.0);
      var53[23] = asinh(var32 / 2.0) / 3.0;
      var53[24] = clamp(var34 / 30.0, -6.0, 6.0);
      var53[25] = asinh(var34 / 2.0) / 3.0;
      var53[26] = var57 ? asinh((var36 - var7.pitch) / 2.0) / 3.0 : 0.0;
      var53[27] = var57 ? asinh((var38 - var7.pitch) / 2.0) / 3.0 : 0.0;
      var53[28] = var57 ? Math.log(Math.toDegrees(Math.atan(0.3 / var40))) / 3.0 : 0.0;
      var53[29] = var57 ? Math.log(var42) / 2.0 : 0.0;
      if (var57) {
         double[] var44 = eyePosition(var7);
         var53[30] = intersectsTarget(var44, lookDirection(var7.yaw, var7.pitch), new double[]{var7.targetX, var7.targetY, var7.targetZ}, var59) ? 1.0 : 0.0;
      }

      boolean[] var60 = new boolean[var4];
      boolean[] var45 = new boolean[var4];

      for (int var46 = 0; var46 < var4; var46++) {
         var60[var46] = var25[var46] && var46 > 0 && var25[var46 - 1] && var5[var46].targetId == var5[var46 - 1].targetId;
         var45[var46] = var25[var46] && !var60[var46] || !var25[var46];
      }

      boolean var61 = var60[var4 - 1];
      if (var61) {
         var53[31] = asinh(wrapDegrees(var26[var4 - 1] - var26[var4 - 2]) / 0.5) / 4.0;
         var53[32] = asinh((var27[var4 - 1] - var27[var4 - 2]) / 0.5) / 4.0;
         double var47 = nanToZero(var7.targetX - var18.targetX);
         double var49 = nanToZero(var7.targetY - var18.targetY);
         double var51 = nanToZero(var7.targetZ - var18.targetZ);
         var53[33] = clamp((var47 * var16[0] + var51 * var16[2]) / 0.3, -3.0, 3.0);
         var53[34] = clamp((var47 * var56[0] + var51 * var56[2]) / 0.3, -3.0, 3.0);
         var53[35] = clamp(var49 / 0.3, -3.0, 3.0);
      }

      var53[36] = var57 && var7.targetSneaking ? 1.0 : 0.0;
      var53[37] = var57 ? Math.min(var7.candidateCount, 3) / 3.0 : 0.0;
      var53[38] = var57 && !var61 ? 1.0 : 0.0;
      var53[39] = var57 ? this.normalizeAge(this.ticksSinceTrue(var45)) : 0.0;
      boolean[] var62 = new boolean[var4];

      for (int var48 = 0; var48 < var4; var48++) {
         var62[var48] = var5[var48].attacked;
      }

      var53[40] = var7.attacked ? 1.0 : 0.0;
      var53[41] = this.normalizeAge(this.ticksSinceTrue(var62));
      if (this.featureCount >= 43) {
         var53[42] = clamp(this.ticksSinceTrue(var62) / 10.0, 0.0, 1.0);
      }

      return var53;
   }

   double binEdgeA(int var1) {
      return var1 == 0 ? 0.0 : (var1 <= this.binCount ? this.field702[var1] : -this.field702[var1 - 1 - this.binCount]);
   }

   static double wrapDegrees(double var0) {
      double var2 = (var0 + 180.0) % 360.0;
      if (var2 < 0.0) {
         var2 += 360.0;
      }

      return var2 - 180.0;
   }

   public static void main(String[] var0) throws Exception {
      try (InputStream var1 = Files.newInputStream(Path.of(var0[0]))) {
         BcCameraNet var2 = load(var1);
         System.out.println("OK: " + var2.validationSummary);
         BcCameraNet.History var3 = var2.createHistory();
         Random var4 = new Random(0L);
         double[] var5 = new double[var2.featureCount + var2.extraFeatureCount()];
         long var6 = System.nanoTime();
         double[] var8 = new double[var2.featureCount];

         for (int var9 = 0; var9 < 2000; var9++) {
            if (var2.hasGuide()) {
               var2.sampleWithGuide(var3, var8, var5, 0.15, var4);
            } else if (var2.motionLimits != null) {
               var2.sampleWithLimits(var3, var8, var5, 0.15, var4);
            } else {
               var2.sampleMotion(var3, var5, 0.15, var4);
            }
         }

         System.out.printf("шаг сети: %.3f мс%n", (System.nanoTime() - var6) / 2000L / 1000000.0);
      }
   }

   private static int __aetherealVaultGate() {
      return 23070;
   }

   static BcCameraNet createModel(int var0, int var1, int var2) {
      BcCameraNet var3 = new BcCameraNet();
      var3.featureCount = var0;
      var3.clip = var1;
      var3.windowSize = var2;
      return var3;
   }

   double binEdgeB(int var1) {
      if (__avt == 23070) {
         return var1 == 0 ? 0.0 : (var1 <= this.binCount ? this.field702[var1 - 1] : -this.field702[var1 - this.binCount]);
      } else {
         throw new IllegalStateException();
      }
   }

   public static double[] quantizeMotion(BcCameraNet.History var0, double var1, double var3, double var5, double var7) {
      var0.field673 += var1;
      var0.field674 += var3;
      double var9 = Math.rint(var0.field673 / var5);
      double var11 = Math.rint(var0.field674 / var5);
      double var13 = var9 * var5;
      double var15 = var11 * var5;
      var0.field673 -= var13;
      var0.field674 -= var15;
      double var17 = Math.max(-90.0, Math.min(90.0, var7 + var15));
      return new double[]{var13, var17 - var7};
   }

   static double clamp(double var0, double var2, double var4) {
      return Math.max(var2, Math.min(var4, var0));
   }

   public double[] sampleMotion(BcCameraNet.History var1, double[] var2, double var3, Random var5) {
      double[] var6 = this.encodeHistory(var1, var2);
      int var7 = this.sampleClass(this.yawLogits(var6), var5.nextDouble());
      int var8 = this.sampleClass(this.pitchLogits(var6, var7), var5.nextDouble());
      return new double[]{this.sampleBin(var7, var3, var5), this.sampleBin(var8, var3, var5)};
   }

   double[] maskBins(double[] var1, double var2, double var4) {
      double[] var6 = (double[])var1.clone();

      for (int var7 = 0; var7 < var6.length; var7++) {
         if (this.binEdgeA(var7) < var2 || this.binEdgeB(var7) > var4) {
            var6[var7] = -1.0E9;
         }
      }

      return var6;
   }

   static double sigmoid(double var0) {
      return 1.0 / (1.0 + Math.exp(-var0));
   }

   int sampleClass(double[] var1, double var2) {
      double var4 = Double.NEGATIVE_INFINITY;

      for (double var9 : var1) {
         var4 = Math.max(var4, var9);
      }

      double var16 = 0.0;
      double[] var17 = new double[var1.length];

      for (int var18 = 0; var18 < var17.length; var18++) {
         var17[var18] = Math.exp(var1[var18] - var4);
         var16 += var17[var18];
      }

      if (this.samplingTemperature != 1.0) {
         double var19 = var17[0] / var16;
         double var11 = Double.NEGATIVE_INFINITY;

         for (int var13 = 1; var13 < var17.length; var13++) {
            var11 = Math.max(var11, var1[var13] / this.samplingTemperature);
         }

         double var22 = 0.0;

         for (int var15 = 1; var15 < var17.length; var15++) {
            var17[var15] = Math.exp(var1[var15] / this.samplingTemperature - var11);
            var22 += var17[var15];
         }

         for (int var24 = 1; var24 < var17.length; var24++) {
            var17[var24] = var17[var24] / var22 * (1.0 - var19);
         }

         var17[0] = var19;
         var16 = 1.0;
      }

      double var20 = 0.0;
      double var21 = var2 * var16;

      for (int var23 = 0; var23 < var17.length; var23++) {
         var20 += var17[var23];
         if (var21 < var20) {
            return var23;
         }
      }

      return var17.length - 1;
   }

   static double[] affine(double[][] var0, double[] var1, double[] var2) {
      double[] var3 = new double[var0.length];

      for (int var4 = 0; var4 < var0.length; var4++) {
         double var5 = var1[var4];
         double[] var7 = var0[var4];

         for (int var8 = 0; var8 < var2.length; var8++) {
            var5 += var7[var8] * var2[var8];
         }

         var3[var4] = var5;
      }

      return var3;
   }

   double[] encodeHistory(BcCameraNet.History var1, double[] var2, int var3) {
      int var4 = this.featureCount + this.extraFeatureCount();
      double[] var5 = new double[var4 + this.embeddingSize];
      System.arraycopy(var2, 0, var5, 0, var4);
      System.arraycopy(this.pemb0, 0, var5, var4, this.embeddingSize);
      double[] var6 = affine(this.inp0Weight, this.inp0Bias, var5);

      for (int var7 = 0; var7 < var6.length; var7++) {
         var6[var7] = gelu(var6[var7]);
      }

      for (int var19 = 0; var19 < this.layers; var19++) {
         double[] var8 = var1.hiddenState[var19];
         double[] var9 = affine(this.rnnWeightIhL[var19], this.rnnBiasIhL[var19], var6);
         double[] var10 = affine(this.rnnWeightHhL[var19], this.rnnBiasHhL[var19], var8);
         double[] var11 = new double[this.hiddenSize];

         for (int var12 = 0; var12 < this.hiddenSize; var12++) {
            double var13 = sigmoid(var9[var12] + var10[var12]);
            double var15 = sigmoid(var9[this.hiddenSize + var12] + var10[this.hiddenSize + var12]);
            double var17 = Math.tanh(var9[2 * this.hiddenSize + var12] + var13 * var10[2 * this.hiddenSize + var12]);
            var11[var12] = (1.0 - var15) * var17 + var15 * var8[var12];
         }

         var1.hiddenState[var19] = var11;
         var6 = var11;
      }

      return var6;
   }

   public static BcCameraNet load(InputStream var0) throws IOException {
      InputStreamReader var2 = new InputStreamReader(var0, StandardCharsets.UTF_8);

      JsonObject var1;
      try {
         var1 = JsonParser.parseReader(var2).getAsJsonObject();
      } catch (Throwable var31) {
         try {
            var2.close();
         } catch (Throwable var30) {
            var31.addSuppressed(var30);
         }

         throw var31;
      }

      var2.close();
      if (!"neurotest-bc-camera-v1".equals(var1.get("format").getAsString())) {
         throw new IOException("формат " + var1.get("format").getAsString() + ", ожидался neurotest-bc-camera-v1");
      } else {
         BcCameraNet var32 = new BcCameraNet();
         var32.featureCount = var1.get("nf").getAsInt();
         var32.hiddenSize = var1.get("h").getAsInt();
         var32.layers = var1.get("layers").getAsInt();
         var32.embeddingSize = var1.get("emb").getAsInt();
         var32.binCount = var1.get("nb").getAsInt();
         var32.classCount = var1.get("ncls").getAsInt();
         var32.clip = var1.get("clip").getAsInt();
         var32.windowSize = var1.get("window").getAsInt();
         var32.includeKeys = var1.has("keys_now") && var1.get("keys_now").getAsBoolean();
         var32.includeIntent = var1.has("intent") && var1.get("intent").getAsBoolean();
         if (var1.has("intent_hold") && var1.get("intent_hold").isJsonObject()) {
            var32.holdFraction = var1.getAsJsonObject("intent_hold").get("ref").getAsDouble();
         }

         if (var1.has("intent_err") && var1.get("intent_err").isJsonObject()) {
            JsonObject var3 = var1.getAsJsonObject("intent_err");
            var32.field696 = var3.get("k").getAsDouble();
            var32.field697 = readDoubles(var3.getAsJsonArray("edges"));
            var32.field698 = readDoubles(var3.getAsJsonArray("p"));
         }

         String var33 = "";
         if (var1.has("guard") && var1.get("guard").isJsonObject()) {
            JsonObject var4 = var1.getAsJsonObject("guard");
            var32.field699 = var4.get("m").getAsDouble();
            var32.field700 = var4.get("front").getAsDouble();
            var32.maskGuard = var4.has("mode") && "mask".equals(var4.get("mode").getAsString());
            JsonObject var5 = var4.getAsJsonObject("ref");
            JsonArray var6 = var5.getAsJsonArray("x");
            JsonArray var7 = var5.getAsJsonArray("d");
            JsonArray var8 = var5.getAsJsonArray("out");
            double var9 = 0.0;

            for (int var11 = 0; var11 < var6.size(); var11++) {
               double[] var12 = readDoubles(var7.get(var11).getAsJsonArray());
               double[] var13 = readDoubles(var8.get(var11).getAsJsonArray());
               double[] var14 = var32.applyGuard(readDoubles(var6.get(var11).getAsJsonArray()), var12[0], var12[1]);
               var9 = Math.max(var9, Math.max(Math.abs(var14[0] - var13[0]), Math.abs(var14[1] - var13[1])));
            }

            if (!(var9 < 1.0E-6)) {
               throw new IOException("эталон предохранителя не сошёлся: max |Δ| " + var9);
            }

            var33 = String.format(
               "; предохранитель M %.1f° %s (эталон %d, max |Δ| %.1e)", var32.field699, var32.maskGuard ? "выбором" : "обрезкой", var6.size(), var9
            );
         }

         if (var1.has("sub_table") && var1.get("sub_table").isJsonObject()) {
            JsonArray var34 = var1.getAsJsonObject("sub_table").getAsJsonArray("p");
            var32.field701 = new double[var34.size()][];

            for (int var37 = 0; var37 < var34.size(); var37++) {
               var32.field701[var37] = readDoubles(var34.get(var37).getAsJsonArray());
            }

            var33 = var33 + String.format("; подбин по людям (%d×%d)", var32.field701.length, var32.field701[0].length);
         }

         if (var1.has("drop")) {
            JsonArray var35 = var1.getAsJsonArray("drop");
            var32.field695 = new int[var35.size()];

            for (int var38 = 0; var38 < var35.size(); var38++) {
               var32.field695[var38] = var35.get(var38).getAsInt();
            }
         }

         JsonArray var36 = var1.getAsJsonArray("edges");
         var32.field702 = new double[var36.size()];

         for (int var39 = 0; var39 < var36.size(); var39++) {
            var32.field702[var39] = var36.get(var39).getAsDouble();
         }

         if (var1.has("limits") && var1.get("limits").isJsonObject()) {
            JsonObject var40 = var1.getAsJsonObject("limits");
            BcCameraNet.MotionLimits var42 = new BcCameraNet.MotionLimits();
            JsonArray var45 = var40.getAsJsonArray("players");
            var42.field682 = new double[var45.size()][];

            for (int var47 = 0; var47 < var45.size(); var47++) {
               var42.field682[var47] = readDoubles(var45.get(var47).getAsJsonArray());
            }

            JsonObject var48 = var40.getAsJsonObject("window");
            double[] var50 = readDoubles(var48.getAsJsonArray("huge"));
            double[] var10 = readDoubles(var48.getAsJsonArray("flip"));
            var42.field683 = var50[0];
            var42.field684 = var50[1];
            var42.field685 = var10[0];
            var42.field686 = var10[1];
            var42.field687 = var40.get("big").getAsDouble();
            var42.field688 = var40.get("flip").getAsDouble();
            var42.field689 = var40.get("hist").getAsInt();
            JsonArray var53 = var40.getAsJsonArray("ref");
            double var54 = 0.0;
            int var57 = 0;

            for (int var15 = 0; var15 < var53.size(); var15++) {
               JsonObject var16 = var53.get(var15).getAsJsonObject();
               JsonArray var17 = var16.getAsJsonArray("h");
               int var18 = var17.size();
               double[] var19 = new double[var18];
               double[] var20 = new double[var18];
               boolean[] var21 = new boolean[var18];

               for (int var22 = 0; var22 < var18; var22++) {
                  double[] var23 = readDoubles(var17.get(var22).getAsJsonArray());
                  var19[var22] = var23[0];
                  var20[var22] = var23[1];
                  var21[var22] = var23[2] > 0.5;
               }

               double[] var65 = var42.method692(
                  var19,
                  var20,
                  var21,
                  var18,
                  var42.field682[var16.get("player").getAsInt()],
                  var16.get("u_big").getAsDouble(),
                  var16.get("u_flip").getAsDouble()
               );
               double[] var66 = readDoubles(var16.getAsJsonArray("out"));

               for (int var24 = 0; var24 < 4; var24++) {
                  var54 = Math.max(var54, Math.abs(var65[var24] - var66[var24]));
               }

               double[] var67 = new double[var32.classCount];
               double[] var25 = var32.limitBins(var67, var65[0], var65[1]);
               double[] var26 = var32.limitBins(var67, var65[2], var65[3]);
               double[] var27 = readDoubles(var16.getAsJsonArray("allow_yaw"));
               double[] var28 = readDoubles(var16.getAsJsonArray("allow_pitch"));

               for (int var29 = 0; var29 < var32.classCount; var29++) {
                  if (var25[var29] > -1.0E8 != var27[var29] > 0.5 || var26[var29] > -1.0E8 != var28[var29] > 0.5) {
                     var57++;
                  }
               }
            }

            if (!(var54 < 1.0E-6) || var57 > 0) {
               throw new IOException("эталон пределов не сошёлся: max |Δ| " + var54 + ", классов не так " + var57);
            }

            var32.motionLimits = var42;
            var33 = var33 + String.format("; пределы людей: %d игроков (эталон %d, max |Δ| %.1e)", var42.field682.length, var53.size(), var54);
         }

         JsonObject var41 = var1.getAsJsonObject("weights");
         var32.inp0Weight = readMatrix(var41, "inp.0.weight");
         var32.inp0Bias = readWeights(var41, "inp.0.bias");
         var32.pemb0 = readWeights(var41, "pemb0");
         var32.rnnWeightIhL = new double[var32.layers][][];
         var32.rnnWeightHhL = new double[var32.layers][][];
         var32.rnnBiasIhL = new double[var32.layers][];
         var32.rnnBiasHhL = new double[var32.layers][];

         for (int var43 = 0; var43 < var32.layers; var43++) {
            var32.rnnWeightIhL[var43] = readMatrix(var41, "rnn.weight_ih_l" + var43);
            var32.rnnWeightHhL[var43] = readMatrix(var41, "rnn.weight_hh_l" + var43);
            var32.rnnBiasIhL[var43] = readWeights(var41, "rnn.bias_ih_l" + var43);
            var32.rnnBiasHhL[var43] = readWeights(var41, "rnn.bias_hh_l" + var43);
         }

         var32.yaw0Weight = readMatrix(var41, "yaw.0.weight");
         var32.yaw0Bias = readWeights(var41, "yaw.0.bias");
         var32.yaw2Weight = readMatrix(var41, "yaw.2.weight");
         var32.yaw2Bias = readWeights(var41, "yaw.2.bias");
         var32.pitch0Weight = readMatrix(var41, "pitch.0.weight");
         var32.pitch0Bias = readWeights(var41, "pitch.0.bias");
         var32.pitch2Weight = readMatrix(var41, "pitch.2.weight");
         var32.pitch2Bias = readWeights(var41, "pitch.2.bias");
         var32.yembWeight = readMatrix(var41, "yemb.weight");
         String var44 = "";
         if (var1.has("guide") && !var1.get("guide").isJsonNull()) {
            JsonObject var46 = var1.getAsJsonObject("guide");
            var32.field710 = var46.get("n").getAsInt();
            var32.field711 = var46.get("lam").getAsDouble();
            JsonArray var49 = var46.getAsJsonArray("discs");
            var32.field709 = new BcCameraNet.GuideNetwork[var49.size()];
            JsonArray var51 = var46.getAsJsonArray("ref_rows");
            double var52 = 0.0;

            for (int var55 = 0; var55 < var49.size(); var55++) {
               JsonObject var56 = var49.get(var55).getAsJsonObject();
               JsonObject var58 = var56.getAsJsonObject("weights");
               BcCameraNet.GuideNetwork var59 = new BcCameraNet.GuideNetwork();
               double[] var60 = readDoubles(var56.getAsJsonArray("cols"));
               var59.field660 = new int[var60.length];

               for (int var61 = 0; var61 < var60.length; var61++) {
                  var59.field660[var61] = (int)var60[var61];
               }

               var59.field661 = var56.get("h").getAsInt();
               var59.field662 = readMatrix(var58, "inp.0.weight");
               var59.field665 = readWeights(var58, "inp.0.bias");
               var59.field663 = readMatrix(var58, "rnn.weight_ih_l0");
               var59.field664 = readMatrix(var58, "rnn.weight_hh_l0");
               var59.field666 = readWeights(var58, "rnn.bias_ih_l0");
               var59.field667 = readWeights(var58, "rnn.bias_hh_l0");
               var59.field668 = readMatrix(var58, "out.weight")[0];
               var59.field669 = readWeights(var58, "out.bias")[0];
               var32.field709[var55] = var59;
               double[] var62 = readDoubles(var56.getAsJsonArray("ref_scores"));
               double[] var63 = new double[var59.field661];

               for (int var64 = 0; var64 < var51.size(); var64++) {
                  var63 = var59.method670(var63, var59.method672(readDoubles(var51.get(var64).getAsJsonArray())));
                  var52 = Math.max(var52, Math.abs(var59.method671(var63) - var62[var64]));
               }
            }

            var44 = String.format("; выбор хода: %d дискр., N %d, lam %.1f, эталон оценок %.2e", var32.field709.length, var32.field710, var32.field711, var52);
            if (!(var52 <= 0.002)) {
               throw new IOException("ЭТАЛОН ДИСКРИМИНАТОРА НЕ СОШЁЛСЯ" + var44);
            }
         }

         var32.source = var1.get("source").getAsString().replace(',', ';') + (var32.hasGuide() ? "+guide" + var32.field709.length : "");
         var32.validationSummary = var32.verifyReferenceRows(var1.getAsJsonArray("ref")) + var44 + var33 + "; модель " + var1.get("source").getAsString();
         return var32;
      }
   }

   double ticksSinceTrue(boolean[] var1) {
      int var2 = var1.length - 1;

      for (int var3 = var2; var3 >= 0; var3--) {
         if (var1[var3]) {
            return Math.min(var2 - var3, this.clip);
         }
      }

      return this.clip;
   }

   static double[] readDoubles(JsonArray var0) {
      double[] var1 = new double[var0.size()];

      for (int var2 = 0; var2 < var1.length; var2++) {
         var1[var2] = var0.get(var2).getAsDouble();
      }

      return var1;
   }

   static double missingToNaN(double var0) {
      return var0 > 1.0E29 ? Double.NaN : var0;
   }

   static double[][] readMatrix(JsonObject var0, String var1) {
      JsonArray var2 = var0.getAsJsonObject(var1).getAsJsonArray("shape");
      int var3 = var2.get(0).getAsInt();
      int var4 = var2.get(1).getAsInt();
      double[] var5 = readWeights(var0, var1);
      double[][] var6 = new double[var3][var4];

      for (int var7 = 0; var7 < var3; var7++) {
         System.arraycopy(var5, var7 * var4, var6[var7], 0, var4);
      }

      return var6;
   }

   public int extraFeatureCount() {
      return (this.includeKeys ? 7 : 0) + (this.includeIntent ? 1 : 0);
   }

   public BcCameraNet.History createHistory() {
      return new BcCameraNet.History();
   }

   public double[] applyGuard(double[] var1, double var2, double var4) {
      if (this.field699 > 0.0 && !(var1[21] <= 0.5)) {
         double var6 = decodeAngle(var1[23]);
         double var8 = decodeAngle(var1[26]);
         double var10 = decodeAngle(var1[27]);
         double var12 = Math.exp(var1[28] * 3.0);
         if (!(Math.abs(var6) < this.field700)) {
            return new double[]{var2, var4};
         } else {
            double var14 = Math.max(Math.abs(var6), var12 + this.field699);
            double var16 = var6 - var2;
            if (Math.abs(var16) > var14) {
               var2 = var6 - Math.signum(var16) * var14;
            }

            double var18 = Math.min(var8 - this.field699, 0.0);
            double var20 = Math.max(var10 + this.field699, 0.0);
            var4 = Math.max(var18, Math.min(var20, var4));
            return new double[]{var2, var4};
         }
      } else {
         return new double[]{var2, var4};
      }
   }

   double[] limitBins(double[] var1, double var2, double var4) {
      double[] var6 = this.maskBins(var1, var2, var4);

      for (double var10 : var6) {
         if (var10 > -1.0E8) {
            return var6;
         }
      }

      return var1;
   }

   static final class GuideNetwork {
      int[] field660;
      int field661;
      double[][] field662;
      double[][] field663;
      double[][] field664;
      double[] field665;
      double[] field666;
      double[] field667;
      double[] field668;
      double field669;
      private static final int __avt = 23070;

      double[] method670(double[] var1, double[] var2) {
         if (__avt != 23070) {
            throw new IllegalStateException();
         } else {
            double[] var3 = BcCameraNet.affine(this.field663, this.field666, var2);
            double[] var4 = BcCameraNet.affine(this.field664, this.field667, var1);
            double[] var5 = new double[this.field661];

            for (int var6 = 0; var6 < this.field661; var6++) {
               double var7 = BcCameraNet.sigmoid(var3[var6] + var4[var6]);
               double var9 = BcCameraNet.sigmoid(var3[this.field661 + var6] + var4[this.field661 + var6]);
               double var11 = Math.tanh(var3[2 * this.field661 + var6] + var7 * var4[2 * this.field661 + var6]);
               var5[var6] = (1.0 - var9) * var11 + var9 * var1[var6];
            }

            return var5;
         }
      }

      double method671(double[] var1) {
         double var2 = this.field669;

         for (int var4 = 0; var4 < this.field661; var4++) {
            var2 += this.field668[var4] * var1[var4];
         }

         return var2;
      }

      double[] method672(double[] var1) {
         if (__avt != 23070) {
            throw new IllegalStateException();
         } else {
            double[] var2 = new double[this.field660.length];

            for (int var3 = 0; var3 < this.field660.length; var3++) {
               var2[var3] = var1[this.field660[var3]];
            }

            double[] var5 = BcCameraNet.affine(this.field662, this.field665, var2);

            for (int var4 = 0; var4 < var5.length; var4++) {
               var5[var4] = BcCameraNet.gelu(var5[var4]);
            }

            return var5;
         }
      }

      private static int __aetherealVaultGate() {
         return 23070;
      }
   }

   public final class History {
      final BcCameraNet.TickSample[] samples = new BcCameraNet.TickSample[BcCameraNet.this.windowSize];
      int n;
      double[][] hiddenState = new double[BcCameraNet.this.layers][BcCameraNet.this.hiddenSize];
      double field673;
      double field674;
      final double[][] field675 = new double[BcCameraNet.this.field709.length][];
      double[] field676;
      double[] field677;
      double[] field678;
      boolean[] field679;
      int field680;
      private static final int __avt = 23070;

      public void resetRemainder() {
         this.field673 = 0.0;
         this.field674 = 0.0;
      }

      public void appendSample(BcCameraNet.TickSample var1) {
         if (__avt == 23070) {
            this.samples[this.n % BcCameraNet.this.windowSize] = var1;
            this.n++;
         } else {
            throw new IllegalStateException();
         }
      }

      History() {
         for (int var2 = 0; var2 < BcCameraNet.this.field709.length; var2++) {
            this.field675[var2] = new double[BcCameraNet.this.field709[var2].field661];
         }
      }

      public void resetRecurrentState() {
         for (double[] var4 : this.hiddenState) {
            Arrays.fill(var4, 0.0);
         }

         for (double[] var8 : this.field675) {
            Arrays.fill(var8, 0.0);
         }

         this.field673 = 0.0;
         this.field674 = 0.0;
      }

      private static int __aetherealVaultGate() {
         return 23070;
      }

      BcCameraNet.TickSample sampleAgo(int var1) {
         if (__avt == 23070) {
            return this.samples[(this.n - 1 - var1) % BcCameraNet.this.windowSize];
         } else {
            throw new IllegalStateException();
         }
      }

      public int size() {
         return Math.min(this.n, BcCameraNet.this.windowSize);
      }
   }

   public static final class MotionLimits {
      double[][] field682;
      double field683;
      double field684;
      double field685;
      double field686;
      double field687 = 40.0;
      double field688 = 15.0;
      int field689 = 200;
      public long field690;
      public long field691;
      private static final int __avt = 23070;

      double[] method692(double[] var1, double[] var2, boolean[] var3, int var4, double[] var5, double var6, double var8) {
         if (__avt != 23070) {
            throw new IllegalStateException();
         } else {
            double[] var10 = new double[var4];
            double[] var11 = new double[var4];

            for (int var12 = 0; var12 < var4; var12++) {
               var10[var12] = var3[var12] ? var1[var12] : 0.0;
               var11[var12] = var3[var12] ? var2[var12] : 0.0;
            }

            double var41 = var4 > 0 ? var10[var4 - 1] : 0.0;
            double var14 = var4 > 0 ? var11[var4 - 1] : 0.0;
            double var16 = Math.max(-var5[0], var41 - var5[1]);
            double var18 = Math.min(var5[0], var41 + var5[1]);
            double var20 = 0.0;
            double var22 = 0.0;

            for (int var24 = Math.max(0, var4 - 3); var24 < var4; var24++) {
               var20 += var10[var24];
            }

            for (int var46 = Math.max(0, var4 - 19); var46 < var4; var46++) {
               var22 += Math.abs(var10[var46]);
            }

            var16 = Math.max(var16, -var5[2] - var20);
            var18 = Math.min(var18, var5[2] - var20);
            double var47 = Math.max(20.0 * var5[3] - var22, 0.0);
            var16 = Math.max(var16, -var47);
            var18 = Math.min(var18, var47);
            int var26 = Math.max(0, var4 - 199);
            int var27 = 0;
            int var28 = 0;

            for (int var29 = var26; var29 < var4; var29++) {
               if (var3[var29] && Math.abs(var10[var29]) > this.field687) {
                  var27++;
               }

               boolean var30 = false;

               for (int var31 = 1; var31 <= 3 && var29 - var31 >= var26; var31++) {
                  int var32 = var29 - var31;
                  if (Math.abs(var10[var29]) > this.field688
                     && Math.abs(var10[var32]) > this.field688
                     && Math.signum(var10[var29]) != Math.signum(var10[var32])
                     && var3[var29]
                     && var3[var32]) {
                     var30 = true;
                  }
               }

               if (var30) {
                  var28++;
               }
            }

            double var48 = Math.max(0.0, Math.min(1.0, (this.field684 - var27) / Math.max(this.field684 - this.field683, 1.0E-9)));
            boolean var49 = var6 > (var27 >= this.field683 ? var48 : 1.0);
            if (var49) {
               var16 = Math.max(var16, -this.field687);
               var18 = Math.min(var18, this.field687);
            }

            double var50 = Math.max(0.0, Math.min(1.0, (this.field686 - var28) / Math.max(this.field686 - this.field685, 1.0E-9)));
            boolean var34 = var8 > (var28 >= this.field685 ? var50 : 1.0);
            double var35 = 0.0;

            for (int var37 = 0; var37 < Math.min(3, var4); var37++) {
               double var38 = var10[var4 - 1 - var37];
               if (var35 == 0.0 && Math.abs(var38) > this.field688) {
                  var35 = Math.signum(var38);
               }
            }

            if (var34 && var35 > 0.0) {
               var16 = Math.max(var16, -this.field688);
            }

            if (var34 && var35 < 0.0) {
               var18 = Math.min(var18, this.field688);
            }

            double var51 = Math.max(-var5[4], var14 - var5[5]);
            double var39 = Math.min(var5[4], var14 + var5[5]);
            if (var16 > var18) {
               var16 = var18 = (var16 + var18) / 2.0;
            }

            if (var51 > var39) {
               var51 = var39 = (var51 + var39) / 2.0;
            }

            return new double[]{var16, var18, var51, var39};
         }
      }

      private static int __aetherealVaultGate() {
         return 23070;
      }
   }

   public static final class TickSample {
      public double playerX = Double.NaN;
      public double playerY = Double.NaN;
      public double playerZ = Double.NaN;
      public int inputMask;
      public boolean onGround;
      public boolean horizontalCollision;
      public boolean attacked;
      public double targetX = Double.NaN;
      public double targetY = Double.NaN;
      public double targetZ = Double.NaN;
      public int targetId = -1;
      public int candidateCount;
      public boolean targetSneaking;
      public double yaw;
      public double pitch;
      public double yawDelta;
      public double pitchDelta;
      public boolean validDelta = true;
      private static final int __avt = 0;

      private static int __aetherealVaultGate() {
         return 0;
      }
   }
}
