package com.fullfud.fullfud.common.entity;

/** Interpolate between Minecraft poses over many frames instead of switching in one tick. */
final class FlightPose {
   static final double FADE_BLOCKS = 960.0;

   static double blend(double remaining, double span) {
      double t = Math.min(1.0, Math.max(0.0, (span - remaining) / (span * 0.55)));
      return t * t * (3.0 - 2.0 * t);
   }

   static float pitch(double rise, double drop, double remaining, boolean transition) {
      double level = Math.max(-6.0, Math.min(6.0, -rise * 0.32));
      double down = Math.max(-6.0, Math.min(17.0, Math.toDegrees(Math.atan2(drop, Math.max(1.0, remaining)))));
      double t = transition ? blend(remaining, FADE_BLOCKS) : 0.0;
      return (float)(level + (down - level) * t);
   }

   static float rate(float previous, float error, float max) {
      float wanted = Math.max(-max, Math.min(max, error * 0.16F));
      return previous + Math.max(-0.035F, Math.min(0.035F, wanted - previous));
   }
}
