package com.flpv.client.ui;

import com.flpv.data.FLPVSignatureData;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

public final class FLPVSignatureRenderer {
   private FLPVSignatureRenderer() {
   }

   public static List<int[]> decode(byte[] var0) {
      ArrayList var1 = new ArrayList();
      if (!FLPVSignatureData.isValid(var0)) {
         return var1;
      } else {
         int var2 = 0;

         while (var2 < var0.length) {
            int var3 = var0[var2++] & 255;
            int[] var4 = new int[var3 * 2];

            for (int var5 = 0; var5 < var3 * 2; var5++) {
               var4[var5] = var0[var2++] & 255;
            }

            var1.add(var4);
         }

         return var1;
      }
   }

   public static byte[] encode(List<int[]> var0) {
      ByteArrayOutputStream var1 = new ByteArrayOutputStream();

      for (int[] var3 : var0) {
         int var4 = var3.length / 2;
         if (var4 >= 1) {
            var1.write(var4);

            for (int var8 : var3) {
               var1.write(var8);
            }
         }
      }

      return var1.toByteArray();
   }

   public static void draw(FLPVPixelCanvas var0, List<int[]> var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (!var1.isEmpty()) {
         float var8 = Math.min(var4 / 256.0F, var5 / 96.0F);
         float var9 = var2 + (var4 - 256.0F * var8) / 2.0F;
         float var10 = var3 + (var5 - 96.0F * var8) / 2.0F;
         float var11 = Math.max(0.75F, var6 * var8);

         for (int[] var13 : var1) {
            int var14 = var13.length / 2;
            if (var14 == 1) {
               float var17 = var9 + var13[0] * var8;
               float var16 = var10 + var13[1] * var8;
               var0.line(var17, var16, var17, var16, var11, var7);
            } else {
               for (int var15 = 1; var15 < var14; var15++) {
                  var0.line(
                     var9 + var13[(var15 - 1) * 2] * var8,
                     var10 + var13[(var15 - 1) * 2 + 1] * var8,
                     var9 + var13[var15 * 2] * var8,
                     var10 + var13[var15 * 2 + 1] * var8,
                     var11,
                     var7
                  );
               }
            }
         }
      }
   }

   public static int totalPoints(List<int[]> var0) {
      int var1 = 0;

      for (int[] var3 : var0) {
         var1 += var3.length / 2;
      }

      return var1;
   }
}
