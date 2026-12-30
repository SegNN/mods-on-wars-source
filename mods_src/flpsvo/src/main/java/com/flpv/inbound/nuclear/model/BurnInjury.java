package com.flpv.inbound.nuclear.model;

public final class BurnInjury {
   private static final double[] SKIN_YIELDS = new double[]{1.0, 10.0, 100.0, 1000.0, 10000.0};
   private static final double[][] SKIN = new double[][]{{2.05, 2.38, 2.78, 3.25, 4.15}, {4.0, 4.32, 5.12, 6.28, 7.65}, {6.18, 6.95, 8.35, 10.0, 11.8}};
   public static final double BETA = 0.18;
   private static final double[] FABRIC_YIELDS = new double[]{35.0, 1400.0, 20000.0};
   private static final double[] THIN = new double[]{14.0, 21.0, 28.0};
   private static final double[] HEAVY = new double[]{20.0, 30.0, 39.0};
   public static final double SHOCK_THIRD = 25.0;
   public static final double SHOCK_SECOND = 30.0;
   public static final double SHOCK_FROM_H = 0.5;
   public static final double SHOCK_TO_H = 12.0;
   public static final int SHOCK_LEVEL = 10;
   public static final double SHOCK_LEFT = 0.05;
   public static final double[] HEAL_DAYS = new double[]{7.0, 14.0, 35.0};

   private BurnInjury() {
   }

   public static double median(int var0, double var1) {
      return interpolate(SKIN_YIELDS, SKIN[var0 - 1], var1);
   }

   public static int degree(double var0, double var2, double var4) {
      for (int var6 = 3; var6 >= 1; var6--) {
         if (Fragility.hit(var0, median(var6, var2), 0.18, var4)) {
            return var6;
         }
      }

      return 0;
   }

   public static double lowest(double var0) {
      return median(1, var0) * Math.exp(-0.44999999999999996);
   }

   public static boolean ignites(BurnInjury.Cover var0, double var1, double var3) {
      return switch (var0) {
         case THIN -> var1 >= interpolate(FABRIC_YIELDS, THIN, var3);
         case HEAVY -> var1 >= interpolate(FABRIC_YIELDS, HEAVY, var3);
         default -> false;
      };
   }

   public static double shock(double var0, double var2) {
      return var0 / 30.0 + var2 / 25.0;
   }

   public static int level(double var0) {
      return var0 >= 1.0 ? 10 : (int)Math.min(9.0, Math.max(0.0, Math.ceil(var0 * 10.0 - 1.0E-9)));
   }

   public static double lost(int var0) {
      return var0 >= 10 ? 0.95 : Math.max(0, var0) / 10.0;
   }

   public static double wound(int var0, int var1) {
      return var1 <= var0 ? 0.0 : lost(var1) - lost(var0);
   }

   public static double shockHours(double var0) {
      return 0.5 * Math.pow(24.0, Math.max(0.0, Math.min(1.0, var0)));
   }

   private static double interpolate(double[] var0, double[] var1, double var2) {
      double var4 = Math.log(Math.max(1.0, Math.min(var0[var0.length - 1], var2)));
      int var6 = 0;

      while (var6 < var0.length - 2 && var4 > Math.log(var0[var6 + 1])) {
         var6++;
      }

      double var7 = Math.log(var0[var6]);
      double var9 = Math.log(var0[var6 + 1]);
      return var1[var6] + (var1[var6 + 1] - var1[var6]) * (var4 - var7) / (var9 - var7);
   }

   public static enum Cover {
      SKIN,
      THIN,
      HEAVY,
      SOLID;
   }
}
