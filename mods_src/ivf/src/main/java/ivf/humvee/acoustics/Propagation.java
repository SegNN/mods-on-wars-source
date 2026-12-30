package ivf.humvee.acoustics;

import ivf.physics.math.Vec3;

public final class Propagation {
   public static final double C = 343.0;
   public static final double MIN_PITCH = 0.5;
   public static final double MAX_PITCH = 2.0;

   private Propagation() {
   }

   public static double doppler(Vec3 source, Vec3 listener, Vec3 toSource) {
      double vs = source.dot(toSource);
      double vl = listener.dot(toSource);
      double num = 343.0 + vl;
      double den = 343.0 + vs;
      return Math.abs(den) < 0.001 ? 2.0 : clamp(Math.abs(num / den), 0.5, 2.0);
   }

   public static double dopplerWeight(double distance, double near, double far) {
      return smooth(distance, near, far);
   }

   public static double occlusion(double solidMetres) {
      return solidMetres <= 0.0 ? 0.0 : 1.0 - Math.exp(-solidMetres / 0.5);
   }

   public static double bent(double detour) {
      return detour <= 0.0 ? 0.0 : 1.0 - Math.exp(-detour / 4.0);
   }

   public static double occludedGain(double occlusion) {
      return 1.0 - 0.68 * clamp(occlusion, 0.0, 1.0);
   }

   public static double occludedHigh(double occlusion) {
      return 1.0 - 0.88 * clamp(occlusion, 0.0, 1.0);
   }

   public static double groundGain(double sourceHeight, double listenerHeight, double distance, Propagation.Ground ground) {
      if (distance < 20.0) {
         return 1.0;
      } else {
         double grazing = 1.0 - smooth((Math.max(0.0, sourceHeight) + Math.max(0.0, listenerHeight)) / distance, 0.015, 0.12);
         double db = -7.0 * ground.absorption * grazing * smooth(distance, 20.0, 350.0);
         return Math.pow(10.0, db / 20.0);
      }
   }

   public static double groundHigh(double sourceHeight, double listenerHeight, double distance, Propagation.Ground ground) {
      double g = groundGain(sourceHeight, listenerHeight, distance, ground);
      return 1.0 - (1.0 - g) * 0.6;
   }

   public static double nightGain(double night, double distance) {
      return 1.0 + 0.45 * clamp(night, 0.0, 1.0) * smooth(distance, 150.0, 900.0);
   }

   public static double nightHigh(double night, double high) {
      return Math.min(1.0, high * (1.0 + 0.25 * clamp(night, 0.0, 1.0)));
   }

   public static double reverbSend(double distance, double reference) {
      double r = Math.max(1.0, reference);
      return clamp(0.35 * Math.sqrt(Math.max(0.0, distance) / r), 0.12, 1.0);
   }

   public static double smooth(double x, double from, double to) {
      double t = clamp((x - from) / (to - from), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   public static double clamp(double x, double lo, double hi) {
      return x < lo ? lo : (x > hi ? hi : x);
   }

   public static enum Ground {
      HARD(0.0),
      MIXED(0.45),
      SOFT(1.0),
      SNOW(1.6);

      final double absorption;

      private Ground(double absorption) {
         this.absorption = absorption;
      }
   }
}
