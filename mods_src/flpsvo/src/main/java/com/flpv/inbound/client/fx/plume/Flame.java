package com.flpv.inbound.client.fx.plume;

public record Flame(
   double core,
   double flame,
   double length,
   double width,
   boolean diamonds,
   double coreLuminance,
   double flameLuminance,
   double tailLuminance,
   int coreColor,
   int flameColor,
   int tailColor,
   double temperature,
   double flameTemperature,
   double emissivity,
   Flame.Sheath sheath,
   double middle,
   double tailMiddle,
   double speed
) {
   public Flame dimmed(double var1) {
      double[] var3 = (double[])this.sheath.luminance().clone();

      for (int var4 = 0; var4 < var3.length; var4++) {
         var3[var4] *= var1;
      }

      return new Flame(
         this.core,
         this.flame,
         this.length,
         this.width,
         this.diamonds,
         this.coreLuminance * var1,
         this.flameLuminance * var1,
         this.tailLuminance * var1,
         this.coreColor,
         this.flameColor,
         this.tailColor,
         this.temperature,
         this.flameTemperature,
         1.0 - Math.pow(1.0 - this.emissivity, var1),
         new Flame.Sheath(this.sheath.x(), var3, this.sheath.color()),
         this.middle,
         this.tailMiddle,
         this.speed
      );
   }

   public double gasReach(double var1) {
      if (!(this.speed <= 0.0) && !(this.core <= 0.0)) {
         double var3 = Math.max(0.0, var1);
         double var5 = this.core / this.speed;
         return var3 <= var5 ? this.speed * var3 : Math.sqrt(this.core * this.core + 2.0 * this.speed * this.core * (var3 - var5));
      } else {
         return 0.0;
      }
   }

   public double widthAt(double var1) {
      return this.width * (1.0 + var1 / this.core);
   }

   public double tailEnd() {
      double var1 = Math.max(this.flame, this.core);
      return Math.min(this.length, Math.max(var1, 2.0 * this.tailMiddle - var1));
   }

   public double spread() {
      return this.widthAt(this.length);
   }

   public double areaTo(double var1) {
      return var1 * (this.width + this.widthAt(var1));
   }

   public double area() {
      return this.areaTo(this.length);
   }

   public double lightRadius() {
      return Math.sqrt(this.area() / Math.PI);
   }

   public double[] partAreas() {
      double var1 = this.core * this.width;
      double var3 = Math.max(0.0, this.areaTo(this.flame) - var1);
      double var5 = Math.max(0.0, this.area() - this.areaTo(this.flame));
      return new double[]{var1, var3, var5};
   }

   public double brightness() {
      double[] var1 = this.partAreas();
      return (this.coreLuminance * var1[0] + this.flameLuminance * var1[1] + this.tailLuminance * var1[2]) / (var1[0] + var1[1] + var1[2]);
   }

   public int lightColor() {
      double[] var1 = this.partAreas();
      double[] var2 = new double[]{this.coreLuminance * var1[0], this.flameLuminance * var1[1], this.tailLuminance * var1[2]};
      int[] var3 = new int[]{this.coreColor, this.flameColor, this.tailColor};
      double[] var4 = new double[3];

      for (int var5 = 0; var5 < 3; var5++) {
         int var6 = 16 - 8 * var5;

         for (int var7 = 0; var7 < 3; var7++) {
            var4[var5] += var2[var7] * FlameModel.linear(var3[var7] >> var6 & 0xFF);
         }
      }

      return FlameModel.pack(var4);
   }

   public record Sheath(double[] x, double[] luminance, int[] color) {
      static final Flame.Sheath NONE = new Flame.Sheath(new double[0], new double[0], new int[0]);

      public int size() {
         return this.x.length;
      }
   }
}
