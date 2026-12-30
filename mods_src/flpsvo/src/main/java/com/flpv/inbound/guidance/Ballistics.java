package com.flpv.inbound.guidance;

import com.flpv.inbound.strike.Article;
import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.StandardAtmosphere;
import net.minecraft.world.phys.Vec3;

public final class Ballistics {
   public static final double GRAVITY = 0.0245;
   static final int SUBSTEPS = 4;
   private static final double RHO0 = StandardAtmosphere.density(0.0);

   private Ballistics() {
   }

   public static Ballistics.Path fly(Vec3 var0, Vec3 var1, Ballistics.Drag var2, Ballistics.Wind var3, double var4, int var6) {
      int var7 = Math.max(2, var6 + 1);
      double[] var8 = new double[var7];
      double[] var9 = new double[var7];
      double[] var10 = new double[var7];
      double[] var11 = new double[]{var0.x, var0.y, var0.z, var1.x, var1.y, var1.z};
      var8[0] = var11[0];
      var9[0] = var11[1];
      var10[0] = var11[2];

      int var12;
      for (var12 = 1; var12 < var7 && (var11[1] >= var4 || var11[4] > 0.0); var12++) {
         step(var11, var2, var3);
         var8[var12] = var11[0];
         var9[var12] = var11[1];
         var10[var12] = var11[2];
      }

      return new Ballistics.Path(var8, var9, var10, var12, new Vec3(var11[3], var11[4], var11[5]));
   }

   static void step(double[] var0, Ballistics.Drag var1, Ballistics.Wind var2) {
      double var3 = 0.25;

      for (int var5 = 0; var5 < 4; var5++) {
         double var6 = var0[3] - var2.x(var0[1]);
         double var8 = var0[4];
         double var10 = var0[5] - var2.z(var0[1]);
         double var12 = Math.sqrt(var6 * var6 + var8 * var8 + var10 * var10);
         double var14 = var1.at(var0[1], var12) * var12;
         double var16 = -var14 * var6;
         double var18 = -var14 * var8 - 0.0245;
         double var20 = -var14 * var10;
         var0[0] += (var0[3] + var16 * var3 / 2.0) * var3;
         var0[1] += (var0[4] + var18 * var3 / 2.0) * var3;
         var0[2] += (var0[5] + var20 * var3 / 2.0) * var3;
         var0[3] += var16 * var3;
         var0[4] += var18 * var3;
         var0[5] += var20 * var3;
      }
   }

   public static Vec3 aim(Vec3 var0, Vec3 var1, float var2, Ballistics.Drag var3, Ballistics.Wind var4) {
      double var5 = var1.x - var0.x;
      double var7 = var1.z - var0.z;
      double var9 = Math.max(1.0, Math.sqrt(var5 * var5 + var7 * var7));
      double var11 = Math.toRadians(var2);
      double var13 = Math.atan2(var7, var5);
      double var15 = 2.0 * Math.cos(var11) * Math.cos(var11) * (var9 * Math.tan(var11) - (var1.y - var0.y));
      double var17 = var15 > 0.0 ? Math.sqrt(0.0245 * var9 * var9 / var15) : Math.sqrt(0.0245 * var9);
      int var19 = (int)Math.min(6000.0, 3.0 * var9 / Math.max(0.1, var17 * Math.cos(var11)) + 400.0);
      double[] var20 = miss(var0, var1, var17, var11, var13, var3, var4, var19);
      double var21 = var17;
      double var23 = var13;
      double var25 = Math.hypot(var20[0], var20[1]);

      for (int var27 = 0; var27 < 40 && var25 > 0.02; var27++) {
         double var28 = var17 * 0.001;
         double var30 = 1.0E-4;
         double[] var32 = miss(var0, var1, var17 + var28, var11, var13, var3, var4, var19);
         double[] var33 = miss(var0, var1, var17, var11, var13 + var30, var3, var4, var19);
         double var34 = (var32[0] - var20[0]) / var28;
         double var36 = (var33[0] - var20[0]) / var30;
         double var38 = (var32[1] - var20[1]) / var28;
         double var40 = (var33[1] - var20[1]) / var30;
         double var42 = var34 * var40 - var36 * var38;
         if (Math.abs(var42) < 1.0E-12) {
            break;
         }

         double var44 = -(var40 * var20[0] - var36 * var20[1]) / var42;
         double var46 = -(-var38 * var20[0] + var34 * var20[1]) / var42;
         var44 = Math.max(-0.5 * var17, Math.min(0.5 * var17, var44));
         var46 = Math.max(-0.2, Math.min(0.2, var46));
         var17 = Math.max(0.05, Math.min(10.0 * Math.sqrt(0.0245 * var9), var17 + var44));
         var13 += var46;
         var20 = miss(var0, var1, var17, var11, var13, var3, var4, var19);
         double var48 = Math.hypot(var20[0], var20[1]);
         if (var48 < var25) {
            var25 = var48;
            var21 = var17;
            var23 = var13;
         }
      }

      return velocity(var21, var11, var23);
   }

   public static boolean hits(Vec3 var0, Vec3 var1, Vec3 var2, Ballistics.Drag var3, Ballistics.Wind var4, double var5) {
      double var7 = Math.sqrt(var2.subtract(var0).horizontalDistanceSqr());
      int var9 = (int)Math.min(6000.0, 3.0 * var7 / Math.max(0.05, var1.horizontalDistance()) + 400.0);
      Ballistics.Path var10 = fly(var0, var1, var3, var4, Math.min(var2.y, var0.y) - 64.0, var9);
      double var11 = var10.arrival(var0, var2);
      return !Double.isNaN(var11) && var10.at(var11).distanceTo(var2) <= var5;
   }

   private static Vec3 velocity(double var0, double var2, double var4) {
      double var6 = var0 * Math.cos(var2);
      return new Vec3(var6 * Math.cos(var4), var0 * Math.sin(var2), var6 * Math.sin(var4));
   }

   private static double[] miss(Vec3 var0, Vec3 var1, double var2, double var4, double var6, Ballistics.Drag var8, Ballistics.Wind var9, int var10) {
      double var11 = var1.x - var0.x;
      double var13 = var1.z - var0.z;
      double var15 = Math.max(1.0E-9, Math.sqrt(var11 * var11 + var13 * var13));
      double var17 = var11 / var15;
      double var19 = var13 / var15;
      Ballistics.Path var21 = fly(var0, velocity(var2, var4, var6), var8, var9, Math.min(var1.y, var0.y) - var15, var10);
      double var22 = var21.reaching(var0, var1);
      Vec3 var24 = var21.at(Double.isNaN(var22) ? var21.ticks() : var22);
      double var25 = (var24.x - var0.x) * var17 + (var24.z - var0.z) * var19;
      double var27 = -(var24.x - var0.x) * var19 + (var24.z - var0.z) * var17;
      double var29 = var24.y - var1.y - (Double.isNaN(var22) ? var15 - var25 : 0.0);
      return new double[]{var29, var27};
   }

   public static int ticksFor(Vec3 var0, Vec3 var1, float var2, int var3) {
      double var4 = var1.x - var0.x;
      double var6 = var1.z - var0.z;
      double var8 = Math.sqrt(var4 * var4 + var6 * var6);
      double var10 = var1.y - var0.y;

      for (float var12 = var2; var12 <= 80.0F; var12 += 5.0F) {
         int var13 = vacuumTicks(var8, var10, var12);
         if (var13 >= var3) {
            return var13;
         }
      }

      return var3;
   }

   public static float elevationFor(Vec3 var0, Vec3 var1, float var2, int var3) {
      double var4 = var1.x - var0.x;
      double var6 = var1.z - var0.z;
      double var8 = Math.sqrt(var4 * var4 + var6 * var6);
      double var10 = var1.y - var0.y;

      for (float var12 = var2; var12 <= 80.0F; var12 += 5.0F) {
         if (vacuumTicks(var8, var10, var12) >= var3) {
            return var12;
         }
      }

      return 80.0F;
   }

   private static int vacuumTicks(double var0, double var2, float var4) {
      double var5 = 2.0 * (var0 * Math.tan(Math.toRadians(var4)) - var2) / 0.0245;
      return var5 <= 0.0 ? 0 : (int)Math.ceil((1.0 + Math.sqrt(1.0 + 4.0 * var5)) / 2.0);
   }

   public static Vec3 launchVelocity(Vec3 var0, Vec3 var1, int var2) {
      return var1.subtract(var0).scale(1.0 / var2).add(0.0, 0.0245 * (var2 - 1) / 2.0, 0.0);
   }

   public static Vec3 at(Vec3 var0, Vec3 var1, double var2) {
      return var0.add(var1.scale(var2)).add(0.0, -0.0245 * var2 * (var2 - 1.0) / 2.0, 0.0);
   }

   public record Drag(double coefficient, double mach) {
      public static Ballistics.Drag of(double var0) {
         return new Ballistics.Drag(var0, 0.0);
      }

      public double at(double var1, double var3) {
         double var5 = var1 - 63.0;
         return this.coefficient * StandardAtmosphere.density(var5) / Ballistics.RHO0 * this.machTerm(var5, var3);
      }

      private double machTerm(double var1, double var3) {
         if (this.mach == 0.0) {
            return 1.0;
         } else {
            double var5 = Article.machFactor(var3 * 20.0 / StandardAtmosphere.soundSpeed(var1));
            return var5 != 1.0 && this.mach != 1.0 ? Math.pow(var5, this.mach) : var5;
         }
      }
   }

   public static final class Path {
      private final double[] xs;
      private final double[] ys;
      private final double[] zs;
      private final int n;
      private final Vec3 last;

      Path(double[] var1, double[] var2, double[] var3, int var4, Vec3 var5) {
         this.xs = var1;
         this.ys = var2;
         this.zs = var3;
         this.n = var4;
         this.last = var5;
      }

      public int ticks() {
         return this.n - 1;
      }

      public Vec3 at(double var1) {
         if (var1 <= 0.0) {
            return new Vec3(this.xs[0], this.ys[0], this.zs[0]);
         } else if (var1 >= this.n - 1) {
            double var6 = var1 - (this.n - 1);
            return new Vec3(
               this.xs[this.n - 1] + this.last.x * var6,
               this.ys[this.n - 1] + this.last.y * var6,
               this.zs[this.n - 1] + this.last.z * var6
            );
         } else {
            int var3 = (int)var1;
            double var4 = var1 - var3;
            return new Vec3(
               this.xs[var3] + (this.xs[var3 + 1] - this.xs[var3]) * var4,
               this.ys[var3] + (this.ys[var3 + 1] - this.ys[var3]) * var4,
               this.zs[var3] + (this.zs[var3 + 1] - this.zs[var3]) * var4
            );
         }
      }

      public double landing(double var1) {
         for (int var3 = 1; var3 < this.n; var3++) {
            if (this.ys[var3] <= var1 && this.ys[var3 - 1] > var1 && this.ys[var3] < this.ys[var3 - 1]) {
               return var3 - 1 + (this.ys[var3 - 1] - var1) / (this.ys[var3 - 1] - this.ys[var3]);
            }
         }

         return Double.NaN;
      }

      public double reaching(Vec3 var1, Vec3 var2) {
         double var3 = var2.x - var1.x;
         double var5 = var2.z - var1.z;
         double var7 = Math.sqrt(var3 * var3 + var5 * var5);
         if (var7 < 1.0E-9) {
            return 0.0;
         } else {
            var3 /= var7;
            var5 /= var7;
            double var9 = (this.xs[0] - var1.x) * var3 + (this.zs[0] - var1.z) * var5;

            for (int var11 = 1; var11 < this.n; var11++) {
               double var12 = (this.xs[var11] - var1.x) * var3 + (this.zs[var11] - var1.z) * var5;
               if (var12 >= var7 && var9 < var7) {
                  return var11 - 1 + (var7 - var9) / (var12 - var9);
               }

               var9 = var12;
            }

            return Double.NaN;
         }
      }

      public double arrival(Vec3 var1, Vec3 var2) {
         double var3 = this.landing(var2.y);
         double var5 = this.reaching(var1, var2);
         if (Double.isNaN(var3)) {
            return var5;
         } else if (Double.isNaN(var5)) {
            return var3;
         } else {
            return this.at(var3).distanceTo(var2) <= this.at(var5).distanceTo(var2) + 2.0 ? var3 : var5;
         }
      }
   }

   public interface Wind {
      Ballistics.Wind CALM = uniform(0.0, 0.0);

      double x(double var1);

      double z(double var1);

      static Ballistics.Wind uniform(final double var0, final double var2) {
         return new Ballistics.Wind() {
            @Override
            public double x(double var1) {
               return var0;
            }

            @Override
            public double z(double var1) {
               return var2;
            }
         };
      }

      static Ballistics.Wind of(final Air var0) {
         return new Ballistics.Wind() {
            @Override
            public double x(double var1) {
               return var0.windX(var1) / 20.0;
            }

            @Override
            public double z(double var1) {
               return var0.windZ(var1) / 20.0;
            }
         };
      }

      static Ballistics.Wind ground(Air var0) {
         double var1 = 73.0;
         return uniform(var0.windX(var1) / 20.0, var0.windZ(var1) / 20.0);
      }
   }
}
