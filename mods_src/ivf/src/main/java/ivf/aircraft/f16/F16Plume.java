package ivf.aircraft.f16;

public final class F16Plume {
   public static final double EXIT_SHUT = 0.7;
   public static final double EXIT_OPEN = 1.0;
   public static final double NPR_STATIC = 3.7;
   public static final double NPR_MAX = 12.0;
   public static final double LENGTH_MIN = 2.5;
   public static final double LENGTH_MAX = 8.0;
   public static final int DIAMONDS_MIN = 3;
   public static final int DIAMONDS_MAX = 5;

   private F16Plume() {
   }

   public static int zone(double afterburner) {
      return afterburner <= 0.0 ? 0 : Math.min(5, 1 + (int)(afterburner * 5.0 - 1.0E-9));
   }

   public static double power(double spool) {
      return Math.max(0.0, Math.min(1.0, (spool - 0.68) / 0.31999999999999995));
   }

   public static double exitDiameter(double nozzle) {
      return (0.7 + 0.30000000000000004 * Math.max(0.0, Math.min(1.0, nozzle))) * 1.216931216931217;
   }

   public static double jetMach(double npr) {
      return Math.sqrt(Math.max(0.0, 5.0 * (Math.pow(Math.max(1.0, npr), 0.2857142857142857) - 1.0)));
   }

   public static double pressureRatio(double mach) {
      return Math.min(12.0, 3.7 * Math.pow(1.0 + 0.2 * mach * mach, 3.5));
   }

   public static double diamondSpacing(double diameter, double mach) {
      double mj = jetMach(pressureRatio(mach));
      return 1.31 * diameter * Math.sqrt(Math.max(0.05, mj * mj - 1.0));
   }

   public static double length(double afterburner, double diameter) {
      if (!(afterburner > 0.0)) {
         return 0.0;
      } else {
         double a = Math.min(1.0, afterburner);
         return diameter * (2.5 + 5.5 * Math.pow(a, 0.8));
      }
   }

   public static int diamonds(double afterburner) {
      return afterburner > 0.0 ? 3 + (int)Math.round(2.0 * Math.min(1.0, afterburner)) : 0;
   }

   public static double brightness(double afterburner) {
      return afterburner > 0.0 ? 0.35 + 0.65 * Math.min(1.0, afterburner) : 0.0;
   }

   public static double[] colour(double afterburner, double along) {
      double a = Math.max(0.0, Math.min(1.0, afterburner));
      double t = Math.max(0.0, Math.min(1.0, along));
      double[] lean = new double[]{0.38 + 0.25 * t, 0.42 - 0.12 * t, 1.0 - 0.25 * t};
      double[] full = new double[]{1.0, 0.86 - 0.42 * t, 0.55 - 0.45 * t};
      double k = Math.pow(a, 0.7);
      return new double[]{lean[0] + (full[0] - lean[0]) * k, lean[1] + (full[1] - lean[1]) * k, lean[2] + (full[2] - lean[2]) * k};
   }

   public static double[] diamondColour(double afterburner) {
      double k = Math.pow(Math.max(0.0, Math.min(1.0, afterburner)), 0.7);
      return new double[]{1.0, 0.55 + 0.4 * k, 0.45 + 0.3 * k};
   }

   public static double nozzleGlow(double spool, double afterburner) {
      double p = power(spool);
      return afterburner > 0.0 ? 0.55 + 0.45 * Math.min(1.0, afterburner) : 0.25 * p * p;
   }

   public static double hazeLength(double spool, double afterburner) {
      double p = power(spool);
      return 6.0 + 20.0 * p * p + 12.0 * Math.min(1.0, Math.max(0.0, afterburner));
   }
}
