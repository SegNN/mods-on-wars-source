package com.flpv.inbound.strike;

import org.jetbrains.annotations.Nullable;

public record Article(
   double dryMass,
   double launchMass,
   double length,
   double diameter,
   double span,
   double cda,
   @Nullable Article.Propulsion sustainer,
   @Nullable Article.SolidMotor booster,
   Article.Envelope real,
   @Nullable Article.Impact impact,
   @Nullable Article.Charge warhead,
   double fuelAtImpact,
   @Nullable Article.Penetrator penetrator
) {
   public static final double G = 9.80665;

   public double burnPath() {
      return this.booster != null && !(this.booster.jettison() > 0.0) ? this.real.cruise() * this.booster.burn() / 2.0 : 0.0;
   }

   public static double machFactor(double var0) {
      if (var0 < 0.8) {
         return 1.0;
      } else if (var0 < 1.05) {
         return 1.0 + 0.8 * (var0 - 0.8) / 0.25;
      } else {
         return var0 < 1.2 ? 1.8 : Math.max(1.1, 1.8 - 0.45 * (var0 - 1.2));
      }
   }

   public record Charge(double tnt, double explosive, double caseMass, double diameter) {
   }

   public record Envelope(double cruise, double dive, double altitude) {
   }

   public record Impact(double speed, double angle) {
   }

   public record Penetrator(double crh) {
   }

   public record Propeller(double power, double rpm, int blades, double efficiency, double fuelFlow) implements Article.Propulsion {
      public double thrust(double var1) {
         return this.efficiency * this.power / var1;
      }
   }

   public sealed interface Propulsion permits Article.Propeller, Article.Turbofan {
      double fuelFlow();
   }

   public record SolidMotor(double thrust, double exhaust, double burn, double jettison) {
      public double flow() {
         return this.thrust / this.exhaust;
      }

      public double propellant() {
         return this.flow() * this.burn;
      }

      public double impulse() {
         return this.thrust * this.burn;
      }
   }

   public record Turbofan(int count, double thrust, double airflow, double jet, double fuelFlow) implements Article.Propulsion {
   }
}
