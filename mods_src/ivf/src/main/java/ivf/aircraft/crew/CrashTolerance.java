package ivf.aircraft.crew;

public final class CrashTolerance {
   public static final double FATAL_SPINE = 40.0;
   public static final double FATAL_LATERAL = 40.0;
   public static final double FATAL_LONGITUDINAL = 80.0;
   public static final double INJURY_ONSET = 0.4;
   public static final double CRUSH_DELTA_V = 35.0;
   public static final double AIRFRAME_PULSE = 15.0;
   public static final double DISINTEGRATION_DELTA_V = 35.0;
   public static final double WRECK_IMPACT_ONSET = 3.0;
   public static final double WRECK_IMPACT_FATAL = 8.0;

   private CrashTolerance() {
   }

   public static double injury(double x, double y, double z) {
      double a = x / 40.0;
      double b = y / 40.0;
      double c = z / 80.0;
      return Math.sqrt(a * a + b * b + c * c);
   }

   public static double injury(SeatLoads.Sample s) {
      return s.valid() ? injury(s.pulseX(), s.pulseY(), s.pulseZ()) : 0.0;
   }

   public static double harm(SeatLoads.Sample s) {
      if (!s.valid()) {
         return 0.0;
      } else {
         return s.deltaV() >= 35.0 ? 1.0 : Math.max(0.0, Math.min(1.0, (injury(s) - 0.4) / 0.6));
      }
   }

   public static double wreckImpactHarm(double equivalentNormalSpeed) {
      if (!(equivalentNormalSpeed > 3.0)) {
         return 0.0;
      } else {
         double onset = 9.0;
         double fatal = 64.0;
         return Math.min(1.0, (equivalentNormalSpeed * equivalentNormalSpeed - onset) / (fatal - onset));
      }
   }

   public static boolean destroys(SeatLoads.Sample s) {
      return s.valid() && (s.pulse() >= 15.0 || s.deltaV() >= 35.0);
   }

   public static boolean disintegrates(SeatLoads.Sample s) {
      return s.valid() && s.deltaV() >= 35.0;
   }
}
