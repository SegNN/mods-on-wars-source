package com.flpv.inbound.nuclear.model;

public final class PromptRadiationModel {
   public static final double LAMBDA = 330.0;
   public static final double K = 1.52E9;
   public static final double REM_PER_GY = 100.0;
   public static final double HALF_PROMPT = 320.0;
   public static final double HALF_FALLOUT = 130.0;

   private PromptRadiationModel() {
   }

   public static double doseRem(double var0, double var2) {
      double var4 = Math.max(var0, 1.0);
      return 1.52E9 * var2 * Math.exp(-var4 / 330.0) / (var4 * var4);
   }

   public static double transmission(double var0, double var2) {
      return Math.pow(0.5, var0 / var2);
   }
}
