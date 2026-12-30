package ivf.aircraft.helictl;

public final class HelicopterCautions {
   public static final int LOW_ROTOR = 1;
   public static final int HIGH_ROTOR = 2;
   public static final int VORTEX_RING = 4;
   public static final int TORQUE_LIMIT = 8;
   public static final int TGT_LIMIT = 16;
   public static final int ENGINE_OUT = 256;
   public static final int FIRE = 4096;
   public static final int TORQUE_HIGH = 65536;
   public static final int TGT_HIGH = 131072;
   public static final int FUEL_LOW = 262144;
   public static final int SCAS_OFF = 524288;
   public static final int ROTOR_BRAKE = 1048576;
   public static final int WARNINGS = 65311;

   private HelicopterCautions() {
   }

   public static int evaluate(HelicopterInstruments i, HelicopterLimits l) {
      int bits = 0;
      int n = i.engineCount();
      HelicopterControls c = i.controls();
      boolean air = !i.onGround();
      boolean anyRunning = i.enginesRunning() != 0;
      double maxLever = 0.0;
      double meanTorque = 0.0;
      if (c != null) {
         for (int e = 0; e < c.engineCount(); e++) {
            maxLever = Math.max(maxLever, (double)c.lever(e));
         }
      }

      if (i.rotorRpm() < l.rotorLow() && (air || anyRunning && c != null && maxLever >= 0.95)) {
         bits |= 1;
      }

      if (i.rotorRpm() > l.rotorHigh()) {
         bits |= 2;
      }

      for (int e = 0; e < n; e++) {
         boolean on = c == null || e >= c.engineCount() || c.engineOn(e);
         if (!i.running(e) && (air || on && !i.starting(e) && c != null)) {
            bits |= 256 << e;
         }

         if (i.fire(e)) {
            bits |= 4096 << e;
         }

         double q = i.torque(e);
         meanTorque += q / n;
         if (q > l.torqueTransient()) {
            bits |= 8;
         } else if (q > l.torqueContinuous()) {
            bits |= 65536;
         }

         double t = i.turbineTemp(e);
         if (t > l.tgtTransient()) {
            bits |= 16;
         } else if (t > l.tgtContinuous()) {
            bits |= 131072;
         }
      }

      if (air && i.indicatedAirspeed() < l.vrsAirspeed() && i.verticalSpeed() < -l.vrsDescent() && meanTorque > l.vrsTorque()) {
         bits |= 4;
      }

      if (i.fuel() < l.fuelLow()) {
         bits |= 262144;
      }

      if ((i.afcsEngaged() & 1) == 0) {
         bits |= 524288;
      }

      if (c != null && c.rotorBrake()) {
         bits |= 1048576;
      }

      return bits;
   }

   public static boolean warning(int bits) {
      return (bits & 65311) != 0;
   }
}
