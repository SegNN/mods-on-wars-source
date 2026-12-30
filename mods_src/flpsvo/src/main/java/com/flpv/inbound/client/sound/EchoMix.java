package com.flpv.inbound.client.sound;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

public final class EchoMix {
   public static final int RATE = 11025;
   public static final int SECTORS = 8;
   static final double DENSITY = 2000.0;
   static final int PULSE_BUDGET = 400000;
   static final double MAX_SECONDS = 30.0;
   static final double PEAK = 0.98;
   static final double[] PATH = new double[]{250.0, 1000.0, 3000.0, Double.POSITIVE_INFINITY};
   static final double[] CUTOFF = new double[]{0.0, 2000.0, 900.0, 450.0};

   private EchoMix() {
   }

   public static EchoMix.Mix render(float[] var0, List<TerrainEcho.Reflection> var1) {
      if (var0.length != 0 && !var1.isEmpty()) {
         EchoMix.Pulses[] var2 = new EchoMix.Pulses[8];
         double var3 = Math.PI / 4;
         double var5 = 0.0;
         double var7 = 0.0;
         double var9 = 0.0;
         int var11 = 0;
         double var12 = 0.0;

         for (TerrainEcho.Reflection var15 : var1) {
            var12 += pulses(var15, 1.0);
         }

         double var46 = Math.min(1.0, 400000.0 / Math.max(1.0, var12));

         for (TerrainEcho.Reflection var17 : var1) {
            double var18 = var17.delay() / 20.0;
            if (var18 < 30.0 && var17.energy() > 0.0) {
               int var20 = variant(var17.extraPath());
               double var21 = wrap(var17.azimuth()) / var3;
               int var23 = (int)Math.floor(var21) % 8;
               int var24 = (var23 + 1) % 8;
               double var25 = var21 - Math.floor(var21);
               double var27 = Math.cos(var25 * Math.PI / 2.0);
               double var29 = Math.sin(var25 * Math.PI / 2.0);
               double var31 = span(var17);
               double var33 = Double.isFinite(var17.early()) ? var17.early() / 20.0 : var18;
               int var35 = pulses(var17, var46);
               SplittableRandom var36 = new SplittableRandom(
                  Double.doubleToLongBits(var17.x()) * 31L + Double.doubleToLongBits(var17.z()) * 17L + Double.doubleToLongBits(var17.y())
               );
               double var37 = Math.sqrt(var17.energy() / var35);

               for (int var39 = 0; var39 < var35; var39++) {
                  double var40 = var35 == 1 ? var18 : var33 + var36.nextDouble() * var31;
                  double var42 = var35 == 1 ? var37 : (var36.nextBoolean() ? var37 : -var37);
                  long var44 = Math.round(Math.max(0.0, var40) * 11025.0);
                  if (var27 > 1.0E-6) {
                     side(var2, var23).add(var44, var42 * var27, var20);
                  }

                  if (var29 > 1.0E-6) {
                     side(var2, var24).add(var44, var42 * var29, var20);
                  }
               }

               var5 += var17.energy();
               var7 += var17.energy() * var18;
               var9 += var17.energy() * var18 * var18;
               var11++;
            }
         }

         if (var11 == 0) {
            return EchoMix.Mix.NONE;
         } else {
            int var47 = var0.length;
            int var48 = 330750;
            int var49 = 0;

            for (EchoMix.Pulses var22 : var2) {
               if (var22 != null) {
                  var49 = Math.max(var49, var22.span(var48));
               }
            }

            int var50 = Integer.highestOneBit(Math.max(1, var49 + var47 - 2)) << 1;
            double[] var52 = new double[var50];
            double[] var54 = new double[var50];

            for (int var55 = 0; var55 < var47; var55++) {
               var52[var55] = var0[var55];
            }

            fft(var52, var54, false);
            ArrayList var56 = new ArrayList();
            double[] var57 = new double[var50];
            double[] var58 = new double[var50];
            double[] var59 = new double[var50];

            for (byte var26 = 0; var26 < 8; var26 += 2) {
               EchoMix.Pulses var61 = var2[var26];
               EchoMix.Pulses var28 = var2[var26 + 1];
               if (var61 != null || var28 != null) {
                  Arrays.fill(var57, 0.0);
                  Arrays.fill(var58, 0.0);
                  if (var61 != null) {
                     response(var61, var57, var59, var48);
                  }

                  if (var28 != null) {
                     response(var28, var58, var59, var48);
                  }

                  fft(var57, var58, false);

                  for (int var63 = 0; var63 < var50; var63++) {
                     double var30 = var57[var63] * var52[var63] - var58[var63] * var54[var63];
                     var58[var63] = var57[var63] * var54[var63] + var58[var63] * var52[var63];
                     var57[var63] = var30;
                  }

                  fft(var57, var58, true);
                  EchoMix.Track var64 = var61 == null ? null : track(var26 * var3, var61, var57, var47, var48);
                  EchoMix.Track var65 = var28 == null ? null : track((var26 + 1) * var3, var28, var58, var47, var48);
                  if (var64 != null) {
                     var56.add(var64);
                  }

                  if (var65 != null) {
                     var56.add(var65);
                  }
               }
            }

            double var60 = var7 / var5;
            double var62 = Math.sqrt(Math.max(0.0, var9 / var5 - var60 * var60));
            double var66 = Math.max(1.5, Math.min(8.0, 1.0 + var60 + 2.0 * var62));
            return new EchoMix.Mix(List.copyOf(var56), var66, var11);
         }
      } else {
         return EchoMix.Mix.NONE;
      }
   }

   private static double span(TerrainEcho.Reflection var0) {
      double var1 = var0.spread() / 20.0;
      return var1 > 0.0 ? Math.min(30.0, var1) : 0.0;
   }

   private static int pulses(TerrainEcho.Reflection var0, double var1) {
      int var3 = variant(var0.extraPath());
      double var4 = CUTOFF[var3] > 0.0 ? Math.min(2000.0, 2.0 * CUTOFF[var3]) : 2000.0;
      return Math.max(1, (int)Math.ceil(span(var0) * var4 * var1));
   }

   private static EchoMix.Pulses side(EchoMix.Pulses[] var0, int var1) {
      if (var0[var1] == null) {
         var0[var1] = new EchoMix.Pulses();
      }

      return var0[var1];
   }

   private static void response(EchoMix.Pulses var0, double[] var1, double[] var2, int var3) {
      long var4 = var0.first();
      int var6 = var0.span(var3);

      for (int var7 = 0; var7 < CUTOFF.length; var7++) {
         boolean var8 = false;
         boolean var9 = CUTOFF[var7] > 0.0;
         if (var9) {
            Arrays.fill(var2, 0.0);
         }

         double[] var10 = var9 ? var2 : var1;

         for (int var11 = 0; var11 < var0.size; var11++) {
            if (var0.variant[var11] == var7 && var0.at[var11] - var4 < var6) {
               var10[(int)(var0.at[var11] - var4)] = var10[(int)(var0.at[var11] - var4)] + var0.amp[var11];
               var8 = true;
            }
         }

         if (var8 && var9) {
            lowpass(var2, CUTOFF[var7]);

            for (int var12 = 0; var12 < var1.length; var12++) {
               var1[var12] += var2[var12];
            }
         }
      }
   }

   private static EchoMix.Track track(double var0, EchoMix.Pulses var2, double[] var3, int var4, int var5) {
      int var6 = Math.min(var5, var2.span(var5) + var4 - 1);
      double var7 = 0.0;

      for (int var9 = 0; var9 < var6; var9++) {
         var7 = Math.max(var7, Math.abs(var3[var9]));
      }

      if (var7 <= 1.0E-9) {
         return null;
      } else {
         double var13 = var7 > 0.98 ? 0.98 / var7 : 1.0;
         short[] var11 = new short[var6];

         for (int var12 = 0; var12 < var6; var12++) {
            var11[var12] = (short)Math.round(Math.max(-1.0, Math.min(1.0, var3[var12] * var13)) * 32767.0);
         }

         return new EchoMix.Track(var0, var2.first() * 20.0 / 11025.0, var11, (float)(1.0 / var13));
      }
   }

   static void fft(double[] var0, double[] var1, boolean var2) {
      int var3 = var0.length;
      int var4 = 1;

      for (int var5 = 0; var4 < var3; var4++) {
         int var6;
         for (var6 = var3 >> 1; (var5 & var6) != 0; var6 >>= 1) {
            var5 ^= var6;
         }

         var5 ^= var6;
         if (var4 < var5) {
            double var7 = var0[var4];
            var0[var4] = var0[var5];
            var0[var5] = var7;
            var7 = var1[var4];
            var1[var4] = var1[var5];
            var1[var5] = var7;
         }
      }

      for (byte var27 = 2; var27 <= var3; var27 <<= 1) {
         double var29 = (Math.PI * 2) / var27 * (var2 ? 1 : -1);
         double var8 = Math.cos(var29);
         double var10 = Math.sin(var29);
         int var12 = var27 >> 1;

         for (byte var13 = 0; var13 < var3; var13 += var27) {
            double var14 = 1.0;
            double var16 = 0.0;

            for (int var18 = 0; var18 < var12; var18++) {
               int var19 = var13 + var18;
               int var20 = var19 + var12;
               double var21 = var0[var20] * var14 - var1[var20] * var16;
               double var23 = var0[var20] * var16 + var1[var20] * var14;
               var0[var20] = var0[var19] - var21;
               var1[var20] = var1[var19] - var23;
               var0[var19] += var21;
               var1[var19] += var23;
               double var25 = var14 * var8 - var16 * var10;
               var16 = var14 * var10 + var16 * var8;
               var14 = var25;
            }
         }
      }

      if (var2) {
         for (int var28 = 0; var28 < var3; var28++) {
            var0[var28] /= var3;
            var1[var28] /= var3;
         }
      }
   }

   static int variant(double var0) {
      for (int var2 = 0; var2 < PATH.length; var2++) {
         if (var0 < PATH[var2]) {
            return var2;
         }
      }

      return PATH.length - 1;
   }

   static double wrap(double var0) {
      double var2 = var0 % (Math.PI * 2);
      return var2 < 0.0 ? var2 + (Math.PI * 2) : var2;
   }

   static void lowpass(double[] var0, double var1) {
      double var3 = 1.0 - Math.exp((-Math.PI * 2) * var1 / 11025.0);

      for (int var5 = 0; var5 < 2; var5++) {
         double var6 = 0.0;

         for (int var8 = 0; var8 < var0.length; var8++) {
            var6 += var3 * (var0[var8] - var6);
            var0[var8] = var6;
         }
      }
   }

   public static float[] pitch(float[] var0, double var1) {
      if (!(Math.abs(var1 - 1.0) < 1.0E-6) && var0.length != 0) {
         int var3 = (int)Math.floor((var0.length - 1) / var1) + 1;
         float[] var4 = new float[var3];

         for (int var5 = 0; var5 < var3; var5++) {
            double var6 = var5 * var1;
            int var8 = Math.min(var0.length - 1, (int)var6);
            int var9 = Math.min(var0.length - 1, var8 + 1);
            double var10 = var6 - var8;
            var4[var5] = (float)(var0[var8] * (1.0 - var10) + var0[var9] * var10);
         }

         return var4;
      } else {
         return var0;
      }
   }

   public static float[] grain(float[] var0, int var1, int var2, double var3) {
      int var5 = var0.length / Math.max(1, var1);
      double var6 = var2 / 11025.0;
      int var8 = (int)Math.min(var5 / var6, var3 * 11025.0);
      float[] var9 = new float[Math.max(0, var8)];

      for (int var10 = 0; var10 < var8; var10++) {
         int var11 = (int)Math.floor(var10 * var6);
         int var12 = Math.max(var11 + 1, (int)Math.floor((var10 + 1) * var6));
         double var13 = 0.0;
         int var15 = 0;

         for (int var16 = var11; var16 < var12 && var16 < var5; var16++) {
            for (int var17 = 0; var17 < var1; var17++) {
               var13 += var0[var16 * var1 + var17];
            }

            var15 += var1;
         }

         var9[var10] = var15 == 0 ? 0.0F : (float)(var13 / var15);
      }

      int var18 = var8 / 3;

      for (int var19 = 0; var19 < var18; var19++) {
         double var20 = Math.cos((Math.PI / 2) * (var19 + 1) / var18);
         var9[var8 - var18 + var19] = var9[var8 - var18 + var19] * (float)(var20 * var20);
      }

      return var9;
   }

   public record Mix(List<EchoMix.Track> tracks, double t60, int taps) {
      public static final EchoMix.Mix NONE = new EchoMix.Mix(List.of(), 0.0, 0);
   }

   private static final class Pulses {
      int size;
      long[] at = new long[64];
      float[] amp = new float[64];
      byte[] variant = new byte[64];

      void add(long var1, double var3, int var5) {
         if (this.size == this.at.length) {
            this.at = Arrays.copyOf(this.at, this.size * 2);
            this.amp = Arrays.copyOf(this.amp, this.size * 2);
            this.variant = Arrays.copyOf(this.variant, this.size * 2);
         }

         this.at[this.size] = var1;
         this.amp[this.size] = (float)var3;
         this.variant[this.size++] = (byte)var5;
      }

      long first() {
         long var1 = Long.MAX_VALUE;

         for (int var3 = 0; var3 < this.size; var3++) {
            var1 = Math.min(var1, this.at[var3]);
         }

         return var1;
      }

      int span(int var1) {
         long var2 = this.first();
         long var4 = 0L;

         for (int var6 = 0; var6 < this.size; var6++) {
            var4 = Math.max(var4, this.at[var6]);
         }

         return (int)Math.min((long)var1, var4 - var2 + 1L);
      }
   }

   public record Track(double azimuth, double start, short[] pcm, float gain) {
      public double seconds() {
         return this.pcm.length / 11025.0;
      }
   }
}
