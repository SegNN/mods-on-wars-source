package com.flpv.inbound.guidance;

import com.flpv.inbound.strike.WeaponSpec;

public final class AltitudeHold {
   private double filter;

   public double filter() {
      return this.filter;
   }

   public void reset(double var1) {
      this.filter = var1;
   }

   public void hold(FlightController var1, double var2, double var4, double var6, WeaponSpec.Handling var8, WeaponSpec.Agility var9) {
      this.filter = this.filter + (var4 - this.filter) / 5.0;
      double var10 = Math.max(-var8.descentAngle(), Math.min(var8.climbAngle(), (this.filter - var2) * 1.2));
      var1.holdPitch(-var10, var6, var9.pitchRate(), var9.pitchAccel());
   }
}
