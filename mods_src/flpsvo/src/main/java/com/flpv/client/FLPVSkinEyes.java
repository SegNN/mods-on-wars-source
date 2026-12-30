package com.flpv.client;

import com.flpv.FLPV;
import com.mojang.blaze3d.platform.NativeImage;

public final class FLPVSkinEyes {
   private static int reported;

   private FLPVSkinEyes() {
   }

   private static void report(String var0) {
      if (reported++ < 6) {
         FLPV.LOGGER.info("FrontPunch: skin eye atlas: {}", var0);
      }
   }

   public static void called() {
      report("the skin loader was reached");
   }

   private static int alpha(int var0) {
      return var0 >>> 24;
   }

   public static boolean writeAtlas(int[] var0) {
      if (var0 != null && var0.length >= 4096) {
         int[] var1 = new int[4];
         int[] var2 = new int[]{9, 10, 13, 14};

         for (int var3 = 0; var3 < 4; var3++) {
            var1[var3] = var0[768 + var2[var3]];
            if (alpha(var1[var3]) != 255) {
               return false;
            }
         }

         int var8 = var0[779];
         int var4 = var0[780];
         if (alpha(var8) == 255 && alpha(var4) == 255) {
            int var5 = -16777216;

            for (byte var6 = 0; var6 < 24; var6 += 8) {
               int var7 = ((var8 >> var6 & 0xFF) + (var4 >> var6 & 0xFF)) / 2;
               var5 |= var7 << var6;
            }

            for (int var9 = 0; var9 < 4; var9++) {
               var0[132 + var9] = var5;
               var0[196 + var9] = var1[var9];
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void apply(NativeImage var0) {
      if (var0 != null && var0.getWidth() == 64 && var0.getHeight() >= 64) {
         for (int var1 = 2; var1 < 4; var1++) {
            for (int var2 = 4; var2 < 8; var2++) {
               if ((var0.getPixelRGBA(var2, var1) & 16777215) != 0) {
                  report("skin skipped, the corner is not empty");
                  return;
               }
            }
         }

         int[] var8 = new int[4];
         int[] var9 = new int[]{9, 10, 13, 14};

         for (int var3 = 0; var3 < 4; var3++) {
            var8[var3] = var0.getPixelRGBA(var9[var3], 12);
            if (alpha(var8[var3]) != 255) {
               report("skin skipped, the face is not opaque");
               return;
            }
         }

         int var10 = var0.getPixelRGBA(11, 12);
         int var4 = var0.getPixelRGBA(12, 12);
         if (alpha(var10) == 255 && alpha(var4) == 255) {
            int var5 = -16777216;

            for (byte var6 = 0; var6 < 24; var6 += 8) {
               int var7 = ((var10 >> var6 & 0xFF) + (var4 >> var6 & 0xFF)) / 2;
               var5 |= var7 << var6;
            }

            for (int var11 = 0; var11 < 4; var11++) {
               var0.setPixelRGBA(4 + var11, 2, var5);
               var0.setPixelRGBA(4 + var11, 3, var8[var11]);
            }

            report("atlas written");
         } else {
            report("skin skipped, the face is not opaque");
         }
      } else {
         report("skin skipped, size " + (var0 == null ? "null" : var0.getWidth() + "x" + var0.getHeight()));
      }
   }
}
