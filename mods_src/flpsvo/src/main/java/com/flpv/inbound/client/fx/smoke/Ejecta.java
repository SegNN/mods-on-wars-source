package com.flpv.inbound.client.fx.smoke;

import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Ejecta {
   public static final double MU = 0.41;
   public static final double C2 = 0.55;
   public static final double FROM = 0.2;
   public static final double ANGLE_DEG = 45.0;
   public static final double SPREAD_DEG = 10.0;
   static final double G = 9.80665;
   public static final int JETS = 8;
   public static final int BANDS = 3;
   public final double radius;
   public final double mass;
   public final double grains;
   public final double vRim;
   public final double vMax;
   final double uMin;
   public final double settled;
   public final double life;

   public Ejecta(double var1, double var3, double var5) {
      this.radius = Math.max(0.0, var1);
      this.mass = Math.max(0.0, var3);
      this.grains = this.mass * (1.0 - Mth.clamp(var5, 0.0, 1.0));
      this.vRim = 0.55 * Math.sqrt(9.80665 * this.radius);
      this.uMin = 0.008000000000000002;
      this.vMax = this.speed(this.uMin);
      this.settled = flight(this.speed(this.uMin + 0.1 * (1.0 - this.uMin)), Math.toRadians(45.0));
      this.life = flight(this.vMax, Math.toRadians(55.0));
   }

   public void bounds(double var1, SmokeBounds var3) {
      if (!(var1 <= 0.0) && !(var1 >= this.life) && !(this.grains <= 0.0)) {
         double var4 = Math.max(Math.toRadians(10.0) / Math.sqrt(3.0) * this.vMax * var1, 0.25 * this.radius);
         double var6 = this.radius + this.vMax * var1 + 10.0 * var4;
         var3.box(-var6, -var6, -var6, var6, var6, var6);
      }
   }

   public void pieces(Vec3 var1, Vec3 var2, int var3, DoubleSupplier var4, Ejecta.Pieces var5) {
      Vec3 var6 = var2.normalize();
      Vec3[] var7 = across(var6);

      for (int var8 = 0; var8 < var3; var8++) {
         double var9 = this.uMin + (1.0 - this.uMin) * var4.getAsDouble();
         double var11 = this.speed(var9);
         double var13 = Math.toRadians(45.0 + (var4.getAsDouble() * 2.0 - 1.0) * 10.0);
         double var15 = var4.getAsDouble() * Math.PI * 2.0;
         Vec3 var17 = var7[0].scale(Math.cos(var15)).add(var7[1].scale(Math.sin(var15)));
         var5.piece(
            var1.add(var17.scale(this.from(var9))).add(var6.scale(0.5)),
            var17.scale(Math.cos(var13) * var11).add(var6.scale(Math.sin(var13) * var11))
         );
      }
   }

   public static Vec3[] across(Vec3 var0) {
      Vec3 var1 = Math.abs(var0.y) < 0.9 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
      Vec3 var2 = var0.cross(var1).normalize();
      return new Vec3[]{var2, var0.cross(var2).normalize()};
   }

   public double speed(double var1) {
      return this.vRim * Math.pow(Math.max(var1, this.uMin), -0.8130081300813008);
   }

   public double from(double var1) {
      return Math.cbrt(Math.max(var1, 0.0)) * this.radius;
   }

   static double flight(double var0, double var2) {
      return 2.0 * var0 * Math.sin(var2) / 9.80665;
   }

   double landed(double var1, double var3) {
      if (!(var1 <= 0.0) && !(this.vRim <= 0.0)) {
         double var5 = 9.80665 * var1 / (2.0 * Math.sin(var3));
         return Math.pow(var5 / this.vRim, -1.23);
      } else {
         return Double.POSITIVE_INFINITY;
      }
   }

   public double aloft(double var1, double var3) {
      double var5 = Math.min(1.0, this.landed(var1, var3));
      return var5 <= this.uMin ? 0.0 : (var5 - this.uMin) / (1.0 - this.uMin);
   }

   static double elevation(long var0, int var2) {
      return Math.toRadians(45.0 + 10.0 * (2.0 * unit(mix(var0 + 2685821657736338717L * (var2 + 1))) - 1.0));
   }

   static double azimuth(long var0, int var2) {
      return (Math.PI * 2) * (var2 + unit(mix(var0 ^ -7046029254386353131L))) / 8.0;
   }

   double bound(int var1) {
      return Math.pow(this.uMin, 1.0 - var1 / 3.0);
   }

   public void jets(double var1, long var3, Ejecta.Jets var5) {
      if (!(var1 <= 0.0) && !(this.grains <= 0.0) && !(this.radius <= 0.0)) {
         double var6 = 4.903325 * var1 * var1;
         double var8 = Math.toRadians(10.0) / Math.sqrt(3.0);

         for (int var10 = 0; var10 < 8; var10++) {
            double var11 = elevation(var3, var10);
            double var13 = azimuth(var3, var10);
            double var15 = Math.sin(var11);
            double var17 = Math.cos(var11);
            double var19 = Math.cos(var13);
            double var21 = Math.sin(var13);
            double var23 = Math.min(1.0, this.landed(var1, var11));

            for (int var25 = 0; var25 < 3; var25++) {
               double var26 = this.bound(var25);
               double var28 = Math.min(this.bound(var25 + 1), var23);
               if (!(var28 <= var26)) {
                  double var30 = this.speed(var26);
                  double var32 = this.speed(var28);
                  double var34 = this.from(var26) + var30 * var1 * var17;
                  double var36 = var30 * var1 * var15 - var6;
                  double var38 = this.from(var28) + var32 * var1 * var17;
                  double var40 = var32 * var1 * var15 - var6;
                  double var42 = 0.5 * (var34 + var38);
                  double var44 = Math.max(0.0, 0.5 * (var36 + var40));
                  double var46 = 0.5 * (var34 - var38);
                  double var48 = 0.5 * (var36 - var40);
                  double var50 = Math.max(var8 * this.speed(Math.sqrt(var26 * var28)) * var1, 0.25 * this.radius);
                  double var52 = this.grains / 8.0 * (var28 - var26) / (1.0 - this.uMin);
                  var5.jet(var42 * var19, var44, var42 * var21, var46 * var19, var48, var46 * var21, var50, var52);
               }
            }
         }
      }
   }

   public double grainsAloft(double var1, long var3) {
      if (var1 <= 0.0) {
         return this.grains;
      } else {
         double var5 = 0.0;

         for (int var7 = 0; var7 < 8; var7++) {
            var5 += this.grains / 8.0 * this.aloft(var1, elevation(var3, var7));
         }

         return var5;
      }
   }

   private static long mix(long var0) {
      var0 = (var0 ^ var0 >>> 30) * -4658895280553007687L;
      var0 = (var0 ^ var0 >>> 27) * -7723592293110705685L;
      return var0 ^ var0 >>> 31;
   }

   private static double unit(long var0) {
      return (var0 >>> 11) * 1.110223E-16F;
   }

   public interface Jets {
      void jet(double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15);
   }

   public interface Pieces {
      void piece(Vec3 var1, Vec3 var2);
   }
}
