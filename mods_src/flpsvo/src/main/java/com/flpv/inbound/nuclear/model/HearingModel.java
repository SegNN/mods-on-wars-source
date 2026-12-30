package com.flpv.inbound.nuclear.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class HearingModel {
   public static final double REFERENCE_PA = 2.0E-5;
   public static final double STEP_A = -38.74;
   public static final double ONSET_EXPOSURE = 85.0 + 10.0 * Math.log10(28800.0);
   static final double TRAUMA_SHIFT = 50.0;
   static final double RUPTURE_ONSET_KPA = BlastModel.kpa(5.0);
   static final double LOW_SHARE = 0.3333333333333333;
   public static final double FIRST_HOURS = 0.03333333333333333;
   static final double FULL_HOURS = 16.0;
   static final double SLOW_FROM = 40.0;
   static final double RUPTURE_MEDIAN_PSI = 15.0;
   static final double RUPTURE_SIGMA = Math.log(3.0) / 2.326;
   static final double RUPTURE_LOW = 25.0;
   static final double RUPTURE_HIGH = 15.0;
   static final double HEAL_FROM_DAYS = 28.0;
   static final double HEAL_DAYS = 56.0;
   static final double LEVEL = 70.0;
   static final double DISCOMFORT = 100.0;
   static final double QUIET_NIGHT_A = 30.0;
   static final double INTEGRATION_S = 0.2;
   private static final double[] AIR_HZ = new double[]{63.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0};
   private static final double[] AIR_DB_KM = new double[]{0.1, 0.3, 1.1, 2.8, 5.0, 9.0, 22.9, 76.6};
   private static final double[] F = new double[480];
   private static final double[] A2 = new double[F.length];
   private static final double[] DF = new double[F.length];
   private static final Map<Double, Double> AUDIBLE = new ConcurrentHashMap<>();

   private HearingModel() {
   }

   public static double aWeight(double var0) {
      double var2 = var0 * var0;
      double var4 = 1.48693636E8
         * var2
         * var2
         / ((var2 + 424.36000000000007) * Math.sqrt((var2 + 11599.29) * (var2 + 544496.4099999999)) * (var2 + 1.48693636E8));
      return var4 * Math.pow(10.0, 0.1);
   }

   public static double exposure(double var0, double var2) {
      return 20.0 * Math.log10(Math.max(var0, 1.0E-9) / 2.0E-5) + 10.0 * Math.log10(shape(var2, 0.0));
   }

   private static double shape(double var0, double var2) {
      double var4 = 0.0;
      double var6 = Math.max(1.0E-6, var0);

      for (int var8 = 0; var8 < F.length; var8++) {
         double var9 = (Math.PI * 2) * F[var8] * var6;
         double var11 = var6 * var9 / (1.0 + var9 * var9);
         double var13 = var2 > 0.0 ? Math.pow(10.0, -airDbPerKm(F[var8]) * var2 / 1000.0 / 10.0) : 1.0;
         var4 += A2[var8] * var11 * var11 * var13 * DF[var8];
      }

      return 2.0 * var4;
   }

   static double airDbPerKm(double var0) {
      if (var0 <= AIR_HZ[0]) {
         return AIR_DB_KM[0] * (var0 / AIR_HZ[0]) * (var0 / AIR_HZ[0]);
      } else {
         int var2 = AIR_HZ.length - 1;
         if (var0 >= AIR_HZ[var2]) {
            return AIR_DB_KM[var2] * (var0 / AIR_HZ[var2]) * (var0 / AIR_HZ[var2]);
         } else {
            int var3 = 0;

            while (var0 > AIR_HZ[var3 + 1]) {
               var3++;
            }

            double var4 = Math.log(var0 / AIR_HZ[var3]) / Math.log(AIR_HZ[var3 + 1] / AIR_HZ[var3]);
            return Math.exp(Math.log(AIR_DB_KM[var3]) + var4 * Math.log(AIR_DB_KM[var3 + 1] / AIR_DB_KM[var3]));
         }
      }
   }

   public static double blastExposureAt(double var0, double var2) {
      double var4 = 1000.0 * BlastModel.surfaceOverpressureKpa(var2, var0);
      double var6 = BlastModel.chemicalPhaseSeconds(var2, var0, true);
      return 20.0 * Math.log10(Math.max(var4, 1.0E-12) / 2.0E-5) + 10.0 * Math.log10(shape(var6, var2));
   }

   public static double audibleRangeM(double var0) {
      return !(var0 > 0.0) ? 0.0 : AUDIBLE.computeIfAbsent(var0, HearingModel::solveAudible);
   }

   private static double solveAudible(double var0) {
      double var2 = 30.0 + 10.0 * Math.log10(0.2);
      double var4 = 1.0;
      double var6 = 1.0E7;
      if (blastExposureAt(var0, var6) >= var2) {
         return var6;
      } else {
         for (int var8 = 0; var8 < 60; var8++) {
            double var9 = Math.sqrt(var4 * var6);
            if (blastExposureAt(var0, var9) > var2) {
               var4 = var9;
            } else {
               var6 = var9;
            }
         }

         return var4;
      }
   }

   public static double exposure(double var0) {
      return 20.0 * Math.log10(Math.max(var0, 1.0E-9) / 2.0E-5) + -38.74;
   }

   public static double shift(double var0) {
      double var2 = exposure(1000.0 * RUPTURE_ONSET_KPA);
      return Math.max(0.0, 50.0 * (var0 - ONSET_EXPOSURE) / (var2 - ONSET_EXPOSURE));
   }

   public static double low(double var0) {
      return 0.3333333333333333 * var0;
   }

   public static double recoveryHours(double var0) {
      return 16.0 * Math.pow(2.0, Math.max(0.0, var0 - 40.0) / 10.0);
   }

   public static double shiftAfter(double var0, double var2) {
      if (var0 <= 0.0) {
         return 0.0;
      } else {
         double var4 = recoveryHours(var0);
         double var6 = Math.max(var2, 0.0033333333333333335);
         return var6 >= var4 ? 0.0 : var0 * (1.0 - Math.log10(var6 / 0.03333333333333333) / Math.log10(var4 / 0.03333333333333333));
      }
   }

   public static double ruptureProbability(double var0) {
      double var2 = BlastModel.psi(var0);
      return var2 <= 0.0 ? 0.0 : normal(Math.log(var2 / 15.0) / RUPTURE_SIGMA);
   }

   public static double rupturedLoss(boolean var0, double var1) {
      double var3 = Math.max(0.0, Math.min(1.0, (var1 - 28.0) / 28.0));
      return (var0 ? 15.0 : 25.0) * (1.0 - var3 * var3 * (3.0 - 2.0 * var3));
   }

   public static double loudnessLoss(double var0) {
      double var2 = Math.max(0.0, Math.min(var0, 70.0));
      return 30.0 * var2 / (100.0 - var2);
   }

   static double normal(double var0) {
      double var2 = 1.0 / (1.0 + 0.2316419 * Math.abs(var0));
      double var4 = var2 * (0.31938153 + var2 * (-0.356563782 + var2 * (1.781477937 + var2 * (-1.821255978 + var2 * 1.330274429))));
      double var6 = Math.exp(-var0 * var0 / 2.0) / Math.sqrt(Math.PI * 2) * var4;
      return var0 >= 0.0 ? 1.0 - var6 : var6;
   }

   static {
      double var0 = Math.log(1.0);
      double var2 = Math.log(40000.0);

      for (int var4 = 0; var4 < F.length; var4++) {
         F[var4] = Math.exp(var0 + (var2 - var0) * var4 / (F.length - 1));
      }

      for (int var7 = 0; var7 < F.length; var7++) {
         double var5 = aWeight(F[var7]);
         A2[var7] = var5 * var5;
         DF[var7] = 0.5 * ((var7 + 1 < F.length ? F[var7 + 1] : F[var7]) - (var7 > 0 ? F[var7 - 1] : F[var7]));
      }
   }

   public static final class Ear {
      private static final int MOST = 16;
      private final List<double[]> doses = new ArrayList<>();

      public void blast(double var1, double var3) {
         double var5 = var1;
         Iterator var7 = this.doses.iterator();

         while (var7.hasNext()) {
            double[] var8 = (double[])var7.next();
            if (!(var3 - var8[1] > 0.03333333333333333)) {
               var5 = 10.0 * Math.log10(Math.pow(10.0, var5 / 10.0) + Math.pow(10.0, var8[0] / 10.0));
               var7.remove();
            }
         }

         this.doses.add(new double[]{var5, var3});
         if (this.doses.size() > 16) {
            double[] var11 = this.doses.get(0);

            for (double[] var10 : this.doses) {
               if (HearingModel.shiftAfter(HearingModel.shift(var10[0]), var3 - var10[1])
                  < HearingModel.shiftAfter(HearingModel.shift(var11[0]), var3 - var11[1])) {
                  var11 = var10;
               }
            }

            this.doses.remove(var11);
         }
      }

      public double shift(double var1) {
         double var3 = 0.0;
         Iterator var5 = this.doses.iterator();

         while (var5.hasNext()) {
            double[] var6 = (double[])var5.next();
            double var7 = HearingModel.shiftAfter(HearingModel.shift(var6[0]), var1 - var6[1]);
            if (var7 <= 0.0 && var1 - var6[1] > 0.03333333333333333) {
               var5.remove();
            } else {
               var3 = Math.max(var3, var7);
            }
         }

         return var3;
      }

      public boolean any() {
         return !this.doses.isEmpty();
      }

      public void clear() {
         this.doses.clear();
      }
   }
}
