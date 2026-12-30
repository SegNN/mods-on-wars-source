package com.flpv.inbound.client.fx.layer;

public final class PuffGeometry {
   private PuffGeometry() {
   }

   public static void face(double var0, double var2, double var4, double var6, double var8, double[] var10) {
      double var11 = Math.hypot(var0, var4);
      double var13 = Math.hypot(var11, var2);
      double var15 = var11 > 1.0E-9 ? var4 / var11 : 1.0;
      double var17 = var11 > 1.0E-9 ? -var0 / var11 : 0.0;
      double var19 = var13 > 1.0E-9 ? var0 / var13 : 0.0;
      double var21 = var13 > 1.0E-9 ? var2 / var13 : 0.0;
      double var23 = var13 > 1.0E-9 ? var4 / var13 : 1.0;
      corners(var0, var2, var4, var15 * var6, 0.0, var17 * var6, var21 * var17 * var8, (var23 * var15 - var19 * var17) * var8, -var21 * var15 * var8, var10);
   }

   public static void flat(double var0, double var2, double var4, double var6, double var8, double var10, double[] var12) {
      double var13 = Math.cos(var10);
      double var15 = Math.sin(var10);
      corners(var0, var2, var4, var13 * var6, 0.0, var15 * var6, -var15 * var8, 0.0, var13 * var8, var12);
   }

   static int faceLight(double var0, double var2, double var4, boolean var6) {
      double var7 = Math.hypot(var0, var4);
      int var9 = var7 + Math.abs(var2) > 1.0E-9 ? unit(var2 / (var7 + Math.abs(var2))) : 0;
      return (var7 > 1.0E-9 ? yaw(var4, -var0) : 0) | var9 << 16 | (var6 ? Integer.MIN_VALUE : 0);
   }

   static int flatLight(double var0, boolean var2) {
      return yaw(Math.cos(var0), Math.sin(var0)) | 1073741824 | (var2 ? Integer.MIN_VALUE : 0);
   }

   private static int yaw(double var0, double var2) {
      return unit(var2 / (Math.abs(var0) + Math.abs(var2))) | (var0 < 0.0 ? 32768 : 0);
   }

   private static int unit(double var0) {
      return (int)Math.round(var0 * 16383.0) & 32767;
   }

   private static void corners(
      double var0, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16, double[] var18
   ) {
      var18[0] = var0 - var6 - var12;
      var18[1] = var2 - var8 - var14;
      var18[2] = var4 - var10 - var16;
      var18[3] = var0 - var6 + var12;
      var18[4] = var2 - var8 + var14;
      var18[5] = var4 - var10 + var16;
      var18[6] = var0 + var6 + var12;
      var18[7] = var2 + var8 + var14;
      var18[8] = var4 + var10 + var16;
      var18[9] = var0 + var6 - var12;
      var18[10] = var2 + var8 - var14;
      var18[11] = var4 + var10 - var16;
   }
}
