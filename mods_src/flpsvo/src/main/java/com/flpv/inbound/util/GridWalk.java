package com.flpv.inbound.util;

public final class GridWalk {
   private GridWalk() {
   }

   public static double walk(double var0, double var2, double var4, double var6, double var8, GridWalk.Visitor var10) {
      return walk(var0, var2, var4, var6, var8, (var1, var2x, var3, var5) -> var10.visit(var1, var2x));
   }

   public static double walk(double var0, double var2, double var4, double var6, double var8, GridWalk.SpanVisitor var10) {
      double var11 = var4 - var0;
      double var13 = var6 - var2;
      int var15 = cell(var0, var8);
      int var16 = cell(var2, var8);
      int var17 = cell(var4, var8);
      int var18 = cell(var6, var8);
      int var19 = var11 > 0.0 ? 1 : -1;
      int var20 = var13 > 0.0 ? 1 : -1;
      double var21 = var11 == 0.0 ? Double.POSITIVE_INFINITY : ((var19 > 0 ? var15 + 1 : var15) * var8 - var0) / var11;
      double var23 = var13 == 0.0 ? Double.POSITIVE_INFINITY : ((var20 > 0 ? var16 + 1 : var16) * var8 - var2) / var13;
      double var25 = var11 == 0.0 ? Double.POSITIVE_INFINITY : var8 / Math.abs(var11);
      double var27 = var13 == 0.0 ? Double.POSITIVE_INFINITY : var8 / Math.abs(var13);
      double var29 = 0.0;

      do {
         boolean var31 = var15 == var17 && var16 == var18;
         if (!var10.visit(var15, var16, var29, var31 ? 1.0 : Math.min(1.0, Math.min(var21, var23)))) {
            return var29;
         }

         if (var31) {
            return 1.0;
         }

         if (var21 < var23) {
            var29 = var21;
            var21 += var25;
            var15 += var19;
         } else {
            var29 = var23;
            var23 += var27;
            var16 += var20;
         }
      } while (!(var29 >= 1.0));

      return 1.0;
   }

   private static int cell(double var0, double var2) {
      return (int)Math.floor(var0 / var2);
   }

   @FunctionalInterface
   public interface SpanVisitor {
      boolean visit(int var1, int var2, double var3, double var5);
   }

   @FunctionalInterface
   public interface Visitor {
      boolean visit(int var1, int var2);
   }
}
