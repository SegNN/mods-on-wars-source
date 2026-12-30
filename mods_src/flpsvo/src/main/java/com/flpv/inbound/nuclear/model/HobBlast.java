package com.flpv.inbound.nuclear.model;

public final class HobBlast {
   private static final double FT = 0.3048;
   private static final double PA_PER_PSI = 6895.0;
   static final double BRODE_ABOVE = 2.0;
   static final double DNA_BELOW = 1.0;
   static final int NR = 384;
   static final int NT = 91;
   static final double R_MIN = 0.001;
   static final double R_MAX = 1000.0;
   private static final double LN_MIN = Math.log(0.001);
   private static final double LN_SPAN = Math.log(1000.0) - LN_MIN;

   private HobBlast() {
   }

   public static double psi(double var0, double var2, double var4) {
      double var6 = scale(var4);
      return HobBlast.Table.psi(Math.max(0.0, var0) / var6, Math.max(0.0, var2) / var6);
   }

   public static double rangeFor(double var0, double var2, double var4) {
      return var0 >= psi(0.0, var2, var4) ? 0.0 : Solve.decreasingRoot(var4x -> psi(var4x, var2, var4), var0, 0.001, 1.0E8);
   }

   public static void warm() {
      HobBlast.Table.psi(1.0, 1.0);
   }

   private static double scale(double var0) {
      return 304.8 * Math.cbrt(Math.max(1.0E-9, var0));
   }

   static double exact(double var0, double var2) {
      double var4 = brode(var0, var2);
      if (var4 >= 2.0) {
         return var4;
      } else {
         double var6 = dna(var0, var2);
         if (var4 <= 1.0) {
            return var6;
         } else {
            double var8 = Math.log(2.0);
            double var10 = Math.log(1.0);
            double var12 = (Math.log(var4) - var10) / (var8 - var10);
            double var14 = var12 * var12 * (3.0 - 2.0 * var12);
            return Math.exp(var14 * Math.log(var4) + (1.0 - var14) * Math.log(var6));
         }
      }
   }

   static double brode(double var0, double var2) {
      var0 = Math.max(var0, 1.0E-9);
      var2 = Math.max(var2, 1.0E-9);
      double var4 = Math.hypot(var0, var2);
      double var6 = Math.min(var2 / var0, 100.0);
      double var8 = var6 * var6;
      double var10 = Math.pow(var6, 5.0);
      double var12 = Math.pow(var6, 17.0);
      double var14 = var12 * var6;
      double var16 = 1.22 - 3.908 * var8 / (1.0 + 810.2 * var10);
      double var18 = 2.321 + 6.195 * var14 / (1.0 + 1.113 * var14) - 0.03831 * var12 / (1.0 + 0.02415 * var12) + 0.6692 / (1.0 + 4164.0 * Math.pow(var6, 8.0));
      double var20 = 4.153 - 1.149 * var14 / (1.0 + 1.641 * var14) - 1.1 / (1.0 + 2.771 * Math.pow(var6, 2.5));
      double var22 = -4.166 + 25.76 * Math.pow(var6, 1.75) / (1.0 + 1.382 * var14) + 8.257 * var6 / (1.0 + 3.219 * var6);
      double var24 = 1.0 - 0.004642 * var14 / (1.0 + 0.003886 * var14);
      double var26 = 0.6096 + 2.879 * Math.pow(var6, 9.25) / (1.0 + 2.359 * Math.pow(var6, 14.5)) - 17.15 * var8 / (1.0 + 71.66 * var8 * var6);
      double var28 = 1.83 + 5.361 * var8 / (1.0 + 0.3139 * Math.pow(var6, 6.0));
      double var30 = 8.808 * Math.pow(var6, 1.5) / (1.0 + 154.5 * Math.pow(var6, 3.5))
         - (0.2905 + 64.67 * var10) / (1.0 + 441.5 * var10)
         - 1.389 * var6 / (1.0 + 49.03 * var10)
         + 1.094 * var4 * var4 / ((781.2 - 123.4 * var4 + 37.98 * Math.pow(var4, 1.5) + var4 * var4) * (1.0 + 2.0 * var2));
      double var32 = 6.29E-4 * Math.pow(var2, 4.0) / (3.493E-9 + Math.pow(var2, 4.0)) - 2.67 * var2 * var2 / (1.0 + 1.0E7 * Math.pow(var2, 4.3));
      double var34 = 5.18 + 0.2803 * Math.pow(var2, 3.5) / (3.788E-6 + Math.pow(var2, 4.0));
      return 10.47 / Math.pow(var4, var16)
         + var18 / Math.pow(var4, var20)
         + var22 * var24 / (1.0 + var26 * Math.pow(var4, var28))
         + var30
         + var32 / Math.pow(var4, var34);
   }

   static double dna(double var0, double var2) {
      double var4 = Math.max(var0 * 1000.0 * 0.3048, 1.0E-6);
      double var6 = var2 * 1000.0 * 0.3048;
      double var8 = Math.atan2(var6, var4);
      double var10 = freeAirPa(Math.hypot(var4, var6));
      double var12 = 340.0 / Math.pow(var10, 0.55);
      double var14 = Math.atan(1.0 / (var12 + 1.0 / (7782.0 * Math.pow(var10, 0.7) + 0.9)));
      double var16 = Math.atan(1.0 / (var12 + 1.0 / (647.0 * Math.pow(var10, 0.8) + 1.0 / (7473.0 * Math.sqrt(var10) + 6.6))));
      double var18 = Math.max(-1.0, Math.min(1.0, (var8 - var14) / var16));
      double var20 = 0.5 * (Math.sin((Math.PI / 2) * var18) + 1.0);
      double var22;
      if (var20 >= 1.0) {
         var22 = regular(var10, var8);
      } else if (var20 <= 0.0) {
         var22 = mach(var4, var8);
      } else {
         var22 = regular(var10, var8) * var20 + mach(var4, var8) * (1.0 - var20);
      }

      return var22 / 6895.0;
   }

   public static double freeAirPsi(double var0, double var2) {
      return freeAirPa(Math.max(var0, 1.0E-6) / Math.cbrt(Math.max(1.0E-9, var2))) / 6895.0;
   }

   static double freeAirPa(double var0) {
      double var2 = var0 / 445.42;
      return 3.04E11 / (var0 * var0 * var0) + 1.13E9 / (var0 * var0) + 7900000.0 / (var0 * Math.sqrt(Math.log(var2 + 3.0 * Math.exp(-Math.sqrt(var2) / 3.0))));
   }

   private static double mach(double var0, double var2) {
      double var4 = Math.log(var0);
      double var6 = Math.max(Math.min(3.7 - 0.94 * var4, 0.7), 0.77 * var4 - 3.8 - 18.0 / var0);
      return freeAirPa(var0 / Math.cbrt(2.0)) / (1.0 - var6 * Math.sin(var2));
   }

   private static double regular(double var0, double var2) {
      double var4 = 2.0 + (shockGamma(var0) + 1.0) * (densityRatio(var0) - 1.0) / 2.0;
      double var6 = var0 / 75842.0;
      double var8 = Math.pow(var6, 6.0);
      double var10 = var8 * (1.2 + 0.07 * Math.sqrt(var6)) / (var8 + 1.0);
      return var0 * ((var4 - 2.0) * Math.pow(Math.sin(var2), var10) + 2.0);
   }

   private static double shockGamma(double var0) {
      double var2 = var0 / 101325.0 + 1.0;
      double var4 = 1.0E-12 * Math.pow(var2, 6.0);
      double var6 = Math.log(var2) - 0.47 * var4 / (100.0 + var4);
      return 1.402 - 3.4E-4 * Math.pow(var6, 4.0) / (1.0 + 2.22E-5 * Math.pow(var6, 6.0));
   }

   public static double densityRatio(double var0) {
      double var2 = var0 / 101325.0 + 1.0;
      double var4 = shockGamma(var0);
      double var6 = (var4 + 1.0) / (var4 - 1.0);
      return (1.0 + var6 * var2) / (5.975 + var2);
   }

   public static double machStem(double var0, double var2) {
      double var4 = Math.cbrt(Math.max(1.0E-9, var2));
      double var6 = Math.max(0.0, var0) / 0.3048 / var4;
      return (170.0 * var6 / (1.0 + 60.0 * Math.pow(var6, 0.25)) + 2.89 * Math.pow(var6 / 100.0, 2.5)) * 0.3048 * var4;
   }

   public static double arrivalSeconds(double var0, double var2, double var4) {
      double var6 = Math.cbrt(Math.max(1.0E-9, var4));
      return tau(Math.max(0.0, var0) / 0.3048 / var6, Math.max(0.0, var2) / 0.3048 / var6) * var6 / 1000.0;
   }

   private static double tau(double var0, double var2) {
      double var4 = Math.hypot(var0, var2) / 1000.0;
      double var6 = var4 * var4;
      double var8 = Math.pow(var4, 8.0);
      double var10 = (0.543 - 21.8 * var4 + 386.0 * var6 + 2383.0 * var6 * var4)
         * var8
         / (2.99E-14 - 1.91E-10 * var6 + 1.032E-6 * var6 * var6 - 4.43E-6 * var6 * var6 * var6 + (1.028 + 2.087 * var4 + 2.69 * var6) * var8);
      double var12 = 170.0 * var2 / (1.0 + 60.0 * Math.pow(var2, 0.25)) + 2.89 * Math.pow(var2 / 100.0, 2.5);
      if (var0 <= var12) {
         return var10;
      } else {
         double var14 = (1.086 - 34.605 * var4 + 486.3 * var6 + 2383.0 * var6 * var4)
            * var8
            / (3.0137E-13 - 1.2128E-9 * var6 + 4.128E-6 * var6 * var6 - 1.116E-5 * var6 * var6 * var6 + (1.632 + 2.629 * var4 + 2.69 * var6) * var8);
         return var10 * var12 / var0 + var14 * (1.0 - var12 / var0);
      }
   }

   public static double freeAirArrivalSeconds(double var0, double var2) {
      double var4 = Math.cbrt(Math.max(1.0E-9, var2));
      double var6 = Math.max(0.0, var0) / var4;
      return var6 * var6 * (6.7 + var6) / (7120000.0 + 73200.0 * var6 + 340.5 * var6 * var6) * var4;
   }

   public static double positivePhaseSeconds(double var0, double var2, double var4) {
      double var6 = Math.cbrt(Math.max(1.0E-9, var4));
      double var8 = Math.max(0.0, var0) / 0.3048 / var6;
      double var10 = Math.max(0.0, var2) / 0.3048 / var6;
      double var12 = brode(var8 / 1000.0, var10 / 1000.0);
      double var14 = brodePhase(var8, var10) * var6;
      if (var12 >= 2.0) {
         return var14;
      } else {
         double var16 = BlastModel.positivePhaseSeconds(Math.hypot(var0, var2), var4);
         if (var12 <= 1.0) {
            return var16;
         } else {
            double var18 = Math.log(2.0);
            double var20 = Math.log(1.0);
            double var22 = (Math.log(var12) - var20) / (var18 - var20);
            double var24 = var22 * var22 * (3.0 - 2.0 * var22);
            return Math.exp(var24 * Math.log(var14) + (1.0 - var24) * Math.log(var16));
         }
      }
   }

   private static double brodePhase(double var0, double var2) {
      double var4 = tau(var0, var2);
      double var6 = Math.pow(var2 / 100.0, 3.5);
      double var8 = 1.0
         - 15.18 * var6 / (1.0 + 15.18 * var6)
         - 0.02441 * Math.pow(var2 / 1000000.0, 2.0) / (1.0 + 9000.0 * Math.pow(var2 / 100.0, 7.0)) * (1.0E10 / (0.441 + Math.pow(var0 / 100.0, 10.0)));
      double var10 = Math.pow(var4, 1.5);
      double var12 = (1640700.0 + 24629.0 * var4 + 416.15 * var4 * var4)
         / (10880.0 + 619.76 * var4 + var4 * var4)
         * (
            0.4
               + 0.001204 * var10 / (1.0 + 0.001559 * var10)
               + (0.6126 + 0.5486 * Math.pow(var4, 0.25) / (1.0 + 0.00357 * var10) - 3.47 * Math.pow(var4, 0.637) / (1.0 + 5.696 * Math.pow(var4, 0.645)))
                  * var8
         );
      return var12 / 1000.0;
   }

   public static double alongGround(double var0, double var2, double var4) {
      double var6 = machStem(var2, var4);
      if (!(var2 <= 0.0) && !(var0 >= var6)) {
         double var8 = Math.max(0.0, (var0 - 0.8 * var6) / (0.2 * var6));
         double var10 = var8 * var8 * (3.0 - 2.0 * var8);
         double var12 = var2 * var2 / (var2 * var2 + var0 * var0);
         return 1.0 - (1.0 - var10) * var12;
      } else {
         return 1.0;
      }
   }

   private static final class Table {
      private static final double[] LN = build();

      private static double[] build() {
         double[] var0 = new double[34944];

         for (int var1 = 0; var1 < 384; var1++) {
            double var2 = Math.exp(HobBlast.LN_MIN + HobBlast.LN_SPAN * var1 / 383.0);

            for (int var4 = 0; var4 < 91; var4++) {
               double var5 = (Math.PI / 2) * var4 / 90.0;
               var0[var1 * 91 + var4] = Math.log(Math.max(HobBlast.exact(var2 * Math.cos(var5), var2 * Math.sin(var5)), 1.0E-12));
            }
         }

         return var0;
      }

      static double psi(double var0, double var2) {
         double var4 = Math.hypot(var0, var2);
         double var6 = var4 > 1000.0 ? 1000.0 / var4 : 1.0;
         double var8 = (Math.log(Math.max(Math.min(var4, 1000.0), 0.001)) - HobBlast.LN_MIN) / HobBlast.LN_SPAN * 383.0;
         double var10 = (var4 <= 0.0 ? 0.0 : Math.atan2(var2, var0)) / (Math.PI / 2) * 90.0;
         int var12 = Math.min((int)var8, 382);
         int var13 = Math.min((int)var10, 89);
         double var14 = var8 - var12;
         double var16 = var10 - var13;
         int var18 = var12 * 91 + var13;
         double var19 = (LN[var18] * (1.0 - var14) + LN[var18 + 91] * var14) * (1.0 - var16)
            + (LN[var18 + 1] * (1.0 - var14) + LN[var18 + 91 + 1] * var14) * var16;
         return Math.exp(var19) * var6;
      }
   }
}
