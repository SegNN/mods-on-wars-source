package com.flpv.convoy.drive;

public final class PurePursuit {
   private PurePursuit() {
   }

   public static double lookahead(double var0, double var2, double var4, double var6) {
      return Math.max(var2, Math.min(var6, var2 + var4 * Math.abs(var0)));
   }

   public static double wheelAngle(double var0, double var2, double var4, double var6, double var8, double var10) {
      double var12 = var6 - var0;
      double var14 = var8 - var2;
      double var16 = Math.hypot(var12, var14);
      if (var16 < 1.0E-6) {
         return 0.0;
      } else {
         double var18 = SplinePath.wrap(Math.atan2(var14, var12) - var4);
         return Math.atan(2.0 * var10 * Math.sin(var18) / var16);
      }
   }

   public static double bearing(double var0, double var2, double var4, double var6, double var8) {
      return SplinePath.wrap(Math.atan2(var8 - var2, var6 - var0) - var4);
   }

   public static final class SteerFilter {
      private double smooth;
      private double out;

      public void reset(double var1) {
         this.smooth = var1;
         this.out = var1;
      }

      public double value() {
         return this.out;
      }

      public double step(double var1, double var3, double var5, double var7, double var9, double var11) {
         this.smooth = this.smooth + (var1 - this.smooth) * Math.min(1.0, var5 * 7.0);
         double var13 = Math.min(1.0, Math.abs(var3) / var11);
         double var15 = var7 + (var9 - var7) * var13;
         double var17 = Math.max(-var15 * var5, Math.min(var15 * var5, this.smooth - this.out));
         this.out += var17;
         if (this.out > 1.0) {
            this.out = 1.0;
         }

         if (this.out < -1.0) {
            this.out = -1.0;
         }

         return this.out;
      }
   }
}
