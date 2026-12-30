package com.flpv.client.look;

import com.flpv.look.LookData;

public final class LookRecolor {
   public static final byte NONE = 0;
   public static final byte SKIN = 1;
   public static final byte HAIR = 2;
   public static final byte EYES = 3;
   public static final byte GEAR = 4;
   private static final float MIN_RATIO = 0.35F;
   private static final float MAX_RATIO = 1.8F;

   private LookRecolor() {
   }

   public static int[] apply(int[] var0, byte[] var1, LookData var2) {
      if (var0 != null && var1 != null && var2 != null && var0.length == var1.length) {
         int[] var3 = (int[])var0.clone();
         region(var3, var0, var1, (byte)1, var2.skin);
         region(var3, var0, var1, (byte)2, var2.hair);
         region(var3, var0, var1, (byte)3, var2.eyes);
         return var3;
      } else {
         return null;
      }
   }

   private static void region(int[] var0, int[] var1, byte[] var2, byte var3, int var4) {
      if (var4 >= 0) {
         double var5 = 0.0;
         float var7 = 0.0F;
         int var8 = 0;

         for (int var9 = 0; var9 < var1.length; var9++) {
            if (var2[var9] == var3 && var1[var9] >>> 24 != 0) {
               float var10 = luma(var1[var9]);
               var5 += var10;
               var7 = Math.max(var7, var10);
               var8++;
            }
         }

         if (var8 != 0) {
            float var21 = (float)Math.max(8.0, var5 / var8);
            int var22 = var4 >> 16 & 0xFF;
            int var11 = var4 >> 8 & 0xFF;
            int var12 = var4 & 0xFF;
            float var13 = Math.min(1.8F, var7 / var21);
            float var14 = 255.0F / Math.max(1, Math.max(var22, Math.max(var11, var12)));
            float var15 = var13 > var14 ? Math.max(0.0F, (var14 - 1.0F) / (var13 - 1.0F)) : 1.0F;

            for (int var16 = 0; var16 < var1.length; var16++) {
               if (var2[var16] == var3 && var1[var16] >>> 24 != 0) {
                  float var17 = Math.max(0.35F, Math.min(1.8F, luma(var1[var16]) / var21));
                  if (var17 > 1.0F) {
                     var17 = 1.0F + (var17 - 1.0F) * var15;
                  }

                  int var18 = clamp(Math.round(var22 * var17));
                  int var19 = clamp(Math.round(var11 * var17));
                  int var20 = clamp(Math.round(var12 * var17));
                  var0[var16] = var1[var16] & 0xFF000000 | var20 << 16 | var19 << 8 | var18;
               }
            }
         }
      }
   }

   static float luma(int var0) {
      int var1 = var0 & 0xFF;
      int var2 = var0 >> 8 & 0xFF;
      int var3 = var0 >> 16 & 0xFF;
      return 0.299F * var1 + 0.587F * var2 + 0.114F * var3;
   }

   private static int clamp(int var0) {
      return var0 < 0 ? 0 : Math.min(255, var0);
   }

   public static byte codeOf(int var0) {
      if (var0 >>> 24 < 128) {
         return 0;
      } else {
         int var1 = var0 & 0xFF;
         int var2 = var0 >> 8 & 0xFF;
         int var3 = var0 >> 16 & 0xFF;
         if (var1 > 200 && var2 < 60 && var3 < 60) {
            return 1;
         } else if (var2 > 200 && var1 < 60 && var3 < 60) {
            return 2;
         } else if (var3 > 200 && var1 < 60 && var2 < 60) {
            return 3;
         } else {
            return (byte)(var1 > 200 && var2 > 200 && var3 < 60 ? 4 : 0);
         }
      }
   }
}
