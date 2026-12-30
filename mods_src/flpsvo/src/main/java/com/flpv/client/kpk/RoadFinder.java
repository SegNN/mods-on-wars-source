package com.flpv.client.kpk;

import java.util.Arrays;

final class RoadFinder {
   static final int CELL = 4;
   private static final int ROAD = 2;
   private static final int TRACK = 7;
   private static final int GROUND = 11;
   private static final int WATER = 90;
   final int w;
   final int h;
   private final byte[] cost;
   private static final int[] DX = new int[]{1, -1, 0, 0, 1, 1, -1, -1};
   private static final int[] DY = new int[]{0, 0, 1, -1, 1, -1, 1, -1};

   RoadFinder(int var1, int var2, RoadFinder.Pixels var3) {
      this.w = Math.max(1, var1 / 4);
      this.h = Math.max(1, var2 / 4);
      this.cost = new byte[this.w * this.h];

      for (int var4 = 0; var4 < this.h; var4++) {
         for (int var5 = 0; var5 < this.w; var5++) {
            int var6 = 0;
            int var7 = 0;
            int var8 = 0;

            for (int var9 = 0; var9 < 4; var9++) {
               for (int var10 = 0; var10 < 4; var10++) {
                  int var11 = var3.rgb(var5 * 4 + var10, var4 * 4 + var9);
                  int var12 = var11 >> 16 & 0xFF;
                  int var13 = var11 >> 8 & 0xFF;
                  int var14 = var11 & 0xFF;
                  int var15 = Math.max(var12, Math.max(var13, var14));
                  int var16 = Math.min(var12, Math.min(var13, var14));
                  if (var14 > var12 + 40 && var14 > var13 + 25) {
                     var7++;
                  } else if (var15 < 150 && var15 - var16 < 26) {
                     var6++;
                  } else if (var15 < 190 && var12 > var14 + 30) {
                     var8++;
                  }
               }
            }

            this.cost[var4 * this.w + var5] = (byte)(var7 >= 6 ? 90 : (var6 >= 4 ? 2 : (var6 + var8 >= 3 ? 7 : 11)));
         }
      }

      byte[] var17 = (byte[])this.cost.clone();

      for (int var18 = 0; var18 < this.h; var18++) {
         for (int var19 = 0; var19 < this.w; var19++) {
            if (var17[var18 * this.w + var19] == 2) {
               int var20 = 0;

               for (int var21 = -1; var21 <= 1; var21++) {
                  for (int var22 = -1; var22 <= 1; var22++) {
                     if ((var22 | var21) != 0
                        && var19 + var22 >= 0
                        && var19 + var22 < this.w
                        && var18 + var21 >= 0
                        && var18 + var21 < this.h
                        && var17[(var18 + var21) * this.w + var19 + var22] == 2) {
                        var20++;
                     }
                  }
               }

               if (var20 < 2) {
                  this.cost[var18 * this.w + var19] = 7;
               }
            }
         }
      }
   }

   boolean road(int var1, int var2) {
      return this.cost[var2 * this.w + var1] == 2;
   }

   int[] route(int var1, int var2, int var3, int var4) {
      if (var1 >= 0 && var2 >= 0 && var1 < this.w && var2 < this.h && var3 >= 0 && var4 >= 0 && var3 < this.w && var4 < this.h) {
         int var5 = var2 * this.w + var1;
         int var6 = var4 * this.w + var3;
         int[] var7 = new int[this.w * this.h];
         Arrays.fill(var7, Integer.MAX_VALUE);
         byte[] var8 = new byte[this.w * this.h];
         long[] var9 = new long[16384];
         int var10 = 0;
         var7[var5] = 0;
         var9[var10++] = var5;

         while (var10 > 0) {
            long var11 = var9[0];
            long var13 = var9[--var10];
            int var15 = 0;

            while (true) {
               int var16 = 2 * var15 + 1;
               if (var16 >= var10) {
                  var9[var15] = var13;
                  break;
               }

               if (var16 + 1 < var10 && var9[var16 + 1] < var9[var16]) {
                  var16++;
               }

               if (var9[var16] >= var13) {
                  var9[var15] = var13;
                  break;
               }

               var9[var15] = var9[var16];
               var15 = var16;
            }

            var15 = (int)(var11 & 4294967295L);
            if (var15 == var6) {
               break;
            }

            int var32 = var15 % this.w;
            int var17 = var15 / this.w;
            int var18 = var7[var15];
            if ((int)(var11 >>> 32) <= var18 + guess(var32, var17, var3, var4)) {
               for (int var19 = 0; var19 < 8; var19++) {
                  int var20 = var32 + DX[var19];
                  int var21 = var17 + DY[var19];
                  if (var20 >= 0 && var21 >= 0 && var20 < this.w && var21 < this.h) {
                     int var22 = var21 * this.w + var20;
                     int var23 = var18 + (this.cost[var15] + this.cost[var22]) * (var19 < 4 ? 5 : 7);
                     if (var23 < var7[var22]) {
                        var7[var22] = var23;
                        var8[var22] = (byte)var19;
                        if (var10 == var9.length) {
                           var9 = Arrays.copyOf(var9, var10 * 2);
                        }

                        long var24 = (long)(var23 + guess(var20, var21, var3, var4)) << 32 | var22;

                        int var26;
                        for (var26 = var10++; var26 > 0 && var9[(var26 - 1) / 2] > var24; var26 = (var26 - 1) / 2) {
                           var9[var26] = var9[(var26 - 1) / 2];
                        }

                        var9[var26] = var24;
                     }
                  }
               }
            }
         }

         if (var7[var6] == Integer.MAX_VALUE) {
            return null;
         } else {
            int var28 = 1;

            for (int var12 = var6; var12 != var5; var12 -= DY[var8[var12]] * this.w + DX[var8[var12]]) {
               var28++;
            }

            int[] var29 = new int[var28 * 2];
            int var30 = var6;

            for (int var14 = var28 - 1; var14 >= 0; var14--) {
               var29[var14 * 2] = var30 % this.w;
               var29[var14 * 2 + 1] = var30 / this.w;
               if (var30 != var5) {
                  var30 -= DY[var8[var30]] * this.w + DX[var8[var30]];
               }
            }

            return var29;
         }
      } else {
         return null;
      }
   }

   private static int guess(int var0, int var1, int var2, int var3) {
      int var4 = Math.abs(var0 - var2);
      int var5 = Math.abs(var1 - var3);
      int var6 = Math.min(var4, var5);
      return 4 * (5 * (Math.max(var4, var5) - var6) + 7 * var6);
   }

   interface Pixels {
      int rgb(int var1, int var2);
   }
}
