package com.flpv.data;

import java.util.Base64;

public final class FLPVSignatureData {
   public static final int GRID_W = 256;
   public static final int GRID_H = 96;
   public static final int MAX_STROKES = 12;
   public static final int MAX_STROKE_POINTS = 96;
   public static final int MAX_TOTAL_POINTS = 360;
   public static final int MAX_BYTES = 732;
   private static final int MIN_TOTAL_POINTS = 10;
   private static final int MIN_WIDTH = 24;
   public static final byte[] EMPTY = new byte[0];

   private FLPVSignatureData() {
   }

   public static boolean isValid(byte[] var0) {
      if (var0 != null && var0.length != 0 && var0.length <= 732) {
         int var1 = 0;
         int var2 = 0;
         int var3 = 0;
         int var4 = Integer.MAX_VALUE;
         int var5 = Integer.MIN_VALUE;

         while (var1 < var0.length) {
            int var6 = var0[var1++] & 255;
            if (var6 < 1 || var6 > 96 || var1 + var6 * 2 > var0.length) {
               return false;
            }

            if (++var2 > 12) {
               return false;
            }

            var3 += var6;
            if (var3 > 360) {
               return false;
            }

            for (int var7 = 0; var7 < var6; var7++) {
               int var8 = var0[var1++] & 255;
               int var9 = var0[var1++] & 255;
               if (var9 >= 96) {
                  return false;
               }

               var4 = Math.min(var4, var8);
               var5 = Math.max(var5, var8);
            }
         }

         return var3 >= 10 && var5 - var4 >= 24;
      } else {
         return false;
      }
   }

   public static String toBase64(byte[] var0) {
      return var0 != null && var0.length != 0 ? Base64.getEncoder().encodeToString(var0) : "";
   }

   public static byte[] fromBase64(String var0) {
      if (var0 != null && !var0.isBlank() && var0.length() <= 1464) {
         try {
            byte[] var1 = Base64.getDecoder().decode(var0);
            return isValid(var1) ? var1 : EMPTY;
         } catch (IllegalArgumentException var2) {
            return EMPTY;
         }
      } else {
         return EMPTY;
      }
   }
}
