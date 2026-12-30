package com.flpv.inbound.client.fx.plume;

import org.jetbrains.annotations.Nullable;

public record Motor(
   String name,
   int nozzles,
   double exhaust,
   double fuel,
   double velocity,
   double temperature,
   double gamma,
   double molarMass,
   double exitRadius,
   @Nullable Smoke smoke,
   double smokeIndex,
   double monoxide,
   double hydrogen,
   double water,
   double heat,
   double efficiency
) {
   public static final double R = 8.31446;
   public static final double G0 = 9.80665;

   public double cp() {
      return this.gamma * 8.31446 / ((this.gamma - 1.0) * this.molarMass);
   }

   public double exitTemperature() {
      return Math.max(1.0, this.temperature - this.velocity * this.velocity / (2.0 * this.cp()));
   }

   public double exitArea() {
      return this.nozzles * Math.PI * this.exitRadius * this.exitRadius;
   }

   public double exitDensity() {
      return this.exhaust / (this.velocity * this.exitArea());
   }

   public double exitPressure() {
      return this.exitDensity() * 8.31446 / this.molarMass * this.exitTemperature();
   }

   public double chamberPressure() {
      return this.exitPressure() * Math.pow(this.temperature / this.exitTemperature(), this.gamma / (this.gamma - 1.0));
   }

   public double thrust() {
      return this.exhaust * this.velocity;
   }

   public double smokeFlow() {
      return this.smoke == null ? 0.0 : this.fuel * this.smokeIndex;
   }

   public double waterFlow() {
      return this.fuel * this.water;
   }

   public Motor throttled(double var1) {
      return new Motor(
         this.name,
         this.nozzles,
         this.exhaust * var1,
         this.fuel * var1,
         this.velocity,
         this.temperature,
         this.gamma,
         this.molarMass,
         this.exitRadius,
         this.smoke,
         this.smokeIndex,
         this.monoxide,
         this.hydrogen,
         this.water,
         this.heat,
         this.efficiency
      );
   }

   public double heatFlow() {
      return this.fuel * this.heat * (1.0 - this.efficiency);
   }

   public static double matchedRadius(int var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      double var13 = var7 * 8.31446 / ((var7 - 1.0) * var9);
      double var15 = var5 - var3 * var3 / (2.0 * var13);
      double var17 = var11 * var9 / (8.31446 * var15);
      return Math.sqrt(var1 / (var0 * var17 * var3 * Math.PI));
   }
}
