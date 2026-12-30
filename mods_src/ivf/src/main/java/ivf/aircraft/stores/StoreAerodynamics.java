package ivf.aircraft.stores;

public final class StoreAerodynamics {
   public static final double SKIN_FRICTION = 0.0035;
   public static final double FIN_THICKNESS = 0.06;
   public static final double CARRIAGE_INTERFERENCE = 0.4;
   public static final double CROSSFLOW_ETA = 0.6;
   public static final double CROSSFLOW_CD = 1.2;

   private StoreAerodynamics() {
   }

   public static double zeroLiftDrag(double length, double diameter, double baseRatio, double finArea) {
      double ld = length / diameter;
      double forebody = 0.0035 * (3.0 * ld + 4.5 * Math.sqrt(1.0 / ld) + 21.0 / (ld * ld));
      double base = 0.029 * Math.pow(baseRatio, 3.0) / Math.sqrt(forebody);
      double fins = finArea * 0.0035 * 2.0 * 1.12 / frontalArea(diameter);
      return forebody + base + fins;
   }

   public static double carriedDrag(double length, double diameter, double baseRatio, double finArea) {
      return zeroLiftDrag(length, diameter, baseRatio, finArea) * 1.4;
   }

   public static double frontalArea(double diameter) {
      return Math.PI * diameter * diameter / 4.0;
   }

   public static double helmbold(double aspect) {
      return (Math.PI * 2) * aspect / (2.0 + Math.sqrt(aspect * aspect + 4.0));
   }

   public static double isaDensity(double altitude) {
      double h = Math.max(-500.0, altitude);
      return h <= 11000.0 ? 1.225 * Math.pow(1.0 - 2.25577E-5 * h, 4.255876) : 0.363918 * Math.exp(-(h - 11000.0) / 6341.62);
   }

   public static StoreAerodynamics.Air isa(double seaLevel) {
      return y -> isaDensity(y - seaLevel);
   }

   @FunctionalInterface
   public interface Air {
      double density(double var1);
   }
}
