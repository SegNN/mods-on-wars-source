package com.flpv.inbound.client.fx.plume;

public enum Smoke {
   ALUMINA(550.0, 0.99, 0.1),
   SALTS(2000.0, 0.95, 0.1),
   SOOT(10000.0, 0.25, 0.75),
   ICE(1600.0, 0.999, 0.0);

   public static final double ASYMMETRY = 0.7;
   public final double extinction;
   public final double albedo;
   public final double hotAbsorption;

   private Smoke(double var3, double var5, double var7) {
      this.extinction = var3;
      this.albedo = var5;
      this.hotAbsorption = var7;
   }

   public static double reflectance(double var0) {
      double var2 = Math.sqrt((1.0 - var0) / (1.0 - var0 * 0.7));
      return (1.0 - var2) / (1.0 + var2);
   }
}
