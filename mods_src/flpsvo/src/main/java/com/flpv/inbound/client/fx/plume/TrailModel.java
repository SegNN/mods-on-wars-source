package com.flpv.inbound.client.fx.plume;

import com.flpv.inbound.util.Air;
import com.flpv.inbound.util.Stability;
import com.flpv.inbound.util.StandardAtmosphere;
import java.util.ArrayList;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class TrailModel {
   public static final int LOOK = 7;
   public static final double THRESHOLD = 0.02;
   static final double CALM = 1.0;
   static final double ALPHA = 0.5;
   static final double CP_AIR = 1004.0;
   private static final double BUOYANCY = 9.80665 / (StandardAtmosphere.density(0.0) * 1004.0 * 288.15);
   static final double LONGEST = 1200.0;
   static final double RICHARDSON = 0.5;
   private static final double[] DISSIPATION = new double[]{0.01, 0.005, 0.002, 0.001, 1.0E-4, 1.0E-5};
   static final int OCTAVES = 9;
   static final double SMALLEST_EDDY = 4.0;
   private static final double[] EDDY = new double[9];
   private static final double[] CBRT_EDDY = new double[9];
   private static final double TAU = Math.PI * 2;
   static final double POINTS_PER_EDDY = 4.0;
   private static final double RISE_STEP = 0.01;
   private static final double[] RISE;

   private TrailModel() {
   }

   public static double emerged(double var0, double var2) {
      if (var2 <= 0.0) {
         return 1.0;
      } else {
         double var4 = Mth.clamp((var0 / var2 - 1.0) / 0.5, 0.0, 1.0);
         return var4 * var4 * (3.0 - 2.0 * var4);
      }
   }

   public static boolean laid(double var0, double var2) {
      return var0 >= Math.max(var2, 1.0);
   }

   public static double inverseSpeed(double var0, double var2) {
      return 1.0 / Math.max(var0, Math.max(var2, 1.0));
   }

   public static double smoke(TrailModel.Trail var0, double var1) {
      Motor var3 = var0.motor();
      return var3.smoke() == null ? 0.0 : var3.smoke().extinction * var3.smokeFlow() * var1;
   }

   public static double ice(TrailModel.Trail var0, double var1, double var3, double var5) {
      return Smoke.ICE.extinction * (var0.motor().waterFlow() * var1 + Math.max(0.0, var3) * 2.0 * Math.PI * var5 * var5);
   }

   public static double excess(double var0, Air var2) {
      return Math.max(0.0, -Contrail.iceDeficit(StandardAtmosphere.temperature(var0 - 63.0), var2.humidity()));
   }

   public static boolean contrail(TrailModel.Trail var0, double var1, Air var3) {
      double var4 = var1 - 63.0;
      return Contrail.forms(var0.motor(), StandardAtmosphere.temperature(var4), StandardAtmosphere.pressure(var4), var3.humidity());
   }

   public static void birth(TrailModel.Trail var0, double var1, double var3, double var5, Air var7, double[] var8) {
      double var9 = var7.brunt();
      double var11 = var7.stability();
      double var13 = smoke(var0, var1);
      double var15 = var13 > 0.0 ? until(var0, sigmaFor(var13), var1, var11, var5, var9) : 0.0;
      double var17 = 0.0;
      if (contrail(var0, var3, var7)) {
         double var19 = var3 - 63.0;
         double var21 = Contrail.iceDeficit(StandardAtmosphere.temperature(var19), var7.humidity());
         var17 = var21 <= 0.0
            ? 1200.0
            : until(var0, Math.min(sigmaFor(ice(var0, var1, 0.0, 0.0)), Contrail.dryAt(var0.motor().waterFlow() * var1, var21)), var1, var11, var5, var9);
      }

      var8[0] = Math.max(var15, var17);
      var8[1] = var17;
   }

   public static void look(TrailModel.Trail var0, double var1, double var3, double var5, double var7, double var9, Air var11, double[] var12) {
      double var13 = var11.brunt();
      look(var0, var1, var3, var5, var7, excess(var9, var11), riseScale(var0, var3, var13), var13, var11.stability(), var12);
   }

   public static void look(
      TrailModel.Trail var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double[] var17
   ) {
      look(var0, var1, var3, var5, var7, var9, var11, var13, var15, 1.0, var17);
   }

   public static void look(
      TrailModel.Trail var0,
      double var1,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double[] var19
   ) {
      double var20 = var11 * risen(var13 * var1);
      double var22 = sigma(var0, var1, var15, var7, var20);
      double var24 = var17 * smoke(var0, var3);
      double var26 = var1 < var5 ? var17 * ice(var0, var3, var9, var22) : 0.0;
      double var28 = var24 + var26;
      double var30 = var28 / (Math.sqrt(Math.PI * 2) * var22);
      var19[2] = var20;
      Smoke var32 = var0.motor().smoke();
      double var33 = var28 <= 0.0 ? 1.0 : ((var32 == null ? 0.0 : var24 * var32.albedo) + var26 * Smoke.ICE.albedo) / var28;
      var19[3] = Smoke.reflectance(var33);
      var19[4] = var22;
      var19[5] = var28;
      var19[6] = var33;
      if (var30 <= 0.02) {
         var19[0] = var19[1] = 0.0;
      } else {
         var19[0] = width(var30, var22);
         var19[1] = 1.0 - Math.exp(-var30);
      }
   }

   public static double width(double var0, double var2) {
      if (!(var0 > 0.02)) {
         return 0.0;
      } else {
         double var4 = Math.exp(-var0);
         double var6 = -Math.log((1.0 + var4) / 2.0) / var0;
         return 2.0 * var2 * Math.sqrt(-2.0 * Math.log(var6));
      }
   }

   public static double sigma(TrailModel.Trail var0, double var1, double var3, double var5, double var7) {
      double var9 = 0.5 * var7 / 2.0;
      return Math.sqrt(var0.sigma0() * var0.sigma0() + spread(var1, var3, var5) + var9 * var9);
   }

   static double spread(double var0, double var2, double var4) {
      double var6 = Math.max(0.0, var4) * var0;
      return Math.min(0.5 * dissipation(var2) * var0 * var0 * var0 / 6.0, Stability.sigmaY(var2, var6) * Stability.sigmaZ(var2, var6));
   }

   static double dissipation(double var0) {
      double var2 = Mth.clamp(var0, 0.0, 5.0);
      int var4 = (int)Math.min(4.0, Math.floor(var2));
      return DISSIPATION[var4] * Math.pow(DISSIPATION[var4 + 1] / DISSIPATION[var4], var2 - var4);
   }

   public static void wander(long var0, double var2, double var4, double var6, double var8, double var10, double var12, double[] var14) {
      var14[0] = var14[1] = var14[2] = 0.0;
      if (!(var4 <= 0.0)) {
         double var15 = Math.max(0.0, var8) * var4;
         double var17 = Stability.sigmaY(var6, var15);
         double var19 = Stability.sigmaZ(var6, var15);
         double var21 = dissipation(var6);
         double var23 = Math.min(0.5 * var21 * var4 * var4 * var4 / 6.0, var17 * var19);
         double var25 = Math.sqrt(Math.max(0.0, var17 * var17 - var23));
         double var27 = Math.min(Math.sqrt(Math.max(0.0, var19 * var19 - var23)), Math.max(0.0, var12) / 3.0);
         if (!(var25 <= 0.0) || !(var27 <= 0.0)) {
            double var29 = Math.max(Math.sqrt(var23), 4.0 * var10);
            double var31 = Math.log(var29 / 4.0) / Math.log(2.0);
            double var33 = Math.cbrt(var21);
            double var35 = 0.0;
            double var37 = 0.0;
            double var39 = 0.0;
            double var41 = 0.0;

            for (int var43 = Math.max(0, (int)Math.floor(var31)); var43 < 9; var43++) {
               double var44 = Mth.clamp((var43 - var31) / 2.0, 0.0, 1.0);
               if (!(var44 <= 0.0)) {
                  double var46 = var33 * CBRT_EDDY[var43];
                  double var48 = EDDY[var43] / var46;
                  var44 = var44 * var44 * (3.0 - 2.0 * var44);
                  double var50 = var44 * var44 * var46 * var46 * Math.min(var4, var48);
                  double var52 = Math.sqrt(var50);
                  double var54 = var2 / EDDY[var43];
                  double var56 = var4 / var48;
                  long var58 = var0 + var43 * -7046029254386353131L;
                  var37 += var52 * noise(var58, var54, var56);
                  var41 += var52 * noise(var58 ^ 25214903917L, var54, var56);
                  var39 += var52 * noise(var58 ^ 2685821657736338717L, var54, var56);
                  var35 += var50;
               }
            }

            if (!(var35 <= 0.0)) {
               double var60 = 1.0 / Math.sqrt(var35);
               var14[0] = var25 * var37 * var60;
               var14[1] = var27 * var39 * var60;
               var14[2] = var25 * var41 * var60;
               double var45 = 0.8 * var12;
               if (var14[1] < 0.0 && var45 < Double.POSITIVE_INFINITY) {
                  var14[1] = -var45 * Math.tanh(-var14[1] / Math.max(var45, 1.0E-6));
               }
            }
         }
      }
   }

   static double noise(long var0, double var2, double var4) {
      long var6 = mix(var0);
      long var8 = mix(var6);
      long var10 = mix(var8);
      double var12 = var2 * jitter(var6) + unit(var6 >>> 42);
      double var14 = var2 * jitter(var8) + unit(var10);
      var12 -= Math.floor(var12);
      var14 -= Math.floor(var14);
      return Mth.cos((float)((Math.PI * 2) * var12 + var4 * jitter(var6 >>> 21)))
         + Mth.cos((float)((Math.PI * 2) * var14 - var4 * jitter(var8 >>> 21)));
   }

   private static double jitter(long var0) {
      return 0.75 + 0.5 * unit(var0);
   }

   private static double unit(long var0) {
      return (var0 & 2097151L) * 4.7683716E-7F;
   }

   private static long mix(long var0) {
      var0 += -7046029254386353131L;
      var0 = (var0 ^ var0 >>> 30) * -4658895280553007687L;
      var0 = (var0 ^ var0 >>> 27) * -7723592293110705685L;
      return var0 ^ var0 >>> 31;
   }

   public static double rise(TrailModel.Trail var0, double var1, double var3, double var5) {
      return var1 <= 0.0 ? 0.0 : riseScale(var0, var3, var5) * risen(var5 * var1);
   }

   public static double riseScale(TrailModel.Trail var0, double var1, double var3) {
      double var5 = var0.motor().heatFlow() * var1;
      return !(var5 <= 0.0) && !(var3 <= 0.0) ? Math.cbrt(3.0 * BUOYANCY * var5 / (Math.PI / 4) / (var3 * var3)) : 0.0;
   }

   static double sigmaFor(double var0) {
      return var0 / (Math.sqrt(Math.PI * 2) * 0.02);
   }

   static double until(TrailModel.Trail var0, double var1, double var3, double var5, double var7, double var9) {
      if (sigma(var0, 0.0, var5, var7, 0.0) >= var1) {
         return 0.0;
      } else {
         double var11 = 0.0;
         double var13 = 1200.0;
         if (sigma(var0, var13, var5, var7, rise(var0, var13, var3, var9)) < var1) {
            return 1200.0;
         } else {
            for (int var15 = 0; var15 < 40; var15++) {
               double var16 = (var11 + var13) / 2.0;
               if (sigma(var0, var16, var5, var7, rise(var0, var16, var3, var9)) < var1) {
                  var11 = var16;
               } else {
                  var13 = var16;
               }
            }

            return var13;
         }
      }
   }

   static double risen(double var0) {
      double var2 = var0 / 0.01;
      int var4 = (int)var2;
      return var4 >= RISE.length - 1 ? RISE[RISE.length - 1] : RISE[var4] + (RISE[var4 + 1] - RISE[var4]) * (var2 - var4);
   }

   private static double[] riseTable() {
      ArrayList var0 = new ArrayList();
      var0.add(0.0);
      double var1 = 0.01;
      double var3 = Math.cbrt(var1 * var1 / 2.0);
      double var5 = var1 / 3.0;
      var0.add(var3);

      while (var5 > 0.0 && var0.size() < 100000) {
         double var7 = 0.01;
         double var9 = var5 / (var3 * var3);
         double var11 = (1.0 - var3 * var3 * var3) / 3.0;
         double var13 = var3 + var7 / 2.0 * var9;
         double var15 = var5 + var7 / 2.0 * var11;
         double var17 = var15 / (var13 * var13);
         double var19 = (1.0 - var13 * var13 * var13) / 3.0;
         double var21 = var3 + var7 / 2.0 * var17;
         double var23 = var5 + var7 / 2.0 * var19;
         double var25 = var23 / (var21 * var21);
         double var27 = (1.0 - var21 * var21 * var21) / 3.0;
         double var29 = var3 + var7 * var25;
         double var31 = var5 + var7 * var27;
         double var33 = var31 / (var29 * var29);
         double var35 = (1.0 - var29 * var29 * var29) / 3.0;
         var3 += var7 / 6.0 * (var9 + 2.0 * var17 + 2.0 * var25 + var33);
         var5 += var7 / 6.0 * (var11 + 2.0 * var19 + 2.0 * var27 + var35);
         if (var5 > 0.0) {
            var0.add(var3);
         }
      }

      double[] var37 = new double[var0.size()];

      for (int var8 = 0; var8 < var37.length; var8++) {
         var37[var8] = (Double)var0.get(var8);
      }

      return var37;
   }

   public static boolean none(@Nullable TrailModel.Trail var0) {
      return var0 == null || var0.motor().smokeFlow() <= 0.0 && var0.motor().waterFlow() <= 0.0;
   }

   static {
      for (int var0 = 0; var0 < 9; var0++) {
         EDDY[var0] = 4.0 * (1 << var0);
         CBRT_EDDY[var0] = Math.cbrt(EDDY[var0]);
      }

      RISE = riseTable();
   }

   public record Trail(Motor motor, int step, double sigma0, double reach, double burn) {
      public static TrailModel.Trail of(Motor var0, int var1) {
         Flame var2 = FlameModel.of(var0, 0.0);
         return new TrailModel.Trail(var0, var1, var2 != null ? var2.spread() / 2.0 : 2.0 * var0.exitRadius() * Math.sqrt(var0.nozzles()), 0.0, 0.0);
      }

      public TrailModel.Trail alongBurn(double var1, double var3) {
         return new TrailModel.Trail(this.motor, this.step, this.sigma0, var1, var3);
      }

      public double inverseSpeed(double var1, double var3) {
         return this.reach > 0.0 ? this.burn / this.reach : TrailModel.inverseSpeed(var1, var3);
      }
   }
}
