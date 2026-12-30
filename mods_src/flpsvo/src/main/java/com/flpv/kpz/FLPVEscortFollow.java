package com.flpv.kpz;

public final class FLPVEscortFollow {
   public static final double OFFICER_MOVING = 0.03;
   public static final double STAND_RADIUS = 2.6;
   public static final double APPROACH = 1.8;
   public static final double AHEAD = 1.6;
   public static final double ARRIVE = 0.3;
   public static final double MAX_SPEED = 0.32;
   public static final double CATCH_UP = 0.3;

   private FLPVEscortFollow() {
   }

   public static double[] step(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = Math.hypot(var8, var10);
      if (var12 < 0.03) {
         double var30 = var0 - var4;
         double var31 = var2 - var6;
         double var32 = Math.hypot(var30, var31);
         if (var32 <= 2.6) {
            return new double[]{0.0, 0.0};
         } else {
            double var33 = var4 + var30 / var32 * 1.8 - var0;
            double var34 = var6 + var31 / var32 * 1.8 - var2;
            double var35 = Math.hypot(var33, var34);
            double var36 = Math.min(0.32, Math.max(0.12, var35 * 0.3));
            return new double[]{var33 / var35 * var36, var34 / var35 * var36};
         }
      } else {
         double var14 = var8 / var12;
         double var16 = var10 / var12;
         double var18 = var4 + var14 * 1.6 - var0;
         double var20 = var6 + var16 * 1.6 - var2;
         double var22 = Math.hypot(var18, var20);
         double var24 = var8;
         double var26 = var10;
         if (var22 >= 0.3) {
            var24 = var8 + var18 * 0.3;
            var26 = var10 + var20 * 0.3;
         }

         double var28 = Math.hypot(var24, var26);
         if (var28 > 0.32) {
            var24 = var24 / var28 * 0.32;
            var26 = var26 / var28 * 0.32;
         }

         return new double[]{var24, var26};
      }
   }
}
