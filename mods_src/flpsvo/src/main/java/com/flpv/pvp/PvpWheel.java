package com.flpv.pvp;

public final class PvpWheel {
   public static final int TURNS = 6;

   private PvpWheel() {
   }

   public static double finalAngle(double var0, double var2) {
      double var4 = ((-var2 * 360.0 - var0) % 360.0 + 360.0) % 360.0;
      return var0 + 2160.0 + var4;
   }

   public static double ease(double var0) {
      double var2 = Math.max(0.0, Math.min(1.0, var0));
      double var4 = 1.0 - var2;
      return 1.0 - var4 * var4 * var4 * var4;
   }

   public static int sliceAt(long[] var0, double var1) {
      long var3 = 0L;

      for (long var8 : var0) {
         var3 += var8;
      }

      if (var3 > 0L && var0.length != 0) {
         double var10 = (-var1 % 360.0 + 360.0) % 360.0 / 360.0 * var3;
         long var11 = 0L;

         for (int var9 = 0; var9 < var0.length; var9++) {
            var11 += var0[var9];
            if (var10 < var11) {
               return var9;
            }
         }

         return var0.length - 1;
      } else {
         return -1;
      }
   }
}
