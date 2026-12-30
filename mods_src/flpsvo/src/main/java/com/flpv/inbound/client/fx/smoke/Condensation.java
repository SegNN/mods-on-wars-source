package com.flpv.inbound.client.fx.smoke;

import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.nuclear.model.ChemicalFront;
import com.flpv.inbound.nuclear.model.HobBlast;
import org.jetbrains.annotations.Nullable;

public final class Condensation {
   private static final int RINGS = 24;
   private static final int DIRECTIONS = 48;
   private static final double P0 = 101325.0;
   private static final double T0 = 288.15;
   private static final double RV = 461.5;
   private static final double RD = 287.05;
   private static final double CP = 1005.0;
   private static final double LV = 2450000.0;
   private static final double DROP_EXTINCTION = 90.00000000000001;
   @Nullable
   private final ChemicalFront front;
   private final double humidity;
   private final double[] radius = new double[24];
   private final double[] volume = new double[24];
   private final double[] arrival = new double[24];
   private final double[] phase = new double[24];
   public final double reach;
   public final double life;

   public Condensation(double var1, boolean var3, double var4) {
      this.humidity = Math.max(0.0, Math.min(1.0, var4));
      if (!(var1 <= 0.0) && !(this.humidity <= 0.0)) {
         this.front = ChemicalFront.cached(var1, var3);
         double var6 = Math.max(0.5, 0.6 * Math.cbrt(var1));
         double var8 = BlastModel.rangeForSurfaceOverpressure(20.0, var1);
         double var10 = 0.0;
         double var12 = 0.0;

         for (int var14 = 0; var14 < 24; var14++) {
            double var15 = var6 * Math.pow(var8 / var6, var14 / 24.0);
            double var17 = var6 * Math.pow(var8 / var6, (var14 + 1.0) / 24.0);
            double var19 = Math.sqrt(var15 * var17);
            this.radius[var14] = var19;
            this.volume[var14] = (var3 ? 2 : 4) * Math.PI / 3.0 * (var17 * var17 * var17 - var15 * var15 * var15);
            this.arrival[var14] = this.front.arrivalSeconds(var19);
            this.phase[var14] = BlastModel.chemicalPhaseSeconds(var19, var1, var3);
            double var21 = 90.00000000000001
               * water(this.front.kpa(var19), -Math.min(50662.5, 1000.0 * this.front.kpa(var19) / Math.exp(2.0)), this.humidity)
               * 2.0
               * Math.sqrt(2.0 * var19 * 3.0 * this.phase[var14] * 343.0);
            if (var21 >= 0.02) {
               var10 = var17;
               var12 = this.arrival[var14] + 8.0 * this.phase[var14];
            }
         }

         this.reach = var10;
         this.life = var12;
      } else {
         this.front = null;
         this.reach = this.life = 0.0;
      }
   }

   public static double saturation(double var0) {
      double var2 = var0 - 273.15;
      return 610.94 * Math.exp(17.625 * var2 / (243.04 + var2));
   }

   public static double temperature(double var0, double var2) {
      double var4 = 101325.0 + 1000.0 * var0;
      double var6 = HobBlast.densityRatio(1000.0 * var0);
      return 288.15 * var4 / 101325.0 / var6 * Math.pow((101325.0 + var2) / var4, 0.2857142857142857);
   }

   public static double water(double var0, double var2, double var4) {
      if (!(var2 >= 0.0) && !(var4 <= 0.0)) {
         double var6 = 101325.0 + var2;
         double var8 = temperature(var0, var2);
         double var10 = Math.max(0.0, Math.min(1.0, var4)) * saturation(288.15) * var6 / 101325.0;
         if (var10 <= saturation(var8)) {
            return 0.0;
         } else {
            double var12 = var6 / (287.05 * var8);
            double var14 = var8;
            double var16 = 388.15;

            for (int var18 = 0; var18 < 24; var18++) {
               double var19 = 0.5 * (var14 + var16);
               double var21 = Math.max(0.0, (var10 - saturation(var19)) / (461.5 * var19));
               if (var19 - var8 < 2450000.0 * var21 / (var12 * 1005.0)) {
                  var14 = var19;
               } else {
                  var16 = var19;
               }
            }

            double var23 = 0.5 * (var14 + var16);
            return Math.max(0.0, (var10 - saturation(var23)) / (461.5 * var23));
         }
      } else {
         return 0.0;
      }
   }

   public double density(double var1, double var3) {
      if (this.front == null) {
         return 0.0;
      } else {
         double var5 = BlastModel.chemicalPhaseSeconds(var1, this.front.tntKg, this.front.surface);
         double var7 = (var3 - this.front.arrivalSeconds(var1)) / var5;
         if (!(var7 <= 1.0) && !(var7 >= 8.0)) {
            double var9 = this.front.kpa(var1);
            double var11 = Math.min(50662.5, 1000.0 * var9 * (var7 - 1.0) * Math.exp(-var7));
            double var13 = Math.min(1.0, 8.0 - var7);
            return water(var9, -var11 * var13 * var13 * (3.0 - 2.0 * var13), this.humidity);
         } else {
            return 0.0;
         }
      }
   }

   public void bounds(double var1, SmokeBounds var3) {
      if (!(var1 <= 0.0) && !(var1 >= this.life) && !(this.reach <= 0.0)) {
         double var4 = this.reach * 2.4000000000000004;
         var3.box(-var4, -var4, -var4, var4, var4, var4);
      }
   }

   public void blobs(double var1, CloudModel.Blobs var3) {
      if (this.front != null && !(var1 <= 0.0) && !(var1 >= this.life) && !(this.reach <= 0.0)) {
         for (int var4 = 0; var4 < 24; var4++) {
            double var5 = this.radius[var4];
            double var7 = var5 > this.reach ? 0.0 : this.density(var5, var1) * this.volume[var4] / 48.0;
            if (var7 <= 0.0) {
               for (int var18 = 0; var18 < 48; var18++) {
                  var3.blob(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 288.15, 0.0);
               }
            } else {
               double var9 = Math.min(0.14 * var5, Math.max(0.0, this.front.radiusAt(var1) - var5) / 4.0);
               if (!(var9 <= 0.0)) {
                  for (int var11 = 0; var11 < 48; var11++) {
                     double var12 = (var11 + 0.5) / 48.0;
                     if (!this.front.surface) {
                        var12 = 2.0 * var12 - 1.0;
                     }

                     double var14 = Math.sqrt(1.0 - var12 * var12);
                     double var16 = var11 * Math.PI * (3.0 - Math.sqrt(5.0));
                     var3.blob(var5 * var14 * Math.cos(var16), var5 * var12, var5 * var14 * Math.sin(var16), var9, var9, 0.0, 0.0, var7, 288.15, 0.0);
                  }
               }
            }
         }
      }
   }
}
