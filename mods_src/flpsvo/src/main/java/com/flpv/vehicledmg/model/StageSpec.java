package com.flpv.vehicledmg.model;

public final class StageSpec {
   public double damagedBelow = 0.6;
   public double criticalBelow = 0.3;
   public double fireBelow = 0.12;
   public double damagedPower = 0.92;
   public double criticalPower = 0.65;

   public StageSpec() {
   }

   public StageSpec(double var1, double var3, double var5) {
      this.damagedBelow = var1;
      this.criticalBelow = var3;
      this.fireBelow = var5;
   }

   public StageSpec copy() {
      StageSpec var1 = new StageSpec(this.damagedBelow, this.criticalBelow, this.fireBelow);
      var1.damagedPower = this.damagedPower;
      var1.criticalPower = this.criticalPower;
      return var1;
   }

   public HealthStage stage(double var1, boolean var3) {
      if (var3 || var1 <= 0.0) {
         return HealthStage.DESTROYED;
      } else if (var1 < this.criticalBelow) {
         return HealthStage.CRITICAL;
      } else {
         return var1 < this.damagedBelow ? HealthStage.DAMAGED : HealthStage.NORMAL;
      }
   }

   public double smokeIntensity(double var1, boolean var3) {
      if (var3 || var1 <= 0.0) {
         return 1.0;
      } else if (!(var1 >= this.criticalBelow) && !(this.criticalBelow <= 0.0)) {
         double var4 = 1.0 - var1 / this.criticalBelow;
         return Math.min(1.0, 0.25 + 0.75 * var4);
      } else {
         return 0.0;
      }
   }

   public double fireIntensity(double var1, boolean var3) {
      if (var3 || var1 <= 0.0) {
         return 1.0;
      } else {
         return !(var1 >= this.fireBelow) && !(this.fireBelow <= 0.0) ? Math.min(1.0, 0.3 + 0.7 * (1.0 - var1 / this.fireBelow)) : 0.0;
      }
   }

   public double darkening(double var1, boolean var3) {
      if (var3 || var1 <= 0.0) {
         return 1.0;
      } else if (var1 >= this.damagedBelow) {
         return 0.0;
      } else if (var1 >= this.criticalBelow) {
         double var6 = (this.damagedBelow - var1) / Math.max(1.0E-6, this.damagedBelow - this.criticalBelow);
         return 0.15 + 0.25 * var6;
      } else {
         double var4 = 1.0 - var1 / Math.max(1.0E-6, this.criticalBelow);
         return 0.4 + 0.45 * var4;
      }
   }

   public double stagePower(HealthStage var1) {
      switch (var1) {
         case DAMAGED:
            return this.damagedPower;
         case CRITICAL:
            return this.criticalPower;
         case DESTROYED:
            return 0.0;
         default:
            return 1.0;
      }
   }
}
