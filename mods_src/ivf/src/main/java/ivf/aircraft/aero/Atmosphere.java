package ivf.aircraft.aero;

public final class Atmosphere {
   public static final double T0 = 288.15;
   public static final double P0 = 101325.0;
   public static final double RHO0 = 1.225;
   public static final double R = 287.05287;
   public static final double GAMMA = 1.4;
   public static final double LAPSE = 0.0065;
   public static final double TROPOPAUSE = 11000.0;
   public static final double G0 = 9.80665;
   private static final double EXPONENT = 5.255879812716677;
   private static final double T11 = 216.64999999999998;
   private static final double P11 = 101325.0 * Math.pow(0.7518653479090751, 5.255879812716677);

   private Atmosphere() {
   }

   public static double temperature(double h) {
      h = clamp(h);
      return h < 11000.0 ? 288.15 - 0.0065 * h : 216.64999999999998;
   }

   public static double pressure(double h) {
      h = clamp(h);
      return h < 11000.0
         ? 101325.0 * Math.pow((288.15 - 0.0065 * h) / 288.15, 5.255879812716677)
         : P11 * Math.exp(-9.80665 * (h - 11000.0) / 62190.00428549999);
   }

   public static double density(double h) {
      return pressure(h) / (287.05287 * temperature(h));
   }

   public static double speedOfSound(double h) {
      return Math.sqrt(401.874018 * temperature(h));
   }

   public static double viscosity(double h) {
      double t = temperature(h);
      return 1.458E-6 * t * Math.sqrt(t) / (t + 110.4);
   }

   private static double clamp(double h) {
      return Math.max(-500.0, Math.min(20000.0, h));
   }
}
