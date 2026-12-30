package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.far.Sightline;
import java.util.ArrayList;
import java.util.List;

public final class TerrainEcho {
   public static final int RAYS = 72;
   public static final double RANGE = 4096.0;
   static final double NEAR = 24.0;
   static final double STEP_SHARE = 0.03;
   static final double STEP_MIN = 8.0;
   static final double STEP_MAX = 96.0;
   static final double ALBEDO = 0.8;
   static final double FLAT = 0.1;
   static final double STEEP = 0.25;
   static final double SHADOW = 0.25;
   static final double LIFT_DB = 12.0;
   static final double CAP_DB = -3.0;
   static final double FLOOR_DB = -45.0;
   static final double MIN_DELAY = 2.0;

   private TerrainEcho() {
   }

   static double step(double var0) {
      return Math.max(8.0, Math.min(96.0, var0 * 0.03));
   }

   public static List<TerrainEcho.Reflection> trace(
      Sightline.Heights var0, double var1, double var3, double var5, double var7, double var9, double var11, TerrainEcho.Blast var13
   ) {
      ArrayList var14 = new ArrayList();

      for (int var15 = 0; var15 < 72; var15++) {
         ray(var0, var15, 72, 4096.0, var1, var3, var5, var7, var9, var11, var13, var14);
      }

      return var14;
   }

   public static void ray(
      Sightline.Heights var0,
      int var1,
      int var2,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      TerrainEcho.Blast var17,
      List<TerrainEcho.Reflection> var18
   ) {
      double var19 = (Math.PI * 2) * var1 / var2;
      double var21 = (Math.PI * 2) / var2;
      double var23 = Math.cos(var19);
      double var25 = Math.sin(var19);
      double var27 = Math.sqrt((var5 - var11) * (var5 - var11) + (var7 - var13) * (var7 - var13) + (var9 - var15) * (var9 - var15));
      double var29 = var17.arrivalTicks(var27);
      double var31 = var17.pressure(var27);
      if (var31 > 0.0) {
         double var33 = Double.NaN;
         double var35 = Double.NaN;
         double var37 = 0.0;

         for (double var39 = 24.0; var39 <= var3; var39 += step(var39)) {
            double var41 = var5 + var23 * var39;
            double var43 = var9 + var25 * var39;
            double var45 = var0.at((int)Math.floor(var41), (int)Math.floor(var43));
            if (!Double.isNaN(var45)) {
               double var47 = (var45 - var7) / var39;
               double var49 = var35;
               double var51 = var37;
               var35 = var45;
               var37 = var39;
               if (Double.isNaN(var33)) {
                  var33 = var47;
               } else if (!(var47 <= var33)) {
                  double var53 = Math.atan(var47) - Math.atan(var33);
                  var33 = var47;
                  double var55 = var53 * var21 * Math.cos(Math.atan(var47));
                  double[] var57 = normal(var0, var41, var43, step(var39), var23, var25, var45, var49, var39 - var51);
                  double var58 = var41 - var11;
                  double var60 = var45 - var13;
                  double var62 = var43 - var15;
                  double var64 = Math.sqrt(var58 * var58 + var60 * var60 + var62 * var62);
                  if (!(var64 < 1.0)) {
                     double var66 = -(var58 * var57[0] + var60 * var57[1] + var62 * var57[2]) / var64;
                     if (!(var66 <= 0.0)) {
                        double var68 = var5 - var41;
                        double var70 = var7 - var45;
                        double var72 = var9 - var43;
                        double var74 = Math.sqrt(var68 * var68 + var70 * var70 + var72 * var72);
                        if (!(var68 * var57[0] + var70 * var57[1] + var72 * var57[2] <= 0.0)) {
                           double var76 = Math.min(var17.pressure(var64) / var31, var27 / var64);
                           double var78 = 1.0 - var57[1] * var57[1];
                           double var80 = 0.8 * (0.1 + 0.9 * Math.min(1.0, var78 / 0.25)) * var66 * var55 / Math.PI * var76 * var76;
                           if (var80 > 0.0) {
                              double var82 = arrival(var17, var41, var45, var43, var5, var7, var9, var11, var13, var15) - var29;
                              if (!(var82 < 2.0)) {
                                 if (Sightline.trace(var0, var11, var13, var15, var41, var45 + 1.0, var43).pathDifference() > 0.0) {
                                    var80 *= 0.25;
                                 }

                                 double var84 = Math.min(-3.0, 10.0 * Math.log10(var80) + 12.0);
                                 if (!(var84 < -45.0)) {
                                    double var86 = var82;
                                    double var88 = var82;
                                    double var90 = var21 / 2.0;

                                    for (int var92 = 0; var92 < 4; var92++) {
                                       double var93 = var92 < 2 ? var51 : var39;
                                       double var95 = var92 < 2 ? var49 : var45;
                                       double var97 = var19 + (var92 % 2 == 0 ? -var90 : var90);
                                       double var99 = arrival(
                                             var17,
                                             var5 + Math.cos(var97) * var93,
                                             var95,
                                             var9 + Math.sin(var97) * var93,
                                             var5,
                                             var7,
                                             var9,
                                             var11,
                                             var13,
                                             var15
                                          )
                                          - var29;
                                       var86 = Math.min(var86, var99);
                                       var88 = Math.max(var88, var99);
                                    }

                                    var18.add(
                                       new TerrainEcho.Reflection(
                                          var41, var45, var43, var19, var82, Math.pow(10.0, var84 / 10.0), var64 + var74 - var27, var74, var86, var88 - var86
                                       )
                                    );
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   static double arrival(
      TerrainEcho.Blast var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17
   ) {
      double var19 = Math.sqrt((var1 - var13) * (var1 - var13) + (var3 - var15) * (var3 - var15) + (var5 - var17) * (var5 - var17));
      double var21 = Math.sqrt((var1 - var7) * (var1 - var7) + (var3 - var9) * (var3 - var9) + (var5 - var11) * (var5 - var11));
      return var0.arrivalTicks(var19) + var21 / 17.15;
   }

   static double[] normal(Sightline.Heights var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15) {
      double var17 = Math.max(2.0, var5 / 2.0);
      double var19 = var0.at((int)Math.floor(var1 + var17), (int)Math.floor(var3));
      double var21 = var0.at((int)Math.floor(var1 - var17), (int)Math.floor(var3));
      double var23 = var0.at((int)Math.floor(var1), (int)Math.floor(var3 + var17));
      double var25 = var0.at((int)Math.floor(var1), (int)Math.floor(var3 - var17));
      double var27;
      double var29;
      if (!Double.isNaN(var19) && !Double.isNaN(var21) && !Double.isNaN(var23) && !Double.isNaN(var25)) {
         var27 = (var19 - var21) / (2.0 * var17);
         var29 = (var23 - var25) / (2.0 * var17);
      } else {
         double var31 = !Double.isNaN(var13) && !(var15 <= 0.0) ? (var11 - var13) / var15 : 0.0;
         var27 = var7 * var31;
         var29 = var9 * var31;
      }

      double var33 = Math.sqrt(var27 * var27 + 1.0 + var29 * var29);
      return new double[]{-var27 / var33, 1.0 / var33, -var29 / var33};
   }

   public interface Blast {
      double arrivalTicks(double var1);

      double pressure(double var1);
   }

   public record Reflection(
      double x, double y, double z, double azimuth, double delay, double energy, double extraPath, double distance, double early, double spread
   ) {
      public double gain() {
         return Math.sqrt(this.energy);
      }
   }
}
