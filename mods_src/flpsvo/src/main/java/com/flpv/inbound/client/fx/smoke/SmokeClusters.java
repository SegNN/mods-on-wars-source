package com.flpv.inbound.client.fx.smoke;

final class SmokeClusters implements SmokeGrid.Sink {
   static final int WIDTH = 16;
   final double[] data;
   private final double[] inbound = new double[16];
   int count;

   SmokeClusters(int var1) {
      this.data = new double[var1 * 16];
   }

   void clear() {
      this.count = 0;
   }

   @Override
   public void segment(
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      double var21,
      float var23,
      float var24,
      float var25,
      double var26,
      double var28
   ) {
      if (!(var17 + var19 + var21 <= 0.0) && !(var13 <= 0.0) && !(var15 <= 0.0)) {
         this.inbound[0] = var1;
         this.inbound[1] = var3;
         this.inbound[2] = var5;
         this.inbound[3] = var13;
         this.inbound[4] = var15;
         this.inbound[5] = var17;
         this.inbound[6] = var19;
         this.inbound[7] = var21;
         this.inbound[8] = var23;
         this.inbound[9] = var24;
         this.inbound[10] = var25;
         this.inbound[11] = var26;
         this.inbound[12] = var28;
         this.inbound[13] = var7;
         this.inbound[14] = var9;
         this.inbound[15] = var11;
         this.add(this.inbound, 0);
      }
   }

   void add(double[] var1, int var2) {
      if (this.count * 16 < this.data.length) {
         System.arraycopy(var1, var2, this.data, this.count++ * 16, 16);
      } else {
         int var3 = 0;
         double var4 = Double.POSITIVE_INFINITY;

         for (int var6 = 0; var6 < this.count; var6++) {
            int var7 = var6 * 16;
            double var8 = this.data[var7] - var1[var2];
            double var10 = this.data[var7 + 1] - var1[var2 + 1];
            double var12 = this.data[var7 + 2] - var1[var2 + 2];
            double var14 = var8 * var8 + var10 * var10 + var12 * var12;
            if (this.data[var7 + 11] > 800.0 != var1[var2 + 11] > 800.0) {
               var14 += 1.0E8;
            }

            if (var14 < var4) {
               var4 = var14;
               var3 = var7;
            }
         }

         this.absorb(var3, var1, var2);
      }
   }

   private void absorb(int var1, double[] var2, int var3) {
      double var4 = SmokeGrid.dustK((float)this.data[var1 + 8], (float)this.data[var1 + 9], (float)this.data[var1 + 10]) * this.data[var1 + 6];
      double var6 = SmokeGrid.dustK((float)var2[var3 + 8], (float)var2[var3 + 9], (float)var2[var3 + 10]) * var2[var3 + 6];
      double var8 = SmokeGrid.SOOT_K * this.data[var1 + 5] + var4 + SmokeGrid.DROP_K * this.data[var1 + 7];
      double var10 = SmokeGrid.SOOT_K * var2[var3 + 5] + var6 + SmokeGrid.DROP_K * var2[var3 + 7];
      double var12 = var10 / Math.max(1.0E-20, var8 + var10);
      double var14 = 1.0 - var12;
      double var16 = var2[var3] - this.data[var1];
      double var18 = var2[var3 + 1] - this.data[var1 + 1];
      double var20 = var2[var3 + 2] - this.data[var1 + 2];
      double var22 = var14
            * (this.data[var1 + 3] * this.data[var1 + 3] + (this.data[var1 + 13] * this.data[var1 + 13] + this.data[var1 + 15] * this.data[var1 + 15]) / 6.0)
         + var12 * (var2[var3 + 3] * var2[var3 + 3] + (var2[var3 + 13] * var2[var3 + 13] + var2[var3 + 15] * var2[var3 + 15]) / 6.0)
         + var14 * var12 * (var16 * var16 + var20 * var20) / 2.0;
      double var24 = var14 * (this.data[var1 + 4] * this.data[var1 + 4] + this.data[var1 + 14] * this.data[var1 + 14] / 3.0)
         + var12 * (var2[var3 + 4] * var2[var3 + 4] + var2[var3 + 14] * var2[var3 + 14] / 3.0)
         + var14 * var12 * var18 * var18;
      this.data[var1] = this.data[var1] + var12 * var16;
      this.data[var1 + 1] = this.data[var1 + 1] + var12 * var18;
      this.data[var1 + 2] = this.data[var1 + 2] + var12 * var20;
      this.data[var1 + 3] = Math.sqrt(var22);
      this.data[var1 + 4] = Math.sqrt(var24);
      this.data[var1 + 5] = this.data[var1 + 5] + var2[var3 + 5];
      this.data[var1 + 7] = this.data[var1 + 7] + var2[var3 + 7];
      double var26 = var4 + var6;
      if (var26 > 0.0) {
         for (int var28 = 8; var28 <= 10; var28++) {
            this.data[var1 + var28] = (var4 * this.data[var1 + var28] + var6 * var2[var3 + var28]) / var26;
         }

         this.data[var1 + 6] = var26 / SmokeGrid.dustK((float)this.data[var1 + 8], (float)this.data[var1 + 9], (float)this.data[var1 + 10]);
      }

      this.data[var1 + 11] = var14 * this.data[var1 + 11] + var12 * var2[var3 + 11];
      this.data[var1 + 12] = var14 * this.data[var1 + 12] + var12 * var2[var3 + 12];
      this.data[var1 + 13] = this.data[var1 + 14] = this.data[var1 + 15] = 0.0;
   }
}
