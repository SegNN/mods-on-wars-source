package com.flpv.inbound.util;

public final class StandardAtmosphere {
   public static final double T0 = 288.15;
   public static final double P0 = 101325.0;
   static final double LAPSE = 0.0065;
   static final double EXPONENT = 5.25588;
   static final double TROPOPAUSE = 11000.0;
   static final double T11 = 216.65;
   static final double P11 = 22632.06;
   static final double SCALE11 = 6341.62;
   public static final double R_AIR = 287.053;
   static final double GAMMA = 1.4;

   private StandardAtmosphere() {
   }

   public static double temperature(double var0) {
      return var0 < 11000.0 ? 288.15 - 0.0065 * var0 : 216.65;
   }

   public static double pressure(double var0) {
      return var0 < 11000.0 ? 101325.0 * Math.pow(temperature(var0) / 288.15, 5.25588) : 22632.06 * Math.exp(-(Math.min(var0, 20000.0) - 11000.0) / 6341.62);
   }

   public static double density(double var0) {
      return pressure(var0) / (287.053 * temperature(var0));
   }

   public static double soundSpeed(double var0) {
      return Math.sqrt(401.8742 * temperature(var0));
   }
}
