package com.flpv.inbound.client.far;

public final class Sightline {
   public static final int MAX_SAMPLES = 64;
   public static final double STEP = 16.0;
   private static final double TOLERANCE = 0.5;

   private Sightline() {
   }

   public static Sightline.Result trace(Sightline.Heights var0, double var1, double var3, double var5, double var7, double var9, double var11) {
      double var13 = var7 - var1;
      double var15 = var9 - var3;
      double var17 = var11 - var5;
      double var19 = Math.sqrt(var13 * var13 + var17 * var17);
      int var21 = (int)Math.min(64.0, Math.ceil(var19 / 16.0));
      if (var21 < 2) {
         return Sightline.Result.OPEN;
      } else {
         double var22 = Math.sqrt(var19 * var19 + var15 * var15);
         double var24 = 0.0;
         double var26 = 0.0;

         for (int var28 = 1; var28 < var21; var28++) {
            double var29 = (double)var28 / var21;
            double var31 = var0.at((int)Math.floor(var1 + var13 * var29), (int)Math.floor(var5 + var17 * var29));
            if (!Double.isNaN(var31)) {
               if (var31 > var3 + var15 * var29 + 0.5) {
                  double var33 = Math.sqrt(var29 * var19 * var29 * var19 + (var31 - var3) * (var31 - var3));
                  double var35 = Math.sqrt((1.0 - var29) * var19 * (1.0 - var29) * var19 + (var9 - var31) * (var9 - var31));
                  var24 = Math.max(var24, var33 + var35 - var22);
               }

               var26 = Math.max(var26, (var31 - var9) / (1.0 - var29) + var9 - var3);
            }
         }

         return new Sightline.Result(var24, var26);
      }
   }

   @FunctionalInterface
   public interface Heights {
      double at(int var1, int var2);
   }

   public record Result(double pathDifference, double hidden) {
      public static final Sightline.Result OPEN = new Sightline.Result(0.0, 0.0);
   }
}
