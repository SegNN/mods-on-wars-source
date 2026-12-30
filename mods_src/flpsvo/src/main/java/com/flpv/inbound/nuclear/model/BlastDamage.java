package com.flpv.inbound.nuclear.model;

import java.util.concurrent.ConcurrentHashMap;

public final class BlastDamage {
   public static final double JARRETT_W = 3175.0;
   public static final double JARRETT_A = 3.8;
   public static final double JARRETT_B = 5.6;
   public static final double JARRETT_CB = 9.6;
   public static final double JARRETT_CA = 28.0;
   public static final double JARRETT_D = 56.0;
   private static final int PER_DECADE = 20;
   private static final int NODES = 141;
   private static final double HUGE = 1.0E12;
   private static final double VENT_CD = 0.6;
   private static final double VENT_SPEED = 340.0;
   private static final ConcurrentHashMap<Double, BlastDamage.Curve> CURVES = new ConcurrentHashMap<>();

   private BlastDamage() {
   }

   public static double jarrett(double var0, double var2) {
      if (var2 <= 0.0) {
         return 0.0;
      } else {
         double var4 = 3175.0 / var2;
         return var0 * Math.cbrt(var2) / Math.pow(1.0 + var4 * var4, 0.16666666666666666);
      }
   }

   public static double scaledRange(double var0) {
      return BlastModel.rangeForSurfaceOverpressure(var0, 1.0E12) / Math.cbrt(1.0E12);
   }

   public static double breakRange(double var0, double var2) {
      return jarrett(scaledRange(var0), var2);
   }

   public static double impulseToBreak(double var0, double var2) {
      if (var0 <= var2) {
         return Double.POSITIVE_INFINITY;
      } else {
         BlastDamage.Curve var4 = CURVES.computeIfAbsent(var2, BlastDamage.Curve::new);
         double[] var5 = var4.p;
         double[] var6 = var4.i;
         if (var0 >= var5[0]) {
            return var6[0];
         } else {
            int var7 = var5.length - 1;
            if (var0 <= var5[var7]) {
               return var6[var7] * (var5[var7] - var2) / (var0 - var2);
            } else {
               int var8 = 0;
               int var9 = var7;

               while (var9 - var8 > 1) {
                  int var10 = var8 + var9 >>> 1;
                  if (var5[var10] >= var0) {
                     var8 = var10;
                  } else {
                     var9 = var10;
                  }
               }

               double var12 = (Math.log(var5[var8]) - Math.log(var0)) / (Math.log(var5[var8]) - Math.log(var5[var9]));
               return Math.exp(Math.log(var6[var8]) + var12 * (Math.log(var6[var9]) - Math.log(var6[var8])));
            }
         }
      }
   }

   public static boolean breaks(double var0, double var2, double var4) {
      return var2 >= impulseToBreak(var0, var4);
   }

   public static double passes(double var0, double var2, double var4) {
      double var6 = impulseToBreak(var0, var4);
      return var6 >= var2 ? 0.0 : 1.0 - var6 / var2;
   }

   public static double quasiStaticKpa(double var0, double var2) {
      return !(var0 <= 0.0) && !(var2 <= 0.0) ? 2250.0 * Math.pow(var0 / var2, 0.72) : 0.0;
   }

   public static double ventSeconds(double var0, double var2) {
      return var2 <= 0.0 ? Double.POSITIVE_INFINITY : var0 / (0.6 * var2 * 340.0);
   }

   private static final class Curve {
      final double[] p = new double[141];
      final double[] i = new double[141];

      Curve(double var1) {
         double var3 = BlastDamage.scaledRange(var1);

         for (int var5 = 0; var5 < 141; var5++) {
            double var6 = Math.pow(10.0, var5 / 20.0);
            double var8 = BlastDamage.jarrett(var3, var6);
            this.p[var5] = BlastModel.surfaceOverpressureKpa(var8, var6);
            this.i[var5] = BlastModel.chemicalImpulse(var8, var6, true);
         }
      }
   }
}
