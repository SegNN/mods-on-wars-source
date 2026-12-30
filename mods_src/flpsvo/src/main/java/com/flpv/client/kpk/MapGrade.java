package com.flpv.client.kpk;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;

public final class MapGrade {
   private static final int WATER = -7445962;
   private static final int WOOD = -10324896;
   private static final int EARTH = -13219748;

   private MapGrade() {
   }

   static int tone(int var0, int var1, int var2) {
      int var3 = (var0 * 3 + var1 * 6 + var2) / 10;
      if (var2 > 200 && var0 < 190) {
         return -7445962;
      } else if (var1 > var0 + 8 && var1 > var2 + 8) {
         return -10324896;
      } else {
         return var0 > var2 + 18 && var3 < 204 ? -13219748 : 0xFF000000 | 49 + var3 * 110 / 255 << 16 | 41 + var3 * 104 / 255 << 8 | 34 + var3 * 96 / 255;
      }
   }

   static NativeImage graded(NativeImage var0) {
      try {
         int var1 = var0.getWidth();
         int var2 = var0.getHeight();
         NativeImage var3 = new NativeImage(var1, var2, false);
         int[][] var4 = new int[][]{row(var0, 0), row(var0, 0), row(var0, Math.min(1, var2 - 1))};

         for (int var5 = 0; var5 < var2; var5++) {
            for (int var6 = 0; var6 < var1; var6++) {
               int var7 = var6 * 3;
               var3.setPixelRGBA(var6, var5, tone(sum(var4, var7), sum(var4, var7 + 1), sum(var4, var7 + 2)));
            }

            var4[0] = var4[1];
            var4[1] = var4[2];
            var4[2] = row(var0, Math.min(var2 - 1, var5 + 2));
         }

         return var3;
      } catch (OutOfMemoryError | RuntimeException var8) {
         FLPV.LOGGER.warn("The tone of the map failed, the plain picture is used: {}", var8.toString());
         return null;
      }
   }

   private static int sum(int[][] var0, int var1) {
      return var0[0][var1] + 2 * var0[1][var1] + var0[2][var1] >> 4;
   }

   private static int[] row(NativeImage var0, int var1) {
      int var2 = var0.getWidth();
      int[] var3 = new int[var2];
      int[] var4 = new int[var2 * 3];

      for (int var5 = 0; var5 < var2; var5++) {
         var3[var5] = var0.getPixelRGBA(var5, var1);
      }

      for (int var10 = 0; var10 < var2; var10++) {
         int var6 = var3[Math.max(0, var10 - 1)];
         int var7 = var3[var10];
         int var8 = var3[Math.min(var2 - 1, var10 + 1)];

         for (int var9 = 0; var9 < 3; var9++) {
            var4[var10 * 3 + var9] = (var6 >> 8 * var9 & 0xFF) + 2 * (var7 >> 8 * var9 & 0xFF) + (var8 >> 8 * var9 & 0xFF);
         }
      }

      return var4;
   }
}
