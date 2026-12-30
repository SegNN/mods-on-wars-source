package com.flpv.inbound.nuclear.model;

public record FuelPool(double kg, double radius, double seconds, double watts, FuelPool.Fuel fuel) {
   public static final double THIN_LAYER = 0.2;
   static final double FADE = 0.2;
   public static final FuelPool NONE = new FuelPool(0.0, 0.0, 0.0, 0.0, FuelPool.Fuel.NONE);

   public static FuelPool of(FuelPool.Fuel var0, double var1, double var3) {
      double var5 = 0.25 * Math.max(0.0, var1);
      double var7 = CraterModel.chargeRadius(var3, CraterModel.Soil.DRY);
      double var9 = 0.2 * var0.poolBurn * Math.PI * var7 * var7;
      return !(var5 <= 0.0) && !(var9 <= 0.0) ? new FuelPool(var5, var7, var5 / var9, var9 * var0.heatJPerKg, var0) : NONE;
   }

   public double area() {
      return Math.PI * this.radius * this.radius;
   }

   public double share(double var1) {
      if (!(this.seconds <= 0.0) && !(var1 < 0.0) && !(var1 >= this.seconds)) {
         double var3 = (this.seconds - var1) / (0.2 * this.seconds);
         return var3 >= 1.0 ? 1.0 : var3 * var3 * (3.0 - 2.0 * var3);
      } else {
         return 0.0;
      }
   }

   public double flame() {
      return this.watts <= 0.0 ? 0.0 : Math.max(0.5, 0.235 * Math.pow(this.watts / 1000.0, 0.4) - 2.04 * this.radius);
   }

   public int cells() {
      return this.seconds <= 0.0 ? 0 : (int)Math.max(1L, Math.round(this.area()));
   }

   public FuelPool spread(int var1, int var2) {
      if (!(this.seconds <= 0.0) && var1 > 0 && var1 < var2) {
         double var3 = (double)var1 / var2;
         return new FuelPool(this.kg, this.radius * Math.sqrt(var3), this.seconds / var3, this.watts * var3, this.fuel);
      } else {
         return this;
      }
   }

   public double cellSeconds(int var1, int var2) {
      if (!(this.seconds <= 0.0) && var2 > 0 && var1 < var2) {
         double var3 = Math.max(0.0, (double)var1 / var2);
         if (var3 <= 0.0) {
            return this.seconds;
         } else {
            double var5 = 0.5 - Math.sin(Math.asin(1.0 - 2.0 * var3) / 3.0);
            return this.seconds - 0.2 * this.seconds * var5;
         }
      } else {
         return 0.0;
      }
   }

   public static enum Fuel {
      NONE(0.0, 0.0, 0.0),
      PETROL(4.34E7, 0.04, 0.055),
      JP10(4.21E7, 0.04, 0.039);

      public final double heatJPerKg;
      public final double sootYield;
      public final double poolBurn;

      private Fuel(double var3, double var5, double var7) {
         this.heatJPerKg = var3;
         this.sootYield = var5;
         this.poolBurn = var7;
      }
   }
}
