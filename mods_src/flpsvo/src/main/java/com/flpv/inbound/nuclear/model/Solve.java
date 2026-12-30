package com.flpv.inbound.nuclear.model;

import java.util.function.DoubleUnaryOperator;

final class Solve {
   private Solve() {
   }

   static double decreasingRoot(DoubleUnaryOperator var0, double var1, double var3, double var5) {
      return decreasingRoot(var0, var1, var3, var5, 0.0);
   }

   static double decreasingRoot(DoubleUnaryOperator var0, double var1, double var3, double var5, double var7) {
      if (var0.applyAsDouble(var3) <= var1) {
         return var3;
      } else if (var0.applyAsDouble(var5) > var1) {
         return var5;
      } else {
         for (int var9 = 0; var9 < 100 && var5 - var3 > var7; var9++) {
            double var10 = Math.sqrt(var3 * var5);
            if (var0.applyAsDouble(var10) > var1) {
               var3 = var10;
            } else {
               var5 = var10;
            }
         }

         return Math.sqrt(var3 * var5);
      }
   }

   static double clamp(double var0, double var2, double var4) {
      return var0 < var2 ? var2 : Math.min(var0, var4);
   }
}
