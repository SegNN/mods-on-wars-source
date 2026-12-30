package com.fullfud.fullfud.core;

public final class ShahedLinkQuality {
   public static final double MAX_DISTANCE_BLOCKS = 10000.0;

   private ShahedLinkQuality() {
   }

   public static boolean isSignalLost(double distance) {
      return isSignalLost(distance, 10000.0);
   }

   public static boolean isSignalLost(double distance, double maxDistance) {
      double limit = Double.isFinite(maxDistance) && maxDistance > 0.0 ? Math.min(10000.0, maxDistance) : 10000.0;
      return !Double.isFinite(distance) || distance < 0.0 || distance > limit;
   }

   public static float distanceDegradation(double distance) {
      return distanceDegradation(distance, 10000.0);
   }

   public static float distanceDegradation(double distance, double maxDistance) {
      if (!Double.isFinite(distance)) {
         return 1.0F;
      } else if (distance <= 0.0) {
         return 0.0F;
      } else {
         double range = Double.isFinite(maxDistance) && maxDistance > 0.0 ? maxDistance : 10000.0;
         double weakLink = Math.max(0.0, Math.min(1.0, (distance / range - 0.45) / 0.55));
         return (float)(weakLink * weakLink * (3.0 - 2.0 * weakLink));
      }
   }
}
