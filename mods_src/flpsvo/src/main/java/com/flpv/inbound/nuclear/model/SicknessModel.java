package com.flpv.inbound.nuclear.model;

public final class SicknessModel {
   public static final double LD50 = 4.5;
   public static final double LD_BETA = 0.34;
   public static final double MIN_DOSE = 1.0;
   private static final double DAY = 24.0;
   private static final double[] DOSE = new double[]{1.0, 2.0, 6.0, 10.0, 50.0};
   private static final double[] ONSET = new double[]{3.0, 2.0, 1.0, 0.5, 0.1};
   private static final double[] PRODROMAL = new double[]{24.0, 36.0, 24.0, 12.0, 2.0};
   private static final double[] LATENT_END = new double[]{504.0, 432.0, 288.0, 120.0, 2.1};
   private static final double[] DEATH = new double[]{1008.0, 1008.0, 720.0, 288.0, 36.0};
   private static final double[] RECOVERY = new double[]{840.0, 1344.0, 1680.0, 1680.0, 1680.0};
   private static final double CNS_EXP = 1.5;

   private SicknessModel() {
   }

   public static double deathChance(double var0) {
      return var0 < 1.0 ? 0.0 : Fragility.probability(var0, 4.5, 0.34);
   }

   public static boolean fated(double var0, double var2) {
      return var2 < deathChance(var0);
   }

   public static SicknessModel.Course course(double var0) {
      if (var0 < 1.0) {
         return null;
      } else {
         double var2 = at(ONSET, var0);
         double var4 = var2 + at(PRODROMAL, var0);
         double var6 = var0 > DOSE[DOSE.length - 1] ? DEATH[DEATH.length - 1] * Math.pow(DOSE[DOSE.length - 1] / var0, 1.5) : at(DEATH, var0);
         var2 = Math.min(var2, var6 * 0.1);
         var4 = Math.min(var4, var6 * 0.5);
         double var8 = Math.max(var4, Math.min(at(LATENT_END, var0), var6 * 0.5));
         return new SicknessModel.Course(var2, var4, var8, var6, Math.max(var8, at(RECOVERY, var0)));
      }
   }

   public static SicknessModel.Stage stage(double var0, double var2, boolean var4) {
      SicknessModel.Course var5 = course(var0);
      if (var5 == null || var2 < var5.onset) {
         return SicknessModel.Stage.NONE;
      } else if (var2 < var5.latentFrom) {
         return SicknessModel.Stage.PRODROMAL;
      } else if (var2 < var5.manifestFrom) {
         return SicknessModel.Stage.LATENT;
      } else if (var4) {
         return var2 < var5.death ? SicknessModel.Stage.MANIFEST : SicknessModel.Stage.FATAL;
      } else {
         return var2 < var5.recovery ? SicknessModel.Stage.MANIFEST : SicknessModel.Stage.NONE;
      }
   }

   public static double onsetHours(double var0) {
      SicknessModel.Course var2 = course(var0);
      return var2 == null ? Double.POSITIVE_INFINITY : var2.onset;
   }

   public static double maxHealthPenalty(double var0) {
      if (var0 >= 6.0) {
         return 10.0;
      } else {
         return var0 >= 2.0 ? 4.0 : 0.0;
      }
   }

   public static double hungerMultiplier(double var0) {
      if (var0 >= 2.0) {
         return 2.0;
      } else {
         return var0 >= 1.0 ? 1.5 : 1.0;
      }
   }

   public static boolean noRegeneration(double var0) {
      return var0 >= 2.0;
   }

   public static int weaknessAmplifier(double var0) {
      if (var0 >= 6.0) {
         return 1;
      } else {
         return var0 >= 1.0 ? 0 : -1;
      }
   }

   private static double at(double[] var0, double var1) {
      if (var1 <= DOSE[0]) {
         return var0[0];
      } else {
         int var3 = DOSE.length - 1;
         if (var1 >= DOSE[var3]) {
            return var0[var3];
         } else {
            int var4 = 1;

            while (DOSE[var4] < var1) {
               var4++;
            }

            double var5 = Math.log(var1 / DOSE[var4 - 1]) / Math.log(DOSE[var4] / DOSE[var4 - 1]);
            return Math.exp(Math.log(var0[var4 - 1]) + var5 * Math.log(var0[var4] / var0[var4 - 1]));
         }
      }
   }

   public record Course(double onset, double latentFrom, double manifestFrom, double death, double recovery) {
   }

   public static enum Stage {
      NONE,
      PRODROMAL,
      LATENT,
      MANIFEST,
      FATAL;
   }
}
