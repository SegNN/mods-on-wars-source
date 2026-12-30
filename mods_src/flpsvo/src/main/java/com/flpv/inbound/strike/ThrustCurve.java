package com.flpv.inbound.strike;

import com.flpv.inbound.entity.FlightPhase;

public record ThrustCurve(double rise, double burn, double tail) {
   public static final double RISE = 6.0;
   public static final double EXPONENT = 0.35;
   public static final double TAIL_SHARE = 0.05;

   public static ThrustCurve of(WeaponSpec.LaunchProfile var0, Article.SolidMotor var1) {
      return new ThrustCurve(6.0, var0.boostTicks(), Math.min(0.05 * var1.burn() * 20.0, var0.boostTicks() / 2.0));
   }

   public static double ignition(double var0) {
      return Math.min(1.0, Math.max(var0, 0.5) / 6.0);
   }

   public double share(FlightPhase var1, double var2) {
      if (var1 == FlightPhase.IGNITION) {
         return Math.min(1.0, Math.max(var2, 0.5) / this.rise);
      } else if (var1 != FlightPhase.BOOST) {
         return 0.0;
      } else {
         double var4 = this.burn - var2;
         if (var4 >= this.tail) {
            return 1.0;
         } else {
            return var4 <= 0.0 ? 0.0 : Math.pow(var4 / this.tail, 1.5384615384615383);
         }
      }
   }
}
