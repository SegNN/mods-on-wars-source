package com.flpv.inbound.nuclear.model;

import java.util.Arrays;

public final class BlastInjury {
   public static final double LUNG_DEATH_PSI = 62.0;
   public static final double LUNG_DEATH_BETA = 0.19;
   public static final double LUNG_INJURY_PSI = 25.0;
   public static final double LUNG_INJURY_BETA = 0.32;
   public static final double IMPACT_DEATH = 16.5;
   public static final double IMPACT_DEATH_BETA = 0.4;
   public static final double IMPACT_INJURY = 5.5;
   public static final double IMPACT_INJURY_BETA = 0.12;
   public static final double TUMBLE_INJURY = 22.9;
   public static final double TUMBLE_INJURY_BETA = 0.4;
   public static final double TUMBLE_DEATH = 68.69999999999999;
   public static final double GLASS_SPEED = 24.4;
   public static final double GLASS_INJURY = 74.7;
   public static final double GLASS_INJURY_BETA = 0.24;
   public static final double CRUSH_DEATH = 0.2;
   public static final double CRUSH_INJURY = 0.5;
   public static final double CASUALTY_SHARE = 0.95;
   public static final double HUMAN_DRAG_PER_KG = 0.008571428571428572;
   public static final double HUMAN_WIDTH = 0.6;
   private static final double TUMBLE_FRICTION = 0.5;
   private static final double G = 9.81;
   private static final double RHO0 = 1.225;
   private static final int STEPS_PER_PHASE = 400;

   private BlastInjury() {
   }

   public static double effectiveKpa(double var0, double var2, boolean var4, double var5) {
      return var4 ? reflectedKpa(var0) : var0 + var2 * Math.max(0.0, Math.min(1.0, var5));
   }

   public static double reflectedKpa(double var0) {
      double var2 = 101.325;
      return 2.0 * var0 * (7.0 * var2 + 4.0 * var0) / (7.0 * var2 + var0);
   }

   public static double lungDeath(double var0) {
      return Fragility.probability(BlastModel.psi(var0), 62.0, 0.19);
   }

   public static double lungInjury(double var0) {
      return Fragility.probability(BlastModel.psi(var0), 25.0, 0.32);
   }

   public static double impactDeath(double var0) {
      return Fragility.probability(var0, 16.5, 0.4);
   }

   public static double impactInjury(double var0) {
      return Fragility.probability(var0, 5.5, 0.12);
   }

   public static double tumbleDeath(double var0) {
      return Fragility.probability(var0, 68.69999999999999, 0.4);
   }

   public static double tumbleInjury(double var0) {
      return Fragility.probability(var0, 22.9, 0.4);
   }

   public static double glassSpeed(double var0) {
      return 24.4 * Math.sqrt(Math.max(0.0, BlastModel.psi(var0)));
   }

   public static double glassInjury(double var0) {
      return Fragility.probability(glassSpeed(var0), 74.7, 0.24);
   }

   public static double any(double... var0) {
      double var1 = 1.0;

      for (double var6 : var0) {
         var1 *= 1.0 - var6;
      }

      return 1.0 - var1;
   }

   public static double lostShare(double var0, double var2, double var4) {
      return var4 < var0 ? 1.0 : Math.min(0.95, Math.max(var0, var2) / Math.max(var4, 1.0E-9));
   }

   public static BlastInjury.Throw thrown(double var0, double var2, double var4, double var6) {
      if (!(var2 <= 0.0) && !(var4 <= 0.0) && !(var6 <= 0.0)) {
         double var8 = 1.225 * (709.275 + 6.0 * var0) / (709.275 + var0);
         double var10 = var4 / 400.0;
         double[] var12 = new double[401];
         double[] var13 = new double[401];
         double var14 = 0.0;
         double var16 = 0.0;
         int var18 = 1;

         for (int var19 = 0; var19 < 400; var19++) {
            double var20 = (var19 + 0.5) * var10;
            double var22 = (1.0 - var20 / var4) * Math.exp(-var20 / var4);
            double var24 = var2 * var22 - var14;
            if (var24 <= 0.0) {
               break;
            }

            double var26 = 0.5 * (1.225 + (var8 - 1.225) * var22) * var6 * var24 * var24;
            var16 += (var14 + 0.5 * var26 * var10) * var10;
            var14 += var26 * var10;
            var12[var18] = var16;
            var13[var18] = var14;
            var18++;
         }

         return new BlastInjury.Throw(var14, var16 + var14 * var14 / 9.81, Arrays.copyOf(var12, var18), Arrays.copyOf(var13, var18));
      } else {
         return BlastInjury.Throw.NONE;
      }
   }

   public record Throw(double peak, double stop, double[] path, double[] speed) {
      public static final BlastInjury.Throw NONE = new BlastInjury.Throw(0.0, 0.0, new double[]{0.0}, new double[]{0.0});

      public double speedAfter(double var1) {
         if (var1 <= 0.0) {
            return 0.0;
         } else {
            double var3 = this.path[this.path.length - 1];
            if (var1 >= var3) {
               double var9 = this.peak * this.peak - 9.81 * (var1 - var3);
               return var9 > 0.0 ? Math.sqrt(var9) : 0.0;
            } else {
               int var5 = Arrays.binarySearch(this.path, var1);
               if (var5 >= 0) {
                  return this.speed[var5];
               } else {
                  var5 = -var5 - 1;
                  double var6 = (var1 - this.path[var5 - 1]) / (this.path[var5] - this.path[var5 - 1]);
                  return this.speed[var5 - 1] + var6 * (this.speed[var5] - this.speed[var5 - 1]);
               }
            }
         }
      }
   }
}
