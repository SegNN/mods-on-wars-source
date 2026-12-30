package com.flpv.client.heads;

import com.flpv.client.FLPVSkinEyes;
import com.flpv.heads.HeadFormat;

public final class HeadCompose {
   public static final boolean TRANSPARENT_HEAD_HAT_ERASES = false;

   private HeadCompose() {
   }

   public static boolean ready(int[] var0, int var1, int var2) {
      if (var0 != null && var1 == 64 && var2 >= 64 && var0.length >= var1 * var2) {
         for (int var3 = 8; var3 < 16; var3++) {
            for (int var4 = 8; var4 < 16; var4++) {
               if (var0[var3 * 64 + var4] >>> 24 != 0) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public static int[] compose(int[] var0, int var1, int var2, byte[] var3) {
      if (ready(var0, var1, var2) && HeadFormat.clientOk(var3)) {
         int[] var4 = (int[])var0.clone();

         for (int var5 = 0; var5 < 16; var5++) {
            for (int var6 = 0; var6 < 64; var6++) {
               if (HeadFormat.inFace(var6, var5)) {
                  int var7 = (var5 * 64 + var6) * 4;
                  int var8 = var3[var7] & 255;
                  int var9 = var3[var7 + 1] & 255;
                  int var10 = var3[var7 + 2] & 255;
                  int var11 = var3[var7 + 3] & 255;
                  int var12 = var5 * 64 + var6;
                  if (var6 < 32 || var11 == 255) {
                     var4[var12] = var11 << 24 | var10 << 16 | var9 << 8 | var8;
                  } else if (var11 != 0) {
                     var4[var12] = over(var8, var9, var10, var11, var4[var12]);
                  }
               }
            }
         }

         FLPVSkinEyes.writeAtlas(var4);
         return var4;
      } else {
         return null;
      }
   }

   static int over(int var0, int var1, int var2, int var3, int var4) {
      int var5 = var4 >>> 24;
      int var6 = var4 & 0xFF;
      int var7 = var4 >> 8 & 0xFF;
      int var8 = var4 >> 16 & 0xFF;
      int var9 = var5 * (255 - var3) / 255;
      int var10 = var3 + var9;
      if (var10 <= 0) {
         return 0;
      } else {
         int var11 = (var0 * var3 + var6 * var9) / var10;
         int var12 = (var1 * var3 + var7 * var9) / var10;
         int var13 = (var2 * var3 + var8 * var9) / var10;
         return var10 << 24 | var13 << 16 | var12 << 8 | var11;
      }
   }
}
