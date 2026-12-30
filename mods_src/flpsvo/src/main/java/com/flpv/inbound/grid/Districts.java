package com.flpv.inbound.grid;

public final class Districts {
   public static final int CELL = 5;
   private static final double JITTER = 0.8;

   private Districts() {
   }

   public static long of(int var0, int var1) {
      double var2 = var0 * 16 + 8;
      double var4 = var1 * 16 + 8;
      int var6 = Math.floorDiv(var0, 5);
      int var7 = Math.floorDiv(var1, 5);
      long var8 = 0L;
      double var10 = Double.MAX_VALUE;

      for (int var12 = -2; var12 <= 2; var12++) {
         for (int var13 = -2; var13 <= 2; var13++) {
            int var14 = var6 + var12;
            int var15 = var7 + var13;
            double var16 = seedX(var14, var15) - var2;
            double var18 = seedZ(var14, var15) - var4;
            double var20 = var16 * var16 + var18 * var18;
            if (var20 < var10) {
               var10 = var20;
               var8 = key(var14, var15);
            }
         }
      }

      return var8;
   }

   public static long key(int var0, int var1) {
      return var0 & 4294967295L | (var1 & 4294967295L) << 32;
   }

   public static int cellX(long var0) {
      return (int)var0;
   }

   public static int cellZ(long var0) {
      return (int)(var0 >>> 32);
   }

   public static double seedX(long var0) {
      return seedX(cellX(var0), cellZ(var0));
   }

   public static double seedZ(long var0) {
      return seedZ(cellX(var0), cellZ(var0));
   }

   private static double seedX(int var0, int var1) {
      return (var0 + 0.5 + 0.8 * (unit(var0, var1, 1) - 0.5)) * 5.0 * 16.0;
   }

   private static double seedZ(int var0, int var1) {
      return (var1 + 0.5 + 0.8 * (unit(var0, var1, 2) - 0.5)) * 5.0 * 16.0;
   }

   public static double unit(long var0, int var2) {
      return unit(cellX(var0), cellZ(var0), var2);
   }

   private static double unit(int var0, int var1, int var2) {
      long var3 = var0 * -7046029254386353131L ^ var1 * -4417276706812531889L ^ var2 * 1609587929392839161L;
      var3 = (var3 ^ var3 >>> 30) * -4658895280553007687L;
      var3 = (var3 ^ var3 >>> 27) * -7723592293110705685L;
      var3 ^= var3 >>> 31;
      return (var3 >>> 11) * 1.110223E-16F;
   }
}
