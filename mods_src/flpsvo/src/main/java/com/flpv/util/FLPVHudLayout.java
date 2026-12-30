package com.flpv.util;

public final class FLPVHudLayout {
   private FLPVHudLayout() {
   }

   public static boolean overlaps(int[] var0, int[] var1, int var2) {
      return var0 != null && var1 != null && var0.length >= 4 && var1.length >= 4
         ? var0[0] < var1[2] + var2 && var1[0] < var0[2] + var2 && var0[1] < var1[3] + var2 && var1[1] < var0[3] + var2
         : false;
   }

   public static boolean hideCapture(int[] var0, int[] var1) {
      return var1 != null;
   }
}
