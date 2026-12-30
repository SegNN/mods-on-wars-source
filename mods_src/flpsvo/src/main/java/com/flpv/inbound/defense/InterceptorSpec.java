package com.flpv.inbound.defense;

import com.flpv.inbound.strike.Article;
import com.flpv.inbound.strike.FlightScale;
import com.flpv.inbound.strike.WeaponSpec;

public record InterceptorSpec(
   double radarRange,
   double engageRange,
   int railTicks,
   double elevation,
   double launchSpeed,
   int boostTicks,
   double gameBoostAccel,
   double gameMaxSpeed,
   double lateralG,
   int fuelTicks,
   double fuse,
   double noseLength,
   InterceptorSpec.Passport passport
) {
   static final InterceptorSpec.Passport M96 = new InterceptorSpec.Passport(
      420.0,
      5.65,
      0.24,
      1000.0,
      20.0,
      1000.0,
      120000.0,
      5.0,
      30000.0,
      new Article.Charge(10.0, 10.0, 14.0, 0.24),
      5.0,
      new Article.SolidMotor(35250.0, 2350.0, 11.0, 0.0),
      new Article.SolidMotor(7050.0, 2350.0, 13.5, 0.0)
   );
   public static final InterceptorSpec SAM = new InterceptorSpec(3000.0, 1500.0, 5, 90.0, 0.8, 30, 0.45, 14.0, 40.0, 300, 6.0, 2.0, M96);

   public double maxSpeed() {
      return this.maxSpeed(FlightScale.x());
   }

   public double maxSpeed(double var1) {
      return FlightScale.blend(this.gameMaxSpeed, this.passport.maxSpeed() / 20.0, var1);
   }

   public double boostAccel() {
      return this.boostAccel(FlightScale.x());
   }

   public double boostAccel(double var1) {
      return var1 == 0.0 ? this.gameBoostAccel : this.gameBoostAccel * (this.maxSpeed(var1) - this.launchSpeed) / (this.gameMaxSpeed - this.launchSpeed);
   }

   public double ceiling() {
      return 63.0 + this.passport.altitudeMax();
   }

   public double speed(double var1, int var3, double var4) {
      double var6 = this.boostAccel();
      double var8 = var3 <= this.boostTicks ? var6 : var6 * this.passport.sustain().thrust() / this.passport.boost().thrust();
      return WeaponSpec.Handling.speed(var1, this.maxSpeed(), var4, var8, 1.0);
   }

   public double turnLimit(double var1) {
      return Math.toDegrees(this.lateralG * 0.0245 / Math.max(var1, this.launchSpeed));
   }

   public record Passport(
      double launchMass,
      double length,
      double diameter,
      double maxSpeed,
      double lateralG,
      double rangeMin,
      double rangeMax,
      double altitudeMin,
      double altitudeMax,
      Article.Charge warhead,
      double fuse,
      Article.SolidMotor boost,
      Article.SolidMotor sustain
   ) {
   }
}
