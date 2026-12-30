package com.flpv.inbound.client.fx.smoke;

public final class Thermal {
   static final double DT = 0.05;
   public final CloudModel.Air air;
   public final double buoyancy;
   public final double r0;
   private final double[] z;
   private final double[] r;
   private final double[] w;
   private final double[] gp;
   private final double[] dx;
   private final double[] dz;
   public final double maxRise;
   public final double topZ;
   public final double topSeconds;
   public final double topR;

   public static double buoyancy(double var0) {
      return 9.80665 * var0 / 354748.66874999995;
   }

   public Thermal(double var1, double var3, double var5, CloudModel.Air var7) {
      this.air = var7;
      this.buoyancy = var1;
      double var8 = var1 > 0.0 && var3 > 0.0 ? var1 / var3 : 0.0;
      if (var1 <= 0.0) {
         var3 = 0.0;
      }

      this.r0 = Math.max(var5, Math.cbrt(3.0 * var8 / (Math.PI * 4)));
      int var10 = (int)Math.ceil(Math.PI / var7.n() / 0.05) + 1;
      this.z = new double[var10];
      this.r = new double[var10];
      this.w = new double[var10];
      this.gp = new double[var10];
      this.dx = new double[var10];
      this.dz = new double[var10];
      double var11 = this.r0 * this.r0 * this.r0;
      double var13 = 0.0;
      double var15 = var11 * var3;
      double var17 = 0.5 * this.r0;
      double var19 = 0.0;
      double var21 = 0.0;
      double[] var23 = new double[4];
      double[] var24 = new double[4];
      double[] var25 = new double[4];
      double[] var26 = new double[4];

      for (int var27 = 0; var27 < var10; var27++) {
         double var28 = Math.cbrt(var11);
         this.z[var27] = var17;
         this.r[var27] = var28;
         this.w[var27] = var13 / var11;
         this.gp[var27] = var15 / var11;
         this.dx[var27] = var19;
         this.dz[var27] = var21;
         this.rate(var11, var13, var15, var23);
         this.rate(var11 + 0.025 * var23[0], var13 + 0.025 * var23[1], var15 + 0.025 * var23[2], var24);
         this.rate(var11 + 0.025 * var24[0], var13 + 0.025 * var24[1], var15 + 0.025 * var24[2], var25);
         this.rate(var11 + 0.05 * var25[0], var13 + 0.05 * var25[1], var15 + 0.05 * var25[2], var26);
         var11 += 0.008333333333333333 * (var23[0] + 2.0 * var24[0] + 2.0 * var25[0] + var26[0]);
         var13 += 0.008333333333333333 * (var23[1] + 2.0 * var24[1] + 2.0 * var25[1] + var26[1]);
         var15 += 0.008333333333333333 * (var23[2] + 2.0 * var24[2] + 2.0 * var25[2] + var26[2]);
         var17 += 0.008333333333333333 * (var23[3] + 2.0 * var24[3] + 2.0 * var25[3] + var26[3]);
         double var30 = var7.wind(var17) * 0.05;
         var19 += var7.windX() * var30;
         var21 += var7.windZ() * var30;
         if (var13 <= 0.0 && var27 > 0) {
            for (int var32 = var27 + 1; var32 < var10; var32++) {
               this.z[var32] = this.z[var27];
               this.r[var32] = this.r[var27];
               this.w[var32] = 0.0;
               this.gp[var32] = this.gp[var27];
               this.dx[var32] = this.dx[var32 - 1] + var7.windX() * var7.wind(this.z[var27]) * 0.05;
               this.dz[var32] = this.dz[var32 - 1] + var7.windZ() * var7.wind(this.z[var27]) * 0.05;
            }
            break;
         }
      }

      int var35 = 0;

      for (int var36 = 1; var36 < var10; var36++) {
         if (this.z[var36] > this.z[var35]) {
            var35 = var36;
         }
      }

      double var37 = 0.0;

      for (double var33 : this.w) {
         var37 = Math.max(var37, var33);
      }

      this.maxRise = var37;
      this.topZ = this.z[var35];
      this.topR = this.r[var35];
      this.topSeconds = var35 * 0.05;
   }

   private void rate(double var1, double var3, double var5, double[] var7) {
      double var8 = Math.cbrt(var1);
      double var10 = var3 / var1;
      var7[0] = 0.855 * var8 * var8 * var10;
      var7[1] = var5;
      var7[2] = -this.air.n() * this.air.n() * var3;
      var7[3] = var10;
   }

   private double step(double var1) {
      return Math.max(0.0, Math.min(this.z.length - 1.0, var1 / 0.05));
   }

   private static double at(double[] var0, double var1) {
      int var3 = (int)Math.min((double)(var0.length - 2), Math.max(0.0, Math.floor(var1)));
      if (var0.length == 1) {
         return var0[0];
      } else {
         double var4 = Math.min(1.0, var1 - var3);
         return var0[var3] + (var0[var3 + 1] - var0[var3]) * var4;
      }
   }

   public double height(double var1) {
      return at(this.z, this.step(var1));
   }

   public double radius(double var1) {
      return at(this.r, this.step(var1));
   }

   public double rise(double var1) {
      return Math.max(0.0, at(this.w, this.step(var1)));
   }

   public double driftX(double var1) {
      return at(this.dx, this.step(var1)) + this.air.windX() * this.air.wind(this.topZ) * this.beyond(var1);
   }

   public double driftZ(double var1) {
      return at(this.dz, this.step(var1)) + this.air.windZ() * this.air.wind(this.topZ) * this.beyond(var1);
   }

   private double beyond(double var1) {
      return Math.max(0.0, var1 - (this.z.length - 1) * 0.05);
   }

   public double kelvin(double var1) {
      return 288.15 / (1.0 - Math.min(0.9, Math.max(0.0, at(this.gp, this.step(var1))) / 9.80665));
   }

   public double sigmaH(double var1) {
      double var3 = this.radius(var1) / Math.sqrt(5.0);
      double var5 = CloudModel.spreadH(this.air.spread(), this.after(var1));
      return Math.sqrt(var3 * var3 + var5 * var5);
   }

   public double sigmaV(double var1) {
      double var3 = this.radius(var1) / Math.sqrt(5.0);
      double var5 = CloudModel.spreadV(this.air.spread(), this.after(var1));
      return Math.sqrt(var3 * var3 + var5 * var5);
   }

   private double after(double var1) {
      double var3 = Math.max(1.0, Math.hypot(this.air.windX(), this.air.windZ()) * this.air.wind(this.height(var1)));
      return var3 * Math.max(0.0, var1);
   }
}
