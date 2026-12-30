package com.flpv.inbound.client.nuclear;

public final class PallLight {
   static final double DUST_G = 0.6;
   static final double MIST_G = 0.85;
   static final double SOOT_G = 0.5;
   static final double LAND = 0.2;
   static final double SEA = 0.06;
   static final double SKY = 0.5;
   static final double GAMMA = 2.2;
   static final double BEAM_BAND = 0.05;
   static final double CROSS = 0.15;

   private PallLight() {
   }

   static double linear(double var0) {
      return Math.pow(Math.max(var0, 0.0), 2.2);
   }

   static double display(double var0) {
      return Math.pow(Math.max(var0, 0.0), 0.45454545454545453);
   }

   static void screen(double[] var0, float[] var1) {
      double var2 = 0.2126 * var0[0] + 0.7152 * var0[1] + 0.0722 * var0[2];
      double var4 = 0.15 * Math.max(var2 - 1.0, 0.0);
      double[] var6 = new double[3];

      for (int var7 = 0; var7 < 3; var7++) {
         var6[var7] = display(var0[var7] + var4);
      }

      double var12 = Math.max(var6[0], Math.max(var6[1], var6[2]));
      double var9 = var12 <= 0.6 ? 1.0 : (0.6 + 0.4 * (1.0 - Math.exp(-(var12 - 0.6) / 0.4))) / var12;

      for (int var11 = 0; var11 < 3; var11++) {
         var1[var11] = (float)Math.min(1.0, var6[var11] * var9);
      }
   }

   static double lift(double var0, double var2) {
      return linear(var0 + var2) - linear(var0);
   }

   static double flame(double var0, double var2, double var4) {
      return Math.min(lift(var0, var2), linear(var4));
   }

   static double truncated(double var0) {
      return var0 / (1.0 + var0);
   }

   static double albedo(double var0, double var2) {
      double var4 = (1.0 - var0) / (1.0 + var0);
      double var6 = 0.75 * var4 * var4;
      return (1.0 - var6) / (1.0 - var2 * var6);
   }

   static double k(double var0, double var2) {
      return Math.sqrt(Math.max(3.0 * (1.0 - var0) * (1.0 - var0 * var2), 1.0E-6));
   }

   static double reflectance(double var0, double var2) {
      double var4 = 2.0 * k(var0, var2) / (3.0 * (1.0 - var0 * var2));
      return (1.0 - var4) / (1.0 + var4);
   }

   static double beamMu(double var0, double var2) {
      double var4 = var0 * var0 * var2 * var2 - 1.0;
      return Math.abs(var4) >= 0.05 ? var2 : Math.sqrt(var4 < 0.0 ? 0.95 : 1.05) / var0;
   }

   static double diffuse(
      double var0,
      double var2,
      double var4,
      double var6,
      double var8,
      double var10,
      double var12,
      double var14,
      double var16,
      double var18,
      double var20,
      double var22
   ) {
      double var24 = 1.0 - var0 * var2;
      double var26 = k(var0, var2);
      double var28 = 0.6666666666666666 * var26 / var24;
      double var30 = Math.exp(-var26 * var6);
      double var32 = beamMu(var26, var10);
      double var34 = beamMu(var26, var14);
      double var36 = 0.75 * var0 * var32 * var32 * var12 * (1.0 + var2 * (1.0 - var0)) / (var26 * var26 * var32 * var32 - 1.0);
      double var38 = 0.75 * var0 * var32 * var12 - 3.0 * var32 * (1.0 - var0) * var36;
      double var40 = 0.75 * var0 * var34 * var34 * var16 * (1.0 + var2 * (1.0 - var0)) / (var26 * var26 * var34 * var34 - 1.0);
      double var42 = 0.75 * var0 * var34 * var16 - 3.0 * var34 * (1.0 - var0) * var40;
      double var44 = Math.exp(-var6 / var32);
      double var46 = Math.exp(-var6 / var34);
      double var48 = var18 - var36 - var40 + 0.6666666666666666 * (var38 + var42);
      double var50 = var20
         + var8 * (var32 * var12 * var44 + var34 * var16 * var46)
         - ((1.0 - var8) * var36 + 0.6666666666666666 * (1.0 + var8) * var38) * var44
         - ((1.0 - var8) * var40 + 0.6666666666666666 * (1.0 + var8) * var42) * var46;
      double var52 = 1.0 + var28;
      double var54 = var30 * (1.0 - var28);
      double var56 = var30 * (1.0 - var8 - (1.0 + var8) * var28);
      double var58 = 1.0 - var8 + (1.0 + var8) * var28;
      double var60 = var52 * var58 - var54 * var56;
      double var62 = (var48 * var58 - var54 * var50) / var60;
      double var64 = (var52 * var50 - var56 * var48) / var60;
      double var66 = Math.exp(-var26 * var4);
      double var68 = Math.exp(-var26 * (var6 - var4));
      double var70 = Math.exp(-var4 / var32);
      double var72 = Math.exp(-var4 / var34);
      double var74 = var62 * var66 + var64 * var68 + var36 * var70 + var40 * var72;
      double var76 = var26 / var24 * (var64 * var68 - var62 * var66) + var38 * var70 + var42 * var72;
      return var74 + var22 * var76;
   }

   static double thin(double var0, double var2, double var4, double var6, double var8) {
      return var0 * (0.25 * var2 + 0.5 * var4 + 0.5 * var8 * (var6 * var2 + var4));
   }
}
