package com.flpv.vehicledmg.model;

public final class EngineSpec {
   public double fullPowerAbove = 0.7;
   public double minPower = 0.35;
   public double stallBelow = 0.05;

   public EngineSpec() {
   }

   public EngineSpec(double var1, double var3, double var5) {
      this.fullPowerAbove = var1;
      this.minPower = var3;
      this.stallBelow = var5;
   }

   public EngineSpec copy() {
      return new EngineSpec(this.fullPowerAbove, this.minPower, this.stallBelow);
   }

   public double power(double var1) {
      if (var1 <= this.stallBelow) {
         return 0.0;
      } else if (var1 >= this.fullPowerAbove) {
         return 1.0;
      } else {
         double var3 = (var1 - this.stallBelow) / Math.max(1.0E-6, this.fullPowerAbove - this.stallBelow);
         return this.minPower + (1.0 - this.minPower) * var3;
      }
   }
}
