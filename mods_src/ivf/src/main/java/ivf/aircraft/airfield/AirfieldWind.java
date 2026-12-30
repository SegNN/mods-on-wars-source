package ivf.aircraft.airfield;

import ivf.physics.math.Vec3;

public final class AirfieldWind {
   public static final double[] DAY_SPEED = new double[]{2.5, 4.0, 6.0};
   public static final long DAY_BLEND = 1000L;
   public static final double GUST = 0.25;
   public static final double GUST_RAIN = 0.4;
   public static final double GUST_STORM = 0.45;
   public static final double RAIN_FACTOR = 1.3;
   public static final double STORM_FACTOR = 1.9;
   public static final double REFERENCE_HEIGHT = 10.0;
   public static final double SHEAR_EXPONENT = 0.14285714285714285;
   public static final double KNOT = 0.514444;
   public static final AirfieldWind.Sample CALM = new AirfieldWind.Sample(0.0, 0.0, 0.0, 0.0);

   private AirfieldWind() {
   }

   public static int dayIndex(long day) {
      long h = (day + 1L) * -7046029254386353131L;
      h ^= h >>> 29;
      h *= -4658895280553007687L;
      h ^= h >>> 32;
      return (int)Math.floorMod(h, 24L);
   }

   public static double[] dayWind(long day) {
      int w = dayIndex(day);
      double a = Math.toRadians(w % 8 * 45);
      double s = DAY_SPEED[w / 8 % 3];
      return new double[]{Math.sin(a) * s, Math.cos(a) * s};
   }

   public static AirfieldWind.Sample at(AirfieldWind.Conditions c, double x, double z, double height) {
      if (c.calm()) {
         return CALM;
      } else {
         long day = Math.floorDiv(c.dayTime(), 24000L);
         long into = Math.floorMod(c.dayTime(), 24000L);
         double[] w = dayWind(day);
         if (into < 1000L) {
            double[] before = dayWind(day - 1L);
            double s = smooth(into / 1000.0);
            w = new double[]{before[0] + (w[0] - before[0]) * s, before[1] + (w[1] - before[1]) * s};
         }

         double t = c.gameTime() / 20.0;
         double seed = 0.6180339887;
         double turn = Math.toRadians(17.0 * Math.sin((Math.PI * 2) * (t / 420.0 + seed)) + 8.0 * Math.sin((Math.PI * 2) * (t / 1380.0 + 2.0 * seed)));
         double strength = 1.0 + 0.17 * Math.sin((Math.PI * 2) * (t / 660.0 + 3.0 * seed)) + 0.08 * Math.sin((Math.PI * 2) * (t / 1010.0 + 5.0 * seed));
         double rain = clamp(c.rain());
         double storm = clamp(c.thunder());
         double weather = 1.0 + 0.30000000000000004 * rain + 0.5999999999999999 * storm * rain;
         double cos = Math.cos(turn);
         double sin = Math.sin(turn);
         double mx = (w[0] * cos + w[1] * sin) * strength * weather;
         double mz = (-w[0] * sin + w[1] * cos) * strength * weather;
         double mean = Math.hypot(mx, mz);
         if (mean < 1.0E-9) {
            return CALM;
         } else {
            double along = (x * mx + z * mz) / mean;
            double across = (-x * mz + z * mx) / mean;
            double tau = t - along / mean + across * 0.004;
            double g = gustWave(tau, seed);
            double swing = gustWave(tau * 1.13 + 37.0, seed + 0.37);
            double size = 0.25 + 0.15000000000000002 * rain + 0.04999999999999999 * storm * rain;
            double shear = Math.pow(Math.max(1.0, Math.min(300.0, height)) / 10.0, 0.14285714285714285);
            double speed = Math.max(0.0, mean * (1.0 + size * g)) * shear;
            double dir = Math.toRadians(12.0 * swing * Math.min(1.0, size / 0.25));
            double ux = mx / mean;
            double uz = mz / mean;
            double c2 = Math.cos(dir);
            double s2 = Math.sin(dir);
            return new AirfieldWind.Sample((ux * c2 + uz * s2) * speed, (-ux * s2 + uz * c2) * speed, mean * shear, g);
         }
      }
   }

   private static double gustWave(double t, double seed) {
      return 0.45 * Math.sin((Math.PI * 2) * (t / 21.0 + seed))
         + 0.3 * Math.sin((Math.PI * 2) * (t / 9.3 + 3.1 * seed) + 1.3)
         + 0.17 * Math.sin((Math.PI * 2) * (t / 5.1 + 7.7 * seed) + 0.4)
         + 0.12 * Math.sin((Math.PI * 2) * (t / 3.5 + 11.3 * seed) + 2.2);
   }

   public static Vec3 forAirframe(AirfieldWind.Sample wind, double airspeedScale) {
      return new Vec3(wind.x() / airspeedScale, 0.0, wind.z() / airspeedScale);
   }

   private static double smooth(double s) {
      s = clamp(s);
      return s * s * (3.0 - 2.0 * s);
   }

   private static double clamp(double v) {
      return Math.max(0.0, Math.min(1.0, v));
   }

   public record Conditions(long dayTime, long gameTime, double rain, double thunder, boolean calm) {
      public static AirfieldWind.Conditions still() {
         return new AirfieldWind.Conditions(0L, 0L, 0.0, 0.0, true);
      }
   }

   public record Sample(double x, double z, double meanSpeed, double gust) {
      public double speed() {
         return Math.hypot(this.x, this.z);
      }

      public double knots() {
         return this.speed() / 0.514444;
      }

      public double fromDegrees() {
         if (this.speed() < 1.0E-9) {
            return 0.0;
         } else {
            double to = Math.toDegrees(Math.atan2(this.x, -this.z));
            return ((to + 180.0) % 360.0 + 360.0) % 360.0;
         }
      }

      public Vec3 vector() {
         return new Vec3(this.x, 0.0, this.z);
      }
   }
}
