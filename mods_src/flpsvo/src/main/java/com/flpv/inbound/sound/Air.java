package com.flpv.inbound.sound;

public final class Air {
   public static final double CELSIUS = 20.0;
   public static final double HUMIDITY = 70.0;
   public static final double KPA = 101.325;
   public static final double DENSITY = 1.204;

   private Air() {
   }

   public static double alpha(double var0) {
      return alpha(var0, 20.0, 70.0, 101.325);
   }

   public static double alphaAt(double var0, double var2) {
      return alpha(var0, 20.0, 100.0 * var2, 101.325);
   }

   public static double alpha(double var0, double var2, double var4, double var6) {
      double var8 = var2 + 273.15;
      double var10 = 293.15;
      double var12 = 273.16;
      double var14 = 101.325;
      double var16 = var6 / var14;
      double var18 = var8 / var10;
      double var20 = -6.8346 * Math.pow(var12 / var8, 1.261) + 4.6151;
      double var22 = var4 * Math.pow(10.0, var20) / var16;
      double var24 = var16 * (24.0 + 40400.0 * var22 * (0.02 + var22) / (0.391 + var22));
      double var26 = var16 / Math.sqrt(var18) * (9.0 + 280.0 * var22 * Math.exp(-4.17 * (Math.pow(var18, -0.3333333333333333) - 1.0)));
      double var28 = var0 * var0;
      return 8.686
         * var28
         * (
            1.84E-11 / var16 * Math.sqrt(var18)
               + Math.pow(var18, -2.5)
                  * (0.01275 * Math.exp(-2239.1 / var8) / (var24 + var28 / var24) + 0.1068 * Math.exp(-3352.0 / var8) / (var26 + var28 / var26))
         );
   }
}
