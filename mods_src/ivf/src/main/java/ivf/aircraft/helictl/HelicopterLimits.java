package ivf.aircraft.helictl;

public record HelicopterLimits(
   double rotorLow,
   double rotorHigh,
   double torqueContinuous,
   double torqueTransient,
   double tgtContinuous,
   double tgtTransient,
   double fuelLow,
   double vrsDescent,
   double vrsAirspeed,
   double vrsTorque,
   double radarMax
) {
   public static final HelicopterLimits AH1Z = new HelicopterLimits(95.0, 110.0, 100.0, 120.0, 850.0, 900.0, 180.0, 4.0, 12.0, 20.0, 1500.0);
}
