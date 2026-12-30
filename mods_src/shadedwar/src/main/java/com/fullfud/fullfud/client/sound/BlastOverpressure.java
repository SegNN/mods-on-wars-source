package com.fullfud.fullfud.client.sound;

public final class BlastOverpressure {
   public static final double RINGING_KPA = 3.0;
   public static final double TOTAL_KPA = 100.0;
   private static final double NEAR_FIELD_Z = 0.4;
   public static final double SOLID_PASS = 0.5;
   public static final double THIN_PASS = 0.8;

   private BlastOverpressure() {
   }

   public static double peakKpa(float chargeKg, double distance) {
      if (Double.isFinite(distance) && Float.isFinite(chargeKg)) {
         double z = Math.max(0.4, Math.max(0.0, distance) / Math.cbrt(Math.max(0.1, (double)chargeKg)));
         return 1772.0 / (z * z * z) - 114.0 / (z * z) + 108.0 / z;
      } else {
         return 0.0;
      }
   }

   public static float strength(double kpa) {
      return !(kpa > 3.0) ? 0.0F : (float)Math.min(1.0, Math.log(kpa / 3.0) / Math.log(33.333333333333336));
   }

   public static float strength(float chargeKg, double distance, double pass) {
      return strength(peakKpa(chargeKg, distance) * Math.max(0.0, Math.min(1.0, pass)));
   }

   public static double wallPass(int solid, int thin) {
      return Math.pow(0.5, Math.max(0, solid)) * Math.pow(0.8, Math.max(0, thin));
   }

   public static double ringingRadius(float chargeKg) {
      double lo = 0.4;
      double hi = 200.0;

      for (int i = 0; i < 60; i++) {
         double mid = 0.5 * (lo + hi);
         if (1772.0 / (mid * mid * mid) - 114.0 / (mid * mid) + 108.0 / mid > 3.0) {
            lo = mid;
         } else {
            hi = mid;
         }
      }

      return lo * Math.cbrt(Math.max(0.1, (double)chargeKg));
   }
}
