package ivf.aircraft.heli;

import java.util.Objects;

public record HelicopterControls(
   double collective,
   double cyclicPitch,
   double cyclicRoll,
   double pedals,
   EngineLever lever1,
   EngineLever lever2,
   double throttle1,
   double throttle2,
   boolean governor,
   double rotorBrake
) {
   public static final HelicopterControls PARKED = new HelicopterControls(0.0, 0.0, 0.0, 0.0, EngineLever.OFF, EngineLever.OFF, 1.0, 1.0, true, 1.0);
   public static final HelicopterControls FLYING = new HelicopterControls(0.0, 0.0, 0.0, 0.0, EngineLever.FLY, EngineLever.FLY, 1.0, 1.0, true, 0.0);

   public HelicopterControls(
      double collective,
      double cyclicPitch,
      double cyclicRoll,
      double pedals,
      EngineLever lever1,
      EngineLever lever2,
      double throttle1,
      double throttle2,
      boolean governor,
      double rotorBrake
   ) {
      Objects.requireNonNull(lever1);
      Objects.requireNonNull(lever2);
      if (collective >= 0.0
         && collective <= 1.0
         && Math.abs(cyclicPitch) <= 1.0
         && Math.abs(cyclicRoll) <= 1.0
         && Math.abs(pedals) <= 1.0
         && throttle1 >= 0.0
         && throttle1 <= 1.0
         && throttle2 >= 0.0
         && throttle2 <= 1.0
         && rotorBrake >= 0.0
         && rotorBrake <= 1.0) {
         this.collective = collective;
         this.cyclicPitch = cyclicPitch;
         this.cyclicRoll = cyclicRoll;
         this.pedals = pedals;
         this.lever1 = lever1;
         this.lever2 = lever2;
         this.throttle1 = throttle1;
         this.throttle2 = throttle2;
         this.governor = governor;
         this.rotorBrake = rotorBrake;
      } else {
         throw new IllegalArgumentException("helicopter control out of range");
      }
   }

   public EngineLever lever(int engine) {
      return engine == 0 ? this.lever1 : this.lever2;
   }

   public double throttle(int engine) {
      return engine == 0 ? this.throttle1 : this.throttle2;
   }

   public HelicopterControls withStick(double collective, double cyclicPitch, double cyclicRoll, double pedals) {
      return new HelicopterControls(
         clamp01(collective),
         clamp1(cyclicPitch),
         clamp1(cyclicRoll),
         clamp1(pedals),
         this.lever1,
         this.lever2,
         this.throttle1,
         this.throttle2,
         this.governor,
         this.rotorBrake
      );
   }

   public HelicopterControls withLevers(EngineLever first, EngineLever second) {
      return new HelicopterControls(
         this.collective, this.cyclicPitch, this.cyclicRoll, this.pedals, first, second, this.throttle1, this.throttle2, this.governor, this.rotorBrake
      );
   }

   public HelicopterControls withGovernor(boolean on, double throttle1, double throttle2) {
      return new HelicopterControls(
         this.collective, this.cyclicPitch, this.cyclicRoll, this.pedals, this.lever1, this.lever2, throttle1, throttle2, on, this.rotorBrake
      );
   }

   public HelicopterControls withRotorBrake(double brake) {
      return new HelicopterControls(
         this.collective, this.cyclicPitch, this.cyclicRoll, this.pedals, this.lever1, this.lever2, this.throttle1, this.throttle2, this.governor, brake
      );
   }

   private static double clamp01(double x) {
      return Math.max(0.0, Math.min(1.0, x));
   }

   private static double clamp1(double x) {
      return Math.max(-1.0, Math.min(1.0, x));
   }
}
