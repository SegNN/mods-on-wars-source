package com.flpv.inbound.sound;

public final class SonicBoom {
   static final double REFLECTION = 2.0;
   static final double SHAPE = 0.685;
   static final double PRESSURE = 101325.0;

   private SonicBoom() {
   }

   public static SonicBoom.Wave at(double var0, double var2, Noise.Body var4) {
      double var5 = var4.length();
      return signature(var0, Math.max(var2, var5), var5, shape(var4.area(), var5, var5), 101325.0, 101325.0, 343.0, 1.0, 1.0);
   }

   static double shape(double var0, double var2, double var4) {
      return 0.685 * Math.sqrt(var0) / (Math.pow(var2, 0.75) * Math.pow(var4, 0.25));
   }

   static SonicBoom.Wave signature(double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16) {
      double var18 = var0 * var0 - 1.0;
      double var20 = Math.pow(var4, 0.75) * var6;
      double var22 = var14 * 2.0 * Math.sqrt(var8 * var10) * Math.pow(var18, 0.125) * Math.pow(var2, -0.75) * var20;
      double var24 = var16 * 3.42 / var12 * var0 / Math.pow(var18, 0.375) * Math.pow(var2, 0.25) * var20;
      return new SonicBoom.Wave(var22, var24);
   }

   public record Wave(double pressure, double seconds) {
   }
}
