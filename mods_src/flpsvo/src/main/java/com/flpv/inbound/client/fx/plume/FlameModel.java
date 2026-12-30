package com.flpv.inbound.client.fx.plume;

import com.flpv.inbound.nuclear.model.BlackBody;
import com.flpv.inbound.util.StandardAtmosphere;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.jetbrains.annotations.Nullable;

public final class FlameModel {
   public static final double DRAPER = 798.0;
   public static final double DIAMONDS = 1.3;
   static final double AIR_CO = 2.46;
   static final double AIR_H2 = 34.5;
   static final double HEAT_CO = 1.01E7;
   static final double HEAT_H2 = 1.2E8;
   static final double CP_FLAME = 1300.0;
   static final double ELDRED = 3.45;
   static final double ELDRED_MACH = 0.38;
   static final double DIMMEST = 0.02 * Math.pow(0.12, 4.0);
   static final double STEP = 50.0;
   private static final Map<Long, Flame> CACHE = new ConcurrentHashMap<>();
   private static final Map<Motor, Integer> IDS = new ConcurrentHashMap<>();
   private static final AtomicInteger NEXT = new AtomicInteger();
   private static final Flame NONE = new Flame(0.0, 0.0, 0.0, 0.0, false, 0.0, 0.0, 0.0, 0, 0, 0, 0.0, 0.0, 0.0, Flame.Sheath.NONE, 0.0, 0.0, 0.0);
   static final double SHARE_STEP = -Math.log(0.98);

   private FlameModel() {
   }

   @Nullable
   public static Flame at(Motor var0, double var1) {
      long var3 = Math.round(var1 / 50.0);
      long var5 = (long)IDS.computeIfAbsent(var0, var0x -> NEXT.getAndIncrement()).intValue() << 32 | var3 & 4294967295L;
      Flame var7 = CACHE.computeIfAbsent(var5, var3x -> {
         Flame var4 = of(var0, var3 * 50.0);
         return var4 == null ? NONE : var4;
      });
      return var7 == NONE ? null : var7;
   }

   @Nullable
   public static Flame at(Motor var0, double var1, double var3) {
      if (var3 >= 1.0) {
         return at(var0, var1);
      } else if (var3 <= 0.0) {
         return null;
      } else {
         double var5 = var0.gamma();
         double var7 = StandardAtmosphere.pressure(Math.round(var1 / 50.0) * 50.0);
         double var9 = Math.min(1.0, var7 * Math.pow((var5 + 1.0) / 2.0, var5 / (var5 - 1.0)) / var0.chamberPressure());
         double var11 = Math.max(var3, var9);
         double var13 = Math.min(1.0, Math.exp(-Math.round(-Math.log(var11) / SHARE_STEP) * SHARE_STEP));
         Flame var15 = at(var13 >= 1.0 ? var0 : var0.throttled(var13), var1);
         return var15 != null && !(var3 >= var9) ? var15.dimmed(var3 / var9) : var15;
      }
   }

   @Nullable
   public static Flame of(Motor var0, double var1) {
      double var3 = StandardAtmosphere.temperature(var1);
      double var5 = StandardAtmosphere.pressure(var1);
      double var7 = var0.gamma();
      double var9 = var0.chamberPressure();
      double var11 = var0.temperature();
      double var13 = Math.pow(var9 / var5, (var7 - 1.0) / var7);
      if (var13 <= 1.0) {
         return null;
      } else {
         double var15 = Math.sqrt(2.0 / (var7 - 1.0) * (var13 - 1.0));
         double var17 = var11 / (1.0 + (var7 - 1.0) / 2.0 * var15 * var15);
         if (!(var17 <= 798.0) && !(var17 <= var3)) {
            double var19 = var15 * Math.sqrt(var7 * 8.31446 * var17 / var0.molarMass());
            double var21 = var5 * var0.molarMass() / (8.31446 * var17);
            double var23 = var0.exhaust() / var0.nozzles();
            double var25 = Math.sqrt(var23 / (var21 * var19 * Math.PI));
            double var27 = 6.9 * var25 * Math.pow(1.0 + 0.38 * var15, 2.0);
            double var29 = var0.monoxide() * 2.46 + var0.hydrogen() * 34.5;
            double var31 = var27;
            double var33 = var17;
            if (var29 > 0.0) {
               double var35 = 1.0 / (1.0 + var29);
               var31 = var27 / var35;
               var33 = Math.max(var17, var35 * var17 + (1.0 - var35) * var3 + var35 * (var0.monoxide() * 1.01E7 + var0.hydrogen() * 1.2E8) / 1300.0);
            }

            double var60 = var31 * (var33 - var3) / (798.0 - var3);
            double var37 = 0.0;
            Smoke var39 = var0.smoke();
            if (var39 != null) {
               var37 = var39.extinction * var39.hotAbsorption * (var0.smokeFlow() / var0.nozzles()) / (var19 * Math.PI * var25 * var25) * 2.0 * var25;
            }

            double var40 = 1.0 - Math.exp(-var37);
            double var42 = var40 * BlackBody.luminance(var17);
            if (var42 < DIMMEST) {
               return null;
            } else {
               double var44 = var25 * Math.sqrt(var0.nozzles());
               double var46 = var0.exitPressure();
               boolean var48 = var46 > var5 * 1.3 || var46 * 1.3 < var5;
               FlameModel.Jet var49 = new FlameModel.Jet(var27, var31, var33, var3, var37);
               double[] var50 = new double[3];
               double[] var51 = new double[3];
               double var52 = var49.mean(0.0, var31, var44, var50);
               double var54 = var49.mean(var31, var60, var44, var51);
               double var56 = var42 * var27 * var44;
               double var58 = (var56 * var27 / 3.0 + var49.moment(0.0, var60, var44)) / (var56 + var49.flux(0.0, var60, var44));
               return new Flame(
                  var27,
                  var31,
                  var60,
                  var44,
                  var48,
                  var42,
                  var52,
                  var54,
                  color(var17),
                  color(var33),
                  var54 > 0.0 ? pack(var51) : color(798.0),
                  var17,
                  var33,
                  var40,
                  var49.sheath(var60),
                  var58,
                  var54 > 0.0 ? var49.moment(var31, var60, var44) / var49.flux(var31, var60, var44) : var31,
                  var19
               );
            }
         } else {
            return null;
         }
      }
   }

   public static int color(double var0) {
      double[] var2 = new double[4];
      BlackBody.light(var0, var2);
      return pack(var2);
   }

   static int pack(double[] var0) {
      double var1 = Math.max(var0[0], Math.max(var0[1], var0[2]));
      if (var1 <= 0.0) {
         return 0;
      } else {
         int var3 = 0;

         for (int var4 = 0; var4 < 3; var4++) {
            var3 = var3 << 8 | (int)Math.round(255.0 * srgb(var0[var4] / var1));
         }

         return var3;
      }
   }

   public static double srgb(double var0) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      return var0 <= 0.0031308 ? 12.92 * var0 : 1.055 * Math.pow(var0, 0.4166666666666667) - 0.055;
   }

   public static double linear(int var0) {
      double var1 = var0 / 255.0;
      return var1 <= 0.04045 ? var1 / 12.92 : Math.pow((var1 + 0.055) / 1.055, 2.4);
   }

   private record Jet(double core, double flame, double tf, double ta, double tau) {
      double temperature(double var1) {
         return var1 <= this.flame ? this.tf : this.ta + (this.tf - this.ta) * this.flame / var1;
      }

      double emissivity(double var1) {
         return 1.0 - Math.exp(-(var1 <= this.core ? this.tau : this.tau * this.core / var1));
      }

      double luminance(double var1) {
         return this.emissivity(var1) * BlackBody.luminance(this.temperature(var1));
      }

      double side(double var1, double var3) {
         return var1 < this.core ? 4.0 * var3 * var1 / this.core : 2.0 * var3 * (1.0 + var1 / this.core);
      }

      double mean(double var1, double var3, double var5, double[] var7) {
         if (var3 <= var1) {
            return 0.0;
         } else {
            byte var8 = 64;
            double var9 = (var3 - var1) / var8;
            double var11 = 0.0;
            double var13 = 0.0;
            double[] var15 = new double[4];

            for (int var16 = 0; var16 < var8; var16++) {
               double var17 = var1 + (var16 + 0.5) * var9;
               double var19 = this.side(var17, var5) * var9;
               double var21 = this.emissivity(var17);
               BlackBody.light(this.temperature(var17), var15);
               var11 += var21 * var15[3] * var19;
               var13 += var19;

               for (int var23 = 0; var23 < 3; var23++) {
                  var7[var23] += var21 * var15[var23] * var19;
               }
            }

            return var13 > 0.0 ? var11 / var13 : 0.0;
         }
      }

      double flux(double var1, double var3, double var5) {
         return this.integral(var1, var3, var5, false);
      }

      double moment(double var1, double var3, double var5) {
         return this.integral(var1, var3, var5, true);
      }

      private double integral(double var1, double var3, double var5, boolean var7) {
         if (var3 <= var1) {
            return 0.0;
         } else {
            short var8 = 128;
            double var9 = (var3 - var1) / var8;
            double var11 = 0.0;

            for (int var13 = 0; var13 < var8; var13++) {
               double var14 = var1 + (var13 + 0.5) * var9;
               var11 += this.luminance(var14) * this.side(var14, var5) * var9 * (var7 ? var14 : 1.0);
            }

            return var11;
         }
      }

      Flame.Sheath sheath(double var1) {
         double[] var3 = new double[13];
         int var4 = 0;

         for (double var8 : new double[]{0.0, this.core, (this.core + this.flame) / 2.0, this.flame}) {
            if (var4 == 0 || var8 > var3[var4 - 1] + 1.0E-6) {
               var3[var4++] = var8;
            }
         }

         double var11 = Math.max(this.flame, 0.001);

         for (int var12 = 1; var12 <= 8 && var1 > var11; var12++) {
            var3[var4++] = var11 * Math.pow(var1 / var11, var12 / 8.0);
         }

         double[] var13 = Arrays.copyOf(var3, var4);
         double[] var14 = new double[var4];
         int[] var9 = new int[var4];

         for (int var10 = 0; var10 < var4; var10++) {
            var14[var10] = this.luminance(var13[var10]);
            var9[var10] = FlameModel.color(this.temperature(var13[var10]));
         }

         return new Flame.Sheath(var13, var14, var9);
      }
   }
}
