package ivf.aircraft.helictl;

public interface HelicopterSpec {
   HelicopterSpec DEFAULT = () -> 2;

   int engineCount();

   default int pilotStation() {
      return 0;
   }

   default HelicopterAfcs.Gains afcs() {
      return HelicopterAfcs.DEFAULT;
   }

   default HelicopterLimits limits() {
      return HelicopterLimits.AH1Z;
   }

   default HelicopterSpec.Units units() {
      return HelicopterSpec.Units.IMPERIAL;
   }

   public static enum Units {
      METRIC,
      IMPERIAL;

      public double speed(double ms) {
         return this == METRIC ? ms * 3.6 : ms / 0.514444;
      }

      public double height(double m) {
         return this == METRIC ? m : m / 0.3048;
      }

      public double climb(double ms) {
         return this == METRIC ? ms : ms / 0.3048 * 60.0;
      }
   }
}
