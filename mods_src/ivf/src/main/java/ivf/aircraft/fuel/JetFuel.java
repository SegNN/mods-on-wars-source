package ivf.aircraft.fuel;

public final class JetFuel {
   public static final double DENSITY = 0.78;

   private JetFuel() {
   }

   public static double kilograms(double litres) {
      return litres * 0.78;
   }

   public static double litres(double kilograms) {
      return kilograms / 0.78;
   }
}
