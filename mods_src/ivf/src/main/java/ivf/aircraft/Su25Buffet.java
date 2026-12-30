package ivf.aircraft;

import ivf.aircraft.aero.Atmosphere;
import ivf.aircraft.stores.StoreRack;
import ivf.aircraft.stores.StoreType;

public final class Su25Buffet {
   public static final double DIVERGENCE_MACH = 0.7966;
   public static final double ONSET_MARGIN = 0.03;
   public static final double SPAN = 0.09;
   public static final double START = 0.7;
   public static final double STORE_SHIFT = 6.5;
   public static final double STORE_SHIFT_MAX = 0.08;
   public static final double LIFT_SHIFT = 0.1;
   public static final double BRAKE_FULL = 55.0;
   public static final double BRAKE_LEVEL = 0.3;
   public static final double Q_REFERENCE = 0.6125 * Math.pow(272.2352, 2.0);
   public static final double Q_EXPONENT = 0.75;
   private static final double WING_AREA = 33.7;
   private static final double MASS = 12500.0;
   public static final double STALL_ALPHA = 15.0;
   public static final double STALL_FLAPS_GAIN = 3.0;
   public static final double STALL_LEAD = 3.0;
   public static final double STALL_SPAN = 4.0;
   public static final double STALL_LEVEL = 0.8;
   public static final double FLOW_FROM = 15.0;
   public static final double FLOW_TO = 35.0;
   public static final double FLAPS_FULL = 40.0;
   public static final double SLATS_FULL = 12.0;
   private static final double NEGATIVE_SHIFT = 6.0;
   public static final double ENGINE_OUT_LEVEL = 0.08;
   public static final double ENGINE_BURN_LEVEL = 0.3;
   public static final double PART_LEVEL = 0.35;
   public static final double CANNON_RECOIL = 0.5;
   public static final double POD_RECOIL = 0.2;
   public static final double ROCKET_KICK = 0.12;
   public static final double RECOIL_PITCH = 0.9;
   public static final double RECOIL_YAW = 0.5;
   public static final double RECOIL_ROLL = 0.3;
   private static final double[] RECOIL_PITCH_HZ = new double[]{29.3, 41.7, 53.1};
   private static final double[] RECOIL_YAW_HZ = new double[]{31.9, 44.3, 57.7};
   private static final double[] RECOIL_ROLL_HZ = new double[]{27.1, 38.9, 49.3};
   private static final double[] RECOIL_WEIGHT = new double[]{0.5, 0.3, 0.2};
   public static final double PITCH = 0.6;
   public static final double YAW = 0.35;
   public static final double ROLL = 0.25;
   private static final double[] PITCH_HZ = new double[]{7.3, 11.1, 14.9, 19.7};
   private static final double[] YAW_HZ = new double[]{6.1, 9.7, 13.3, 17.9};
   private static final double[] ROLL_HZ = new double[]{8.3, 12.7, 16.1, 21.1};
   private static final double[] WEIGHT = new double[]{0.4, 0.3, 0.2, 0.1};

   private Su25Buffet() {
   }

   public static double mach(double eas, double altitude) {
      double sigma = Atmosphere.density(altitude) / 1.225;
      return eas / Math.sqrt(sigma) / Atmosphere.speedOfSound(altitude);
   }

   public static double lift(double eas, double n) {
      double q = 0.6125 * eas * eas;
      return q < 1.0 ? 0.0 : Math.max(0.0, n) * 12500.0 * 9.80665 / (q * 33.7);
   }

   public static double drag(StoreType store) {
      return store.carriedDragCoefficient() * store.frontalArea() + StoreRack.launcherDragArea(store);
   }

   public static double onset(double cl, double storeDrag) {
      double stores = Math.min(0.08, 6.5 * Math.max(0.0, storeDrag) / 33.7);
      return 0.7666 - 0.1 * Math.min(cl, 1.2) - stores;
   }

   public static double pressure(double eas) {
      double q = 0.6125 * eas * eas;
      return Math.min(1.5, Math.pow(q / Q_REFERENCE, 0.75));
   }

   public static double machLevel(double eas, double altitude, double n, double storeDrag) {
      double past = (mach(eas, altitude) - onset(lift(eas, n), storeDrag)) / 0.09;
      return past <= 0.0 ? 0.0 : Math.min(1.0, Math.pow(Math.min(1.0, past), 0.7) * pressure(eas));
   }

   public static double brakeLevel(double eas, double airbrakeDegrees) {
      return 0.3 * Math.max(0.0, Math.min(1.0, airbrakeDegrees / 55.0)) * pressure(eas);
   }

   public static double level(double eas, double altitude, double n, double airbrakeDegrees, double storeDrag) {
      double a = machLevel(eas, altitude, n, storeDrag);
      double b = brakeLevel(eas, airbrakeDegrees);
      return Math.min(1.0, Math.sqrt(a * a + b * b));
   }

   public static double configuration(double flapsDegrees, double slatDegrees) {
      return Math.max(0.0, Math.min(1.0, Math.max(flapsDegrees / 40.0, slatDegrees / 12.0)));
   }

   public static double stallAngle(double configuration) {
      return 15.0 + 3.0 * Math.max(0.0, Math.min(1.0, configuration));
   }

   public static double stallLevel(double alphaDegrees, double configuration, double eas) {
      double flow = Math.max(0.0, Math.min(1.0, (eas - 15.0) / 20.0));
      if (flow <= 0.0) {
         return 0.0;
      } else {
         double a = alphaDegrees >= 0.0 ? alphaDegrees : -alphaDegrees - 6.0;
         double x = (a - (stallAngle(configuration) - 3.0)) / 4.0;
         if (x <= 0.0) {
            return 0.0;
         } else {
            x = Math.min(1.0, x);
            return 0.8 * x * x * (3.0 - 2.0 * x) * (0.75 + 0.25 * Math.min(1.0, 2.0 * pressure(eas))) * flow * flow * (3.0 - 2.0 * flow);
         }
      }
   }

   public static double damageLevel(int enginesOut, int enginesBurning, int partsLost, double eas) {
      double engines = Math.min(1.0, Math.max(0, enginesOut) * 0.08 + Math.max(0, enginesBurning) * 0.3);
      double parts = partsLost <= 0 ? 0.0 : Math.min(1.0, 0.35 * Math.pow(partsLost, 0.7)) * Math.sqrt(pressure(eas));
      return combine(engines, parts);
   }

   public static double combine(double... levels) {
      double sum = 0.0;

      for (double l : levels) {
         sum += l * l;
      }

      return Math.min(1.0, Math.sqrt(sum));
   }

   public static Su25Buffet.Angles recoil(double seconds, double level) {
      return level <= 0.0
         ? new Su25Buffet.Angles(0.0, 0.0, 0.0)
         : new Su25Buffet.Angles(
            0.9 * level * sum(RECOIL_PITCH_HZ, RECOIL_WEIGHT, seconds, 0.7),
            0.5 * level * sum(RECOIL_YAW_HZ, RECOIL_WEIGHT, seconds, 2.1),
            0.3 * level * sum(RECOIL_ROLL_HZ, RECOIL_WEIGHT, seconds, 4.3)
         );
   }

   public static Su25Buffet.Angles shake(double seconds, double level) {
      if (level <= 0.0) {
         return new Su25Buffet.Angles(0.0, 0.0, 0.0);
      } else {
         double gust = 0.775 + 0.225 * (Math.sin(seconds * 2.0 * Math.PI * 0.37 + 1.3) * 0.6 + Math.sin(seconds * 2.0 * Math.PI * 0.91 + 0.4) * 0.4);
         return new Su25Buffet.Angles(
            0.6 * level * gust * sum(PITCH_HZ, WEIGHT, seconds, 0.0),
            0.35 * level * gust * sum(YAW_HZ, WEIGHT, seconds, 1.7),
            0.25 * level * gust * sum(ROLL_HZ, WEIGHT, seconds, 3.1)
         );
      }
   }

   private static double sum(double[] hz, double[] weight, double seconds, double phase) {
      double s = 0.0;

      for (int i = 0; i < hz.length; i++) {
         s += weight[i] * Math.sin(seconds * 2.0 * Math.PI * hz[i] + phase * (i + 1));
      }

      return s;
   }

   public record Angles(double pitch, double yaw, double roll) {
   }
}
