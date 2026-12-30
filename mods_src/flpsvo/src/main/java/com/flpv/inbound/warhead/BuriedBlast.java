package com.flpv.inbound.warhead;

import com.flpv.inbound.nuclear.model.CraterModel;

public record BuriedBlast(double tnt, double depth) {
   static final double CAVITY = 0.25;
   static final double CRUSH = 3.0;
   static final double FRACTURE = 2.0;
   static final double BREACH = 1.0;
   static final double CHIMNEY = 5.0;
   static final double ROCK_DENSITY = 2400.0;

   public static double collapseTnt(double var0) {
      double var2 = Math.cbrt(3.0 * var0 / (Math.PI * 4));
      return var0 * 2400.0 * 9.80665 * 5.0 * var2 / 4184000.0;
   }

   public double cube() {
      return Math.cbrt(this.tnt);
   }

   public double scaledDepth() {
      return this.depth / this.cube();
   }

   public boolean breaches() {
      return this.scaledDepth() < 1.0;
   }

   public double cavity() {
      return 0.25 * this.cube();
   }

   public double crush() {
      return 3.0 * this.cavity();
   }

   public double fracture() {
      return 2.0 * this.cube();
   }

   public double chimney() {
      return 5.0 * this.cavity();
   }

   public boolean subsides() {
      return !this.breaches() && this.depth <= this.chimney();
   }

   public double craterRadius(CraterModel.Soil var1) {
      if (!this.breaches()) {
         return 0.0;
      } else {
         double var2 = Math.max(0.0, this.scaledDepth()) / 1.0;
         return CraterModel.chargeRadius(this.tnt, var1) * (1.0 + 2.0 * var2) * (1.0 - var2 * var2);
      }
   }

   public double craterDepth(CraterModel.Soil var1) {
      return 0.5 * this.craterRadius(var1);
   }

   public double craterVolume(CraterModel.Soil var1) {
      double var2 = this.craterRadius(var1);
      return (Math.PI / 2) * var2 * var2 * this.craterDepth(var1);
   }

   public double airShare(double var1) {
      double var3 = this.cavity();
      double var5 = Math.min(1.0, var1 / ((Math.PI * 4) * var3 * var3));
      return this.breaches() ? Math.max(var5, 1.0 - Math.max(0.0, this.scaledDepth()) / 1.0) : var5;
   }

   public double airCharge(double var1) {
      return this.tnt * this.airShare(var1);
   }
}
