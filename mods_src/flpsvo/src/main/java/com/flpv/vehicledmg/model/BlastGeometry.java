package com.flpv.vehicledmg.model;

public final class BlastGeometry {
   private BlastGeometry() {
   }

   public static double distanceToBox(double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16) {
      double var18 = Math.max(0.0, Math.abs(var0 - var6) - Math.max(0.0, var12));
      double var20 = Math.max(0.0, Math.abs(var2 - var8) - Math.max(0.0, var14));
      double var22 = Math.max(0.0, Math.abs(var4 - var10) - Math.max(0.0, var16));
      return Math.sqrt(var18 * var18 + var20 * var20 + var22 * var22);
   }

   public static boolean within(
      double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16, double var18
   ) {
      return distanceToBox(var0, var2, var4, var6, var8, var10, var12, var14, var16) <= var18;
   }
}
