package com.flpv.inbound.client.nuclear;

final class FootColumn {
   static final int NODES = 64;
   static final int EDGE_NODES = 128;
   private final double top;
   private final double sigma;
   private final double share;
   private final double rise;
   private final double merge;
   private final double end;
   private final double[] intervals = new double[16];
   private int count;

   FootColumn(double var1, double var3, double var5, double var7, double var9) {
      this.top = Math.max(var1, 1.0);
      this.sigma = var5 > 0.0 ? Math.max(var3, 0.0) : 0.0;
      this.share = Math.max(var5, 0.0);
      this.rise = Math.max(var7, 0.0) / this.top;
      this.merge = Math.max(var9, 0.0);
      this.end = Math.max(0.0, Math.min(var9 / this.top, this.rise));
      if (!(this.sigma <= 0.0) && !(this.end <= 0.0)) {
         if (this.rise >= 2.0) {
            this.intervals[this.count++] = 0.0;
            this.intervals[this.count++] = this.end;
         } else {
            double var11 = Math.min(this.end, 1.0);
            double var13 = 0.0;
            double var15 = this.difference(var13);
            double var17 = var15 > 0.0 ? 0.0 : -1.0;

            for (int var19 = 1; var19 <= 512; var19++) {
               double var20 = var11 * var19 / 512.0;
               double var22 = this.difference(var20);
               if (var15 > 0.0 != var22 > 0.0) {
                  double var24 = var13;
                  double var26 = var20;

                  for (int var28 = 0; var28 < 40; var28++) {
                     double var29 = (var24 + var26) * 0.5;
                     if (this.difference(var29) > 0.0 == var15 > 0.0) {
                        var24 = var29;
                     } else {
                        var26 = var29;
                     }
                  }

                  double var31 = (var24 + var26) * 0.5;
                  if (var22 > 0.0) {
                     var17 = var31;
                  } else {
                     this.intervals[this.count++] = var17;
                     this.intervals[this.count++] = var31;
                     var17 = -1.0;
                  }
               }

               var13 = var20;
               var15 = var22;
            }

            if (this.end > 1.0 && var17 < 0.0) {
               var17 = 1.0;
            }

            if (var17 >= 0.0) {
               this.intervals[this.count++] = var17;
               this.intervals[this.count++] = this.end;
            }
         }
      }
   }

   private double difference(double var1) {
      return Math.max(0.0, Math.min(1.0, this.rise - var1)) / (1.0 + var1 * var1) - PallField.profile(var1);
   }

   double above(double var1) {
      double var3 = Math.max(var1 / this.top, 0.0);
      double var5 = 0.0;

      for (byte var7 = 0; var7 < this.count; var7 += 2) {
         double var8 = Math.max(var3, this.intervals[var7]);
         double var10 = this.intervals[var7 + 1];
         if (var10 > var8) {
            var5 += this.primitive(var10) - this.primitive(var8);
         }
      }

      return this.sigma * this.top * Math.max(var5, 0.0);
   }

   double removed(double var1) {
      if (var1 <= 0.0) {
         return this.above(this.merge);
      } else if (var1 >= MushroomField.footBand(0.0, this.top, this.share, this.merge)) {
         return this.above(0.0);
      } else {
         double var3 = 0.0;
         double var5 = this.merge;

         for (int var7 = 0; var7 < 48; var7++) {
            double var8 = (var3 + var5) * 0.5;
            if (MushroomField.footBand(var8, this.top, this.share, this.merge) > var1) {
               var3 = var8;
            } else {
               var5 = var8;
            }
         }

         return this.above((var3 + var5) * 0.5);
      }
   }

   double above(double var1, double var3) {
      return Math.max(this.above(var1) - this.removed(var3), 0.0);
   }

   private double primitive(double var1) {
      double var3 = Math.max(this.rise - 1.0, 0.0);
      double var5 = Math.min(var1, var3);
      double var7 = Math.atan(var5);
      if (var1 > var3) {
         var7 += this.rise * (Math.atan(var1) - Math.atan(var3)) - 0.5 * Math.log((1.0 + var1 * var1) / (1.0 + var3 * var3));
      }

      return var7 - profilePrimitive(var1);
   }

   private static double profilePrimitive(double var0) {
      double var2 = 0.45;
      double var4 = Math.min(var0, var2);
      double var6 = 0.55 * var4 - 0.18 * Math.exp(-2.5 * var4);
      return var0 <= var2 ? var6 : var6 + envelopePrimitive(Math.min(var0, 1.0)) - envelopePrimitive(var2);
   }

   private static double envelopePrimitive(double var0) {
      double var2 = 0.55;
      double var4 = var0 - 0.45;
      double var6 = var4 / var2;
      double var8 = 2.5;
      double var10 = 1.0 - 3.0 * var6 * var6 + 2.0 * var6 * var6 * var6;
      double var12 = (-6.0 * var6 + 6.0 * var6 * var6) / var2;
      double var14 = (-6.0 + 12.0 * var6) / (var2 * var2);
      double var16 = 12.0 / (var2 * var2 * var2);
      double var18 = var0 - var4 * var4 * var4 / (var2 * var2) + 0.5 * var4 * var4 * var4 * var4 / (var2 * var2 * var2);
      return 0.55 * var18
         - 0.45 * Math.exp(-var8 * var0) * (var10 / var8 + var12 / (var8 * var8) + var14 / (var8 * var8 * var8) + var16 / (var8 * var8 * var8 * var8));
   }

   void pack(double var1, float[] var3, int var4) {
      for (int var5 = 0; var5 < 64; var5++) {
         var3[var4 + var5] = (float)this.above(var1 * var5 / 63.0);
      }

      double var8 = MushroomField.footBand(0.0, this.top, this.share, var1);

      for (int var7 = 0; var7 < 128; var7++) {
         var3[var4 + 64 + var7] = (float)this.removed(var8 * var7 / 127.0);
      }
   }
}
