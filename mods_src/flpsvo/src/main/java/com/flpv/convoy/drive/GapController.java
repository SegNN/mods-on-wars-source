package com.flpv.convoy.drive;

public final class GapController {
   private static final double KP = 0.45;
   private static final double KI = 0.025;
   private static final double I_MAX = 60.0;
   private double integ;

   public void reset() {
      this.integ = 0.0;
   }

   public static double desiredGap(double var0, double var2, double var4) {
      return var0 + var2 * Math.max(0.0, var4);
   }

   public double speed(double var1, double var3, double var5, double var7) {
      double var9 = var1 - var3;
      if (var9 < 0.0 && this.integ > 0.0) {
         this.integ = 0.0;
      }

      this.integ = Math.max(-60.0, Math.min(60.0, this.integ + var9 * var7));
      return Math.max(0.0, var5 + 0.45 * var9 + 0.025 * this.integ);
   }
}
