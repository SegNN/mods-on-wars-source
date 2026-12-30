package com.flpv.inbound.client.fx.smoke;

public final class History {
   private final double[] when;
   private final double[] value;
   private int records;

   public History(int var1) {
      this.when = new double[var1];
      this.value = new double[var1];
   }

   public void record(double var1, double var3) {
      int var5 = this.records++ % this.when.length;
      this.when[var5] = var1;
      this.value[var5] = var3;
   }

   public double at(double var1) {
      if (this.records == 0) {
         return 0.0;
      } else {
         int var3 = Math.min(this.records, this.when.length);
         int var4 = this.records - var3;
         int var5 = (this.records - 1) % this.when.length;
         if (var1 >= this.when[var5]) {
            return this.value[var5];
         } else if (var1 <= this.when[var4 % this.when.length]) {
            return this.value[var4 % this.when.length];
         } else {
            int var6 = var4;
            int var7 = this.records - 1;

            while (var7 - var6 > 1) {
               int var8 = var6 + var7 >>> 1;
               if (this.when[var8 % this.when.length] <= var1) {
                  var6 = var8;
               } else {
                  var7 = var8;
               }
            }

            int var12 = var6 % this.when.length;
            int var9 = var7 % this.when.length;
            double var10 = (var1 - this.when[var12]) / Math.max(1.0E-9, this.when[var9] - this.when[var12]);
            return this.value[var12] + (this.value[var9] - this.value[var12]) * var10;
         }
      }
   }
}
